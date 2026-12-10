package de.swfdtf.graphics;

import de.swfdtf.graphics.PipelineCacheStore.LoadResult;
import de.swfdtf.graphics.PipelineCacheStore.Status;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #4628}: Ein zweiter Kaltstart erzeugt 200 Pipelines mindestens 5× schneller als der erste. Der
 * Pipeline-Compiler ist die headless Referenz {@link SimulatedPipelineCompiler} (kein echtes Vulkan); der Cache wird
 * pro GPU-UUID und Treiberversion unter {@code .kagcache/pipelines.bin} abgelegt und bei Header-Mismatch verworfen.
 */
class PipelineCacheStoreTest {

    private static final String GPU = "00112233445566778899aabbccddeeff";
    private static final String OTHER_GPU = "ffeeddccbbaa99887766554433221100";
    private static final String DRIVER = "mesa-24.1.2";
    private static final int PIPELINES = 200;

    @TempDir
    Path root;

    private static SimulatedPipelineCompiler compiler(String gpu, String driver) {
        return SimulatedPipelineCompiler.create(gpu, driver);
    }

    /** Kaltstart: Cache laden, 200 Pipelines erzeugen, Cache speichern; liefert die Dauer der Erzeugung in ns. */
    private long coldStart(Path dir, SimulatedPipelineCompiler backend, Status expected) throws IOException {
        PipelineCacheStore store = new PipelineCacheStore(dir);
        assertEquals(expected, store.restore(backend).status());
        long t0 = System.nanoTime();
        long[] handles = new long[PIPELINES];
        for (int i = 0; i < PIPELINES; i++) {
            handles[i] = backend.createPipeline("material-" + i + "|lit|rgba8");
        }
        long dt = System.nanoTime() - t0;
        for (long h : handles) {
            backend.destroyPipeline(h);
        }
        assertEquals(0, backend.liveCount());
        store.persist(backend);
        return dt;
    }

    @Test
    void secondColdStartCreates200PipelinesAtLeastFiveTimesFaster() throws IOException {
        long bestFirst = Long.MAX_VALUE;
        long bestSecond = Long.MAX_VALUE;
        for (int round = 0; round < 3; round++) {
            Path dir = Files.createDirectory(root.resolve("run" + round));
            SimulatedPipelineCompiler first = compiler(GPU, DRIVER);
            bestFirst = Math.min(bestFirst, coldStart(dir, first, Status.MISSING));
            assertEquals(PIPELINES, first.compiledCount());
            assertEquals(0, first.cacheHitCount());
            for (int again = 0; again < 3; again++) {
                SimulatedPipelineCompiler second = compiler(GPU, DRIVER);
                bestSecond = Math.min(bestSecond, coldStart(dir, second, Status.LOADED));
                assertEquals(0, second.compiledCount(), "zweiter Kaltstart kompiliert nichts");
                assertEquals(PIPELINES, second.cacheHitCount());
            }
        }
        double ratio = (double) bestFirst / Math.max(bestSecond, 1);
        System.out.printf("[#4628] 200 Pipelines: erster Kaltstart %.2f ms, zweiter %.3f ms, Faktor %.1f%n",
                bestFirst / 1e6, bestSecond / 1e6, ratio);
        assertTrue(ratio >= 5.0, "Faktor " + ratio);
        assertTrue(Files.isRegularFile(root.resolve("run0").resolve(".kagcache").resolve("pipelines.bin")));
    }

    @Test
    void headerMismatchesDiscardTheFileAndForceRecompilation() throws IOException {
        coldStart(root, compiler(GPU, DRIVER), Status.MISSING);
        PipelineCacheStore store = new PipelineCacheStore(root);

        LoadResult otherGpu = store.load(OTHER_GPU, DRIVER);
        assertEquals(Status.DISCARDED_GPU_MISMATCH, otherGpu.status());
        assertFalse(Files.exists(store.file()), "Datei verworfen");

        coldStart(root, compiler(GPU, DRIVER), Status.MISSING);
        assertEquals(Status.DISCARDED_DRIVER_MISMATCH, store.load(GPU, "mesa-24.2.0").status());
        assertFalse(Files.exists(store.file()));

        SimulatedPipelineCompiler again = compiler(GPU, DRIVER);
        coldStart(root, again, Status.MISSING);
        assertEquals(PIPELINES, again.compiledCount(), "nach dem Verwerfen wird neu kompiliert");
    }

    @Test
    void corruptTruncatedAndForeignFilesAreDiscarded() throws IOException {
        PipelineCacheStore store = new PipelineCacheStore(root);
        coldStart(root, compiler(GPU, DRIVER), Status.MISSING);
        byte[] good = Files.readAllBytes(store.file());

        byte[] flipped = good.clone();
        flipped[flipped.length - 1] ^= 0x5A;
        Files.write(store.file(), flipped);
        assertEquals(Status.DISCARDED_CORRUPT, store.load(GPU, DRIVER).status());
        assertFalse(Files.exists(store.file()));

        Files.write(store.file(), java.util.Arrays.copyOf(good, good.length / 2));
        assertEquals(Status.DISCARDED_CORRUPT, store.load(GPU, DRIVER).status());

        byte[] magic = good.clone();
        magic[0] = 'X';
        Files.write(store.file(), magic);
        assertEquals(Status.DISCARDED_CORRUPT, store.load(GPU, DRIVER).status());

        Files.write(store.file(), new byte[]{1, 2, 3});
        assertEquals(Status.DISCARDED_CORRUPT, store.load(GPU, DRIVER).status());

        assertEquals(Status.MISSING, store.load(GPU, DRIVER).status());
        assertThrows(IllegalArgumentException.class, () -> store.load("zu-kurz", DRIVER));
    }

    @Test
    void savedFileRoundTripsPayloadAndLeavesNoTemporaryFile() throws IOException {
        PipelineCacheStore store = new PipelineCacheStore(root);
        byte[] payload = {9, 8, 7, 6, 5};
        store.save(GPU, DRIVER, payload);
        LoadResult loaded = store.load(GPU, DRIVER);
        assertEquals(Status.LOADED, loaded.status());
        assertTrue(java.util.Arrays.equals(payload, loaded.data()));
        try (var files = Files.list(store.file().getParent())) {
            assertEquals(1, files.count(), "nur pipelines.bin, keine .tmp-Datei");
        }
    }
}
