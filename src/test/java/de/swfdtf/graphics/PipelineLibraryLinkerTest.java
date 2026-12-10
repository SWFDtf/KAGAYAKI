package de.swfdtf.graphics;

import de.swfdtf.graphics.PipelineLibraryBackend.Part;
import de.swfdtf.graphics.PipelineLibraryLinker.Linked;
import de.swfdtf.graphics.PipelineLibraryLinker.Material;
import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #4629}: Eine neue Material-Permutation entsteht ohne Hitch mit weniger als 1 ms Link-Zeit im
 * Benchmark. Backend ist die headless Referenz {@link SimulatedPipelineCompiler} (Teile kosten Rechenzeit, Link nur
 * einen Bruchteil); echte Treiberzeiten belegt dieser Test nicht.
 */
class PipelineLibraryLinkerTest {

    private static final int SHADERS = 8;

    private static boolean quiet() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < 0.75 * cores;
    }

    private static List<Material> permutations() {
        List<Material> all = new ArrayList<>();
        for (int v = 0; v < SHADERS; v++) {
            for (int f = 0; f < SHADERS; f++) {
                all.add(new Material("pos-uv-normal", "vs" + v, "fs" + f, "rgba16f+depth"));
            }
        }
        return all;
    }

    @Test
    void newPermutationsOfPrecompiledPartsLinkInUnderOneMillisecond() {
        SimulatedPipelineCompiler backend = SimulatedPipelineCompiler.create("00112233445566778899aabbccddeeff", "1");
        List<Material> all = permutations();
        long[] bestLink = new long[all.size()];
        java.util.Arrays.fill(bestLink, Long.MAX_VALUE);
        for (int round = 0; round < 5; round++) {
            try (PipelineLibraryLinker linker = new PipelineLibraryLinker(backend)) {
                for (Material m : all) {
                    linker.precompile(m);
                }
                assertEquals(1, linker.partCount(Part.VERTEX_INPUT_INTERFACE));
                assertEquals(SHADERS, linker.partCount(Part.PRE_RASTERIZATION_SHADERS));
                assertEquals(SHADERS, linker.partCount(Part.FRAGMENT_SHADER));
                assertEquals(1, linker.partCount(Part.FRAGMENT_OUTPUT_INTERFACE));
                for (int i = 0; i < all.size(); i++) {
                    Linked linked = linker.link(all.get(i));
                    assertEquals(0, linked.partsCompiled(), "kein Teil muss nachkompiliert werden");
                    assertFalse(linked.usedFallback());
                    assertFalse(linked.cachedByLinker());
                    bestLink[i] = Math.min(bestLink[i], linked.linkNanos());
                }
                assertEquals(all.size(), linker.permutationCount());
            }
            assertEquals(0, backend.liveCount(), "close() räumt alle Pipelines und Libraries");
        }
        long worst = 0;
        long sum = 0;
        for (long n : bestLink) {
            worst = Math.max(worst, n);
            sum += n;
        }
        long t0 = System.nanoTime();
        long monolithic = backend.createPipeline("vs0|fs0|full-cold-" + t0);
        long monoNanos = System.nanoTime() - t0;
        backend.destroyPipeline(monolithic);
        System.out.printf("[#4629] %d Permutationen: Link Ø %.1f µs, schlechtester (bester von 5) %.1f µs; "
                + "monolithische Kompilierung %.2f ms; 64 Permutationen aus %d Teilen%n", all.size(),
                sum / (double) all.size() / 1e3, worst / 1e3, monoNanos / 1e6, 2 + 2 * SHADERS);
        if (quiet()) {
            assertTrue(worst < 1_000_000L, "Link-Zeit " + worst / 1e3 + " µs >= 1 ms");
        }
    }

    @Test
    void aMissingPartIsCompiledOnceAndAReusedPermutationIsServedFromTheLinker() {
        SimulatedPipelineCompiler backend = SimulatedPipelineCompiler.create("00112233445566778899aabbccddeeff", "1");
        try (PipelineLibraryLinker linker = new PipelineLibraryLinker(backend)) {
            Material a = new Material("layout", "vs", "fs-a", "out");
            Material b = new Material("layout", "vs", "fs-b", "out");
            Linked first = linker.link(a);
            assertEquals(4, first.partsCompiled());
            Linked second = linker.link(b);
            assertEquals(1, second.partsCompiled(), "nur der neue Fragment-Teil");
            Linked again = linker.link(a);
            assertTrue(again.cachedByLinker());
            assertEquals(first.pipeline(), again.pipeline());
            assertEquals(2, backend.linkCount());
        }
        assertEquals(0, backend.liveCount());
    }

    @Test
    void withoutTheExtensionTheLinkerFallsBackToMonolithicPipelines() {
        SimulatedPipelineCompiler backend = new SimulatedPipelineCompiler("00112233445566778899aabbccddeeff", "1",
                false, 1000);
        try (PipelineLibraryLinker linker = new PipelineLibraryLinker(backend)) {
            Linked linked = linker.link(new Material("l", "v", "f", "o"));
            assertTrue(linked.usedFallback());
            assertEquals(0, backend.linkCount());
            assertEquals(1, backend.compiledCount());
            assertEquals(0, linker.precompile(new Material("l", "v2", "f2", "o")));
        }
        assertEquals(0, backend.liveCount());
    }
}
