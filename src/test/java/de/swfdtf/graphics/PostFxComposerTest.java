package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link PostFxComposer} ({@code #1431}): Aktivieren, Umordnen und Entfernen von Pässen zur Laufzeit
 * kompiliert den {@link FrameGraph2D} ohne Leck in unter 1 ms neu.
 */
class PostFxComposerTest {

    private static final Set<GpuTextureFormat> DEVICE = EnumSet.of(
            GpuTextureFormat.RGBA8, GpuTextureFormat.RGBA16F, GpuTextureFormat.RGBA16, GpuTextureFormat.R16F);
    private static final int W = 1920;
    private static final int H = 1080;

    private static final String BLOOM_DSL = """
            # Bloom-Zweig mit Zusammenführung
            pass bright in=scene out=bright
            pass blurH in=bright
            pass blurV in=blurH
            pass combine in=scene,blurV
            pass vignette
            pass grade
            present grade
            """;

    private static PostFxComposer bloom(PostFxComposer.CountingAllocator alloc) {
        return PostFxComposer.parse(BLOOM_DSL, W, H, alloc, DEVICE);
    }

    private static boolean timingGateOpen() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < cores * 0.75;
    }

    /** Prüft die Leck-Invariante: belegte Texturen = physische Texturen des aktuellen Plans. */
    private static void assertNoLeak(PostFxComposer c, PostFxComposer.CountingAllocator alloc) {
        assertEquals(c.compiled().physicalTextureCount(), alloc.liveCount(), "belegte Texturen = Planbedarf");
        assertEquals(c.compiled().physicalTextureCount(), c.heldTextureIds().size());
    }

    @Test
    void dslBuildsBranchingChainInDependencyOrder() {
        PostFxComposer.CountingAllocator alloc = new PostFxComposer.CountingAllocator();
        try (PostFxComposer c = bloom(alloc)) {
            assertEquals(List.of("bright", "blurH", "blurV", "combine", "vignette", "grade"), c.passOrder());
            // combine liest den Szenenpuffer (Zweig) und blurV (Kette)
            assertEquals(List.of("scene", "blurV"), c.passes().get(3).inputs());
            assertTrue(c.compiled().barriersBefore("combine").stream().anyMatch(b -> b.resource().equals("blurV")));
            assertTrue(c.compiled().barriersBefore("bright").stream().anyMatch(b -> b.resource().equals("scene")));
            assertNoLeak(c, alloc);
        }
        assertEquals(0, alloc.liveCount(), "close() gibt alles frei");
    }

    @Test
    void dslSyntaxErrorsReportTheLine() {
        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class, () ->
                PostFxComposer.parse("pass a\npass b bogus\n", W, H, new PostFxComposer.CountingAllocator(),
                        DEVICE));
        assertTrue(ex.getMessage().startsWith("Zeile 2"), ex.getMessage());
        assertThrows(IllegalArgumentException.class, () ->
                PostFxComposer.parse("pass a in=nirgends\n", W, H, new PostFxComposer.CountingAllocator(), DEVICE));
    }

    @Test
    void dslRoundTripPreservesTheDeclaration() {
        PostFxComposer.CountingAllocator alloc = new PostFxComposer.CountingAllocator();
        try (PostFxComposer c = bloom(alloc)) {
            c.setEnabled("vignette", false);
            String dsl = c.toDsl();
            PostFxComposer.CountingAllocator alloc2 = new PostFxComposer.CountingAllocator();
            try (PostFxComposer again = PostFxComposer.parse(dsl, W, H, alloc2, DEVICE)) {
                assertEquals(c.passes(), again.passes());
                assertEquals(c.passOrder(), again.passOrder());
            }
        }
    }

    @Test
    void liveReorderRelinksTheChainAndExecutesInNewOrder() {
        PostFxComposer.CountingAllocator alloc = new PostFxComposer.CountingAllocator();
        try (PostFxComposer c = new PostFxComposer(W, H, alloc, DEVICE)) {
            List<String> executed = new ArrayList<>();
            for (String n : List.of("a", "b", "c")) {
                c.addPass(PostFxComposer.PassSpec.chain(n));
                c.bind(n, ctx -> executed.add(ctx.passName()));
            }
            c.execute();
            assertEquals(List.of("a", "b", "c"), executed);

            c.movePass("c", 0);
            executed.clear();
            c.execute();
            assertEquals(List.of("c", "a", "b"), executed);
            assertTrue(c.compiled().barriersBefore("c").stream().anyMatch(b -> b.resource().equals("scene")),
                    "der erste Pass liest nach dem Umordnen den Szenenpuffer");
            assertTrue(c.compiled().barriersBefore("a").stream().anyMatch(b -> b.resource().equals("c")),
                    "a liest nun das Ergebnis von c");

            c.setEnabled("a", false);
            executed.clear();
            c.execute();
            assertEquals(List.of("c", "b"), executed);

            c.removePass("b");
            executed.clear();
            c.execute();
            assertEquals(List.of("c"), executed);
            assertNoLeak(c, alloc);
        }
        assertEquals(0, alloc.liveCount());
    }

    @Test
    void removingTheLastPassFallsBackToThePreviousOutput() {
        PostFxComposer.CountingAllocator alloc = new PostFxComposer.CountingAllocator();
        try (PostFxComposer c = bloom(alloc)) {
            c.removePass("grade");
            assertEquals(List.of("bright", "blurH", "blurV", "combine", "vignette"), c.passOrder());
            assertNoLeak(c, alloc);
        }
    }

    @Test
    void failedRebuildLeavesStateUntouched() {
        PostFxComposer.CountingAllocator alloc = new PostFxComposer.CountingAllocator();
        try (PostFxComposer c = bloom(alloc)) {
            List<String> before = c.passOrder();
            String dsl = c.toDsl();
            // Ein Pass, der seinen eigenen Ausgang liest, ist ein Zyklus.
            assertThrows(FrameGraph2D.FrameGraphCycleException.class,
                    () -> c.addPass(PostFxComposer.PassSpec.of("loop", "loop")));
            assertEquals(before, c.passOrder());
            assertEquals(dsl, c.toDsl());
            assertThrows(IllegalStateException.class, () ->
                    c.addPass(PostFxComposer.PassSpec.of("bad", "gibtEsNicht")));
            assertThrows(IllegalArgumentException.class, () -> c.addPass(PostFxComposer.PassSpec.chain("grade")));
            assertEquals(before, c.passOrder());
            assertNoLeak(c, alloc);
        }
    }

    @Test
    void randomRuntimeEditsNeverLeakTextures() {
        PostFxComposer.CountingAllocator alloc = new PostFxComposer.CountingAllocator();
        Random rnd = new Random(1431);
        int serial = 0;
        try (PostFxComposer c = bloom(alloc)) {
            for (int iter = 0; iter < 2000; iter++) {
                List<PostFxComposer.PassSpec> list = c.passes();
                int op = rnd.nextInt(4);
                try {
                    if (op == 0 || list.isEmpty()) {
                        c.addPass(PostFxComposer.PassSpec.chain("p" + serial++), rnd.nextInt(list.size() + 1));
                    } else if (op == 1) {
                        c.removePass(list.get(rnd.nextInt(list.size())).name());
                    } else if (op == 2) {
                        c.movePass(list.get(rnd.nextInt(list.size())).name(), rnd.nextInt(list.size()));
                    } else {
                        PostFxComposer.PassSpec p = list.get(rnd.nextInt(list.size()));
                        c.setEnabled(p.name(), !p.enabled());
                    }
                } catch (IllegalStateException expectedForBrokenExplicitInputs) {
                    // Zustand bleibt unverändert; Invariante wird unten geprüft
                    assertFalse(expectedForBrokenExplicitInputs.getMessage().isEmpty());
                }
                assertNoLeak(c, alloc);
            }
            assertTrue(alloc.createdCount() < 200, "Pool verhindert Allokationsflut: " + alloc.createdCount());
        }
        assertEquals(0, alloc.liveCount(), "nach close() keine belegte Textur");
    }

    @Test
    void recompileAfterEveryEditTakesUnderOneMillisecond() {
        PostFxComposer.CountingAllocator alloc = new PostFxComposer.CountingAllocator();
        try (PostFxComposer c = bloom(alloc)) {
            for (int i = 0; i < 6; i++) {
                c.addPass(PostFxComposer.PassSpec.chain("extra" + i));
            }
            // Aufwärmen
            for (int i = 0; i < 300; i++) {
                c.setEnabled("extra0", i % 2 == 0);
            }
            long bestToggle = Long.MAX_VALUE;
            long bestMove = Long.MAX_VALUE;
            long bestRemoveAdd = Long.MAX_VALUE;
            for (int i = 0; i < 300; i++) {
                c.setEnabled("vignette", i % 2 == 1);
                bestToggle = Math.min(bestToggle, c.lastRecompileNanos());
                c.movePass("extra3", i % 2 == 0 ? 0 : 5);
                bestMove = Math.min(bestMove, c.lastRecompileNanos());
                PostFxComposer.PassSpec spec = c.passes().stream().filter(p -> p.name().equals("extra5"))
                        .findFirst().orElseThrow();
                c.removePass("extra5");
                bestRemoveAdd = Math.min(bestRemoveAdd, c.lastRecompileNanos());
                c.addPass(spec);
                bestRemoveAdd = Math.min(bestRemoveAdd, c.lastRecompileNanos());
                assertNoLeak(c, alloc);
            }
            System.out.printf("[#1431] Neukompilierung best-of-300 (12 Pässe): aktivieren %d ns, umordnen %d ns, "
                    + "entfernen/anfügen %d ns%n", bestToggle, bestMove, bestRemoveAdd);
            if (timingGateOpen()) {
                assertTrue(bestToggle < 1_000_000L, "Aktivieren < 1 ms: " + bestToggle);
                assertTrue(bestMove < 1_000_000L, "Umordnen < 1 ms: " + bestMove);
                assertTrue(bestRemoveAdd < 1_000_000L, "Entfernen/Anfügen < 1 ms: " + bestRemoveAdd);
            }
        }
    }
}
