package de.swfdtf.gpu;

import de.swfdtf.graphics.LwjglVulkanDriver;
import de.swfdtf.graphics.VulkanDevice;
import de.swfdtf.graphics.VulkanFeature;
import de.swfdtf.graphics.VulkanTimelineScheduler;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.lwjgl.PointerBuffer;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VkBufferCopy;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkPhysicalDevice;

import java.nio.LongBuffer;
import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Echter Vulkan-GPU-Test für {@code #4624}: 3 Frames-in-Flight laufen 10 000 Frames mit echten
 * {@code VK_SEMAPHORE_TYPE_TIMELINE}-Semaphoren, {@code vkQueueSubmit2} und asynchronen Uploads ohne
 * CPU-GPU-Hazard laut Khronos-Synchronization-Validation-Layer.
 */
class TimelineFrameSchedulerGpuTest {

    private static final int FRAMES_IN_FLIGHT = 3;
    private static final int UPLOAD_RING = 8;
    private static final int TOTAL_FRAMES = 10_000;
    private static final long CHUNK_BYTES = 64L;

    @Test
    void threeFramesInFlightRunTenThousandFramesWithoutSyncValidationHazards() {
        LwjglVulkanDriver driver = new LwjglVulkanDriver(true, false, null);
        VulkanDevice device = VulkanTestSupport.requireDevice(driver, "TimelineFrameSchedulerGpuTest",
                EnumSet.of(VulkanFeature.SYNCHRONIZATION_2, VulkanFeature.TIMELINE_SEMAPHORE), true);
        try {
            Assumptions.assumeTrue(driver.hasValidationLayer(device),
                    "VK_LAYER_KHRONOS_validation nicht installiert");
            Assumptions.assumeTrue(driver.hasSyncValidation(device),
                    "Synchronization-Validation (VK_EXT_validation_features) nicht verfügbar");

            VkPhysicalDevice phys = driver.vkPhysicalDevice(device);
            VkDevice vkDevice = driver.vkDevice(device);
            int hostFlags = VK10.VK_MEMORY_PROPERTY_HOST_VISIBLE_BIT | VK10.VK_MEMORY_PROPERTY_HOST_COHERENT_BIT;

            VulkanTestSupport.GpuBuffer[] frameStaging = new VulkanTestSupport.GpuBuffer[FRAMES_IN_FLIGHT];
            VulkanTestSupport.GpuBuffer[] frameDevice = new VulkanTestSupport.GpuBuffer[FRAMES_IN_FLIGHT];
            long[] frameMapped = new long[FRAMES_IN_FLIGHT];

            VulkanTestSupport.GpuBuffer[] uploadStaging = new VulkanTestSupport.GpuBuffer[UPLOAD_RING];
            VulkanTestSupport.GpuBuffer[] uploadDevice = new VulkanTestSupport.GpuBuffer[UPLOAD_RING];
            long[] uploadMapped = new long[UPLOAD_RING];

            try {
                for (int i = 0; i < FRAMES_IN_FLIGHT; i++) {
                    frameStaging[i] = VulkanTestSupport.createBuffer(phys, vkDevice, CHUNK_BYTES,
                            VK10.VK_BUFFER_USAGE_TRANSFER_SRC_BIT, hostFlags);
                    frameDevice[i] = VulkanTestSupport.createBuffer(phys, vkDevice, CHUNK_BYTES * 2L,
                            VK10.VK_BUFFER_USAGE_TRANSFER_DST_BIT, VK10.VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT);
                    frameMapped[i] = mapBuffer(vkDevice, frameStaging[i]);
                }
                for (int i = 0; i < UPLOAD_RING; i++) {
                    uploadStaging[i] = VulkanTestSupport.createBuffer(phys, vkDevice, CHUNK_BYTES,
                            VK10.VK_BUFFER_USAGE_TRANSFER_SRC_BIT, hostFlags);
                    uploadDevice[i] = VulkanTestSupport.createBuffer(phys, vkDevice, CHUNK_BYTES,
                            VK10.VK_BUFFER_USAGE_TRANSFER_DST_BIT | VK10.VK_BUFFER_USAGE_TRANSFER_SRC_BIT,
                            VK10.VK_MEMORY_PROPERTY_DEVICE_LOCAL_BIT);
                    uploadMapped[i] = mapBuffer(vkDevice, uploadStaging[i]);
                }

                long startNanos = System.nanoTime();
                try (VulkanTimelineScheduler scheduler = new VulkanTimelineScheduler(
                        device, FRAMES_IN_FLIGHT, UPLOAD_RING)) {
                    for (int i = 0; i < TOTAL_FRAMES; i++) {
                        VulkanTimelineScheduler.FrameSlot frame = scheduler.beginFrame();
                        int slot = frame.slot();
                        // CPU beschreibt Frame-Slot erst nach vkWaitSemaphores(n - F).
                        LongBuffer frameWords = MemoryUtil.memLongBuffer(frameMapped[slot], 8);
                        frameWords.put(0, frame.number());

                        int[] uploadedSlot = {-1};
                        if ((i & 3) == 0) {
                            long payload = frame.number();
                            scheduler.uploadAsync((uploadCmd, uSlot) -> {
                                uploadedSlot[0] = uSlot;
                                MemoryUtil.memLongBuffer(uploadMapped[uSlot], 8).put(0, payload);
                                try (MemoryStack stack = MemoryStack.stackPush()) {
                                    VkBufferCopy.Buffer copy = VkBufferCopy.calloc(1, stack);
                                    copy.get(0).srcOffset(0L).dstOffset(0L).size(CHUNK_BYTES);
                                    VK10.vkCmdCopyBuffer(uploadCmd, uploadStaging[uSlot].buffer(),
                                            uploadDevice[uSlot].buffer(), copy);
                                }
                            });
                        }

                        try (MemoryStack stack = MemoryStack.stackPush()) {
                            VkBufferCopy.Buffer copy = VkBufferCopy.calloc(1, stack);
                            copy.get(0).srcOffset(0L).dstOffset(0L).size(CHUNK_BYTES);
                            VK10.vkCmdCopyBuffer(frame.commandBuffer(), frameStaging[slot].buffer(),
                                    frameDevice[slot].buffer(), copy);
                            if (uploadedSlot[0] >= 0) {
                                copy.get(0).srcOffset(0L).dstOffset(CHUNK_BYTES).size(CHUNK_BYTES);
                                VK10.vkCmdCopyBuffer(frame.commandBuffer(), uploadDevice[uploadedSlot[0]].buffer(),
                                        frameDevice[slot].buffer(), copy);
                            }
                        }
                        scheduler.submitFrame(frame);
                    }
                    scheduler.waitIdle();
                    double millis = (System.nanoTime() - startNanos) / 1e6;
                    System.out.printf("[#4624 GPU] %s: %d Frames (3 in Flight, %d Uploads) in %.1f ms, "
                                    + "maxInFlight=%d, cpuWaits=%d, validation=%d%n",
                            device.physicalDevice().name(), TOTAL_FRAMES, scheduler.transferTimelineValue(),
                            millis, scheduler.maxFramesInFlight(), scheduler.cpuWaits(),
                            driver.validationMessages().size());

                    assertEquals(TOTAL_FRAMES, scheduler.graphicsTimelineValue());
                    assertEquals(TOTAL_FRAMES / 4, scheduler.transferTimelineValue());
                    assertTrue(scheduler.maxFramesInFlight() <= FRAMES_IN_FLIGHT,
                            "maxFramesInFlight=" + scheduler.maxFramesInFlight());
                }
            } finally {
                VK10.vkDeviceWaitIdle(vkDevice);
                for (int i = 0; i < FRAMES_IN_FLIGHT; i++) {
                    if (frameMapped[i] != 0L) {
                        VK10.vkUnmapMemory(vkDevice, frameStaging[i].memory());
                    }
                    VulkanTestSupport.destroyBuffer(vkDevice, frameStaging[i]);
                    VulkanTestSupport.destroyBuffer(vkDevice, frameDevice[i]);
                }
                for (int i = 0; i < UPLOAD_RING; i++) {
                    if (uploadMapped[i] != 0L) {
                        VK10.vkUnmapMemory(vkDevice, uploadStaging[i].memory());
                    }
                    VulkanTestSupport.destroyBuffer(vkDevice, uploadStaging[i]);
                    VulkanTestSupport.destroyBuffer(vkDevice, uploadDevice[i]);
                }
            }
        } finally {
            device.close();
        }
        assertEquals(List.of(), driver.validationMessages(),
                "Synchronization-Validation-Fehler: " + driver.validationMessages());
    }

    private static long mapBuffer(VkDevice device, VulkanTestSupport.GpuBuffer buffer) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            PointerBuffer pp = stack.mallocPointer(1);
            VulkanTestSupport.check(VK10.vkMapMemory(device, buffer.memory(), 0L, buffer.size(), 0, pp),
                    "vkMapMemory");
            return pp.get(0);
        }
    }
}
