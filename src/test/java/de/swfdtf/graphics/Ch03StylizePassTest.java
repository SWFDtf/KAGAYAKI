package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Ziele {@code #1538}, {@code #1539}, {@code #1540}, {@code #1541} und {@code #1553}. */
class Ch03StylizePassTest {

    @Test
    void zeroIntensityRemovesTheGlitchPassFromTheFrameGraph() {
        PostFxComposer.CountingAllocator textures = new PostFxComposer.CountingAllocator();
        java.util.Set<GpuTextureFormat> formats = java.util.EnumSet.of(GpuTextureFormat.RGBA8,
                GpuTextureFormat.RGBA16F);
        try (PostFxComposer composer = new PostFxComposer(64, 64, textures, formats)) {
            composer.addPass(PostFxComposer.PassSpec.chain("tone"));
            int baseline = textures.liveCount();
            VhsGlitchPass glitch = new VhsGlitchPass(composer, "vhs");
            int[] runs = {0};
            composer.bind("vhs", ctx -> runs[0]++);
            composer.execute();
            assertEquals(List.of("tone"), composer.passOrder());
            assertEquals(baseline, textures.liveCount(), "kein zusätzlicher Puffer");
            assertEquals(0, runs[0]);

            glitch.setIntensity(0.5f);
            composer.addPass(PostFxComposer.PassSpec.of("grade", "vhs"));
            int recompiles = composer.recompileCount();
            glitch.setIntensity(0.8f);
            assertEquals(recompiles, composer.recompileCount());
            composer.execute();
            assertEquals(1, runs[0]);
            assertEquals(List.of("tone", "vhs", "grade"), composer.passOrder());

            glitch.setIntensity(0.0f);
            composer.execute();
            assertEquals(1, runs[0]);
            assertEquals(List.of("tone", "grade"), composer.passOrder());
        }
        assertEquals(0, textures.liveCount());
    }

    @Test
    void glitchPresetIsTimeControlledAndNeutralAtZero() {
        float[] src = noise(64 * 32 * 3, 0.2f, 0.6f, 7);
        float[] a = VhsGlitchPass.apply(src, 64, 32, 1.0f, VhsGlitchPass.frameAt(1.0));
        float[] b = VhsGlitchPass.apply(src, 64, 32, 1.0f, VhsGlitchPass.frameAt(2.0));
        assertFalse(java.util.Arrays.equals(a, b));
        assertArrayEquals(src, VhsGlitchPass.apply(src, 64, 32, 0.0f, 24), 1e-6f);
    }

    @Test
    void darkStrokesGetAPigmentRimAndMaskedTextStaysUntouched() {
        int w = 48;
        int h = 32;
        float[] src = new float[w * h * 3];
        float[] mask = new float[w * h];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float v = x >= 14 && x < 30 ? 0.3f : 0.92f;
                if (y >= 24) {
                    mask[y * w + x] = 1.0f;
                    v = (x + y) % 2 == 0 ? 0.0f : 1.0f;
                }
                for (int c = 0; c < 3; c++) {
                    src[(y * w + x) * 3 + c] = v;
                }
            }
        }
        float[] out = WatercolorPostPass.apply(src, mask, w, h, 0.8f, 0.0f);
        float rimLeft = out[(10 * w + 14) * 3];
        float rimRight = out[(10 * w + 29) * 3];
        float inside = out[(10 * w + 22) * 3];
        assertEquals(0.3f, inside, 1e-5f);
        assertTrue(rimLeft < inside * 0.7f && rimRight < inside * 0.7f, "Saum " + rimLeft + "/" + rimRight);
        float[] paper = WatercolorPostPass.apply(src, mask, w, h, 0.8f, 0.2f);
        assertTrue(paper[(10 * w + 5) * 3] < out[(10 * w + 5) * 3]);
        for (int i = 24 * w * 3; i < src.length; i++) {
            assertEquals(src[i], paper[i], 0.0f, "Text unter der UI-Maske bitgleich");
        }
    }

    @Test
    void hatchingBlendsContinuouslyThroughSixDensities() {
        float[] previous = null;
        double previousMean = 0;
        double[] levelMeans = new double[7];
        for (int i = 0; i <= 600; i++) {
            float[] now = new float[48 * 48];
            double mean = 0;
            for (int p = 0; p < now.length; p++) {
                now[p] = HatchingShader2D.coverage(p % 48 + 0.5f, p / 48 + 0.5f, i / 600f, 1.0f);
                mean += now[p] / now.length;
                if (previous != null) {
                    assertTrue(now[p] >= previous[p] - 1e-5f, "Stufen sind verschachtelt");
                    assertTrue(now[p] - previous[p] <= 6.0f / 600f + 1e-5f, "kein Sprung");
                }
            }
            assertTrue(mean - previousMean < 0.005, "keine Bandkante");
            if (i % 100 == 0) {
                levelMeans[i / 100] = mean;
            }
            previous = now;
            previousMean = mean;
        }
        for (int i = 1; i <= 6; i++) {
            assertTrue(levelMeans[i] > levelMeans[i - 1] + 0.02, "Dichte " + i + " unterscheidbar");
        }
        // Skalenkorrekt: Strichbreite und -abstand wachsen mit dem Anzeigefaktor (Schar 1, Normale bei 45 Grad).
        for (int scale = 1; scale <= 3; scale++) {
            int covered = 0;
            for (int s = 0; s < 800 * scale; s++) {
                float d = s / 100f;
                float x = 100 - d * 0.70710677f;
                float y = 100 + d * 0.70710677f;
                if (HatchingShader2D.coverage(x, y, 1f / 6f, scale) > 0.5f) {
                    covered++;
                }
            }
            assertEquals(1.4 * scale, covered / 100.0, 0.05, "Strichbreite je Periode");
        }
    }

    @Test
    void scaleFxRoundsCurvesWithoutThickeningRightAngleCorners() {
        for (int[][] shape : new int[][][]{{{4, 4, 12, 12}}, {{3, 3, 13, 7}, {3, 3, 7, 13}}}) {
            float[] src = new float[16 * 16 * 3];
            boolean[] ideal = new boolean[128 * 128];
            for (int[] r : shape) {
                for (int y = r[1]; y < r[3]; y++) {
                    for (int x = r[0]; x < r[2]; x++) {
                        src[(y * 16 + x) * 3] = 1;
                        src[(y * 16 + x) * 3 + 1] = 1;
                        src[(y * 16 + x) * 3 + 2] = 1;
                    }
                }
                for (int y = r[1] * 8; y < r[3] * 8; y++) {
                    for (int x = r[0] * 8; x < r[2] * 8; x++) {
                        ideal[y * 128 + x] = true;
                    }
                }
            }
            float[] out = ScaleFxPass.apply(src, 16, 16, 128, 128);
            int outside = 0;
            int missing = 0;
            for (int i = 0; i < ideal.length; i++) {
                outside += !ideal[i] && out[3 * i] > 0.5f ? 1 : 0;
                missing += ideal[i] && out[3 * i] <= 0.5f ? 1 : 0;
            }
            assertEquals(0, outside, "keine Verdickung");
            assertTrue(missing <= 6, "Ecken bleiben scharf, fehlend: " + missing);
        }
        float[] circle = new float[24 * 24 * 3];
        for (int i = 0; i < 24 * 24; i++) {
            float v = Math.hypot(i % 24 + 0.5 - 12, i / 24 + 0.5 - 12) <= 9 ? 1 : 0;
            circle[3 * i] = v;
            circle[3 * i + 1] = v;
            circle[3 * i + 2] = v;
        }
        float[] out = ScaleFxPass.apply(circle, 24, 24, 192, 192);
        int scaled = 0;
        int nearest = 0;
        for (int y = 0; y < 192; y++) {
            for (int x = 0; x < 192; x++) {
                boolean ideal = Math.hypot((x + 0.5) / 8 - 12, (y + 0.5) / 8 - 12) <= 9;
                scaled += out[(y * 192 + x) * 3] > 0.5f != ideal ? 1 : 0;
                nearest += circle[(y / 8 * 24 + x / 8) * 3] > 0.5f != ideal ? 1 : 0;
            }
        }
        assertTrue(scaled < nearest * 0.85, "Kurve runder als Nearest: " + scaled + " vs " + nearest);
    }

    @Test
    void selectiveGlitchTouchesOnlyTheGhost() {
        int w = 40;
        int h = 24;
        SelectiveFxMask mask = new SelectiveFxMask(w, h);
        float[] alpha = new float[14 * 20];
        java.util.Arrays.fill(alpha, 1f);
        mask.stamp(mask.idFor("characters", "hero"), 0, 2, 14, 20, alpha);
        int ghost = mask.idFor("characters", "ghost");
        mask.stamp(ghost, 14, 2, 14, 20, alpha);
        mask.stamp(mask.idFor("characters", "friend"), 24, 2, 14, 20, alpha);
        mask.selectCharacter("ghost");
        assertArrayEquals(new int[]{ghost}, mask.selectedIds());

        float[] src = noise(w * h * 3, 0.7f, 0.8f, 1);
        boolean[] isGhost = new boolean[w * h];
        for (int y = 2; y < 22; y++) {
            for (int x = 14; x < 24; x++) {
                isGhost[y * w + x] = true;
                for (int c = 0; c < 3; c++) {
                    src[(y * w + x) * 3 + c] = 0.2f + 0.1f * ((x * 7 + y * 3 + c) % 11) / 11f;
                }
            }
        }
        for (SelectiveFxMask.Effect effect : SelectiveFxMask.Effect.values()) {
            float[] out = mask.apply(src, effect, 4);
            int changed = 0;
            for (int i = 0; i < src.length; i++) {
                if (!isGhost[i / 3]) {
                    assertEquals(src[i], out[i], 0.0f, "Nachbar unverändert bei " + effect);
                } else {
                    changed += src[i] != out[i] ? 1 : 0;
                    if (effect == SelectiveFxMask.Effect.GLITCH || effect == SelectiveFxMask.Effect.PIXELATE) {
                        assertTrue(out[i] <= 0.3f + 1e-6f, "keine Nachbarfarbe im Geist");
                    }
                }
            }
            assertTrue(changed > 0, effect + " wirkt");
        }
        SelectiveFxMask byLayer = new SelectiveFxMask(4, 4);
        byLayer.idFor("background", "sky");
        int hero = byLayer.idFor("characters", "hero");
        byLayer.selectLayer("characters");
        assertArrayEquals(new int[]{hero}, byLayer.selectedIds());
    }

    private static float[] noise(int n, float lo, float hi, long seed) {
        Random random = new Random(seed);
        float[] out = new float[n];
        for (int i = 0; i < n; i++) {
            out[i] = lo + (hi - lo) * random.nextFloat();
        }
        return out;
    }
}
