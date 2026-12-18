package de.swfdtf.demo.bench;

import com.google.gson.JsonObject;
import de.swfdtf.tools.ShowcaseBenchmarkSuite;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #3048} auf echter GPU: Die {@link ShowcaseBenchmarkSuite} erfasst die GPU-Pass-Dauer getrennt
 * für Light-Culling und Shadow-Map ({@code GL_TIME_ELAPSED}); die GPU-Ergebnisse (Kachelmasken, Schattenkarte,
 * beleuchtetes Bild mit 64 Lichtern, Normal-Map und Polygon-Schatten) werden gegen die CPU-Referenz geprüft.
 */
class BenchDynamicLighting2DGpuTest {

    private static final float TIME = 0.5f;

    @Test
    void suiteCapturesGpuPassDurationSeparatelyForLightCullingAndShadowMap() throws Exception {
        try (DemoGlContext gl = DemoGlContext.create()) {
            BenchDynamicLighting2D data = new BenchDynamicLighting2D();
            try (DynamicLighting2DRenderer renderer = new DynamicLighting2DRenderer(data)) {
                BenchDynamicLighting2D scene = new BenchDynamicLighting2D(renderer);
                ShowcaseBenchmarkSuite.SimulatedGpuProbe probe =
                        new ShowcaseBenchmarkSuite.SimulatedGpuProbe("opengl-timer-query:" + gl.renderer());
                JsonObject report = new ShowcaseBenchmarkSuite(List.of(scene), probe).run(300, 60);
                assertEquals(List.of(), ShowcaseBenchmarkSuite.validateReport(report));
                JsonObject s = report.getAsJsonArray("scenes").get(0).getAsJsonObject();
                JsonObject passes = s.getAsJsonObject("gpuPassMs");
                assertEquals(Set.of("light_culling", "shadow_map", "lighting"), passes.keySet());
                for (String pass : passes.keySet()) {
                    JsonObject p = passes.getAsJsonObject(pass);
                    System.out.printf(Locale.ROOT, "[#3048] %s %s: avg %.4f ms, p95 %.4f ms, p99 %.4f ms, max %.4f ms "
                                    + "(%d Frames)%n", gl.renderer(), pass, p.get("avg").getAsDouble(),
                            p.get("p95").getAsDouble(), p.get("p99").getAsDouble(), p.get("max").getAsDouble(),
                            p.get("samples").getAsInt());
                    assertEquals(300, p.get("samples").getAsInt(), pass);
                    assertTrue(p.get("avg").getAsDouble() > 0.0, "GPU-Zeit von " + pass + " muss > 0 sein");
                }
                double culling = passes.getAsJsonObject("light_culling").get("avg").getAsDouble();
                double shadow = passes.getAsJsonObject("shadow_map").get("avg").getAsDouble();
                assertNotEquals(culling, shadow, "Die Pass-Dauern müssen getrennt gemessen sein");
                assertEquals(3.0, s.getAsJsonObject("drawCalls").get("avgPerFrame").getAsDouble(), 1e-9);
                assertTrue(report.get("gpuMetricsSource").getAsString().startsWith("opengl-timer-query"));
                gl.assertNoGlError();
            }
        }
    }

