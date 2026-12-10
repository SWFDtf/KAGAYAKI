package de.swfdtf.graphics;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Headless Referenz-Implementierung von {@link PipelineLibraryBackend} ({@code #4628}, {@code #4629}).
 *
 * <p>Ersetzt den Treiber-Shader-Compiler durch echte, aber synthetische CPU-Arbeit (Mischrunden einer Hash-Funktion):
 * ein neu kompilierter Teil kostet Rechenzeit proportional zu seinem Anteil, ein Cache-Treffer und ein Link nur
 * einen Bruchteil. Der Cache-Inhalt ist ein serialisiertes {@code Schlüssel → Binärblob}-Verzeichnis. Es wird keine
 * GPU angesprochen; die Zeiten belegen das Zusammenspiel von Cache und Linker, nicht die Leistung eines echten
 * Treibers.</p>
 */
public final class SimulatedPipelineCompiler implements PipelineLibraryBackend {

    /** Mischrunden einer vollständigen Pipeline-Kompilierung. */
    public static final long DEFAULT_COMPILE_ROUNDS = 400_000L;

    private static final int BLOB_BYTES = 256;
    private static final double[] PART_SHARE = {0.05, 0.40, 0.45, 0.05};
    private static final long LINK_ROUNDS = 400L;

    private final String gpuUuid;
    private final String driverVersion;
    private final boolean librarySupport;
    private final long compileRounds;
    private final Map<String, byte[]> cache = new LinkedHashMap<>();
    private final Set<Long> live = new HashSet<>();
    private long nextHandle = 0x2000;
    private int compiled;
    private int cacheHits;
    private int links;
    private volatile long sink;

    /**
     * Erzeugt einen Compiler.
     *
     * @param gpuUuid        32 Hex-Zeichen Geräte-UUID
     * @param driverVersion  Treiberversion
     * @param librarySupport ob {@code VK_EXT_graphics_pipeline_library} verfügbar ist
     * @param compileRounds  Mischrunden je vollständiger Kompilierung
     */
    public SimulatedPipelineCompiler(String gpuUuid, String driverVersion, boolean librarySupport,
                                     long compileRounds) {
        this.gpuUuid = gpuUuid;
        this.driverVersion = driverVersion;
        this.librarySupport = librarySupport;
        this.compileRounds = compileRounds;
    }

    /**
     * Erzeugt einen Compiler mit Library-Unterstützung und {@link #DEFAULT_COMPILE_ROUNDS}.
     *
     * @param gpuUuid       32 Hex-Zeichen Geräte-UUID
     * @param driverVersion Treiberversion
     * @return Compiler
     */
    public static SimulatedPipelineCompiler create(String gpuUuid, String driverVersion) {
        return new SimulatedPipelineCompiler(gpuUuid, driverVersion, true, DEFAULT_COMPILE_ROUNDS);
    }

    @Override
    public String gpuUuid() {
        return gpuUuid;
    }

    @Override
    public String driverVersion() {
        return driverVersion;
    }

    @Override
    public synchronized void loadCache(byte[] data) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            int n = in.readInt();
            Map<String, byte[]> loaded = new LinkedHashMap<>();
            for (int i = 0; i < n; i++) {
                byte[] key = new byte[in.readInt()];
                in.readFully(key);
                byte[] blob = new byte[in.readInt()];
                in.readFully(blob);
                loaded.put(new String(key, StandardCharsets.UTF_8), blob);
            }
            cache.putAll(loaded);
        } catch (IOException | NegativeArraySizeException e) {
            // Unbrauchbare Initialdaten ignoriert der Treiber (kein Fehler nach Vulkan-Spezifikation).
        }
    }

    @Override
    public synchronized byte[] cacheData() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(cache.size());
            for (Map.Entry<String, byte[]> e : cache.entrySet()) {
                byte[] key = e.getKey().getBytes(StandardCharsets.UTF_8);
                out.writeInt(key.length);
                out.write(key);
                out.writeInt(e.getValue().length);
                out.write(e.getValue());
            }
        } catch (IOException e) {
            throw new IllegalStateException(e);
        }
        return bytes.toByteArray();
    }

    @Override
    public long createPipeline(String key) {
        return create("full:" + key, compileRounds);
    }

    @Override
    public synchronized void destroyPipeline(long handle) {
        if (!live.remove(handle)) {
            throw new IllegalArgumentException("unbekannte oder bereits zerstörte Pipeline 0x"
                    + Long.toHexString(handle));
        }
    }

    @Override
    public boolean supportsGraphicsPipelineLibrary() {
        return librarySupport;
    }

    @Override
    public long compilePart(Part part, String key) {
        if (!librarySupport) {
            throw new IllegalStateException("VK_EXT_graphics_pipeline_library nicht aktiviert");
        }
        return create("part:" + part + ":" + key, Math.round(compileRounds * PART_SHARE[part.ordinal()]));
    }

    @Override
    public long link(long[] parts) {
        if (!librarySupport) {
            throw new IllegalStateException("VK_EXT_graphics_pipeline_library nicht aktiviert");
        }
        long mixed = 0;
        synchronized (this) {
            for (long p : parts) {
                if (!live.contains(p)) {
                    throw new IllegalArgumentException("Library 0x" + Long.toHexString(p) + " ist nicht lebendig");
                }
                mixed ^= p;
            }
            links++;
        }
        burn(LINK_ROUNDS, mixed);
        synchronized (this) {
            long h = nextHandle++;
            live.add(h);
            return h;
        }
    }

    private long create(String cacheKey, long rounds) {
        byte[] hit;
        synchronized (this) {
            hit = cache.get(cacheKey);
            if (hit != null) {
                cacheHits++;
            }
        }
        if (hit == null) {
            long h = burn(rounds, cacheKey.hashCode());
            byte[] blob = new byte[BLOB_BYTES];
            for (int i = 0; i < BLOB_BYTES; i++) {
                blob[i] = (byte) (h >>> (i % 8 * 8));
            }
            synchronized (this) {
                cache.put(cacheKey, blob);
                compiled++;
            }
        }
        synchronized (this) {
            long handle = nextHandle++;
            live.add(handle);
            return handle;
        }
    }

    private long burn(long rounds, long seed) {
        long x = seed | 1L;
        for (long i = 0; i < rounds; i++) {
            x ^= x << 13;
            x ^= x >>> 7;
            x ^= x << 17;
        }
        sink = x;
        return x;
    }

    /**
     * Anzahl tatsächlich kompilierter Objekte (Cache-Fehlschläge).
     *
     * @return Anzahl
     */
    public synchronized int compiledCount() {
        return compiled;
    }

    /**
     * Anzahl der aus dem Cache bedienten Erzeugungen.
     *
     * @return Anzahl
     */
    public synchronized int cacheHitCount() {
        return cacheHits;
    }

    /**
     * Anzahl durchgeführter Link-Vorgänge.
     *
     * @return Anzahl
     */
    public synchronized int linkCount() {
        return links;
    }

    /**
     * Anzahl lebender Pipelines und Libraries (Leck-Prüfung).
     *
     * @return Anzahl
     */
    public synchronized int liveCount() {
        return live.size();
    }
}
