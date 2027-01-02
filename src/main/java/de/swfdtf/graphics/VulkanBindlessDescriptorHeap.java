package de.swfdtf.graphics;

import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VK11;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkDescriptorBufferInfo;
import org.lwjgl.vulkan.VkDescriptorImageInfo;
import org.lwjgl.vulkan.VkDescriptorPoolCreateInfo;
import org.lwjgl.vulkan.VkDescriptorPoolSize;
import org.lwjgl.vulkan.VkDescriptorSetAllocateInfo;
import org.lwjgl.vulkan.VkDescriptorSetLayoutBinding;
import org.lwjgl.vulkan.VkDescriptorSetLayoutBindingFlagsCreateInfo;
import org.lwjgl.vulkan.VkDescriptorSetLayoutCreateInfo;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPhysicalDeviceDescriptorIndexingProperties;
import org.lwjgl.vulkan.VkPhysicalDeviceProperties2;
import org.lwjgl.vulkan.VkWriteDescriptorSet;

import java.nio.LongBuffer;
import java.util.Objects;

/**
 * Echte Vulkan-1.2/1.3-Anbindung des {@link BindlessDescriptorHeap} über Descriptor-Indexing ({@code #4623}).
 *
 * <p>Erzeugt genau ein globales {@code VkDescriptorSet} mit drei {@code UPDATE_AFTER_BIND | PARTIALLY_BOUND |
 * UPDATE_UNUSED_WHILE_PENDING}-Bindings (0: {@code SAMPLED_IMAGE}, 1: {@code STORAGE_BUFFER}, 2: {@code SAMPLER}).
 * Die 32-Bit-Handle-Vergabe, Generationsprüfung und das verzögerte Slot-Recycling nach {@link #retireFrames(long)}
 * delegiert diese Klasse an {@link BindlessDescriptorHeap}; jeder Slot-Eintrag wird per
 * {@code vkUpdateDescriptorSets} in das Vulkan-Set geschrieben.</p>
 */
public final class VulkanBindlessDescriptorHeap implements AutoCloseable {

    private static final int BINDING_FLAGS = VK12.VK_DESCRIPTOR_BINDING_UPDATE_AFTER_BIND_BIT
            | VK12.VK_DESCRIPTOR_BINDING_PARTIALLY_BOUND_BIT
            | VK12.VK_DESCRIPTOR_BINDING_UPDATE_UNUSED_WHILE_PENDING_BIT;

    private static final int SHADER_STAGES = VK10.VK_SHADER_STAGE_ALL_GRAPHICS | VK10.VK_SHADER_STAGE_COMPUTE_BIT;

    private static final int MAX_CONTIGUOUS_BATCH = 4096;
    private static final int MAX_SCATTER_BATCH = 256;

    /**
     * Vom physischen Gerät gemeldete Descriptor-Indexing-Grenzen (auf {@link BindlessDescriptorHeap#MAX_DESCRIPTORS}
     * begrenzt).
     *
     * @param maxSampledImages   maximal erlaubte Sampled-Images im Update-after-bind-Set
     * @param maxStorageBuffers  maximal erlaubte Storage-Buffer im Update-after-bind-Set
     * @param maxSamplers        maximal erlaubte Sampler im Update-after-bind-Set
     * @param maxTotalDescriptors maximale Gesamtzahl über alle Update-after-bind-Pools
     */
    public record Limits(int maxSampledImages, int maxStorageBuffers, int maxSamplers, int maxTotalDescriptors) {
    }

    private final VkDevice vkDevice;
    private final BindlessDescriptorHeap heap;
    private final int sampledImageCapacity;
    private final int storageBufferCapacity;
    private final int samplerCapacity;
    private final long descriptorSetLayout;
    private final long descriptorPool;
    private final long descriptorSet;
    private boolean closed;

