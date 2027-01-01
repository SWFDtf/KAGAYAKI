package de.swfdtf.gpu;

import de.swfdtf.graphics.BindlessDescriptorHeap;
import de.swfdtf.graphics.LwjglVulkanDriver;
import de.swfdtf.graphics.VulkanBindlessDescriptorHeap;
import de.swfdtf.graphics.VulkanDevice;
import de.swfdtf.graphics.VulkanFeature;
import de.swfdtf.graphics.VulkanShaderCompiler;
import de.swfdtf.graphics.VulkanTimelineScheduler;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VK13;
import org.lwjgl.vulkan.VkBufferImageCopy;
import org.lwjgl.vulkan.VkClearValue;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkDependencyInfo;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkGraphicsPipelineCreateInfo;
import org.lwjgl.vulkan.VkImageCreateInfo;
import org.lwjgl.vulkan.VkImageMemoryBarrier2;
import org.lwjgl.vulkan.VkImageViewCreateInfo;
import org.lwjgl.vulkan.VkMemoryAllocateInfo;
import org.lwjgl.vulkan.VkMemoryRequirements;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkPipelineColorBlendAttachmentState;
import org.lwjgl.vulkan.VkPipelineColorBlendStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineDynamicStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineInputAssemblyStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineLayoutCreateInfo;
import org.lwjgl.vulkan.VkPipelineMultisampleStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineRasterizationStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineRenderingCreateInfo;
import org.lwjgl.vulkan.VkPipelineShaderStageCreateInfo;
import org.lwjgl.vulkan.VkPipelineVertexInputStateCreateInfo;
import org.lwjgl.vulkan.VkPipelineViewportStateCreateInfo;
import org.lwjgl.vulkan.VkPushConstantRange;
import org.lwjgl.vulkan.VkQueue;
import org.lwjgl.vulkan.VkRect2D;
import org.lwjgl.vulkan.VkRenderingAttachmentInfo;
import org.lwjgl.vulkan.VkRenderingInfo;
import org.lwjgl.vulkan.VkSamplerCreateInfo;
import org.lwjgl.vulkan.VkViewport;

