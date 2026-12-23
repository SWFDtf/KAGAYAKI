package de.swfdtf.core;

import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link RadixSorter} und {@link RenderSortKey} ({@code #1751}). */
class RadixSorterTest {

    private static final int DRAWS = 5_000;

    @Test
    void sortMatchesUnsignedReferenceAndIsStableForEqualKeys() {
        Random random = new Random(1751L);
        long[] keys = new long[DRAWS];
        int[] payload = new int[DRAWS];
        for (int i = 0; i < DRAWS; i++) {
            // Kleiner Schlüsselraum erzwingt Duplikate; oberstes Bit gesetzt prüft die unsignierte Ordnung.
            keys[i] = (random.nextBoolean() ? Long.MIN_VALUE : 0L) | random.nextInt(64);
            payload[i] = i;
        }
        Integer[] order = new Integer[DRAWS];
        for (int i = 0; i < DRAWS; i++) {
            order[i] = i;
        }
        long[] originalKeys = keys.clone();
        // Referenz: unsigniert aufsteigend, bei Gleichheit nach ursprünglicher Position (stabil).
        Comparator<Integer> reference = (a, b) -> {
            int byKey = Long.compareUnsigned(originalKeys[a], originalKeys[b]);
            return byKey != 0 ? byKey : Integer.compare(a, b);
        };
        Arrays.sort(order, reference);
        long[] expectedKeys = new long[DRAWS];
        int[] expectedPayload = new int[DRAWS];
        for (int i = 0; i < DRAWS; i++) {
            expectedKeys[i] = originalKeys[order[i]];
            expectedPayload[i] = order[i];
        }

        new RadixSorter(DRAWS).sort(keys, payload, DRAWS);

        assertArrayEquals(expectedKeys, keys);
        assertArrayEquals(expectedPayload, payload);
    }

    @Test
    void sortHandlesEmptyAndSingleEntries() {
        RadixSorter sorter = new RadixSorter(4);
        long[] keys = {5L};
        int[] payload = {9};
        sorter.sort(keys, payload, 0);
        sorter.sort(keys, payload, 1);
        assertArrayEquals(new long[] {5L}, keys);
        assertArrayEquals(new int[] {9}, payload);
        assertThrows(IllegalArgumentException.class, () -> sorter.sort(keys, payload, 2));
    }

    @Test
    void opaqueKeysOrderByLayerShaderMaterialThenFrontToBackDepth() {
        long near = RenderSortKey.opaque(0, 1, 1, 0.1f);
        long far = RenderSortKey.opaque(0, 1, 1, 0.9f);
        long otherMaterial = RenderSortKey.opaque(0, 1, 2, 0.0f);
        long otherShader = RenderSortKey.opaque(0, 2, 0, 0.0f);
        long otherLayer = RenderSortKey.opaque(1, 0, 0, 0.0f);

        assertTrue(Long.compareUnsigned(near, far) < 0);
        assertTrue(Long.compareUnsigned(far, otherMaterial) < 0);
        assertTrue(Long.compareUnsigned(otherMaterial, otherShader) < 0);
        assertTrue(Long.compareUnsigned(otherShader, otherLayer) < 0);
        assertEquals(1, RenderSortKey.shader(RenderSortKey.opaque(0, 1, 1, 0.5f)));
        assertEquals(0, RenderSortKey.layer(RenderSortKey.opaque(0, 1, 1, 0.5f)));
        assertFalse(RenderSortKey.isTransparent(near));
    }

    @Test
    void transparentKeysOrderBackToFrontAndAfterOpaqueOfSameLayer() {
        long nearTransparent = RenderSortKey.transparent(0, 1, 1, 0.1f);
        long farTransparent = RenderSortKey.transparent(0, 1, 1, 0.9f);
        long opaqueSameLayer = RenderSortKey.opaque(0, 1, 1, 0.5f);

        assertTrue(Long.compareUnsigned(farTransparent, nearTransparent) < 0, "hinten zuerst");
        assertTrue(Long.compareUnsigned(opaqueSameLayer, nearTransparent) < 0, "opak vor transparent");
        assertTrue(RenderSortKey.isTransparent(nearTransparent));
        assertEquals(1, RenderSortKey.shader(nearTransparent));
    }

    @Test
    void invalidKeyInputsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> RenderSortKey.opaque(256, 0, 0, 0f));
        assertThrows(IllegalArgumentException.class, () -> RenderSortKey.opaque(0, 65_536, 0, 0f));
        assertThrows(IllegalArgumentException.class, () -> RenderSortKey.transparent(0, 0, -1, 0f));
        assertThrows(IllegalArgumentException.class, () -> RenderSortKey.opaque(0, 0, 0, Float.NaN));
    }

    @Test
    void sortingDrawsCutsShaderBindsByAtLeastThreeQuarters() {
        Random random = new Random(7L);
        int shaders = 8;
        int materials = 64;
        long[] keys = new long[DRAWS];
        int[] shaderOfDraw = new int[DRAWS];
        int[] payload = new int[DRAWS];
        for (int i = 0; i < DRAWS; i++) {
            int layer = random.nextInt(4);
            int shader = random.nextInt(shaders);
            int material = random.nextInt(materials);
            shaderOfDraw[i] = shader;
            keys[i] = RenderSortKey.opaque(layer, shader, material, random.nextFloat());
            payload[i] = i;
        }
        int submissionBinds = countBinds(shaderOfDraw, DRAWS, null);

        new RadixSorter(DRAWS).sort(keys, payload, DRAWS);

        int sortedBinds = countBinds(shaderOfDraw, DRAWS, payload);
        assertTrue(sortedBinds <= submissionBinds * 0.25,
                "Shader-Binds vorher " + submissionBinds + " nachher " + sortedBinds);
    }

    @Test
    void sortOfFiveThousandDrawsStaysWithinBudgetWhenMachineIsQuiet() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        Assumptions.assumeTrue(cores >= 8, "Zeitmessung nur ab 8 Kernen");
        Assumptions.assumeTrue(load >= 0 && load < 0.75 * cores, "Zeitmessung nur bei niedriger Systemlast");

        Random random = new Random(3L);
        long[] template = new long[DRAWS];
        for (int i = 0; i < DRAWS; i++) {
            template[i] = RenderSortKey.opaque(random.nextInt(4), random.nextInt(8), random.nextInt(64),
                    random.nextFloat());
        }
        RadixSorter sorter = new RadixSorter(DRAWS);
        long[] keys = new long[DRAWS];
        int[] payload = new int[DRAWS];
        for (int warm = 0; warm < 300; warm++) {
            System.arraycopy(template, 0, keys, 0, DRAWS);
            sorter.sort(keys, payload, DRAWS);
        }
        List<Long> times = new ArrayList<>();
        for (int run = 0; run < 101; run++) {
            System.arraycopy(template, 0, keys, 0, DRAWS);
            long start = System.nanoTime();
            sorter.sort(keys, payload, DRAWS);
            times.add(System.nanoTime() - start);
        }
        times.sort(Long::compare);
        long median = times.get(times.size() / 2);
        assertTrue(median < 150_000L, "Median " + median + " ns");
    }

    /** Zählt Shader-Wechsel über die Reihenfolge; {@code payload == null} heißt Einreichungsreihenfolge. */
    private static int countBinds(int[] shaderOfDraw, int count, int[] payload) {
        int binds = 0;
        int previous = -1;
        for (int i = 0; i < count; i++) {
            int shader = payload == null ? shaderOfDraw[i] : shaderOfDraw[payload[i]];
            if (shader != previous) {
                binds++;
                previous = shader;
            }
        }
        return binds;
    }
}
