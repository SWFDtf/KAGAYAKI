package de.swfdtf.graphics;

/**
 * Für KAGAYAKI relevante Vulkan-Gerätemerkmale samt Feature-Struktur bzw. Extension, über die sie aktiviert werden
 * ({@code #4622}).
 */
public enum VulkanFeature {
    /** {@code dynamicRendering} (Vulkan 1.3) — Rendering ohne {@code VkRenderPass}/{@code VkFramebuffer}. */
    DYNAMIC_RENDERING("VkPhysicalDeviceVulkan13Features", null, 3),
    /** {@code synchronization2} (Vulkan 1.3) — {@code vkQueueSubmit2} und 64-Bit-Stage-Masks. */
    SYNCHRONIZATION_2("VkPhysicalDeviceVulkan13Features", null, 3),
    /** {@code timelineSemaphore} (Vulkan 1.2). */
    TIMELINE_SEMAPHORE("VkPhysicalDeviceVulkan12Features", null, 2),
    /** {@code descriptorIndexing} inkl. {@code UPDATE_AFTER_BIND} und {@code PARTIALLY_BOUND} (Vulkan 1.2). */
    DESCRIPTOR_INDEXING("VkPhysicalDeviceVulkan12Features", null, 2),
    /** {@code bufferDeviceAddress} (Vulkan 1.2). */
    BUFFER_DEVICE_ADDRESS("VkPhysicalDeviceVulkan12Features", null, 2),
    /** Speicherbudget-Abfrage über die Geräte-Extension {@code VK_EXT_memory_budget}. */
    MEMORY_BUDGET(null, "VK_EXT_memory_budget", 0);

    private final String featureStructure;
    private final String extension;
    private final int minMinorVersion;

    VulkanFeature(String featureStructure, String extension, int minMinorVersion) {
        this.featureStructure = featureStructure;
        this.extension = extension;
        this.minMinorVersion = minMinorVersion;
    }

    /**
     * Name der {@code pNext}-Feature-Struktur, in der das Merkmal eingeschaltet wird.
     *
     * @return Strukturname oder {@code null} bei reinen Extensions
     */
    public String featureStructure() {
        return featureStructure;
    }

    /**
     * Name der zu aktivierenden Geräte-Extension.
     *
     * @return Extension-Name oder {@code null} bei Kern-Merkmalen
     */
    public String extension() {
        return extension;
    }

    /**
     * Kleinste Vulkan-1.x-Minor-Version, ab der das Merkmal zum Kern gehört.
     *
     * @return Minor-Version ({@code 0} für Extensions)
     */
    public int minMinorVersion() {
        return minMinorVersion;
    }
}
