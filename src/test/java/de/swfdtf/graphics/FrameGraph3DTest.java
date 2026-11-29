package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.EnumSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link FrameGraph3D} ({@code #1622}).
 */
class FrameGraph3DTest {

    private static final Set<GpuTextureFormat> DEVICE = EnumSet.of(GpuTextureFormat.RGBA8, GpuTextureFormat.RGBA16F,
            GpuTextureFormat.RG16F, GpuTextureFormat.R16F, GpuTextureFormat.R32F, GpuTextureFormat.DEPTH32F);
    private static final int W = 1920;
    private static final int H = 1080;
    private static final int SHADOW = 2048;

    /** Vollständige 3D-Pipeline: Depth, 4 Shadow-Kaskaden, Forward+, SSAO, Volumetrics, Post-FX. */
    private static final class Pipeline {
        private final FrameGraph3D graph = new FrameGraph3D();
        private final Map<String, FrameGraph2D.ResourceHandle> targets = new LinkedHashMap<>();
        private final List<String> executed = new ArrayList<>();

        private FrameGraph2D.ResourceHandle color(String name, int w, int h, GpuTextureFormat f) {
            FrameGraph2D.ResourceHandle h0 = graph.createColorTarget(name, w, h, f);
            targets.put(name, h0);
            return h0;
        }

        private FrameGraph3D.Pass pass(String name, FrameGraph3D.PassKind kind) {
            return graph.addPass(name, kind, ctx -> executed.add(ctx.passName()));
        }

        Pipeline() {
            FrameGraph2D.ResourceHandle depth = graph.createDepthTarget("depth", W, H, GpuTextureFormat.DEPTH32F);
            targets.put("depth", depth);
            FrameGraph2D.ResourceHandle backbuffer = graph.importTarget("backbuffer", W, H, GpuTextureFormat.RGBA8);
            pass("depthPrepass", FrameGraph3D.PassKind.DEPTH_PREPASS).writes(depth);
            FrameGraph2D.ResourceHandle previousMask = null;
            for (int i = 0; i < 4; i++) {
                FrameGraph2D.ResourceHandle cascade =
                        graph.createDepthTarget("cascade" + i, SHADOW, SHADOW, GpuTextureFormat.DEPTH32F);
                targets.put("cascade" + i, cascade);
                pass("shadow" + i, FrameGraph3D.PassKind.SHADOW).writes(cascade);
                FrameGraph2D.ResourceHandle mask = color("shadowMask" + i, W, H, GpuTextureFormat.R16F);
                FrameGraph3D.Pass resolve = pass("shadowResolve" + i, FrameGraph3D.PassKind.LIGHTING)
                        .reads(depth).reads(cascade).writes(mask);
                if (previousMask != null) {
                    resolve.reads(previousMask);
                }
                previousMask = mask;
            }
            FrameGraph2D.ResourceHandle lightGrid = color("lightGrid", 16 * 24, 9, GpuTextureFormat.R32F);
            pass("lightCulling", FrameGraph3D.PassKind.LIGHT_CULLING).reads(depth).writes(lightGrid);
            FrameGraph2D.ResourceHandle ssaoRaw = color("ssaoRaw", W, H, GpuTextureFormat.R16F);
            pass("ssao", FrameGraph3D.PassKind.LIGHTING).reads(depth).writes(ssaoRaw);
            FrameGraph2D.ResourceHandle ssao = color("ssao", W, H, GpuTextureFormat.R16F);
            pass("ssaoBlur", FrameGraph3D.PassKind.LIGHTING).reads(ssaoRaw).writes(ssao);
            FrameGraph2D.ResourceHandle hdr = color("hdr", W, H, GpuTextureFormat.RGBA16F);
            pass("forwardPlus", FrameGraph3D.PassKind.FORWARD_PLUS)
                    .reads(depth).reads(lightGrid).reads(previousMask).reads(ssao).writes(hdr);
            FrameGraph2D.ResourceHandle fog = color("fog", W / 2, H / 2, GpuTextureFormat.RGBA16F);
            pass("volumetricFog", FrameGraph3D.PassKind.VOLUMETRIC).reads(depth).reads(previousMask).writes(fog);
            FrameGraph2D.ResourceHandle fogBlur = color("fogBlur", W / 2, H / 2, GpuTextureFormat.RGBA16F);
            pass("fogBlur", FrameGraph3D.PassKind.VOLUMETRIC).reads(fog).writes(fogBlur);
            FrameGraph2D.ResourceHandle hdrFog = color("hdrFog", W, H, GpuTextureFormat.RGBA16F);
            pass("fogComposite", FrameGraph3D.PassKind.VOLUMETRIC).reads(hdr).reads(fogBlur).writes(hdrFog);
            FrameGraph2D.ResourceHandle bright = color("bloomBright", W / 2, H / 2, GpuTextureFormat.RGBA16F);
            pass("bloomBright", FrameGraph3D.PassKind.POST_FX).reads(hdrFog).writes(bright);
            FrameGraph2D.ResourceHandle down1 = color("bloomDown1", W / 4, H / 4, GpuTextureFormat.RGBA16F);
            pass("bloomDown1", FrameGraph3D.PassKind.POST_FX).reads(bright).writes(down1);
            FrameGraph2D.ResourceHandle down2 = color("bloomDown2", W / 8, H / 8, GpuTextureFormat.RGBA16F);
            pass("bloomDown2", FrameGraph3D.PassKind.POST_FX).reads(down1).writes(down2);
            FrameGraph2D.ResourceHandle up1 = color("bloomUp1", W / 4, H / 4, GpuTextureFormat.RGBA16F);
            pass("bloomUp1", FrameGraph3D.PassKind.POST_FX).reads(down2).reads(down1).writes(up1);
            FrameGraph2D.ResourceHandle up2 = color("bloomUp2", W / 2, H / 2, GpuTextureFormat.RGBA16F);
            pass("bloomUp2", FrameGraph3D.PassKind.POST_FX).reads(up1).reads(bright).writes(up2);
            FrameGraph2D.ResourceHandle hdrBloom = color("hdrBloom", W, H, GpuTextureFormat.RGBA16F);
            pass("bloomComposite", FrameGraph3D.PassKind.POST_FX).reads(hdrFog).reads(up2).writes(hdrBloom);
            FrameGraph2D.ResourceHandle ldr = color("ldr", W, H, GpuTextureFormat.RGBA8);
            pass("tonemap", FrameGraph3D.PassKind.POST_FX).reads(hdrBloom).writes(ldr);
            pass("fxaaPresent", FrameGraph3D.PassKind.PRESENT).reads(ldr).writes(backbuffer);
            FrameGraph2D.ResourceHandle debug = color("debugOverdraw", W, H, GpuTextureFormat.RGBA8);
            pass("debugOverdraw", FrameGraph3D.PassKind.POST_FX).reads(depth).writes(debug);
        }
    }

    @Test
    void nonOverlappingTargetsShareHandlesAndSaveAtLeastThirtyFivePercentVram() {
        Pipeline p = new Pipeline();
        FrameGraph3D.Compiled compiled = p.graph.compile(DEVICE);

        // Disjunkte Lebensdauern + gleicher Deskriptor ⇒ identisches physisches Handle.
        int cascadeHandle = compiled.physicalHandle(p.targets.get("cascade0"));
        for (int i = 1; i < 4; i++) {
            assertEquals(cascadeHandle, compiled.physicalHandle(p.targets.get("cascade" + i)));
        }
        assertEquals(compiled.physicalHandle(p.targets.get("shadowMask0")),
                compiled.physicalHandle(p.targets.get("shadowMask2")));
        assertEquals(compiled.physicalHandle(p.targets.get("hdr")), compiled.physicalHandle(p.targets.get("hdrBloom")));
        assertEquals(compiled.physicalHandle(p.targets.get("fog")),
                compiled.physicalHandle(p.targets.get("bloomBright")));

        // Gegenprobe für alle Paare: gleiches Handle nur bei disjunkter Lebensdauer und gleichem Deskriptor.
        List<FrameGraph2D.ResourceHandle> used = new ArrayList<>();
        for (FrameGraph2D.ResourceHandle h : p.targets.values()) {
            if (compiled.physicalHandle(h) >= 0) {
                used.add(h);
            }
        }
        int sharedPairs = 0;
        for (int a = 0; a < used.size(); a++) {
            for (int b = a + 1; b < used.size(); b++) {
                FrameGraph2D.ResourceHandle ha = used.get(a);
                FrameGraph2D.ResourceHandle hb = used.get(b);
                int[] la = compiled.plan().lifetime(ha);
                int[] lb = compiled.plan().lifetime(hb);
                boolean overlap = la[0] <= lb[1] && lb[0] <= la[1];
                if (compiled.physicalHandle(ha) == compiled.physicalHandle(hb)) {
                    sharedPairs++;
                    assertFalse(overlap, ha.name() + " / " + hb.name() + " überlappen, teilen aber eine Textur");
                    assertEquals(compiled.plan().format(ha), compiled.plan().format(hb));
                } else if (overlap) {
                    assertNotEquals(compiled.physicalHandle(ha), compiled.physicalHandle(hb));
                }
            }
        }
        assertTrue(sharedPairs >= 8, "geteilte Paare: " + sharedPairs);

        long without = compiled.vramBytesWithoutAliasing();
        long with = compiled.vramBytesWithAliasing();
        double savings = compiled.vramSavings();
        System.out.printf("FrameGraph3D: %d transiente -> %d physische Targets, VRAM %.1f MiB -> %.1f MiB (-%.1f %%)%n",
                compiled.plan().transientResourceCount(), compiled.plan().physicalTextureCount(),
                without / 1048576.0, with / 1048576.0, savings * 100.0);
        assertTrue(savings >= 0.35, "VRAM-Einsparung " + savings);
        assertEquals(List.of("debugOverdraw"), compiled.plan().culledPasses());

        compiled.execute();
        assertEquals(compiled.passOrder(), p.executed);
        assertEquals("depthPrepass", p.executed.get(0));
        assertEquals("fxaaPresent", p.executed.get(p.executed.size() - 1));
        assertEquals(List.of("shadow0", "shadowResolve0", "shadow1", "shadowResolve1"), p.executed.subList(1, 5));
    }

    @Test
    void passKindsAndAttachmentsAreTracked() {
        Pipeline p = new Pipeline();
        FrameGraph3D.Compiled compiled = p.graph.compile(DEVICE);
        assertEquals(FrameGraph3D.PassKind.SHADOW, compiled.passKind("shadow2"));
        assertEquals(p.targets.get("cascade2"), compiled.depthAttachment("shadow2"));
        assertTrue(compiled.colorAttachments("shadow2").isEmpty());
        assertEquals(List.of(p.targets.get("hdr")), compiled.colorAttachments("forwardPlus"));
        assertNull(compiled.depthAttachment("forwardPlus"));
        assertEquals(GpuTextureFormat.DEPTH32F, compiled.plan().format(p.targets.get("depth")));
        assertThrows(IllegalArgumentException.class, () -> compiled.passKind("unknown"));
    }

    @Test
    void depthAndColorFormatsAreValidated() {
        FrameGraph3D graph = new FrameGraph3D();
        assertThrows(IllegalArgumentException.class,
                () -> graph.createColorTarget("c", W, H, GpuTextureFormat.DEPTH32F));
        assertThrows(IllegalArgumentException.class,
                () -> graph.createDepthTarget("d", W, H, GpuTextureFormat.RGBA8));
        assertThrows(IllegalArgumentException.class, () -> graph.createDepthTarget("d", W, H));
        FrameGraph2D.ResourceHandle d1 = graph.createDepthTarget("d1", W, H, GpuTextureFormat.DEPTH32F);
        FrameGraph2D.ResourceHandle d2 = graph.createDepthTarget("d2", W, H, GpuTextureFormat.DEPTH32F);
        FrameGraph3D.Pass pass = graph.addPass("p", FrameGraph3D.PassKind.DEPTH_PREPASS, ctx -> { }).writes(d1);
        assertThrows(IllegalStateException.class, () -> pass.writes(d2));
    }

    @Test
    void cyclesAreRejectedLikeInTheTwoDimensionalGraph() {
        FrameGraph3D graph = new FrameGraph3D();
        FrameGraph2D.ResourceHandle a = graph.createColorTarget("a", W, H, GpuTextureFormat.RGBA16F);
        FrameGraph2D.ResourceHandle b = graph.createColorTarget("b", W, H, GpuTextureFormat.RGBA16F);
        FrameGraph2D.ResourceHandle out = graph.importTarget("out", W, H, GpuTextureFormat.RGBA8);
        graph.addPass("x", FrameGraph3D.PassKind.POST_FX, ctx -> { }).reads(b).writes(a);
        graph.addPass("y", FrameGraph3D.PassKind.POST_FX, ctx -> { }).reads(a).writes(b);
        graph.addPass("present", FrameGraph3D.PassKind.PRESENT, ctx -> { }).reads(b).writes(out);
        assertThrows(FrameGraph2D.FrameGraphCycleException.class, () -> graph.compile(DEVICE));
    }
}