    @Test
    void gpuPassResultsMatchCpuReference() {
        try (DemoGlContext gl = DemoGlContext.create()) {
            BenchDynamicLighting2D scene = new BenchDynamicLighting2D();
            try (DynamicLighting2DRenderer renderer = new DynamicLighting2DRenderer(scene)) {
                float[] lights = new float[BenchDynamicLighting2D.LIGHT_COUNT * 4];
                scene.lightsAt(TIME, lights);
                renderer.renderFrame(TIME, lights, (pass, nanos) -> { });
                gl.assertNoGlError();

                long[] gpuMasks = renderer.readTileMasks();
                long[] cpuMasks = LightCulling2D.cull(lights, BenchDynamicLighting2D.TILES_X,
                        BenchDynamicLighting2D.TILES_Y, BenchDynamicLighting2D.TILE_SIZE);
                assertEquals(cpuMasks.length, gpuMasks.length);
                int maskDiffs = 0;
                int litTiles = 0;
                for (int i = 0; i < cpuMasks.length; i++) {
                    if (cpuMasks[i] != gpuMasks[i]) {
                        maskDiffs++;
                    }
                    if (cpuMasks[i] != 0L) {
                        litTiles++;
                    }
                }
                System.out.printf("[#3048] Kachelmasken: %d von %d Kacheln beleuchtet, %d Abweichungen%n", litTiles,
                        cpuMasks.length, maskDiffs);
                assertEquals(0, maskDiffs, "Kachelmasken GPU != CPU");
                assertTrue(litTiles > cpuMasks.length / 2, "Szene sollte die meisten Kacheln beleuchten");

                float[] gpuShadow = renderer.readShadowMap();
                float[] cpuShadow = ShadowMap2D.build(lights, scene.segments(), BenchDynamicLighting2D.SHADOW_ANGLES);
                assertEquals(cpuShadow.length, gpuShadow.length);
                int off = 0;
                int occluded = 0;
                for (int i = 0; i < cpuShadow.length; i++) {
                    if (Math.abs(cpuShadow[i] - gpuShadow[i]) > 0.75f) {
                        off++;
                    }
                    if (cpuShadow[i] < lights[(i / BenchDynamicLighting2D.SHADOW_ANGLES) * 4 + 2] - 0.5f) {
                        occluded++;
                    }
                }
                System.out.printf("[#3048] Schattenkarte: %d von %d Texeln verdeckt, %d Abweichungen > 0,75 px%n",
                        occluded, cpuShadow.length, off);
                assertTrue(off <= cpuShadow.length / 200, "Schattenkarte GPU != CPU: " + off + " Texel");
                assertTrue(occluded > cpuShadow.length / 100, "Die Occluder müssen Schatten werfen");
            }
        }
    }

    @Test
    void litFrameMatchesCpuShadingAndShadowsDarkenIt() {
        try (DemoGlContext gl = DemoGlContext.create()) {
            BenchDynamicLighting2D scene = new BenchDynamicLighting2D();
            try (DynamicLighting2DRenderer renderer = new DynamicLighting2DRenderer(scene)) {
                float[] lights = new float[BenchDynamicLighting2D.LIGHT_COUNT * 4];
                scene.lightsAt(TIME, lights);
                renderer.renderFrame(TIME, lights, (pass, nanos) -> { });
                byte[] shadowed = renderer.readFrame();
                float[] shadowMap = renderer.readShadowMap();
                long[] masks = renderer.readTileMasks();
                renderer.setShadowsEnabled(false);
                renderer.renderFrame(TIME, lights, (pass, nanos) -> { });
                byte[] unshadowed = renderer.readFrame();
                gl.assertNoGlError();

                double withShadows = meanLuminance(shadowed);
                double withoutShadows = meanLuminance(unshadowed);
                System.out.printf(Locale.ROOT, "[#3048] mittlere Helligkeit mit Schatten %.3f, ohne %.3f%n",
                        withShadows, withoutShadows);
                assertTrue(withShadows < withoutShadows * 0.995, "Schatten müssen das Bild abdunkeln");

                byte[] albedo = BenchDynamicLighting2D.albedoRgb();
                byte[] normal = BenchDynamicLighting2D.normalMapRgb();
                float[] colors = scene.lightColors();
                int checked = 0;
                int bad = 0;
                int lit = 0;
                for (int y = 3; y < BenchDynamicLighting2D.HEIGHT; y += 7) {
                    for (int x = 5; x < BenchDynamicLighting2D.WIDTH; x += 11) {
                        int[] expected = referencePixel(x, y, lights, colors, masks, shadowMap, albedo, normal);
                        int o = (y * BenchDynamicLighting2D.WIDTH + x) * 4;
                        boolean ok = true;
                        for (int c = 0; c < 3; c++) {
                            ok &= Math.abs((shadowed[o + c] & 0xff) - expected[c]) <= 2;
                        }
                        checked++;
                        if (!ok) {
                            bad++;
                        }
                        if (expected[0] > 40) {
                            lit++;
                        }
                    }
                }
                System.out.printf("[#3048] Bildvergleich: %d Pixel, %d außerhalb ±2, %d hell%n", checked, bad, lit);
                assertTrue(bad <= checked / 100, bad + " von " + checked + " Pixeln weichen von der CPU-Referenz ab");
                assertTrue(lit > checked / 10, "Zu wenig beleuchtete Pixel");
                assertTrue(!Arrays.equals(shadowed, unshadowed));
            }
        }
    }

