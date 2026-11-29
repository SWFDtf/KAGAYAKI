package de.swfdtf.graphics;

import java.util.List;
import java.util.Objects;
import java.util.Set;

/**
 * Beschreibung eines physischen Vulkan-Geräts, wie sie {@code vkGetPhysicalDeviceProperties2},
 * {@code vkGetPhysicalDeviceQueueFamilyProperties} und {@code vkGetPhysicalDeviceFeatures2} liefern ({@code #4622}).
 *
 * @param name             Gerätename
 * @param type             Gerätetyp
 * @param apiVersion       unterstützte API-Version (gepackt, siehe {@link #apiVersion(int, int, int)})
 * @param queueFamilies    Queue-Familien in Indexreihenfolge
 * @param features         unterstützte Merkmale
 * @param maxImageDimension2D maximale 2D-Bildkantenlänge
 */
public record VulkanPhysicalDeviceInfo(
        String name,
        DeviceType type,
        int apiVersion,
        List<QueueFamily> queueFamilies,
        Set<VulkanFeature> features,
        int maxImageDimension2D
) {

    /** Gerätetyp ({@code VkPhysicalDeviceType}); die Reihenfolge entspricht absteigender Präferenz. */
    public enum DeviceType {
        /** Diskrete GPU. */
        DISCRETE_GPU,
        /** Integrierte GPU. */
        INTEGRATED_GPU,
        /** Virtuelle GPU. */
        VIRTUAL_GPU,
        /** Software-Implementierung auf der CPU (z. B. Lavapipe). */
        CPU,
        /** Sonstiges Gerät. */
        OTHER
    }

    /**
     * Queue-Familie.
     *
     * @param index      Familienindex
     * @param queueCount Anzahl Queues
     * @param graphics   {@code VK_QUEUE_GRAPHICS_BIT}
     * @param compute    {@code VK_QUEUE_COMPUTE_BIT}
     * @param transfer   {@code VK_QUEUE_TRANSFER_BIT}
     */
    public record QueueFamily(int index, int queueCount, boolean graphics, boolean compute, boolean transfer) {

        /**
         * Validiert die Werte.
         *
         * @param index      Familienindex (≥ 0)
         * @param queueCount Anzahl Queues (≥ 1)
         * @param graphics   Grafikfähigkeit
         * @param compute    Compute-Fähigkeit
         * @param transfer   Transferfähigkeit
         */
        public QueueFamily {
            if (index < 0 || queueCount < 1) {
                throw new IllegalArgumentException("Ungültige Queue-Familie " + index + "/" + queueCount);
            }
        }
    }

    /**
     * Validiert und kopiert die Werte.
     *
     * @param name                Gerätename
     * @param type                Gerätetyp
     * @param apiVersion          API-Version
     * @param queueFamilies       Queue-Familien
     * @param features            Merkmale
     * @param maxImageDimension2D maximale Bildkantenlänge
     */
    public VulkanPhysicalDeviceInfo {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(type, "type");
        queueFamilies = List.copyOf(queueFamilies);
        features = Set.copyOf(features);
        for (int i = 0; i < queueFamilies.size(); i++) {
            if (queueFamilies.get(i).index() != i) {
                throw new IllegalArgumentException("Queue-Familien müssen lückenlos indiziert sein");
            }
        }
    }

    /**
     * Packt eine Version wie {@code VK_MAKE_API_VERSION(0, major, minor, patch)}.
     *
     * @param major Major-Version
     * @param minor Minor-Version
     * @param patch Patch-Version
     * @return gepackte Version
     */
    public static int apiVersion(int major, int minor, int patch) {
        return (major << 22) | (minor << 12) | patch;
    }

    /**
     * Major-Version einer gepackten Version.
     *
     * @param version gepackte Version
     * @return Major
     */
    public static int major(int version) {
        return (version >>> 22) & 0x7F;
    }

    /**
     * Minor-Version einer gepackten Version.
     *
     * @param version gepackte Version
     * @return Minor
     */
    public static int minor(int version) {
        return (version >>> 12) & 0x3FF;
    }

    /**
     * Prüft, ob das Gerät mindestens Vulkan 1.3 unterstützt.
     *
     * @return {@code true} ab 1.3
     */
    public boolean supportsVulkan13() {
        return Integer.compareUnsigned(apiVersion, apiVersion(1, 3, 0)) >= 0;
    }
}
