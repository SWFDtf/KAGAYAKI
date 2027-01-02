package de.swfdtf.graphics;

import org.lwjgl.system.MemoryStack;
import org.lwjgl.vulkan.KHRSwapchain;
import org.lwjgl.vulkan.VK10;
import org.lwjgl.vulkan.VK12;
import org.lwjgl.vulkan.VK13;
import org.lwjgl.vulkan.VkCommandBuffer;
import org.lwjgl.vulkan.VkDependencyInfo;
import org.lwjgl.vulkan.VkDevice;
import org.lwjgl.vulkan.VkEventCreateInfo;
import org.lwjgl.vulkan.VkImageMemoryBarrier2;

import java.nio.LongBuffer;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Führt einen {@link BarrierPlanner.Plan} über echte Vulkan-1.3-Sync2-Befehle ({@code vkCmdPipelineBarrier2},
 * {@code vkCmdSetEvent2}, {@code vkCmdWaitEvents2}) auf einem {@link VkCommandBuffer} aus ({@code #4634}).
 */
public final class VulkanBarrierExecutor {

    /**
     * Zuordnung eines Ressourcennamens aus dem {@link BarrierPlanner} auf ein echtes Vulkan-Image samt Aspect-Mask.
     *
     * @param image      {@code VkImage}-Handle
     * @param aspectMask {@code VK_IMAGE_ASPECT_COLOR_BIT} oder {@code VK_IMAGE_ASPECT_DEPTH_BIT}
     */
    public record ImageResource(long image, int aspectMask) {
    }

    private VulkanBarrierExecutor() {
    }

    /**
     * Erzeugt je Split-Barriere des Plans ein {@code VkEvent} ({@code VK_EVENT_CREATE_DEVICE_ONLY_BIT}).
     *
     * @param device logisches Vulkan-Gerät
     * @param plan   Barrierenplan
     * @return Array der Event-Handles (Länge {@code plan.splitCount()})
     */
    public static long[] createEvents(VkDevice device, BarrierPlanner.Plan plan) {
        Objects.requireNonNull(device, "device");
        Objects.requireNonNull(plan, "plan");
        int count = plan.splitCount();
        long[] events = new long[count];
        if (count == 0) {
            return events;
        }
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkEventCreateInfo info = VkEventCreateInfo.calloc(stack)
                    .sType(VK10.VK_STRUCTURE_TYPE_EVENT_CREATE_INFO)
                    .flags(VK13.VK_EVENT_CREATE_DEVICE_ONLY_BIT);
            LongBuffer pEvent = stack.mallocLong(1);
            for (int i = 0; i < count; i++) {
                int res = VK10.vkCreateEvent(device, info, null, pEvent);
                if (res != VK10.VK_SUCCESS) {
                    for (int k = 0; k < i; k++) {
                        VK10.vkDestroyEvent(device, events[k], null);
                    }
                    throw new VulkanDriver.VulkanException("vkCreateEvent fehlgeschlagen: VkResult=" + res);
                }
                events[i] = pEvent.get(0);
            }
        }
        return events;
    }

    /**
     * Zerstört alle zuvor mit {@link #createEvents} erzeugten Events.
     *
     * @param device logisches Vulkan-Gerät
     * @param events Event-Handles
     */
    public static void destroyEvents(VkDevice device, long[] events) {
        if (events == null) {
            return;
        }
        for (long event : events) {
            if (event != VK10.VK_NULL_HANDLE) {
                VK10.vkDestroyEvent(device, event, null);
            }
        }
    }

    /**
     * Zeichnet alle Befehle des Plans auf, die vor Pass {@code passIndex} liegen ({@code passes.size()} = nach dem
     * letzten Pass).
     *
     * @param commandBuffer    aktiver primärer Command-Buffer (außerhalb von Dynamic Rendering)
     * @param plan             Barrierenplan
     * @param passIndex        Pass-Position
     * @param images           Zuordnung Ressourcenname → {@link ImageResource}
     * @param events           Event-Handles aus {@link #createEvents}
     * @param swapchainEnabled {@code true}, wenn {@code VK_KHR_swapchain} aktiv ist
     * @return Anzahl aufgezeichneter Vulkan-Synchronisationsbefehle
     */
    public static int recordBeforePass(VkCommandBuffer commandBuffer, BarrierPlanner.Plan plan, int passIndex,
                                       Map<String, ImageResource> images, long[] events, boolean swapchainEnabled) {
        Objects.requireNonNull(commandBuffer, "commandBuffer");
        Objects.requireNonNull(plan, "plan");
        Objects.requireNonNull(images, "images");
        int recorded = 0;
        for (BarrierPlanner.Command cmd : plan.commands()) {
            if (cmd.beforePass() != passIndex) {
                continue;
            }
            recordCommand(commandBuffer, cmd, images, events, swapchainEnabled);
            recorded++;
        }
        return recorded;
    }

    /**
     * Übersetzt ein {@link BarrierPlanner.Layout} in das entsprechende {@code VkImageLayout}.
     *
     * @param layout           Planer-Layout
     * @param swapchainEnabled {@code true}, wenn {@code VK_KHR_swapchain} auf dem Gerät aktiviert ist
     * @return {@code VkImageLayout}-Konstante
     */
    public static int toVkLayout(BarrierPlanner.Layout layout, boolean swapchainEnabled) {
        return switch (layout) {
            case UNDEFINED -> VK10.VK_IMAGE_LAYOUT_UNDEFINED;
            case GENERAL -> VK10.VK_IMAGE_LAYOUT_GENERAL;
            case COLOR_ATTACHMENT -> VK10.VK_IMAGE_LAYOUT_COLOR_ATTACHMENT_OPTIMAL;
            case DEPTH_ATTACHMENT -> VK12.VK_IMAGE_LAYOUT_DEPTH_ATTACHMENT_OPTIMAL;
            case DEPTH_READ_ONLY -> VK12.VK_IMAGE_LAYOUT_DEPTH_READ_ONLY_OPTIMAL;
            case SHADER_READ_ONLY -> VK10.VK_IMAGE_LAYOUT_SHADER_READ_ONLY_OPTIMAL;
            case TRANSFER_SRC -> VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL;
            case TRANSFER_DST -> VK10.VK_IMAGE_LAYOUT_TRANSFER_DST_OPTIMAL;
            case PRESENT_SRC -> swapchainEnabled ? KHRSwapchain.VK_IMAGE_LAYOUT_PRESENT_SRC_KHR
                    : VK10.VK_IMAGE_LAYOUT_TRANSFER_SRC_OPTIMAL;
        };
    }

    private static void recordCommand(VkCommandBuffer commandBuffer, BarrierPlanner.Command cmd,
                                      Map<String, ImageResource> images, long[] events, boolean swapchainEnabled) {
        List<BarrierPlanner.ImageBarrier> list = cmd.barriers();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            VkImageMemoryBarrier2.Buffer barriers = VkImageMemoryBarrier2.calloc(list.size(), stack);
            for (int i = 0; i < list.size(); i++) {
                BarrierPlanner.ImageBarrier b = list.get(i);
                ImageResource res = Objects.requireNonNull(images.get(b.resource()),
                        "Unbekannte Image-Ressource: " + b.resource());
                barriers.get(i)
                        .sType(VK13.VK_STRUCTURE_TYPE_IMAGE_MEMORY_BARRIER_2)
                        .srcStageMask(b.srcStage())
                        .srcAccessMask(b.srcAccess())
                        .dstStageMask(b.dstStage())
                        .dstAccessMask(b.dstAccess())
                        .oldLayout(toVkLayout(b.oldLayout(), swapchainEnabled))
                        .newLayout(toVkLayout(b.newLayout(), swapchainEnabled))
                        .srcQueueFamilyIndex(VK10.VK_QUEUE_FAMILY_IGNORED)
                        .dstQueueFamilyIndex(VK10.VK_QUEUE_FAMILY_IGNORED)
                        .image(res.image())
                        .subresourceRange(r -> r.aspectMask(res.aspectMask())
                                .baseMipLevel(0).levelCount(1).baseArrayLayer(0).layerCount(1));
            }
            switch (cmd.kind()) {
                case PIPELINE_BARRIER -> {
                    VkDependencyInfo dep = VkDependencyInfo.calloc(stack)
                            .sType(VK13.VK_STRUCTURE_TYPE_DEPENDENCY_INFO)
                            .pImageMemoryBarriers(barriers);
                    VK13.vkCmdPipelineBarrier2(commandBuffer, dep);
                }
                case SET_EVENT -> {
                    VkDependencyInfo dep = VkDependencyInfo.calloc(stack)
                            .sType(VK13.VK_STRUCTURE_TYPE_DEPENDENCY_INFO)
                            .pImageMemoryBarriers(barriers);
                    VK13.vkCmdSetEvent2(commandBuffer, events[cmd.event()], dep);
                }
                case WAIT_EVENTS -> {
                    VkDependencyInfo.Buffer deps = VkDependencyInfo.calloc(1, stack);
                    deps.get(0)
                            .sType(VK13.VK_STRUCTURE_TYPE_DEPENDENCY_INFO)
                            .pImageMemoryBarriers(barriers);
                    VK13.vkCmdWaitEvents2(commandBuffer, stack.longs(events[cmd.event()]), deps);
                }
            }
        }
    }
}