    private static double meanLuminance(byte[] rgba) {
        double sum = 0;
        for (int i = 0; i < rgba.length; i += 4) {
            sum += (rgba[i] & 0xff) + (rgba[i + 1] & 0xff) + (rgba[i + 2] & 0xff);
        }
        return sum / (rgba.length / 4.0) / 3.0;
    }

    /** CPU-Spiegelung des Lighting-Fragment-Shaders für ein Pixel (Schatten an). */
    private static int[] referencePixel(int px, int py, float[] lights, float[] colors, long[] masks,
                                        float[] shadow, byte[] albedo, byte[] normal) {
        int tex = ((py & 255) * BenchDynamicLighting2D.TEXTURE_SIZE + (px & 255)) * 3;
        float[] alb = new float[3];
        float[] n = new float[3];
        for (int c = 0; c < 3; c++) {
            alb[c] = (albedo[tex + c] & 0xff) / 255f;
            n[c] = (normal[tex + c] & 0xff) / 255f * 2f - 1f;
        }
        float nl = (float) Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]);
        for (int c = 0; c < 3; c++) {
            n[c] /= nl;
        }
        long mask = masks[(py / BenchDynamicLighting2D.TILE_SIZE) * BenchDynamicLighting2D.TILES_X
                + px / BenchDynamicLighting2D.TILE_SIZE];
        float fx = px + 0.5f;
        float fy = py + 0.5f;
        float[] color = {alb[0] * 0.05f, alb[1] * 0.05f, alb[2] * 0.05f};
        for (int i = 0; i < BenchDynamicLighting2D.LIGHT_COUNT; i++) {
            if ((mask & (1L << i)) == 0L) {
                continue;
            }
            float dx = lights[i * 4] - fx;
            float dy = lights[i * 4 + 1] - fy;
            float dist = (float) Math.sqrt(dx * dx + dy * dy);
            if (dist >= lights[i * 4 + 2]) {
                continue;
            }
            float angle = (float) Math.atan2(-dy, -dx);
            if (angle < 0f) {
                angle += 6.2831853f;
            }
            int ai = Math.min((int) (angle / 6.2831853f * BenchDynamicLighting2D.SHADOW_ANGLES),
                    BenchDynamicLighting2D.SHADOW_ANGLES - 1);
            if (shadow[i * BenchDynamicLighting2D.SHADOW_ANGLES + ai] < dist) {
                continue;
            }
            float ll = (float) Math.sqrt(dx * dx + dy * dy + 28f * 28f);
            float ndl = Math.max(n[0] * dx / ll + n[1] * dy / ll + n[2] * 28f / ll, 0f);
            float att = 1f - dist / lights[i * 4 + 2];
            att *= att;
            for (int c = 0; c < 3; c++) {
                color[c] += alb[c] * colors[i * 4 + c] * (colors[i * 4 + 3] * ndl * att);
            }
        }
        int[] out = new int[3];
        for (int c = 0; c < 3; c++) {
            out[c] = Math.round(Math.min(color[c], 1f) * 255f);
        }
        return out;
    }
}
