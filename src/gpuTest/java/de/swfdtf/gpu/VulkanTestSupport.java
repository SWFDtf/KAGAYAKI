package de.swfdtf.gpu;

import de.swfdtf.graphics.LwjglVulkanDriver;
import de.swfdtf.graphics.VulkanDevice;
import de.swfdtf.graphics.VulkanDriver;
import de.swfdtf.graphics.VulkanFeature;
import org.junit.jupiter.api.Assumptions;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VK13;
import org.lwjgl.vulkan.VkBufferCreateInfo;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkCommandBufferAllocateInfo;
import org.lwjgl.vulkan.VkCommandBufferBeginInfo;
import org.lwjgl.vulkan.VkCommandBufferSubmitInfo;
import org.lwjgl.vulkan.VkCommandPoolCreateInfo;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkImageCreateInfo;
import org.lwjgl.vulkan.VkImageViewCreateInfo;
import org.lwjgl.vulkan.VkMemoryAllocateInfo;
import org.lwjgl.vulkan.VkMemoryRequirements;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkQueue;
import org.lwjgl.vulkan.VkSubmitInfo2;

import java.nio.LongBuffer;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Gemeinsame Hilfsmittel für echte Vulkan-1.3-Tests im Source-Set {@code gpuTest}.
 *
 * <p>Überspringt Tests sauber per {@link Assumptions}, wenn kein Vulkan-Loader oder kein passendes Vulkan-1.3-Gerät
 * (z. B. Mesa Lavapipe) vorhanden ist.</p>
 */
final class VulkanTestSupport {

    /**
     * Allokierter Vulkan-Puffer samt Speicher.
     *
     * @param buffer {@code VkBuffer}-Handle
     * @param memory {@code VkDeviceMemory}-Handle
     * @param size   angeforderte Größe in Bytes
     */
    record GpuBuffer(long buffer, long memory, long size) {
    }

    /**
     * Allokiertes 2D-Image samt Speicher und View.
     *
     * @param image  {@code VkImage}-Handle
     * @param memory {@code VkDeviceMemory}-Handle
     * @param view   {@code VkImageView}-Handle
     * @param width  Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param format {@code VkFormat}
     * @param aspect {@code VkImageAspectFlags}
     */
    record GpuImage(long image, long memory, long view, int width, int height, int format, int aspect) {
    }

    private VulkanTestSupport() {
    }

    /**
     * Öffnet ein echtes Vulkan-1.3-Gerät oder überspringt den Test per {@link Assumptions}.
     *
     * @param driver     LWJGL-Treiber
     * @param appName    Anwendungsname
     * @param features   geforderte Merkmale
     * @param validation Validation-Layer anfordern
     * @return geöffnetes Gerät
     */
    static VulkanDevice requireDevice(LwjglVulkanDriver driver, String appName, Set<VulkanFeature> features,
                                      boolean validation) {
        Assumptions.assumeTrue(driver.loaderAvailable(), "Kein Vulkan-Loader verfügbar");
        try {
            return VulkanDevice.create(driver, appName, features, validation);
        } catch (VulkanDevice.VulkanUnavailableException e) {
            Assumptions.assumeTrue(false, "Kein Vulkan-1.3-Gerät mit " + features + ": " + e.getMessage());
            throw e;
        }
    }

