package de.swfdtf.graphics;

/**
 * Service-Provider-Schnittstelle für die Pipeline-Erzeugung eines Vulkan-Geräts ({@code #4628}).
 *
 * <p>Ein natives Backend bildet {@link #createPipeline} auf {@code vkCreateGraphicsPipelines} mit einem
 * {@code VkPipelineCache} ab, {@link #loadCache} auf {@code initialData} von {@code vkCreatePipelineCache} und
 * {@link #cacheData} auf {@code vkGetPipelineCacheData}. Der Build enthält keine {@code lwjgl-vulkan}-Abhängigkeit;
 * mitgeliefert wird die headless Referenz {@link SimulatedPipelineCompiler}.</p>
 */
public interface PipelineBackend {

    /**
     * Eindeutige Gerätekennung ({@code VkPhysicalDeviceIDProperties.deviceUUID} bzw.
     * {@code pipelineCacheUUID}), 16 Byte als 32 Hex-Zeichen.
     *
     * @return UUID-Text
     */
    String gpuUuid();

    /**
     * Treiberversion ({@code VkPhysicalDeviceProperties.driverVersion}) als Text.
     *
     * @return Version
     */
    String driverVersion();

    /**
     * Initialisiert den Pipeline-Cache mit zuvor gespeicherten Daten. Unbrauchbare Daten ignoriert der Treiber.
     *
     * @param data Rohdaten aus {@link #cacheData()} eines früheren Laufs
     */
    void loadCache(byte[] data);

    /**
     * Liefert den aktuellen Cache-Inhalt ({@code vkGetPipelineCacheData}).
     *
     * @return Rohdaten
     */
    byte[] cacheData();

    /**
     * Erzeugt eine Grafik-Pipeline vollständig (monolithisch).
     *
     * @param key Schlüssel der Pipeline-Konfiguration (Shader, Vertex-Layout, Blend-/Depth-Zustand)
     * @return Pipeline-Handle
     */
    long createPipeline(String key);

    /**
     * Zerstört eine Pipeline.
     *
     * @param handle Handle aus {@link #createPipeline}
     */
    void destroyPipeline(long handle);
}
