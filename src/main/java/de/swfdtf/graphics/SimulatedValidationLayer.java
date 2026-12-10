package de.swfdtf.graphics;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Headless Nachbildung der Image-Layout-Prüfung der Khronos-Validation-Layer ({@code #4631}): verfolgt je Image
 * das zuletzt per Barrier gesetzte Layout und meldet eine fehlerhafte Barrier ({@code oldLayout} passt nicht zum
 * tatsächlichen Layout) wie {@code VUID-VkImageMemoryBarrier-oldLayout-01197} über den {@link VkDebugMessenger}.
 */
public final class SimulatedValidationLayer {

    private final VkDebugMessenger messenger;
    private final Map<Long, DynamicRenderingEncoder.ImageLayout> layouts = new HashMap<>();

    /**
     * Erzeugt die Prüfschicht.
     *
     * @param messenger Ziel der Meldungen
     */
    public SimulatedValidationLayer(VkDebugMessenger messenger) {
        this.messenger = Objects.requireNonNull(messenger, "messenger");
    }

    /**
     * Zeichnet eine Image-Barrier auf ({@code vkCmdPipelineBarrier2}) und prüft {@code oldLayout}.
     *
     * @param image     Image-Handle
     * @param oldLayout in der Barrier angegebenes altes Layout
     * @param newLayout neues Layout
     */
    public void cmdImageBarrier(long image, DynamicRenderingEncoder.ImageLayout oldLayout,
                                DynamicRenderingEncoder.ImageLayout newLayout) {
        DynamicRenderingEncoder.ImageLayout actual = layouts.getOrDefault(image,
                DynamicRenderingEncoder.ImageLayout.UNDEFINED);
        if (oldLayout != DynamicRenderingEncoder.ImageLayout.UNDEFINED && oldLayout != actual) {
            messenger.onMessage(new VkDebugMessenger.Message(VkDebugMessenger.Severity.ERROR,
                    VkDebugMessenger.MessageType.VALIDATION, "VUID-VkImageMemoryBarrier-oldLayout-01197",
                    "Barrier erwartet oldLayout " + oldLayout + ", das Image liegt aber in " + actual,
                    List.of(new VkDebugMessenger.ObjectRef(VulkanObjectType.IMAGE, image))));
        }
        layouts.put(image, newLayout);
    }
}
