package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Hierarchischer SplitMix64-/PCG32-Seed-Generator ({@code #4426}).
 */
class SeedHierarchyTest {

    private static final long TERRAIN = 1;

    @Test
    void referenceVectorsOfSplitMix64AndPcg32() {
        SplitMix64 sm = new SplitMix64(0L);
        assertEquals(0xE220A8397B1DCDAFL, sm.nextLong());
        assertEquals(0x6E789E6AA1B965F4L, sm.nextLong());
        Pcg32 pcg = new Pcg32(42L, 54L);
        int[] expected = {0xA15C02B7, 0x7B47F409, 0xBA1D3330, 0x83D2F293, 0xBFA4784B, 0xCBED606E};
        for (int e : expected) {
            assertEquals(e, pcg.nextInt());
        }
        Pcg32 bounded = new Pcg32(1L, 2L);
        for (int i = 0; i < 1000; i++) {
            int v = bounded.nextInt(7);
            assertTrue(v >= 0 && v < 7);
            float f = bounded.nextFloat();
            assertTrue(f >= 0.0f && f < 1.0f);
        }
    }

    /** Erzeugt die Bytes eines Chunks: Gelände aus dem Chunk-Strom und 16 Entities aus eigenen Seeds. */
    private static byte[] chunkBytes(SeedNode region, int cx, int cz, Map<Long, Long> entityOverrides)
            throws IOException {
        SeedNode chunk = region.chunk(cx, cz);
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        DataOutputStream out = new DataOutputStream(bytes);
        Pcg32 terrain = new Pcg32(chunk.fork(TERRAIN), TERRAIN);
        for (int i = 0; i < 256; i++) {
            out.writeInt(terrain.nextInt());
        }
        for (long e = 0; e < 16; e++) {
            long id = cx * 1000L + cz * 100L + e;
            long seed = entityOverrides.getOrDefault(id, chunk.entity(id).seed());
            SplitMix64 rng = new SplitMix64(seed);
            for (int k = 0; k < 8; k++) {
                out.writeLong(rng.nextLong());
            }
        }
        return bytes.toByteArray();
    }

    @Test
    void changingOneEntitySeedLeavesNeighbouringChunksBitIdentical() throws IOException {
        SeedNode region = SeedNode.world(0xC0FFEEL).region(3, -2);
        Map<String, byte[]> before = new HashMap<>();
        for (int cz = -1; cz <= 1; cz++) {
            for (int cx = -1; cx <= 1; cx++) {
                before.put(cx + "," + cz, chunkBytes(region, cx, cz, Map.of()));
            }
        }
        long changedId = 0 * 1000L + 0 * 100L + 5;
        Map<Long, Long> override = Map.of(changedId, 0x1234_5678_9ABCL);
        for (int cz = 1; cz >= -1; cz--) {
            for (int cx = 1; cx >= -1; cx--) {
                byte[] after = chunkBytes(region, cx, cz, override);
                byte[] old = before.get(cx + "," + cz);
                if (cx == 0 && cz == 0) {
                    int entityStart = 256 * 4 + 5 * 64;
                    assertArrayEquals(Arrays.copyOf(old, entityStart), Arrays.copyOf(after, entityStart),
                            "Gelände und vorige Entities des eigenen Chunks unverändert");
                    assertArrayEquals(Arrays.copyOfRange(old, entityStart + 64, old.length),
                            Arrays.copyOfRange(after, entityStart + 64, after.length),
                            "folgende Entities des eigenen Chunks unverändert");
                    assertFalse(Arrays.equals(old, after), "geänderte Entity weicht ab");
                } else {
                    assertArrayEquals(old, after, "Nachbarchunk " + cx + "," + cz + " bitgenau unverändert");
                }
            }
        }
        SeedNode world = SeedNode.world(0xC0FFEEL);
        assertEquals(world.region(3, -2).chunk(0, 0).entity(5), world.region(3, -2).chunk(0, 0).entity(5));
        assertNotEquals(world.region(3, -2).chunk(0, 0).seed(), world.region(-2, 3).chunk(0, 0).seed());
        assertNotEquals(world.region(0, 0).chunk(1, 0).seed(), world.region(0, 0).chunk(0, 1).seed());
        assertNotEquals(SeedNode.world(1).seed(), SeedNode.world(2).seed());
        assertThrows(IllegalStateException.class, () -> world.chunk(0, 0), "Ebenen nur in fester Reihenfolge");
        assertThrows(IllegalStateException.class, () -> world.region(0, 0).entity(1));
    }

    /** Statistik-Akkumulator (Monobit, Byte-Häufigkeiten, Nibble-Paare, Bitpositionen) für 64-Bit-Wörter. */
    private static final class Battery {
        final long[] byteCounts = new long[256];
        final long[] nibblePairs = new long[256];
        final long[] bitPositions = new long[64];
        long ones;
        long words;

        void accept(long v) {
            ones += Long.bitCount(v);
            for (int s = 0; s < 64; s += 8) {
                int b = (int) (v >>> s) & 0xFF;
                byteCounts[b]++;
            }
            nibblePairs[(int) (v ^ (v >>> 36)) & 0xFF]++;
            if (words < (1 << 22)) {
                for (int b = 0; b < 64; b++) {
                    bitPositions[b] += (v >>> b) & 1L;
                }
            }
            words++;
        }

        void assertRandom(String label) {
            double bits = words * 64.0;
            double z = (ones - bits / 2) / Math.sqrt(bits / 4);
            double chiBytes = chi(byteCounts, words * 8.0 / 256);
            double chiPairs = chi(nibblePairs, words / 256.0);
            double sampled = Math.min(words, 1 << 22);
            double worstBit = 0;
            for (long c : bitPositions) {
                worstBit = Math.max(worstBit, Math.abs((c - sampled / 2) / Math.sqrt(sampled / 4)));
            }
            System.out.printf("%s: %d MB, Monobit z=%.2f, Byte-Chi2=%.1f, Paar-Chi2=%.1f, Bitposition max|z|=%.2f%n",
                    label, words * 8 / (1024 * 1024), z, chiBytes, chiPairs, worstBit);
            assertTrue(Math.abs(z) < 6, label + " Monobit z=" + z);
            assertTrue(chiBytes > 150 && chiBytes < 400, label + " Byte-Chi2=" + chiBytes);
            assertTrue(chiPairs > 150 && chiPairs < 400, label + " Paar-Chi2=" + chiPairs);
            assertTrue(worstBit < 6, label + " Bitposition z=" + worstBit);
        }

        private static double chi(long[] counts, double expected) {
            double sum = 0;
            for (long c : counts) {
                double d = c - expected;
                sum += d * d / expected;
            }
            return sum;
        }
    }

    @Test
    void oneGigabyteOfHierarchicalStreamsPassesStatisticalBattery() {
        long totalWords = 1L << 27;
        int perEntity = 1024;
        SeedNode world = SeedNode.world(4426L);
        Battery splitMix = new Battery();
        Battery pcg = new Battery();
        long produced = 0;
        int entity = 0;
        while (produced < totalWords) {
            SeedNode node = world.region(entity >>> 16, 0).chunk((entity >>> 8) & 0xFF, 0).entity(entity & 0xFF);
            SplitMix64 sm = node.splitMix();
            Pcg32 p = node.pcg32();
            for (int k = 0; k < perEntity; k++) {
                splitMix.accept(sm.nextLong());
                pcg.accept(((long) p.nextInt() << 32) | (p.nextInt() & 0xFFFFFFFFL));
            }
            produced += perEntity;
            entity++;
        }
        assertEquals(1L << 30, splitMix.words * 8, "1 GB SplitMix64-Kaskade");
        splitMix.assertRandom("SplitMix64-Kaskade");
        pcg.assertRandom("PCG32-Kaskade");
    }
}