    /**
     * Fragt die Descriptor-Indexing-Grenzen des physischen Geräts ab.
     *
     * @param device Vulkan-Gerät mit {@link LwjglVulkanDriver}
     * @return Gerätegrenzen
     */
    public static Limits queryLimits(VulkanDevice device) {
        Objects.requireNonNull(device, "device");
        if (!(device.driver() instanceof LwjglVulkanDriver driver)) {
            throw new IllegalArgumentException("VulkanBindlessDescriptorHeap benötigt LwjglVulkanDriver");
        }
        VkPhysicalDevice phys = driver.vkPhysicalDevice(device);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkPhysicalDeviceDescriptorIndexingProperties idx = VkPhysicalDeviceDescriptorIndexingProperties
                    .calloc(stack)
                    .sType(VK12.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_DESCRIPTOR_INDEXING_PROPERTIES);
            VkPhysicalDeviceProperties2 props = VkPhysicalDeviceProperties2.calloc(stack)
                    .sType(VK11.VK_STRUCTURE_TYPE_PHYSICAL_DEVICE_PROPERTIES_2)
                    .pNext(idx.address());
            VK11.vkGetPhysicalDeviceProperties2(phys, props);

            int sampled = clampLimit(Math.min(
                    Integer.toUnsignedLong(idx.maxPerStageDescriptorUpdateAfterBindSampledImages()),
                    Integer.toUnsignedLong(idx.maxDescriptorSetUpdateAfterBindSampledImages())),
                    BindlessDescriptorHeap.MAX_DESCRIPTORS);
            int storage = clampLimit(Math.min(
                    Integer.toUnsignedLong(idx.maxPerStageDescriptorUpdateAfterBindStorageBuffers()),
                    Integer.toUnsignedLong(idx.maxDescriptorSetUpdateAfterBindStorageBuffers())),
                    BindlessDescriptorHeap.MAX_DESCRIPTORS);
            int samplers = clampLimit(Math.min(
                    Integer.toUnsignedLong(idx.maxPerStageDescriptorUpdateAfterBindSamplers()),
                    Integer.toUnsignedLong(idx.maxDescriptorSetUpdateAfterBindSamplers())),
                    BindlessDescriptorHeap.MAX_DESCRIPTORS);
            int total = clampLimit(Integer.toUnsignedLong(idx.maxUpdateAfterBindDescriptorsInAllPools()),
                    Integer.MAX_VALUE);
            return new Limits(sampled, storage, samplers, total);
        }
    }

    /**
     * Erzeugt den Bindless-Heap mit gleicher Kapazität je Binding.
     *
     * @param device          Vulkan-Gerät mit {@link VulkanFeature#DESCRIPTOR_INDEXING}
     * @param capacityPerType Einträge je Binding
     */
    public VulkanBindlessDescriptorHeap(VulkanDevice device, int capacityPerType) {
        this(device, capacityPerType, capacityPerType, capacityPerType);
    }

    /**
     * Erzeugt den Bindless-Heap mit getrennt konfigurierbaren Kapazitäten je Binding.
     *
     * @param device                Vulkan-Gerät mit {@link VulkanFeature#DESCRIPTOR_INDEXING}
     * @param sampledImageCapacity  Kapazität für Binding 0 ({@code SAMPLED_IMAGE})
     * @param storageBufferCapacity Kapazität für Binding 1 ({@code STORAGE_BUFFER})
     * @param samplerCapacity       Kapazität für Binding 2 ({@code SAMPLER})
     */
    public VulkanBindlessDescriptorHeap(VulkanDevice device, int sampledImageCapacity, int storageBufferCapacity,
                                        int samplerCapacity) {
        Objects.requireNonNull(device, "device");
        if (!(device.driver() instanceof LwjglVulkanDriver driver)) {
            throw new IllegalArgumentException("VulkanBindlessDescriptorHeap benötigt LwjglVulkanDriver");
        }
        if (!device.isEnabled(VulkanFeature.DESCRIPTOR_INDEXING)) {
            throw new IllegalArgumentException("DESCRIPTOR_INDEXING muss auf dem VulkanDevice aktiviert sein");
        }
        validateCapacity("sampledImageCapacity", sampledImageCapacity);
        validateCapacity("storageBufferCapacity", storageBufferCapacity);
        validateCapacity("samplerCapacity", samplerCapacity);

        this.vkDevice = driver.vkDevice(device);
        this.sampledImageCapacity = sampledImageCapacity;
        this.storageBufferCapacity = storageBufferCapacity;
        this.samplerCapacity = samplerCapacity;
        int maxCap = Math.max(sampledImageCapacity, Math.max(storageBufferCapacity, samplerCapacity));
        this.heap = new BindlessDescriptorHeap(maxCap);

        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkDescriptorSetLayoutBinding.Buffer bindings = VkDescriptorSetLayoutBinding.calloc(3, stack);
            bindings.get(0)
                    .binding(0)
                    .descriptorType(VK10.VK_DESCRIPTOR_TYPE_SAMPLED_IMAGE)
                    .descriptorCount(sampledImageCapacity)
                    .stageFlags(SHADER_STAGES);
            bindings.get(1)
                    .binding(1)
                    .descriptorType(VK10.VK_DESCRIPTOR_TYPE_STORAGE_BUFFER)
                    .descriptorCount(storageBufferCapacity)
                    .stageFlags(SHADER_STAGES);
            bindings.get(2)
                    .binding(2)
                    .descriptorType(VK10.VK_DESCRIPTOR_TYPE_SAMPLER)
                    .descriptorCount(samplerCapacity)
                    .stageFlags(SHADER_STAGES);

            VkDescriptorSetLayoutBindingFlagsCreateInfo flagsInfo = VkDescriptorSetLayoutBindingFlagsCreateInfo
                    .calloc(stack)
                    .sType(VK12.VK_STRUCTURE_TYPE_DESCRIPTOR_SET_LAYOUT_BINDING_FLAGS_CREATE_INFO)
                    .pBindingFlags(stack.ints(BINDING_FLAGS, BINDING_FLAGS, BINDING_FLAGS));

            VkDescriptorSetLayoutCreateInfo layoutInfo = VkDescriptorSetLayoutCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_DESCRIPTOR_SET_LAYOUT_CREATE_INFO)
                    .pNext(flagsInfo.address())
                    .flags(VK12.VK_DESCRIPTOR_SET_LAYOUT_CREATE_UPDATE_AFTER_BIND_POOL_BIT)
                    .pBindings(bindings);

            LongBuffer pLayout = stack.mallocLong(1);
            check(VK10.vkCreateDescriptorSetLayout(vkDevice, layoutInfo, null, pLayout),
                    "vkCreateDescriptorSetLayout");
            this.descriptorSetLayout = pLayout.get(0);
            driver.recordCreated(VulkanObjectType.DESCRIPTOR_SET_LAYOUT);

            VkDescriptorPoolSize.Buffer poolSizes = VkDescriptorPoolSize.calloc(3, stack);
            poolSizes.get(0).type(VK10.VK_DESCRIPTOR_TYPE_SAMPLED_IMAGE).descriptorCount(sampledImageCapacity);
            poolSizes.get(1).type(VK10.VK_DESCRIPTOR_TYPE_STORAGE_BUFFER).descriptorCount(storageBufferCapacity);
            poolSizes.get(2).type(VK10.VK_DESCRIPTOR_TYPE_SAMPLER).descriptorCount(samplerCapacity);

            VkDescriptorPoolCreateInfo poolInfo = VkDescriptorPoolCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_DESCRIPTOR_POOL_CREATE_INFO)
                    .flags(VK12.VK_DESCRIPTOR_POOL_CREATE_UPDATE_AFTER_BIND_BIT)
                    .maxSets(1)
                    .pPoolSizes(poolSizes);

            LongBuffer pPool = stack.mallocLong(1);
            check(VK10.vkCreateDescriptorPool(vkDevice, poolInfo, null, pPool), "vkCreateDescriptorPool");
            this.descriptorPool = pPool.get(0);
            driver.recordCreated(VulkanObjectType.DESCRIPTOR_POOL);

            VkDescriptorSetAllocateInfo allocInfo = VkDescriptorSetAllocateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_DESCRIPTOR_SET_ALLOCATE_INFO)
                    .descriptorPool(descriptorPool)
                    .pSetLayouts(stack.longs(descriptorSetLayout));

            LongBuffer pSet = stack.mallocLong(1);
            check(VK10.vkAllocateDescriptorSets(vkDevice, allocInfo, pSet), "vkAllocateDescriptorSets");
            this.descriptorSet = pSet.get(0);
            driver.recordCreated(VulkanObjectType.DESCRIPTOR_SET);
        }
    }

    /**
     * Belegt einen Sampled-Image-Slot und schreibt den Descriptor per {@code vkUpdateDescriptorSets}.
     *
     * @param imageView {@code VkImageView}-Handle (Image muss beim Sampling in {@code SHADER_READ_ONLY_OPTIMAL} sein)
     * @return 32-Bit-Handle für Push-Constants/Buffer
     */
    public int allocateSampledImage(long imageView) {
        requireOpen();
        int handle = heap.allocate(BindlessDescriptorHeap.DescriptorType.SAMPLED_IMAGE, imageView);
        int index = BindlessDescriptorHeap.indexOf(handle);
        if (index >= sampledImageCapacity) {
            throw new IllegalStateException("SAMPLED_IMAGE-Binding voll (" + sampledImageCapacity + ")");
        }
        writeSingleSampledImage(index, imageView);
        return handle;
    }

    /**
     * Belegt viele Sampled-Image-Slots auf einmal und schreibt die Descriptoren gebündelt über
     * {@code vkUpdateDescriptorSets}.
     *
     * @param imageViews Array der {@code VkImageView}-Handles
     * @return zugehörige 32-Bit-Handles
     */
    public int[] allocateSampledImages(long[] imageViews) {
        requireOpen();
        Objects.requireNonNull(imageViews, "imageViews");
        int n = imageViews.length;
        int[] handles = new int[n];
        for (int i = 0; i < n; i++) {
            int h = heap.allocate(BindlessDescriptorHeap.DescriptorType.SAMPLED_IMAGE, imageViews[i]);
            int index = BindlessDescriptorHeap.indexOf(h);
            if (index >= sampledImageCapacity) {
                throw new IllegalStateException("SAMPLED_IMAGE-Binding voll (" + sampledImageCapacity + ")");
            }
            handles[i] = h;
        }
        writeSampledImageBatch(handles, imageViews);
        return handles;
    }

    /**
     * Aktualisiert das {@code VkImageView} eines bestehenden Sampled-Image-Handles (Update-after-bind).
     *
     * @param handle    gültiges Handle
     * @param imageView neues {@code VkImageView}-Handle
     */
    public void updateSampledImage(int handle, long imageView) {
        requireOpen();
        heap.update(handle, imageView);
        writeSingleSampledImage(BindlessDescriptorHeap.indexOf(handle), imageView);
    }

    /**
     * Belegt einen Storage-Buffer-Slot und schreibt den Descriptor.
     *
     * @param buffer {@code VkBuffer}-Handle
     * @param offset Byte-Offset
     * @param range  Größe in Bytes oder {@code VK_WHOLE_SIZE}
     * @return 32-Bit-Handle
     */
    public int allocateStorageBuffer(long buffer, long offset, long range) {
        requireOpen();
        int handle = heap.allocate(BindlessDescriptorHeap.DescriptorType.STORAGE_BUFFER, buffer);
        int index = BindlessDescriptorHeap.indexOf(handle);
        if (index >= storageBufferCapacity) {
            throw new IllegalStateException("STORAGE_BUFFER-Binding voll (" + storageBufferCapacity + ")");
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkDescriptorBufferInfo.Buffer bufInfo = VkDescriptorBufferInfo.calloc(1, stack);
            bufInfo.get(0).buffer(buffer).offset(offset).range(range);

            VkWriteDescriptorSet.Buffer write = VkWriteDescriptorSet.calloc(1, stack);
            write.get(0)
                    .sType(VK10.VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET)
                    .dstSet(descriptorSet)
                    .dstBinding(1)
                    .dstArrayElement(index)
                    .descriptorCount(1)
                    .descriptorType(VK10.VK_DESCRIPTOR_TYPE_STORAGE_BUFFER)
                    .pBufferInfo(bufInfo);
            VK10.vkUpdateDescriptorSets(vkDevice, write, null);
        }
        return handle;
    }

    /**
     * Belegt einen Sampler-Slot und schreibt den Descriptor.
     *
     * @param sampler {@code VkSampler}-Handle
     * @return 32-Bit-Handle
     */
    public int allocateSampler(long sampler) {
        requireOpen();
        int handle = heap.allocate(BindlessDescriptorHeap.DescriptorType.SAMPLER, sampler);
        int index = BindlessDescriptorHeap.indexOf(handle);
        if (index >= samplerCapacity) {
            throw new IllegalStateException("SAMPLER-Binding voll (" + samplerCapacity + ")");
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkDescriptorImageInfo.Buffer imgInfo = VkDescriptorImageInfo.calloc(1, stack);
            imgInfo.get(0)
                    .sampler(sampler)
                    .imageView(VK10.VK_NULL_HANDLE)
                    .imageLayout(VK10.VK_IMAGE_LAYOUT_UNDEFINED);

            VkWriteDescriptorSet.Buffer write = VkWriteDescriptorSet.calloc(1, stack);
            write.get(0)
                    .sType(VK10.VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET)
                    .dstSet(descriptorSet)
                    .dstBinding(2)
                    .dstArrayElement(index)
                    .descriptorCount(1)
                    .descriptorType(VK10.VK_DESCRIPTOR_TYPE_SAMPLER)
                    .pImageInfo(imgInfo);
            VK10.vkUpdateDescriptorSets(vkDevice, write, null);
        }
        return handle;
    }

    /**
     * Merkt ein Handle zur Freigabe vor; der Slot wird erst nach {@link #retireFrames(long)} recycelt.
     *
     * @param handle          Handle
     * @param lastUsedInFrame Frame-Nummer der letzten GPU-Nutzung
     */
    public void release(int handle, long lastUsedInFrame) {
        requireOpen();
        heap.release(handle, lastUsedInFrame);
    }

    /**
     * Gibt alle vorgemerkten Slots bis einschließlich {@code completedFrame} zur Wiederverwendung frei.
     *
     * @param completedFrame abgeschlossene Frame-Nummer (z. B. Wert der Grafik-Timeline)
     * @return Anzahl recycelter Slots
     */
    public int retireFrames(long completedFrame) {
        requireOpen();
        return heap.retireFrames(completedFrame);
    }

    /**
     * Bindet das globale Bindless-Set an Set 0 des Command-Buffers und zählt die Bindung im {@link #logicalHeap()}.
     *
     * @param commandBuffer  Command-Buffer
     * @param pipelineLayout Pipeline-Layout, das {@link #descriptorSetLayout()} an Set 0 nutzt
     * @param bindPoint      {@code VK_PIPELINE_BIND_POINT_GRAPHICS} oder {@code VK_PIPELINE_BIND_POINT_COMPUTE}
     */
    public void bind(VkCommandBuffer commandBuffer, long pipelineLayout, int bindPoint) {
        requireOpen();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VK10.vkCmdBindDescriptorSets(commandBuffer, bindPoint, pipelineLayout, 0,
                    stack.longs(descriptorSet), null);
        }
        heap.recordSetBind();
    }

    /**
     * Zugrunde liegende logische Slot-Verwaltung.
     *
     * @return {@link BindlessDescriptorHeap}
     */
    public BindlessDescriptorHeap logicalHeap() {
        return heap;
    }

    /**
     * {@code VkDescriptorSetLayout}-Handle des globalen Sets.
     *
     * @return Handle
     */
    public long descriptorSetLayout() {
        return descriptorSetLayout;
    }

    /**
     * {@code VkDescriptorSet}-Handle des globalen Sets.
     *
     * @return Handle
     */
    public long descriptorSet() {
        return descriptorSet;
    }

    /**
     * Kapazität für Sampled-Images (Binding 0).
     *
     * @return Kapazität
     */
    public int sampledImageCapacity() {
        return sampledImageCapacity;
    }

    /**
     * Kapazität für Storage-Buffer (Binding 1).
     *
     * @return Kapazität
     */
    public int storageBufferCapacity() {
        return storageBufferCapacity;
    }

    /**
     * Kapazität für Sampler (Binding 2).
     *
     * @return Kapazität
     */
    public int samplerCapacity() {
        return samplerCapacity;
    }

    /**
     * Anzahl bisheriger {@link #bind}-Aufrufe.
     *
     * @return Set-Bindungen
     */
    public int setBindCount() {
        return heap.setBindCount();
    }

    /** Zerstört Descriptor-Pool und Descriptor-Set-Layout. */
    @Override
    public void close() {
        if (closed) {
            return;
        }
        closed = true;
        VK10.vkDestroyDescriptorPool(vkDevice, descriptorPool, null);
        VK10.vkDestroyDescriptorSetLayout(vkDevice, descriptorSetLayout, null);
    }

    private void writeSingleSampledImage(int index, long imageView) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkDescriptorImageInfo.Buffer imgInfo = VkDescriptorImageInfo.calloc(1, stack);
            imgInfo.get(0)
                    .sampler(VK10.VK_NULL_HANDLE)
                    .imageView(imageView)
                    .imageLayout(VK10.VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL);

            VkWriteDescriptorSet.Buffer write = VkWriteDescriptorSet.calloc(1, stack);
            write.get(0)
                    .sType(VK10.VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET)
                    .dstSet(descriptorSet)
                    .dstBinding(0)
                    .dstArrayElement(index)
                    .descriptorCount(1)
                    .descriptorType(VK10.VK_DESCRIPTOR_TYPE_SAMPLED_IMAGE)
                    .pImageInfo(imgInfo);
            VK10.vkUpdateDescriptorSets(vkDevice, write, null);
        }
    }

    private void writeSampledImageBatch(int[] handles, long[] imageViews) {
        int n = handles.length;
        int i = 0;
        while (i < n) {
            int startSlot = BindlessDescriptorHeap.indexOf(handles[i]);
            int runEnd = i + 1;
            while (runEnd < n && runEnd - i < MAX_CONTIGUOUS_BATCH
                    && BindlessDescriptorHeap.indexOf(handles[runEnd]) == startSlot + (runEnd - i)) {
                runEnd++;
            }
            int runLen = runEnd - i;
            if (runLen >= 4) {
                VkDescriptorImageInfo.Buffer imgInfos = VkDescriptorImageInfo.calloc(runLen);
                VkWriteDescriptorSet.Buffer write = VkWriteDescriptorSet.calloc(1);
                try {
                    for (int k = 0; k < runLen; k++) {
                        imgInfos.get(k)
                                .sampler(VK10.VK_NULL_HANDLE)
                                .imageView(imageViews[i + k])
                                .imageLayout(VK10.VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL);
                    }
                    write.get(0)
                            .sType(VK10.VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET)
                            .dstSet(descriptorSet)
                            .dstBinding(0)
                            .dstArrayElement(startSlot)
                            .descriptorCount(runLen)
                            .descriptorType(VK10.VK_DESCRIPTOR_TYPE_SAMPLED_IMAGE)
                            .pImageInfo(imgInfos);
                    VK10.vkUpdateDescriptorSets(vkDevice, write, null);
                } finally {
                    write.free();
                    imgInfos.free();
                }
                i = runEnd;
            } else {
                int batchLen = Math.min(MAX_SCATTER_BATCH, n - i);
                VkDescriptorImageInfo.Buffer imgInfos = VkDescriptorImageInfo.calloc(batchLen);
                VkWriteDescriptorSet.Buffer writes = VkWriteDescriptorSet.calloc(batchLen);
                try {
                    for (int k = 0; k < batchLen; k++) {
                        imgInfos.get(k)
                                .sampler(VK10.VK_NULL_HANDLE)
                                .imageView(imageViews[i + k])
                                .imageLayout(VK10.VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL);
                        VkDescriptorImageInfo.Buffer slice = VkDescriptorImageInfo.create(imgInfos.address(k), 1);
                        writes.get(k)
                                .sType(VK10.VK_STRUCTURE_TYPE_WRITE_DESCRIPTOR_SET)
                                .dstSet(descriptorSet)
                                .dstBinding(0)
                                .dstArrayElement(BindlessDescriptorHeap.indexOf(handles[i + k]))
                                .descriptorCount(1)
                                .descriptorType(VK10.VK_DESCRIPTOR_TYPE_SAMPLED_IMAGE)
                                .pImageInfo(slice);
                    }
                    VK10.vkUpdateDescriptorSets(vkDevice, writes, null);
                } finally {
                    writes.free();
                    imgInfos.free();
                }
                i += batchLen;
            }
        }
    }

    private static void validateCapacity(String name, int capacity) {
        if (capacity < 1 || capacity > BindlessDescriptorHeap.MAX_DESCRIPTORS) {
            throw new IllegalArgumentException(name + " 1.." + BindlessDescriptorHeap.MAX_DESCRIPTORS
                    + ": " + capacity);
        }
    }

    private static int clampLimit(long unsignedValue, int cap) {
        return (int) Math.min(unsignedValue, cap);
    }

    private void requireOpen() {
        if (closed) {
            throw new IllegalStateException("VulkanBindlessDescriptorHeap ist bereits geschlossen");
        }
    }

    private static void check(int result, String call) {
        if (result != VK10.VK_SUCCESS) {
            throw new VulkanDriver.VulkanException(call + " fehlgeschlagen: VkResult=" + result);
        }
    }
}
