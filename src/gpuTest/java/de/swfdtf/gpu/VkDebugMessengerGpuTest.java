package de.swfdtf.gpu;

import de.swfdtf.core.EngineLogger;
import de.swfdtf.graphics.LwjglVulkanDriver;
import de.swfdtf.graphics.VkDebugMessenger;
import de.swfdtf.graphics.VkDebugMessenger.ProblemEntry;
import de.swfdtf.graphics.VkDebugMessenger.Severity;
import de.swfdtf.graphics.VulkanDevice;
import de.swfdtf.graphics.VulkanFeature;
import de.swfdtf.graphics.VulkanObjectType;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VK13;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkDependencyInfo;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkImageMemoryBarrier2;
import org.lwjgl.vulkan.VkPhysicalDevice;
import org.lwjgl.vulkan.VkQueue;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Echter Vulkan-GPU-Test für {@code #4631}: Leitet reale {@code VK_EXT_debug_utils}-Meldungen der
 * Khronos-Validation-Layer über {@link VkDebugMessenger} ins {@link EngineLogger}-Log und ins Problems-Panel weiter.
 * Eine absichtlich fehlerhafte Barrier erzeugt genau einen Problems-Eintrag mit dem via
 * {@code vkSetDebugUtilsObjectNameEXT} vergebenen Objektnamen des betroffenen Images.
 */
class VkDebugMessengerGpuTest {

    @Test
    void deliberatelyBrokenBarrierCreatesExactlyOneProblemWithImageObjectName() {
        EngineLogger log = new EngineLogger();
        log.setConsoleOutputEnabled(false);
        log.setMinimumLevel(EngineLogger.Level.DEBUG);
        List<ProblemEntry> panel = new ArrayList<>();
        VkDebugMessenger messenger = new VkDebugMessenger(log, panel::add, Severity.WARNING);

        LwjglVulkanDriver driver = new LwjglVulkanDriver(true, false, messenger);
        VulkanDevice device = VulkanTestSupport.requireDevice(driver, "VkDebugMessengerGpuTest",
                EnumSet.of(VulkanFeature.SYNCHRONIZATION_2), true);
        try {
            Assumptions.assumeTrue(driver.hasValidationLayer(device) && driver.hasDebugUtils(device),
                    "VK_LAYER_KHRONOS_validation oder VK_EXT_debug_utils nicht verfügbar");

            VkPhysicalDevice phys = driver.vkPhysicalDevice(device);
            VkDevice vkDevice = driver.vkDevice(device);
            int graphicsFamily = device.queueFamilies().graphics();
            VkQueue queue = driver.vkQueue(device, graphicsFamily, 0);

            VulkanTestSupport.GpuImage image = VulkanTestSupport.createImage(phys, vkDevice, 16, 16,
                    VK10.VK_FORMAT_R8G8B8A8_UNORM,
                    VK10.VK_IMAGE_USAGE_COLOR_ATTACHMENT_BIT | VK10.VK_IMAGE_USAGE_SAMPLED_BIT
                            | VK10.VK_IMAGE_USAGE_TRANSFER_SRC_BIT,
                    VK10.VK_IMAGE_ASPECT_COLOR_BIT);
            try {
                driver.setObjectName(device, VulkanObjectType.IMAGE, image.image(), "gbuffer_albedo");

                // Zwei gültige Barrieren: UNDEFINED -> COLOR_ATTACHMENT -> SHADER_READ_ONLY.
                VulkanTestSupport.submitAndWait(vkDevice, queue, graphicsFamily, cmd -> {
                    barrier(cmd, image.image(),
                            VK10.VK_IMAGE_LAYOUT_UNDEFINED, VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL,
                            VK13.VK_PIPELINE_STAGE_2_NONE, VK13.VK_ACCESS_2_NONE,
                            VK13.VK_PIPELINE_STAGE_2_COLOR_ATTACHMENT_OUTPUT_BIT,
                            VK13.VK_ACCESS_2_COLOR_ATTACHMENT_WRITE_BIT);
                    barrier(cmd, image.image(),
                            VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL,
                            VK10.VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL,
                            VK13.VK_PIPELINE_STAGE_2_COLOR_ATTACHMENT_OUTPUT_BIT,
                            VK13.VK_ACCESS_2_COLOR_ATTACHMENT_WRITE_BIT,
                            VK13.VK_PIPELINE_STAGE_2_FRAGMENT_SHADER_BIT,
                            VK13.VK_ACCESS_2_SHADER_SAMPLED_READ_BIT);
                });
                assertTrue(panel.isEmpty(), "Korrekte Barrieren dürfen keine Probleme erzeugen: " + panel);

                // Absichtlich fehlerhafte Barrier: tatsächliches Layout ist SHADER_READ_ONLY, oldLayout behauptet
                // TRANSFER_SRC (statisch gültiges Farblayout → genau ein Layout-Fehler bei vkQueueSubmit2).
                VulkanTestSupport.submitAndWait(vkDevice, queue, graphicsFamily, cmd -> barrier(cmd, image.image(),
                        VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL, VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL,
                        VK13.VK_PIPELINE_STAGE_2_ALL_COMMANDS_BIT, VK13.VK_ACCESS_2_NONE,
                        VK13.VK_PIPELINE_STAGE_2_COLOR_ATTACHMENT_OUTPUT_BIT,
                        VK13.VK_ACCESS_2_COLOR_ATTACHMENT_WRITE_BIT));

                System.out.printf("[#4631 GPU] %s: Problems=%d, Objekte=%s, ID=%s, Hash=%d%n",
                        device.physicalDevice().name(), panel.size(),
                        panel.isEmpty() ? List.of() : panel.get(0).objectNames(),
                        panel.isEmpty() ? "-" : panel.get(0).messageId(),
                        panel.isEmpty() ? 0 : panel.get(0).callstackHash());

                assertEquals(1, panel.size(), "Genau ein Problems-Eintrag erwartet: " + panel);
                ProblemEntry entry = panel.get(0);
                assertEquals(Severity.ERROR, entry.severity());
                assertTrue(entry.objectNames().contains("gbuffer_albedo"),
                        "Objektname gbuffer_albedo fehlt: " + entry.objectNames());
                assertNotEquals(0, entry.callstackHash());
                assertTrue(log.getRecentEntries(50).stream()
                                .anyMatch(e -> e.level() == EngineLogger.Level.ERROR
                                        && e.message().contains("gbuffer_albedo")),
                        "EngineLogger muss Fehler mit Objektname enthalten");
            } finally {
                VulkanTestSupport.destroyImage(vkDevice, image);
            }
        } finally {
            device.close();
        }
    }

    private static void barrier(VkCommandBuffer cmd, long image, int oldLayout, int newLayout, long srcStage,
                                long srcAccess, long dstStage, long dstAccess) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkImageMemoryBarrier2.Buffer b = VkImageMemoryBarrier2.calloc(1, stack);
            b.get(0)
                    .sType(VK13.VK_STRUCTURE_TYPE_IMAGE_MEMORY_BARRIER_2)
                    .srcStageMask(srcStage)
                    .srcAccessMask(srcAccess)
                    .dstStageMask(dstStage)
                    .dstAccessMask(dstAccess)
                    .oldLayout(oldLayout)
                    .newLayout(newLayout)
                    .srcQueueFamilyIndex(VK10.VK_QUEUE_FAMILY_IGNORED)
                    .dstQueueFamilyIndex(VK10.VK_QUEUE_FAMILY_IGNORED)
                    .image(image)
                    .subresourceRange(r -> r.aspectMask(VK10.VK_IMAGE_ASPECT_COLOR_BIT)
                            .baseMipLevel(0).levelCount(1).baseArrayLayer(0).layerCount(1));
            VK13.vkCmdPipelineBarrier2(cmd, VkDependencyInfo.calloc(stack)
                    .sType(VK13.VK_STRUCTURE_TYPE_DEPENDENCY_INFO)
                    .pImageMemoryBarriers(b));
        }
    }
}
