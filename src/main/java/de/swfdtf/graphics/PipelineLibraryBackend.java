package de.swfdtf.graphics;

/**
 * Erweiterung von {@link PipelineBackend} um {@code VK_EXT_graphics_pipeline_library} ({@code #4629}): Teile der
 * Grafik-Pipeline werden getrennt kompiliert ({@code VK_PIPELINE_CREATE_LIBRARY_BIT_KHR}) und zur Laufzeit gelinkt
 * ({@code VkPipelineLibraryCreateInfoKHR}).
 */
public interface PipelineLibraryBackend extends PipelineBackend {

    /** Getrennt kompilierbare Pipeline-Teile ({@code VkGraphicsPipelineLibraryFlagBitsEXT}). */
    enum Part {
        /** Vertex-Input-Interface (Attribute, Topologie). */
        VERTEX_INPUT_INTERFACE,
        /** Pre-Raster-Shader (Vertex-/Geometry-Shader, Viewport, Rasterisierung). */
        PRE_RASTERIZATION_SHADERS,
        /** Fragment-Shader (inkl. Depth/Stencil). */
        FRAGMENT_SHADER,
        /** Fragment-Output-Interface (Attachment-Formate, Blend). */
        FRAGMENT_OUTPUT_INTERFACE
    }

    /**
     * Gibt an, ob die Geräte-Extension {@code VK_EXT_graphics_pipeline_library} aktiviert ist.
     *
     * @return {@code true}, wenn Teile kompiliert und gelinkt werden können
     */
    boolean supportsGraphicsPipelineLibrary();

    /**
     * Kompiliert einen Pipeline-Teil als Library.
     *
     * @param part Teil
     * @param key  Schlüssel der Teil-Konfiguration
     * @return Handle der Library
     * @throws IllegalStateException wenn die Extension nicht unterstützt wird
     */
    long compilePart(Part part, String key);

    /**
     * Linkt vier Teile (in {@link Part}-Reihenfolge) zu einer ausführbaren Pipeline.
     *
     * @param parts Handles aus {@link #compilePart}, je Teil genau eines
     * @return Pipeline-Handle
     * @throws IllegalStateException wenn die Extension nicht unterstützt wird
     */
    long link(long[] parts);
}
