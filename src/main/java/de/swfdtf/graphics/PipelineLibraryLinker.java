package de.swfdtf.graphics;

import java.util.EnumMap;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Vorlinkung von Grafik-Pipelines über {@code VK_EXT_graphics_pipeline_library} ({@code #4629}).
 *
 * <p>Vertex-Input, Pre-Raster, Fragment-Shader und Fragment-Output werden je nach eigenem Schlüssel einmal
 * kompiliert und geteilt ({@link #precompile}); eine neue Material-Permutation aus bereits vorkompilierten Teilen
 * kostet danach nur noch den Link ({@link #link}). Fehlt ein Teil, wird er nachkompiliert; ohne Extension
 * ({@link PipelineLibraryBackend#supportsGraphicsPipelineLibrary()}) fällt der Linker auf die monolithische
 * Erzeugung zurück.</p>
 */
public final class PipelineLibraryLinker implements AutoCloseable {

    /**
     * Material-Permutation und die Schlüssel ihrer vier Teile.
     *
     * @param vertexInput    Schlüssel des Vertex-Input-Interfaces (Vertex-Layout)
     * @param vertexShader   Schlüssel der Pre-Raster-Shader
     * @param fragmentShader Schlüssel des Fragment-Shaders
     * @param outputFormat   Schlüssel des Fragment-Output-Interfaces (Attachment-Formate, Blend)
     */
    public record Material(String vertexInput, String vertexShader, String fragmentShader, String outputFormat) {

        /**
         * Prüft, dass kein Schlüssel {@code null} ist.
         *
         * @param vertexInput    Vertex-Layout
         * @param vertexShader   Pre-Raster-Shader
         * @param fragmentShader Fragment-Shader
         * @param outputFormat   Output-Interface
         */
        public Material {
            Objects.requireNonNull(vertexInput, "vertexInput");
            Objects.requireNonNull(vertexShader, "vertexShader");
            Objects.requireNonNull(fragmentShader, "fragmentShader");
            Objects.requireNonNull(outputFormat, "outputFormat");
        }

        String key(PipelineLibraryBackend.Part part) {
            return switch (part) {
                case VERTEX_INPUT_INTERFACE -> vertexInput;
                case PRE_RASTERIZATION_SHADERS -> vertexShader;
                case FRAGMENT_SHADER -> fragmentShader;
                case FRAGMENT_OUTPUT_INTERFACE -> outputFormat;
            };
        }

        String fullKey() {
            return vertexInput + '|' + vertexShader + '|' + fragmentShader + '|' + outputFormat;
        }
    }

    /**
     * Ergebnis von {@link #link}.
     *
     * @param pipeline       Pipeline-Handle
     * @param linkNanos      reine Linkzeit bzw. bei Fallback die Kompilierzeit in ns
     * @param partsCompiled  dabei nachkompilierte Teile (0 = reiner Link)
     * @param usedFallback   {@code true}, wenn monolithisch erzeugt wurde
     * @param cachedByLinker {@code true}, wenn die Permutation bereits gelinkt war
     */
    public record Linked(long pipeline, long linkNanos, int partsCompiled, boolean usedFallback,
                         boolean cachedByLinker) {
    }

    private final PipelineLibraryBackend backend;
    private final Map<PipelineLibraryBackend.Part, Map<String, Long>> parts = new EnumMap<>(
            PipelineLibraryBackend.Part.class);
    private final Map<Material, Long> permutations = new HashMap<>();

    /**
     * Erzeugt den Linker.
     *
     * @param backend Backend
     */
    public PipelineLibraryLinker(PipelineLibraryBackend backend) {
        this.backend = Objects.requireNonNull(backend, "backend");
        for (PipelineLibraryBackend.Part p : PipelineLibraryBackend.Part.values()) {
            parts.put(p, new HashMap<>());
        }
    }

    /**
     * Kompiliert alle Teile eines Materials vorab (z. B. in einem Hintergrund-Thread beim Laden); bereits
     * vorhandene Teile werden wiederverwendet.
     *
     * @param material Material
     * @return Anzahl neu kompilierter Teile
     */
    public synchronized int precompile(Material material) {
        if (!backend.supportsGraphicsPipelineLibrary()) {
            return 0;
        }
        int compiled = 0;
        for (PipelineLibraryBackend.Part part : PipelineLibraryBackend.Part.values()) {
            Map<String, Long> byKey = parts.get(part);
            if (!byKey.containsKey(material.key(part))) {
                byKey.put(material.key(part), backend.compilePart(part, material.key(part)));
                compiled++;
            }
        }
        return compiled;
    }

    /**
     * Liefert die Pipeline einer Material-Permutation; ein neues Material aus vorkompilierten Teilen kostet nur
     * einen Link.
     *
     * @param material Material
     * @return Pipeline samt Messwerten
     */
    public synchronized Linked link(Material material) {
        Long known = permutations.get(material);
        if (known != null) {
            return new Linked(known, 0L, 0, false, true);
        }
        if (!backend.supportsGraphicsPipelineLibrary()) {
            long t0 = System.nanoTime();
            long handle = backend.createPipeline(material.fullKey());
            long dt = System.nanoTime() - t0;
            permutations.put(material, handle);
            return new Linked(handle, dt, 0, true, false);
        }
        int compiled = precompile(material);
        long[] handles = new long[PipelineLibraryBackend.Part.values().length];
        for (PipelineLibraryBackend.Part part : PipelineLibraryBackend.Part.values()) {
            handles[part.ordinal()] = parts.get(part).get(material.key(part));
        }
        long t0 = System.nanoTime();
        long handle = backend.link(handles);
        long dt = System.nanoTime() - t0;
        permutations.put(material, handle);
        return new Linked(handle, dt, compiled, false, false);
    }

    /**
     * Anzahl gelinkter Permutationen.
     *
     * @return Anzahl
     */
    public synchronized int permutationCount() {
        return permutations.size();
    }

    /**
     * Anzahl geteilter, kompilierter Teile eines Typs.
     *
     * @param part Teil
     * @return Anzahl
     */
    public synchronized int partCount(PipelineLibraryBackend.Part part) {
        return parts.get(part).size();
    }

    /** Zerstört alle gelinkten Pipelines und Libraries. */
    @Override
    public synchronized void close() {
        for (long handle : permutations.values()) {
            backend.destroyPipeline(handle);
        }
        permutations.clear();
        for (Map<String, Long> byKey : parts.values()) {
            for (long handle : byKey.values()) {
                backend.destroyPipeline(handle);
            }
            byKey.clear();
        }
    }
}