    /**
     * Legt einen Vulkan-Puffer samt passendem Speicher an.
     *
     * @param phys     physisches Gerät
     * @param device   logisches Gerät
     * @param size     Byte-Größe
     * @param usage    {@code VkBufferUsageFlags}
     * @param memProps {@code VkMemoryPropertyFlags}
     * @return Puffer
     */
    static GpuBuffer createBuffer(VkPhysicalDevice phys, VkDevice device, long size, int usage, int memProps) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkBufferCreateInfo info = VkBufferCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_BUFFER_CREATE_INFO)
                    .size(size)
                    .usage(usage)
                    .sharingMode(VK10.VK_SHARING_MODE_EXCLUSIVE);
            LongBuffer pBuf = stack.mallocLong(1);
            check(VK10.vkCreateBuffer(device, info, null, pBuf), "vkCreateBuffer");
            long buf = pBuf.get(0);

            VkMemoryRequirements req = VkMemoryRequirements.calloc(stack);
            VK10.vkGetBufferMemoryRequirements(device, buf, req);
            int typeIndex = LwjglVulkanDriver.findMemoryType(phys, req.memoryTypeBits(), memProps);
            VkMemoryAllocateInfo alloc = VkMemoryAllocateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO)
                    .allocationSize(req.size())
                    .memoryTypeIndex(typeIndex);
            LongBuffer pMem = stack.mallocLong(1);
            check(VK10.vkAllocateMemory(device, alloc, null, pMem), "vkAllocateMemory");
            long mem = pMem.get(0);
            check(VK10.vkBindBufferMemory(device, buf, mem, 0L), "vkBindBufferMemory");
            return new GpuBuffer(buf, mem, size);
        }
    }

    /**
     * Zerstört einen Puffer samt Speicher.
     *
     * @param device logisches Gerät
     * @param buffer Puffer
     */
    static void destroyBuffer(VkDevice device, GpuBuffer buffer) {
        if (buffer == null) {
            return;
        }
        VK10.vkDestroyBuffer(device, buffer.buffer(), null);
        VK10.vkFreeMemory(device, buffer.memory(), null);
    }

    /**
     * Legt ein 2D-Image samt Speicher und View an.
     *
     * @param phys   physisches Gerät
     * @param device logisches Gerät
     * @param width  Breite
     * @param height Höhe
     * @param format {@code VkFormat}
     * @param usage  {@code VkImageUsageFlags}
     * @param aspect {@code VkImageAspectFlags}
     * @return Image
     */
    static GpuImage createImage(VkPhysicalDevice phys, VkDevice device, int width, int height, int format,
                                int usage, int aspect) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkImageCreateInfo info = VkImageCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_IMAGE_CREATE_INFO)
                    .imageType(VK10.VK_IMAGE_TYPE_2D)
                    .format(format)
                    .mipLevels(1)
                    .arrayLayers(1)
                    .samples(VK10.VK_SAMPLE_COUNT_1_BIT)
                    .tiling(VK10.VK_IMAGE_TILING_OPTIMAL)
                    .usage(usage)
                    .sharingMode(VK10.VK_SHARING_MODE_EXCLUSIVE)
                    .initialLayout(VK10.VK_IMAGE_LAYOUT_UNDEFINED);
            info.extent().set(width, height, 1);

            LongBuffer pImg = stack.mallocLong(1);
            check(VK10.vkCreateImage(device, info, null, pImg), "vkCreateImage");
            long img = pImg.get(0);

            VkMemoryRequirements req = VkMemoryRequirements.calloc(stack);
            VK10.vkGetImageMemoryRequirements(device, img, req);
            int typeIndex = LwjglVulkanDriver.findMemoryType(phys, req.memoryTypeBits(),
                    VK10.VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT);
            VkMemoryAllocateInfo alloc = VkMemoryAllocateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO)
                    .allocationSize(req.size())
                    .memoryTypeIndex(typeIndex);
            LongBuffer pMem = stack.mallocLong(1);
            check(VK10.vkAllocateMemory(device, alloc, null, pMem), "vkAllocateMemory(image)");
            long mem = pMem.get(0);
            check(VK10.vkBindImageMemory(device, img, mem, 0L), "vkBindImageMemory");

            VkImageViewCreateInfo viewInfo = VkImageViewCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_IMAGE_VIEW_CREATE_INFO)
                    .image(img)
                    .viewType(VK10.VK_IMAGE_VIEW_TYPE_2D)
                    .format(format)
                    .subresourceRange(r -> r.aspectMask(aspect).baseMipLevel(0).levelCount(1)
                            .baseArrayLayer(0).layerCount(1));
            LongBuffer pView = stack.mallocLong(1);
            check(VK10.vkCreateImageView(device, viewInfo, null, pView), "vkCreateImageView");
            return new GpuImage(img, mem, pView.get(0), width, height, format, aspect);
        }
    }

    /**
     * Zerstört ImageView, Image und Speicher.
     *
     * @param device logisches Gerät
     * @param image  Image
     */
    static void destroyImage(VkDevice device, GpuImage image) {
        if (image == null) {
            return;
        }
        VK10.vkDestroyImageView(device, image.view(), null);
        VK10.vkDestroyImage(device, image.image(), null);
        VK10.vkFreeMemory(device, image.memory(), null);
    }

    /**
     * Zeichnet einen einmaligen Command-Buffer auf, schickt ihn per {@code vkQueueSubmit2} ab und wartet auf das Ende.
     *
     * @param device      logisches Gerät
     * @param queue       Queue
     * @param queueFamily Queue-Familie
     * @param recorder    Befehlsaufzeichnung
     */
    static void submitAndWait(VkDevice device, VkQueue queue, int queueFamily, Consumer<VkCommandBuffer> recorder) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkCommandPoolCreateInfo poolInfo = VkCommandPoolCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_COMMAND_POOL_CREATE_INFO)
                    .queueFamilyIndex(queueFamily);
            LongBuffer pPool = stack.mallocLong(1);
            check(VK10.vkCreateCommandPool(device, poolInfo, null, pPool), "vkCreateCommandPool");
            long pool = pPool.get(0);
            try {
                VkCommandBufferAllocateInfo allocInfo = VkCommandBufferAllocateInfo.calloc(stack)
                        .sType(VK10.VK_STRUCTURE_TYPE_COMMAND_BUFFER_ALLOCATE_INFO)
                        .commandPool(pool)
                        .level(VK10.VK_COMMAND_BUFFER_LEVEL_PRIMARY)
                        .commandBufferCount(1);
                PointerBuffer pCmd = stack.mallocPointer(1);
                check(VK10.vkAllocateCommandBuffers(device, allocInfo, pCmd), "vkAllocateCommandBuffers");
                VkCommandBuffer cmd = new VkCommandBuffer(pCmd.get(0), device);

                VkCommandBufferBeginInfo beginInfo = VkCommandBufferBeginInfo.calloc(stack)
                        .sType(VK10.VK_STRUCTURE_TYPE_COMMAND_BUFFER_BEGIN_INFO)
                        .flags(VK10.VK_COMMAND_BUFFER_USAGE_ONE_TIME_SUBMIT_BIT);
                check(VK10.vkBeginCommandBuffer(cmd, beginInfo), "vkBeginCommandBuffer");
                recorder.accept(cmd);
                check(VK10.vkEndCommandBuffer(cmd), "vkEndCommandBuffer");

                VkCommandBufferSubmitInfo.Buffer cmdInfo = VkCommandBufferSubmitInfo.calloc(1, stack);
                cmdInfo.get(0)
                        .sType(VK13.VK_STRUCTURE_TYPE_COMMAND_BUFFER_SUBMIT_INFO)
                        .commandBuffer(cmd);
                VkSubmitInfo2.Buffer submit = VkSubmitInfo2.calloc(1, stack);
                submit.get(0)
                        .sType(VK13.VK_STRUCTURE_TYPE_SUBMIT_INFO_2)
                        .pCommandBufferInfos(cmdInfo);
                check(VK13.vkQueueSubmit2(queue, submit, VK10.VK_NULL_HANDLE), "vkQueueSubmit2");
                check(VK10.vkQueueWaitIdle(queue), "vkQueueWaitIdle");
            } finally {
                VK10.vkDestroyCommandPool(device, pool, null);
            }
        }
    }

    /**
     * Prüft ein {@code VkResult} auf {@code VK_SUCCESS}.
     *
     * @param result Rückgabewert
     * @param call   Aufrufname
     */
    static void check(int result, String call) {
        if (result != VK10.VK_SUCCESS) {
            throw new VulkanDriver.VulkanException(call + " fehlgeschlagen: VkResult=" + result);
        }
    }
}
