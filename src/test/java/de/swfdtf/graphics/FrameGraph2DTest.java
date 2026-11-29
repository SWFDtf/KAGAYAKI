package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link FrameGraph2D} ({@code #1422}).
 */
class FrameGraph2DTest {

    private static final Set<GpuTextureFormat> DEVICE = EnumSet.of(
            GpuTextureFormat.RGBA8, GpuTextureFormat.RGBA16F, GpuTextureFormat.RGBA16, GpuTextureFormat.R16F);
    private static final int W = 1920;
    private static final int H = 1080;

    @Test
    void cycleDetectionRejectsCircularPassDependencies() {
        FrameGraph2D graph = new FrameGraph2D();
        FrameGraph2D.ResourceHandle a = graph.createTexture("a", W, H, GpuTextureFormat.RGBA8);
        FrameGraph2D.ResourceHandle b = graph.createTexture("b", W, H, GpuTextureFormat.RGBA8);
        FrameGraph2D.ResourceHandle c = graph.createTexture("c", W, H, GpuTextureFormat.RGBA8);
        FrameGraph2D.ResourceHandle backbuffer = graph.importTexture("backbuffer", W, H, GpuTextureFormat.RGBA8);
        graph.addPass("blur", ctx -> { }).reads(c).writes(a);
        graph.addPass("light", ctx -> { }).reads(a).writes(b);
        graph.addPass("grade", ctx -> { }).reads(b).writes(c);
        graph.addPass("present", ctx -> { }).reads(c).writes(backbuffer);

        FrameGraph2D.FrameGraphCycleException ex =
                assertThrows(FrameGraph2D.FrameGraphCycleException.class, () -> graph.compile(DEVICE));
        List<String> cycle = ex.cycle();
        assertEquals(cycle.get(0), cycle.get(cycle.size() - 1));
        assertEquals(4, cycle.size(), "Zyklus blur -> light -> grade -> blur: " + cycle);
        assertTrue(cycle.containsAll(List.of("blur", "light", "grade")));
        assertTrue(ex.getMessage().contains("->"));

        FrameGraph2D self = new FrameGraph2D();
        FrameGraph2D.ResourceHandle x = self.createTexture("x", 4, 4, GpuTextureFormat.RGBA8);
        self.addPass("feedback", ctx -> { }).reads(x).writes(x).sideEffect();
        FrameGraph2D.FrameGraphCycleException selfEx =
                assertThrows(FrameGraph2D.FrameGraphCycleException.class, () -> self.compile(DEVICE));
        assertEquals(List.of("feedback", "feedback"), selfEx.cycle());
    }

    /** Baut die 8-Pass-2D-Pipeline (Sprites → Licht → Bloom → Komposit → Tonemap → Present) auf. */
    private static FrameGraph2D eightPassPipeline(List<String> executed) {
        FrameGraph2D g = new FrameGraph2D();
        GpuTextureFormat hdr = GpuTextureFormat.RGBA16F;
        FrameGraph2D.ResourceHandle scene = g.createTexture("scene", W, H, hdr);
        FrameGraph2D.ResourceHandle lit = g.createTexture("lit", W, H, hdr);
        FrameGraph2D.ResourceHandle bright = g.createTexture("bright", W, H, hdr);
        FrameGraph2D.ResourceHandle blurH = g.createTexture("blurH", W, H, hdr);
        FrameGraph2D.ResourceHandle blurV = g.createTexture("blurV", W, H, hdr);
        FrameGraph2D.ResourceHandle composite = g.createTexture("composite", W, H, hdr);
        // LDR-Ausgabe bevorzugt RGBA8, akzeptiert aber RGBA16F → Formataushandlung ermöglicht Aliasing.
        FrameGraph2D.ResourceHandle graded = g.createTexture("graded", W, H, GpuTextureFormat.RGBA8, hdr);
        FrameGraph2D.ResourceHandle backbuffer = g.importTexture("backbuffer", W, H, GpuTextureFormat.RGBA8);
        // Absichtlich in vertauschter Reihenfolge deklariert: die Ordnung folgt allein aus den Abhängigkeiten.
        g.addPass("present", ctx -> executed.add(ctx.passName())).reads(graded).writes(backbuffer);
        g.addPass("sprites", ctx -> executed.add(ctx.passName())).writes(scene);
        g.addPass("lighting", ctx -> executed.add(ctx.passName())).reads(scene).writes(lit);
        g.addPass("bloomThreshold", ctx -> executed.add(ctx.passName())).reads(lit).writes(bright);
        g.addPass("blurH", ctx -> executed.add(ctx.passName())).reads(bright).writes(blurH);
        g.addPass("blurV", ctx -> executed.add(ctx.passName())).reads(blurH).writes(blurV);
        g.addPass("composite", ctx -> executed.add(ctx.passName())).reads(lit).reads(blurV).writes(composite);
        g.addPass("tonemap", ctx -> executed.add(ctx.passName())).reads(composite).writes(graded);
        return g;
    }

    @Test
    void eightPassPipelineReducesFboAllocationsByAtLeastFiftyPercent() {
        List<String> executed = new ArrayList<>();
        FrameGraph2D.Compiled plan = eightPassPipeline(executed).compile(DEVICE);

        assertEquals(List.of("sprites", "lighting", "bloomThreshold", "blurH", "blurV", "composite", "tonemap",
                "present"), plan.passOrder());
        assertEquals(7, plan.transientResourceCount(), "7 transiente Texturen = 7 FBOs ohne Aliasing");
        System.out.printf("[#1422] 8-Pass-Pipeline: %d virtuelle Texturen -> %d physische FBOs (%.1f %% weniger)%n",
                plan.transientResourceCount(), plan.physicalTextureCount(), plan.allocationReduction() * 100.0);
        assertTrue(plan.allocationReduction() >= 0.5,
                "Reduktion " + plan.allocationReduction() + " < 50 % bei " + plan.physicalTextureCount() + " FBOs");
        assertEquals(3, plan.physicalTextureCount());

        plan.execute();
        assertEquals(plan.passOrder(), executed);

        // Ohne aliasing-bewusste Formatwahl bekommt die LDR-Textur ein eigenes RGBA8-FBO.
        FrameGraph2D.Compiled naive = eightPassPipeline(new ArrayList<>())
                .aliasAwareFormatNegotiation(false).compile(DEVICE);
        assertEquals(4, naive.physicalTextureCount());
        assertTrue(naive.allocationReduction() < 0.5);
    }

    @Test
    void aliasedTexturesNeverOverlapInLifetimeAndBarriersSeparateWritesFromReads() {
        FrameGraph2D g = new FrameGraph2D();
        FrameGraph2D.ResourceHandle scene = g.createTexture("scene", W, H, GpuTextureFormat.RGBA16F);
        FrameGraph2D.ResourceHandle lit = g.createTexture("lit", W, H, GpuTextureFormat.RGBA16F);
        FrameGraph2D.ResourceHandle bright = g.createTexture("bright", W, H, GpuTextureFormat.RGBA16F);
        FrameGraph2D.ResourceHandle backbuffer = g.importTexture("backbuffer", W, H, GpuTextureFormat.RGBA8);
        FrameGraph2D.ResourceHandle unused = g.createTexture("debug", W, H, GpuTextureFormat.RGBA8);
        g.addPass("sprites", ctx -> { }).writes(scene);
        g.addPass("lighting", ctx -> { }).reads(scene).writes(lit);
        g.addPass("threshold", ctx -> { }).reads(lit).writes(bright);
        g.addPass("debugView", ctx -> { }).reads(lit).writes(unused);
        g.addPass("present", ctx -> { }).reads(bright).writes(backbuffer);
        FrameGraph2D.Compiled plan = g.compile(DEVICE);

        assertEquals(List.of("debugView"), plan.culledPasses());
        assertEquals(-1, plan.physicalIndex(unused));
        assertEquals(plan.physicalIndex(scene), plan.physicalIndex(bright), "scene endet vor bright → Aliasing");
        assertNotEquals(plan.physicalIndex(scene), plan.physicalIndex(lit));
        int[] ls = plan.lifetime(scene);
        int[] lb = plan.lifetime(bright);
        assertTrue(ls[1] < lb[0]);

        List<FrameGraph2D.Barrier> beforeLighting = plan.barriersBefore("lighting");
        assertTrue(beforeLighting.contains(new FrameGraph2D.Barrier("scene", "T0",
                FrameGraph2D.Access.RENDER_TARGET_WRITE, FrameGraph2D.Access.SHADER_READ)), beforeLighting.toString());
        // bright übernimmt T0 von scene: Inhalt wird verworfen (UNDEFINED → Schreiben).
        assertTrue(plan.barriersBefore("threshold").contains(new FrameGraph2D.Barrier("bright", "T0",
                FrameGraph2D.Access.UNDEFINED, FrameGraph2D.Access.RENDER_TARGET_WRITE)));
        assertTrue(plan.barriersBefore("present").contains(new FrameGraph2D.Barrier("bright", "T0",
                FrameGraph2D.Access.RENDER_TARGET_WRITE, FrameGraph2D.Access.SHADER_READ)));
    }

    @Test
    void formatNegotiationHonoursReaderConstraintsAndDeviceSupport() {
        FrameGraph2D g = new FrameGraph2D();
        FrameGraph2D.ResourceHandle sdf = g.createTexture("sdf", 512, 512,
                GpuTextureFormat.R32F, GpuTextureFormat.R16F, GpuTextureFormat.RGBA16F);
        FrameGraph2D.ResourceHandle out = g.importTexture("out", 512, 512, GpuTextureFormat.RGBA8);
        g.addPass("jfa", ctx -> { }).writes(sdf);
        g.addPass("gi", ctx -> assertEquals(GpuTextureFormat.RGBA16F, ctx.format(sdf)))
                .reads(sdf, GpuTextureFormat.RGBA16F, GpuTextureFormat.R32F).writes(out);
        // Gerät kann kein R32F: R16F wird vom Leser nicht akzeptiert → RGBA16F.
        FrameGraph2D.Compiled plan = g.compile(DEVICE);
        assertEquals(GpuTextureFormat.RGBA16F, plan.format(sdf));
        plan.execute();

        FrameGraph2D impossible = new FrameGraph2D();
        FrameGraph2D.ResourceHandle t = impossible.createTexture("t", 8, 8, GpuTextureFormat.R32F);
        FrameGraph2D.ResourceHandle o = impossible.importTexture("o", 8, 8, GpuTextureFormat.RGBA8);
        impossible.addPass("p", ctx -> { }).writes(t);
        impossible.addPass("q", ctx -> { }).reads(t).writes(o);
        assertThrows(IllegalStateException.class, () -> impossible.compile(DEVICE));

        FrameGraph2D doubleWrite = new FrameGraph2D();
        FrameGraph2D.ResourceHandle d = doubleWrite.createTexture("d", 8, 8, GpuTextureFormat.RGBA8);
        doubleWrite.addPass("p1", ctx -> { }).writes(d);
        doubleWrite.addPass("p2", ctx -> { }).writes(d);
        assertThrows(IllegalStateException.class, () -> doubleWrite.compile(DEVICE));
    }
}