import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.LongBuffer;
import java.util.EnumSet;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Echter Vulkan-GPU-Test für {@code #4623}: Bindet 100 000 Texturen in ein globales
 * {@code UPDATE_AFTER_BIND | PARTIALLY_BOUND}-Descriptor-Set ({@link VulkanBindlessDescriptorHeap}), rendert alle
 * 100 000 Texturen über 32-Bit-Handles im Push-Constant-Block ohne Set-Rebind und prüft das Slot-Recycling nach
 * GPU-Frame-Retire.
 */
class BindlessDescriptorHeapGpuTest {

    private static final int TEXTURES = 100_000;
    private static final int DISTINCT_IMAGES = 256;
    private static final int GRID_W = 320;
    private static final int GRID_H = 320;

    private static final String VERTEX_GLSL = """
            #version 450
            layout(push_constant) uniform Push {
                uint bufferHandle;
                uint samplerHandle;
                uint gridWidth;
                uint gridHeight;
            } pc;
            layout(location = 0) flat out uint vInstance;
            void main() {
                uint idx = uint(gl_InstanceIndex);
                uint gx = idx % pc.gridWidth;
                uint gy = idx / pc.gridWidth;
                vec2 corners[6] = vec2[](
                    vec2(0.0, 0.0), vec2(1.0, 0.0), vec2(1.0, 1.0),
                    vec2(0.0, 0.0), vec2(1.0, 1.0), vec2(0.0, 1.0)
                );
                vec2 p = (vec2(float(gx), float(gy)) + corners[gl_VertexIndex])
                        / vec2(float(pc.gridWidth), float(pc.gridHeight));
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
                vInstance = idx;
            }
            """;

    private static final String FRAGMENT_GLSL = """
            #version 450
            #extension GL_EXT_nonuniform_qualifier : require
            layout(set = 0, binding = 0) uniform texture2D uTextures[];
            layout(set = 0, binding = 1) readonly buffer HandleBuffer { uint handles[]; } uBuffers[];
            layout(set = 0, binding = 2) uniform sampler uSamplers[];
            layout(push_constant) uniform Push {
                uint bufferHandle;
                uint samplerHandle;
                uint gridWidth;
                uint gridHeight;
            } pc;
            layout(location = 0) flat in uint vInstance;
            layout(location = 0) out vec4 fragColor;
            void main() {
                uint bufIdx = pc.bufferHandle & 0xFFFFFu;
                uint sampIdx = pc.samplerHandle & 0xFFFFFu;
                uint texHandle = uBuffers[bufIdx].handles[vInstance];
                uint texIdx = texHandle & 0xFFFFFu;
                fragColor = texture(sampler2D(uTextures[nonuniformEXT(texIdx)], uSamplers[sampIdx]), vec2(0.5, 0.5));
            }
            """;

    @Test
    void bindsAndRendersOneHundredThousandTexturesWithoutSetRebindAndRecyclesAfterRetire() {
        LwjglVulkanDriver driver = new LwjglVulkanDriver(true, false, null);
        VulkanDevice device = VulkanTestSupport.requireDevice(driver, "BindlessDescriptorHeapGpuTest",
                EnumSet.of(VulkanFeature.DYNAMIC_RENDERING, VulkanFeature.SYNCHRONIZATION_2,
                        VulkanFeature.TIMELINE_SEMAPHORE, VulkanFeature.DESCRIPTOR_INDEXING), true);
        try {
            Assumptions.assumeTrue(driver.hasValidationLayer(device),
                    "VK_LAYER_KHRONOS_validation nicht installiert");
            VulkanBindlessDescriptorHeap.Limits limits = VulkanBindlessDescriptorHeap.queryLimits(device);
            Assumptions.assumeTrue(limits.maxSampledImages() >= TEXTURES + 1,
                    "Gerät unterstützt < " + (TEXTURES + 1) + " Update-after-bind Sampled-Images: " + limits);

            VkPhysicalDevice phys = driver.vkPhysicalDevice(device);
            VkDevice vkDevice = driver.vkDevice(device);
            int graphicsFamily = device.queueFamilies().graphics();
            VkQueue graphicsQueue = driver.vkQueue(device, graphicsFamily, 0);

            long[] images = new long[DISTINCT_IMAGES];
            long[] views = new long[DISTINCT_IMAGES];
            long sharedImageMem = 0L;
            long sampler = 0L;
            long pipelineLayout = 0L;
            long pipeline = 0L;
            long vsModule = 0L;
            long fsModule = 0L;
            VulkanTestSupport.GpuBuffer handleBuf = null;
            VulkanTestSupport.GpuImage colorTarget = null;
            VulkanTestSupport.GpuBuffer readbackBuf = null;

            try (VulkanBindlessDescriptorHeap heap = new VulkanBindlessDescriptorHeap(device, TEXTURES + 1, 16, 16);
                 VulkanTimelineScheduler scheduler = new VulkanTimelineScheduler(device, 3, 4)) {
                // 256 unterscheidbare 2x2-Texturen in einem gemeinsamen VkDeviceMemory anlegen und füllen.
                sharedImageMem = createAndUploadPaletteImages(phys, vkDevice, graphicsQueue, graphicsFamily,
                        images, views);
                sampler = createNearestSampler(vkDevice);

                int samplerHandle = heap.allocateSampler(sampler);
                long[] views100k = new long[TEXTURES];
                for (int i = 0; i < TEXTURES; i++) {
                    views100k[i] = views[i & 255];
                }
                int[] handles = heap.allocateSampledImages(views100k);
                assertEquals(TEXTURES,
                        heap.logicalHeap().liveCount(BindlessDescriptorHeap.DescriptorType.SAMPLED_IMAGE));
                assertEquals(TEXTURES,
                        heap.logicalHeap().highWaterMark(BindlessDescriptorHeap.DescriptorType.SAMPLED_IMAGE));

                int hostFlags = VK10.VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK10.VK_MEMORY_PROPERTY_HOST_COHERENT_BIT;
                handleBuf = VulkanTestSupport.createBuffer(phys, vkDevice, (long) TEXTURES * Integer.BYTES,
                        VK10.VK_BUFFER_USAGE_STORAGE_BUFFER_BIT, hostFlags);
                writeInts(vkDevice, handleBuf, handles);
                int bufferHandle = heap.allocateStorageBuffer(handleBuf.buffer(), 0L, VK10.VK_WHOLE_SIZE);

                colorTarget = VulkanTestSupport.createImage(phys, vkDevice, GRID_W, GRID_H,
                        VK10.VK_FORMAT_R8G8B8A8_UNORM,
                        VK10.VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT | VK10.VK_IMAGE_USAGE_TRANSFER_SRC_BIT,
                        VK10.VK_IMAGE_ASPECT_COLOR_BIT);
                readbackBuf = VulkanTestSupport.createBuffer(phys, vkDevice, (long) GRID_W * GRID_H * 4L,
                        VK10.VK_BUFFER_USAGE_TRANSFER_DST_BIT, hostFlags);

                vsModule = VulkanShaderCompiler.createShaderModule(vkDevice,
                        VulkanShaderCompiler.compileGlsl(VERTEX_GLSL, VulkanShaderCompiler.Stage.VERTEX,
                                "bindless.vert", true));
                fsModule = VulkanShaderCompiler.createShaderModule(vkDevice,
                        VulkanShaderCompiler.compileGlsl(FRAGMENT_GLSL, VulkanShaderCompiler.Stage.FRAGMENT,
                                "bindless.frag", true));
                pipelineLayout = createPipelineLayout(vkDevice, heap.descriptorSetLayout());
                pipeline = createGraphicsPipeline(vkDevice, pipelineLayout, vsModule, fsModule);

                // Frame 1: alle 100 000 Texturen mit genau einem Descriptor-Set-Bind rendern.
                VulkanTimelineScheduler.FrameSlot frame1 = scheduler.beginFrame();
                recordBindlessFrame(frame1.commandBuffer(), heap, pipelineLayout, pipeline, colorTarget, readbackBuf,
                        bufferHandle, samplerHandle, true);
                scheduler.submitFrame(frame1);
                assertEquals(1, heap.setBindCount(), "Genau 1 Set-Bind für 100 000 Texturen");

                // Freigabe von 50 000 Handles für Frame 1: vor Retire kein Slot-Recycling.
                for (int i = 0; i < TEXTURES; i += 2) {
                    heap.release(handles[i], frame1.number());
                }
                int freshBeforeRetire = heap.allocateSampledImage(views[0]);
                assertEquals(TEXTURES, BindlessDescriptorHeap.indexOf(freshBeforeRetire),
                        "Kein Recycling vor Frame-Retire");
                assertTrue(heap.logicalHeap().isValid(handles[0]));
                assertEquals(0, heap.retireFrames(0L));

                // Auf Frame 1 warten und alle 100 000 gerenderten Pixel prüfen.
                scheduler.waitIdle();
                assertEquals(1L, scheduler.graphicsTimelineValue());
                byte[] pixels1 = readBytes(vkDevice, readbackBuf, GRID_W * GRID_H * 4);
                for (int i = 0; i < TEXTURES; i++) {
                    int expectedIdx = i & 255;
                    int off = i * 4;
                    assertEquals(expectedIdx, pixels1[off] & 0xFF, "Frame 1 R bei Textur " + i);
                    assertEquals((expectedIdx * 73) & 255, pixels1[off + 1] & 0xFF, "Frame 1 G bei Textur " + i);
                    assertEquals(255 - expectedIdx, pixels1[off + 2] & 0xFF, "Frame 1 B bei Textur " + i);
                }

                // Frame 1 ist abgeschlossen → retireFrames recycelt alle 50 000 Slots mit Generation 1.
                assertEquals(TEXTURES / 2, heap.retireFrames(scheduler.graphicsTimelineValue()));
                assertFalse(heap.logicalHeap().isValid(handles[0]));
                assertThrows(IllegalStateException.class, () -> heap.logicalHeap().resolve(handles[0]));

                long[] replacementViews = new long[TEXTURES / 2];
                for (int k = 0; k < replacementViews.length; k++) {
                    int origIdx = k * 2;
                    replacementViews[k] = views[(origIdx + 1) & 255];
                }
                int[] recycled = heap.allocateSampledImages(replacementViews);
                Set<Integer> recycledSlots = new HashSet<>();
                for (int k = 0; k < recycled.length; k++) {
                    assertEquals(1, BindlessDescriptorHeap.generationOf(recycled[k]));
                    recycledSlots.add(BindlessDescriptorHeap.indexOf(recycled[k]));
                    handles[k * 2] = recycled[k];
                }
                assertEquals(TEXTURES / 2, recycledSlots.size());
                assertEquals(TEXTURES + 1,
                        heap.logicalHeap().highWaterMark(BindlessDescriptorHeap.DescriptorType.SAMPLED_IMAGE),
                        "Recycling statt Wachstum");

                // Frame 2: aktualisierte Handles ohne Set-Rebind zwischen Draws rendern.
                writeInts(vkDevice, handleBuf, handles);
                VulkanTimelineScheduler.FrameSlot frame2 = scheduler.beginFrame();
                recordBindlessFrame(frame2.commandBuffer(), heap, pipelineLayout, pipeline, colorTarget, readbackBuf,
                        bufferHandle, samplerHandle, false);
                scheduler.submitFrame(frame2);
                scheduler.waitIdle();
                assertEquals(2, heap.setBindCount(), "Genau 1 Set-Bind pro Frame");

                byte[] pixels2 = readBytes(vkDevice, readbackBuf, GRID_W * GRID_H * 4);
                for (int i = 0; i < TEXTURES; i++) {
                    int expectedIdx = ((i & 1) == 0 ? (i + 1) : i) & 255;
                    int off = i * 4;
                    assertEquals(expectedIdx, pixels2[off] & 0xFF, "Frame 2 R bei Textur " + i);
                    assertEquals((expectedIdx * 73) & 255, pixels2[off + 1] & 0xFF, "Frame 2 G bei Textur " + i);
                    assertEquals(255 - expectedIdx, pixels2[off + 2] & 0xFF, "Frame 2 B bei Textur " + i);
                }
                System.out.printf("[#4623 GPU] %s: %d Texturen in 1 Set-Bind gerendert, %d Slots nach Retire recycelt, "
                                + "validation=%d%n",
                        device.physicalDevice().name(), TEXTURES, recycled.length,
                        driver.validationMessages().size());
            } finally {
                VK10.vkDeviceWaitIdle(vkDevice);
                if (pipeline != 0L) {
                    VK10.vkDestroyPipeline(vkDevice, pipeline, null);
                }
                if (pipelineLayout != 0L) {
                    VK10.vkDestroyPipelineLayout(vkDevice, pipelineLayout, null);
                }
                if (fsModule != 0L) {
                    VK10.vkDestroyShaderModule(vkDevice, fsModule, null);
                }
                if (vsModule != 0L) {
                    VK10.vkDestroyShaderModule(vkDevice, vsModule, null);
                }
                VulkanTestSupport.destroyBuffer(vkDevice, readbackBuf);
                VulkanTestSupport.destroyImage(vkDevice, colorTarget);
                VulkanTestSupport.destroyBuffer(vkDevice, handleBuf);
                if (sampler != 0L) {
                    VK10.vkDestroySampler(vkDevice, sampler, null);
                }
                for (int i = 0; i < DISTINCT_IMAGES; i++) {
                    if (views[i] != 0L) {
                        VK10.vkDestroyImageView(vkDevice, views[i], null);
                    }
                    if (images[i] != 0L) {
                        VK10.vkDestroyImage(vkDevice, images[i], null);
                    }
                }
                if (sharedImageMem != 0L) {
                    VK10.vkFreeMemory(vkDevice, sharedImageMem, null);
                }
            }
        } finally {
            device.close();
        }
        assertEquals(List.of(), driver.validationMessages(),
                "Validation-Fehler: " + driver.validationMessages());
    }

    private static void recordBindlessFrame(VkCommandBuffer cmd, VulkanBindlessDescriptorHeap heap,
                                            long pipelineLayout, long pipeline, VulkanTestSupport.GpuImage target,
                                            VulkanTestSupport.GpuBuffer readback, int bufferHandle, int samplerHandle,
                                            boolean firstFrame) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkImageMemoryBarrier2.Buffer toColor = VkImageMemoryBarrier2.calloc(1, stack);
            toColor.get(0)
                    .sType(VK13.VK_STRUCTURE_TYPE_IMAGE_MEMORY_BARRIER_2)
                    .srcStageMask(firstFrame ? VK13.VK_PIPELINE_STAGE_2_NONE : VK13.VK_PIPELINE_STAGE_2_COPY_BIT)
                    .srcAccessMask(VK13.VK_ACCESS_2_NONE)
                    .dstStageMask(VK13.VK_PIPELINE_STAGE_2_COLOR_ATTACHMENT_OUTPUT_BIT)
                    .dstAccessMask(VK13.VK_ACCESS_2_COLOR_ATTACHMENT_WRITE_BIT)
                    .oldLayout(VK10.VK_IMAGE_LAYOUT_UNDEFINED)
                    .newLayout(VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL)
                    .srcQueueFamilyIndex(VK10.VK_QUEUE_FAMILY_IGNORED)
                    .dstQueueFamilyIndex(VK10.VK_QUEUE_FAMILY_IGNORED)
                    .image(target.image())
                    .subresourceRange(r -> r.aspectMask(VK10.VK_IMAGE_ASPECT_COLOR_BIT)
                            .baseMipLevel(0).levelCount(1).baseArrayLayer(0).layerCount(1));
            VK13.vkCmdPipelineBarrier2(cmd, VkDependencyInfo.calloc(stack)
                    .sType(VK13.VK_STRUCTURE_TYPE_DEPENDENCY_INFO)
                    .pImageMemoryBarriers(toColor));

            VkClearValue clear = VkClearValue.calloc(stack);
            clear.color().float32(0, 0f).float32(1, 0f).float32(2, 0f).float32(3, 1f);
            VkRenderingAttachmentInfo.Buffer att = VkRenderingAttachmentInfo.calloc(1, stack);
            att.get(0)
                    .sType(VK13.VK_STRUCTURE_TYPE_RENDERING_ATTACHMENT_INFO)
                    .imageView(target.view())
                    .imageLayout(VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL)
                    .loadOp(VK10.VK_ATTACHMENT_LOAD_OP_CLEAR)
                    .storeOp(VK10.VK_ATTACHMENT_STORE_OP_STORE)
                    .clearValue(clear);
            VkRenderingInfo ri = VkRenderingInfo.calloc(stack)
                    .sType(VK13.VK_STRUCTURE_TYPE_RENDERING_INFO)
                    .renderArea(r -> r.offset(o -> o.set(0, 0)).extent(e -> e.set(GRID_W, GRID_H)))
                    .layerCount(1)
                    .pColorAttachments(att);
            VK13.vkCmdBeginRendering(cmd, ri);

            VkViewport.Buffer vp = VkViewport.calloc(1, stack);
            vp.get(0).x(0f).y(0f).width(GRID_W).height(GRID_H).minDepth(0f).maxDepth(1f);
            VK10.vkCmdSetViewport(cmd, 0, vp);
            VkRect2D.Buffer sc = VkRect2D.calloc(1, stack);
            sc.get(0).offset(o -> o.set(0, 0)).extent(e -> e.set(GRID_W, GRID_H));
            VK10.vkCmdSetScissor(cmd, 0, sc);

            VK10.vkCmdBindPipeline(cmd, VK10.VK_PIPELINE_BIND_POINT_GRAPHICS, pipeline);
            heap.bind(cmd, pipelineLayout, VK10.VK_PIPELINE_BIND_POINT_GRAPHICS);

            ByteBuffer pc = stack.malloc(16);
            pc.putInt(0, bufferHandle).putInt(4, samplerHandle).putInt(8, GRID_W).putInt(12, GRID_H);
            VK10.vkCmdPushConstants(cmd, pipelineLayout,
                    VK10.VK_SHADER_STAGE_VERTEX_BIT | VK10.VK_SHADER_STAGE_FRAGMENT_BIT, 0, pc);
            VK10.vkCmdDraw(cmd, 6, TEXTURES, 0, 0);
            VK13.vkCmdEndRendering(cmd);

            VkImageMemoryBarrier2.Buffer toSrc = VkImageMemoryBarrier2.calloc(1, stack);
            toSrc.get(0)
                    .sType(VK13.VK_STRUCTURE_TYPE_IMAGE_MEMORY_BARRIER_2)
                    .srcStageMask(VK13.VK_PIPELINE_STAGE_2_COLOR_ATTACHMENT_OUTPUT_BIT)
                    .srcAccessMask(VK13.VK_ACCESS_2_COLOR_ATTACHMENT_WRITE_BIT)
                    .dstStageMask(VK13.VK_PIPELINE_STAGE_2_COPY_BIT)
                    .dstAccessMask(VK13.VK_ACCESS_2_TRANSFER_READ_BIT)
                    .oldLayout(VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL)
                    .newLayout(VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL)
                    .srcQueueFamilyIndex(VK10.VK_QUEUE_FAMILY_IGNORED)
                    .dstQueueFamilyIndex(VK10.VK_QUEUE_FAMILY_IGNORED)
                    .image(target.image())
                    .subresourceRange(r -> r.aspectMask(VK10.VK_IMAGE_ASPECT_COLOR_BIT)
                            .baseMipLevel(0).levelCount(1).baseArrayLayer(0).layerCount(1));
            VK13.vkCmdPipelineBarrier2(cmd, VkDependencyInfo.calloc(stack)
                    .sType(VK13.VK_STRUCTURE_TYPE_DEPENDENCY_INFO)
                    .pImageMemoryBarriers(toSrc));

            VkBufferImageCopy.Buffer region = VkBufferImageCopy.calloc(1, stack);
            region.get(0)
                    .bufferOffset(0L)
                    .imageSubresource(s -> s.aspectMask(VK10.VK_IMAGE_ASPECT_COLOR_BIT)
                            .mipLevel(0).baseArrayLayer(0).layerCount(1))
                    .imageOffset(o -> o.set(0, 0, 0))
                    .imageExtent(e -> e.set(GRID_W, GRID_H, 1));
            VK10.vkCmdCopyImageToBuffer(cmd, target.image(), VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL,
                    readback.buffer(), region);
        }
    }

    private static long createAndUploadPaletteImages(VkPhysicalDevice phys, VkDevice device, VkQueue queue,
                                                     int queueFamily, long[] images, long[] views) {
        long[] offsets = new long[DISTINCT_IMAGES];
        long totalSize = 0L;
        int typeBits = 0xFFFFFFFF;
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkImageCreateInfo imgInfo = VkImageCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_IMAGE_CREATE_INFO)
                    .imageType(VK10.VK_IMAGE_TYPE_2D)
                    .format(VK10.VK_FORMAT_R8G8B8A8_UNORM)
                    .mipLevels(1)
                    .arrayLayers(1)
                    .samples(VK10.VK_SAMPLE_COUNT_1_BIT)
                    .tiling(VK10.VK_IMAGE_TILING_OPTIMAL)
                    .usage(VK10.VK_IMAGE_USAGE_SAMPLED_BIT | VK10.VK_IMAGE_USAGE_TRANSFER_DST_BIT)
                    .sharingMode(VK10.VK_SHARING_MODE_EXCLUSIVE)
                    .initialLayout(VK10.VK_IMAGE_LAYOUT_UNDEFINED);
            imgInfo.extent().set(2, 2, 1);
            VkMemoryRequirements req = VkMemoryRequirements.calloc(stack);
            LongBuffer pImg = stack.mallocLong(1);
            for (int i = 0; i < DISTINCT_IMAGES; i++) {
                VulkanTestSupport.check(VK10.vkCreateImage(device, imgInfo, null, pImg), "vkCreateImage");
                images[i] = pImg.get(0);
                VK10.vkGetImageMemoryRequirements(device, images[i], req);
                long align = req.alignment();
                totalSize = (totalSize + align - 1L) & ~(align - 1L);
                offsets[i] = totalSize;
                totalSize += req.size();
                typeBits &= req.memoryTypeBits();
            }

            int memType = LwjglVulkanDriver.findMemoryType(phys, typeBits, VK10.VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT);
            VkMemoryAllocateInfo alloc = VkMemoryAllocateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_MEMORY_ALLOCATE_INFO)
                    .allocationSize(totalSize)
                    .memoryTypeIndex(memType);
            LongBuffer pMem = stack.mallocLong(1);
            VulkanTestSupport.check(VK10.vkAllocateMemory(device, alloc, null, pMem), "vkAllocateMemory(palette)");
            long mem = pMem.get(0);

            VkImageViewCreateInfo viewInfo = VkImageViewCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_IMAGE_VIEW_CREATE_INFO)
                    .viewType(VK10.VK_IMAGE_VIEW_TYPE_2D)
                    .format(VK10.VK_FORMAT_R8G8B8A8_UNORM)
                    .subresourceRange(r -> r.aspectMask(VK10.VK_IMAGE_ASPECT_COLOR_BIT)
                            .baseMipLevel(0).levelCount(1).baseArrayLayer(0).layerCount(1));
            LongBuffer pView = stack.mallocLong(1);
            for (int i = 0; i < DISTINCT_IMAGES; i++) {
                VulkanTestSupport.check(VK10.vkBindImageMemory(device, images[i], mem, offsets[i]),
                        "vkBindImageMemory");
                viewInfo.image(images[i]);
                VulkanTestSupport.check(VK10.vkCreateImageView(device, viewInfo, null, pView), "vkCreateImageView");
                views[i] = pView.get(0);
            }

            int hostFlags = VK10.VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK10.VK_MEMORY_PROPERTY_HOST_COHERENT_BIT;
            VulkanTestSupport.GpuBuffer staging = VulkanTestSupport.createBuffer(phys, device,
                    DISTINCT_IMAGES * 16L, VK10.VK_BUFFER_USAGE_TRANSFER_SRC_BIT, hostFlags);
            try {
                PointerBuffer pp = stack.mallocPointer(1);
                VulkanTestSupport.check(VK10.vkMapMemory(device, staging.memory(), 0L, staging.size(), 0, pp),
                        "vkMapMemory(staging)");
                ByteBuffer dst = MemoryUtil.memByteBuffer(pp.get(0), (int) staging.size());
                for (int i = 0; i < DISTINCT_IMAGES; i++) {
                    byte r = (byte) i;
                    byte g = (byte) ((i * 73) & 255);
                    byte b = (byte) (255 - i);
                    byte a = (byte) 255;
                    for (int p = 0; p < 4; p++) {
                        dst.put(r).put(g).put(b).put(a);
                    }
                }
                VK10.vkUnmapMemory(device, staging.memory());

                VulkanTestSupport.submitAndWait(device, queue, queueFamily, cmd -> {
                    VkImageMemoryBarrier2.Buffer toDst = VkImageMemoryBarrier2.calloc(DISTINCT_IMAGES);
                    VkImageMemoryBarrier2.Buffer toRead = VkImageMemoryBarrier2.calloc(DISTINCT_IMAGES);
                    try (MemoryStack s = MemoryStack.stackPush()) {
                        for (int i = 0; i < DISTINCT_IMAGES; i++) {
                            toDst.get(i)
                                    .sType(VK13.VK_STRUCTURE_TYPE_IMAGE_MEMORY_BARRIER_2)
                                    .srcStageMask(VK13.VK_PIPELINE_STAGE_2_NONE)
                                    .srcAccessMask(VK13.VK_ACCESS_2_NONE)
                                    .dstStageMask(VK13.VK_PIPELINE_STAGE_2_COPY_BIT)
                                    .dstAccessMask(VK13.VK_ACCESS_2_TRANSFER_WRITE_BIT)
                                    .oldLayout(VK10.VK_IMAGE_LAYOUT_UNDEFINED)
                                    .newLayout(VK10.VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL)
                                    .srcQueueFamilyIndex(VK10.VK_QUEUE_FAMILY_IGNORED)
                                    .dstQueueFamilyIndex(VK10.VK_QUEUE_FAMILY_IGNORED)
                                    .image(images[i])
                                    .subresourceRange(r -> r.aspectMask(VK10.VK_IMAGE_ASPECT_COLOR_BIT)
                                            .baseMipLevel(0).levelCount(1).baseArrayLayer(0).layerCount(1));
                        }
                        VK13.vkCmdPipelineBarrier2(cmd, VkDependencyInfo.calloc(s)
                                .sType(VK13.VK_STRUCTURE_TYPE_DEPENDENCY_INFO)
                                .pImageMemoryBarriers(toDst));

                        VkBufferImageCopy.Buffer region = VkBufferImageCopy.calloc(1, s);
                        for (int i = 0; i < DISTINCT_IMAGES; i++) {
                            region.get(0)
                                    .bufferOffset(i * 16L)
                                    .imageSubresource(sub -> sub.aspectMask(VK10.VK_IMAGE_ASPECT_COLOR_BIT)
                                            .mipLevel(0).baseArrayLayer(0).layerCount(1))
                                    .imageOffset(o -> o.set(0, 0, 0))
                                    .imageExtent(e -> e.set(2, 2, 1));
                            VK10.vkCmdCopyBufferToImage(cmd, staging.buffer(), images[i],
                                    VK10.VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL, region);
                        }

                        for (int i = 0; i < DISTINCT_IMAGES; i++) {
                            toRead.get(i)
                                    .sType(VK13.VK_STRUCTURE_TYPE_IMAGE_MEMORY_BARRIER_2)
                                    .srcStageMask(VK13.VK_PIPELINE_STAGE_2_COPY_BIT)
                                    .srcAccessMask(VK13.VK_ACCESS_2_TRANSFER_WRITE_BIT)
                                    .dstStageMask(VK13.VK_PIPELINE_STAGE_2_FRAGMENT_SHADER_BIT)
                                    .dstAccessMask(VK13.VK_ACCESS_2_SHADER_SAMPLED_READ_BIT)
                                    .oldLayout(VK10.VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL)
                                    .newLayout(VK10.VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL)
                                    .srcQueueFamilyIndex(VK10.VK_QUEUE_FAMILY_IGNORED)
                                    .dstQueueFamilyIndex(VK10.VK_QUEUE_FAMILY_IGNORED)
                                    .image(images[i])
                                    .subresourceRange(r -> r.aspectMask(VK10.VK_IMAGE_ASPECT_COLOR_BIT)
                                            .baseMipLevel(0).levelCount(1).baseArrayLayer(0).layerCount(1));
                        }
                        VK13.vkCmdPipelineBarrier2(cmd, VkDependencyInfo.calloc(s)
                                .sType(VK13.VK_STRUCTURE_TYPE_DEPENDENCY_INFO)
                                .pImageMemoryBarriers(toRead));
                    } finally {
                        toRead.free();
                        toDst.free();
                    }
                });
            } finally {
                VulkanTestSupport.destroyBuffer(device, staging);
            }
            return mem;
        }
    }

    private static long createNearestSampler(VkDevice device) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkSamplerCreateInfo info = VkSamplerCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_SAMPLER_CREATE_INFO)
                    .magFilter(VK10.VK_FILTER_NEAREST)
                    .minFilter(VK10.VK_FILTER_NEAREST)
                    .mipmapMode(VK10.VK_SAMPLER_MIPMAP_MODE_NEAREST)
                    .addressModeU(VK10.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE)
                    .addressModeV(VK10.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE)
                    .addressModeW(VK10.VK_SAMPLER_ADDRESS_MODE_CLAMP_TO_EDGE);
            LongBuffer pSampler = stack.mallocLong(1);
            VulkanTestSupport.check(VK10.vkCreateSampler(device, info, null, pSampler), "vkCreateSampler");
            return pSampler.get(0);
        }
    }

    private static long createPipelineLayout(VkDevice device, long setLayout) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkPushConstantRange.Buffer pushRange = VkPushConstantRange.calloc(1, stack);
            pushRange.get(0)
                    .stageFlags(VK10.VK_SHADER_STAGE_VERTEX_BIT | VK10.VK_SHADER_STAGE_FRAGMENT_BIT)
                    .offset(0)
                    .size(16);
            VkPipelineLayoutCreateInfo info = VkPipelineLayoutCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_LAYOUT_CREATE_INFO)
                    .pSetLayouts(stack.longs(setLayout))
                    .pPushConstantRanges(pushRange);
            LongBuffer pLayout = stack.mallocLong(1);
            VulkanTestSupport.check(VK10.vkCreatePipelineLayout(device, info, null, pLayout),
                    "vkCreatePipelineLayout");
            return pLayout.get(0);
        }
    }

    private static long createGraphicsPipeline(VkDevice device, long layout, long vs, long fs) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            ByteBuffer main = stack.UTF8("main");
            VkPipelineShaderStageCreateInfo.Buffer stages = VkPipelineShaderStageCreateInfo.calloc(2, stack);
            stages.get(0).sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO)
                    .stage(VK10.VK_SHADER_STAGE_VERTEX_BIT).module(vs).pName(main);
            stages.get(1).sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_SHADER_STAGE_CREATE_INFO)
                    .stage(VK10.VK_SHADER_STAGE_FRAGMENT_BIT).module(fs).pName(main);

            VkPipelineVertexInputStateCreateInfo vi = VkPipelineVertexInputStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_VERTEX_INPUT_STATE_CREATE_INFO);
            VkPipelineInputAssemblyStateCreateInfo ia = VkPipelineInputAssemblyStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_INPUT_ASSEMBLY_STATE_CREATE_INFO)
                    .topology(VK10.VK_PRIMITIVE_TOPOLOGY_TRIANGLE_LIST);
            VkPipelineViewportStateCreateInfo vp = VkPipelineViewportStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_VIEWPORT_STATE_CREATE_INFO)
                    .viewportCount(1).scissorCount(1);
            VkPipelineRasterizationStateCreateInfo rs = VkPipelineRasterizationStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_RASTERIZATION_STATE_CREATE_INFO)
                    .polygonMode(VK10.VK_POLYGON_MODE_FILL).cullMode(VK10.VK_CULL_MODE_NONE)
                    .frontFace(VK10.VK_FRONT_FACE_COUNTER_CLOCKWISE).lineWidth(1.0f);
            VkPipelineMultisampleStateCreateInfo ms = VkPipelineMultisampleStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_MULTISAMPLE_STATE_CREATE_INFO)
                    .rasterizationSamples(VK10.VK_SAMPLE_COUNT_1_BIT);
            VkPipelineColorBlendAttachmentState.Buffer att = VkPipelineColorBlendAttachmentState.calloc(1, stack);
            att.get(0).colorWriteMask(VK10.VK_COLOR_COMPONENT_R_BIT | VK10.VK_COLOR_COMPONENT_G_BIT
                    | VK10.VK_COLOR_COMPONENT_B_BIT | VK10.VK_COLOR_COMPONENT_A_BIT).blendEnable(false);
            VkPipelineColorBlendStateCreateInfo cb = VkPipelineColorBlendStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_COLOR_BLEND_STATE_CREATE_INFO)
                    .pAttachments(att);
            VkPipelineDynamicStateCreateInfo ds = VkPipelineDynamicStateCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_PIPELINE_DYNAMIC_STATE_CREATE_INFO)
                    .pDynamicStates(stack.ints(VK10.VK_DYNAMIC_STATE_VIEWPORT, VK10.VK_DYNAMIC_STATE_SCISSOR));
            VkPipelineRenderingCreateInfo ri = VkPipelineRenderingCreateInfo.calloc(stack)
                    .sType(VK13.VK_STRUCTURE_TYPE_PIPELINE_RENDERING_CREATE_INFO)
                    .pColorAttachmentFormats(stack.ints(VK10.VK_FORMAT_R8G8B8A8_UNORM));

            VkGraphicsPipelineCreateInfo.Buffer pi = VkGraphicsPipelineCreateInfo.calloc(1, stack);
            pi.get(0).sType(VK10.VK_STRUCTURE_TYPE_GRAPHICS_PIPELINE_CREATE_INFO)
                    .pNext(ri.address())
                    .pStages(stages).pVertexInputState(vi).pInputAssemblyState(ia).pViewportState(vp)
                    .pRasterizationState(rs).pMultisampleState(ms).pColorBlendState(cb).pDynamicState(ds)
                    .layout(layout).renderPass(VK10.VK_NULL_HANDLE).subpass(0);

            LongBuffer pPipe = stack.mallocLong(1);
            VulkanTestSupport.check(VK10.vkCreateGraphicsPipelines(device, VK10.VK_NULL_HANDLE, pi, null, pPipe),
                    "vkCreateGraphicsPipelines");
            return pPipe.get(0);
        }
    }

    private static void writeInts(VkDevice device, VulkanTestSupport.GpuBuffer buffer, int[] values) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer pp = stack.mallocPointer(1);
            VulkanTestSupport.check(VK10.vkMapMemory(device, buffer.memory(), 0L, buffer.size(), 0, pp),
                    "vkMapMemory(writeInts)");
            IntBuffer dst = MemoryUtil.memIntBuffer(pp.get(0), values.length);
            dst.put(values);
            VK10.vkUnmapMemory(device, buffer.memory());
        }
    }

    private static byte[] readBytes(VkDevice device, VulkanTestSupport.GpuBuffer buffer, int length) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer pp = stack.mallocPointer(1);
            VulkanTestSupport.check(VK10.vkMapMemory(device, buffer.memory(), 0L, length, 0, pp),
                    "vkMapMemory(readBytes)");
            ByteBuffer src = MemoryUtil.memByteBuffer(pp.get(0), length);
            byte[] out = new byte[length];
            src.get(out);
            VK10.vkUnmapMemory(device, buffer.memory());
            return out;
        }
    }
}
