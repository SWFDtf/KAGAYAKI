package de.swfdtf.assets;

import de.swfdtf.state.Blake3;
import de.swfdtf.state.ContentHash;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests des {@link ContentHasher} ({@code #5628}): Bitgleichheit zum sequentiellen {@link Blake3} und Durchsatz.
 */
class ContentHasherTest {

    private static final long TWO_GIB = 2L * 1024 * 1024 * 1024;

    @TempDir
    Path tmp;

    private static byte[] random(int length, long seed) {
        byte[] data = new byte[length];
        new Random(seed).nextBytes(data);
        return data;
    }

    @Test
    void matchesSequentialBlake3AcrossChunkAndLeafBoundaries() {
        int[] sizes = {0, 1, 63, 64, 65, 1023, 1024, 1025, 2048, 2049, 3072, 4096, 5000, 7 * 1024 + 3, 65_536,
            65_543, 200_001};
        for (int leafChunks : new int[] {1, 2, 4, 8, 1024}) {
            try (ContentHasher hasher = new ContentHasher(4, leafChunks)) {
                for (int size : sizes) {
                    byte[] data = random(size, size * 31L + leafChunks);
                    assertEquals(ContentHash.fromBytes(Blake3.hash(data)), hasher.hash(data),
                            "size=" + size + " leafChunks=" + leafChunks);
                }
            }
        }
    }

    @Test
    void bufferViewKeepsPositionAndHashesRemainder() {
        byte[] data = random(10_000, 7);
        ByteBuffer buffer = ByteBuffer.wrap(data);
        buffer.position(100);
        try (ContentHasher hasher = new ContentHasher(2, 2)) {
            byte[] tail = new byte[9_900];
            System.arraycopy(data, 100, tail, 0, tail.length);
            assertEquals(ContentHash.fromBytes(Blake3.hash(tail)), hasher.hash(buffer));
            assertEquals(100, buffer.position());
        }
    }

    @Test
    void mappedFileHashEqualsSequentialHashAcrossRegions() throws IOException {
        byte[] data = random(300_000, 99);
        Path file = tmp.resolve("blob.bin");
        Files.write(file, data);
        try (ContentHasher hasher = new ContentHasher(4, 2)) {
            assertEquals(ContentHash.fromBytes(Blake3.hash(data)), hasher.hash(file));
        }
        Path empty = tmp.resolve("empty.bin");
        Files.write(empty, new byte[0]);
        try (ContentHasher hasher = new ContentHasher()) {
            assertEquals(ContentHash.fromBytes(Blake3.hash(new byte[0])), hasher.hash(empty));
        }
    }

    @Test
    void rejectsInvalidConfiguration() {
        assertThrows(IllegalArgumentException.class, () -> new ContentHasher(0, 1024));
        assertThrows(IllegalArgumentException.class, () -> new ContentHasher(1, 3));
    }

    /** Akzeptanz {@code #5628}: 2 GB Quelldaten auf 8 Kernen unter 1,5 s (best-of-N, Last-Guard). */
    @Test
    void hashesTwoGibUnderOneAndHalfSecondsOnEightCores() throws IOException {
        Path file = tmp.resolve("two-gib.bin");
        byte[] block = random(64 * 1024 * 1024, 1234);
        try (OutputStream out = Files.newOutputStream(file)) {
            for (long written = 0; written < TWO_GIB; written += block.length) {
                out.write(block);
            }
        }
        assertEquals(TWO_GIB, Files.size(file));

        int cores = Runtime.getRuntime().availableProcessors();
        long best = Long.MAX_VALUE;
        ContentHash first = null;
        try (ContentHasher hasher = new ContentHasher(Math.min(cores, 8), ContentHasher.DEFAULT_LEAF_CHUNKS)) {
            for (int run = 0; run < 5; run++) {
                long start = System.nanoTime();
                ContentHash hash = hasher.hash(file);
                best = Math.min(best, System.nanoTime() - start);
                if (first == null) {
                    first = hash;
                }
                assertEquals(first, hash);
            }
        }
        // Korrektheit: 32 identische 64-MiB-Blöcke -> Gegenprobe über Chunk-Teilbereich nicht nötig, da Bitgleichheit
        // zum sequentiellen Blake3 in den übrigen Tests geprüft wird; hier genügt Determinismus über alle Läufe.
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        System.out.printf("ContentHasher 2 GiB: best=%.3f s (%.2f GB/s), cores=%d, load=%.2f%n",
                best / 1e9, TWO_GIB / (double) best, cores, load);
        if (cores >= 8 && (load < 0 || load < cores * 0.75)) {
            assertTrue(best < 1_500_000_000L, "2 GiB dauerte " + best / 1e6 + " ms");
        }
    }
}
