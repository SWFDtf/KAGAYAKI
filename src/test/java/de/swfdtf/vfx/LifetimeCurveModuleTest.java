package de.swfdtf.vfx;

import org.junit.jupiter.api.Test;

import java.util.List;

import static de.swfdtf.vfx.VfxTestAssets.asset;
import static de.swfdtf.vfx.VfxTestAssets.burst;
import static de.swfdtf.vfx.VfxTestAssets.life;
import static de.swfdtf.vfx.VfxTestAssets.velocity;
import static de.swfdtf.vfx.VfxTestAssets.world;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #4845}: Farbgradient je Partikel exakt gemäß Lebenszeit, über 100 Samplepunkte. */
class LifetimeCurveModuleTest {

    private static final float[][] STOPS = {
        {0f, 1f, 0f, 0f, 1f}, {0.25f, 1f, 1f, 0f, 0.8f}, {0.6f, 0f, 1f, 1f, 0.5f}, {1f, 0f, 0f, 1f, 0f}};

    private static ColorGradient gradient() {
        return new ColorGradient(java.util.Arrays.stream(STOPS)
                .map(s -> new ColorGradient.Stop(s[0], s[1], s[2], s[3], s[4])).toList());
    }

    /** Unabhängige Referenzauswertung in doppelter Genauigkeit. */
    private static double reference(double t, int channel) {
        int i = 1;
        while (t > STOPS[i][0]) {
            i++;
        }
        double f = (t - STOPS[i - 1][0]) / (STOPS[i][0] - STOPS[i - 1][0]);
        return STOPS[i - 1][channel + 1] + (STOPS[i][channel + 1] - STOPS[i - 1][channel + 1]) * f;
    }

    private static LifetimeCurveModule curves(LifetimeCurveModule.ColorRange color) {
        return new LifetimeCurveModule(color,
                LifetimeCurveModule.Range.of(BezierCurve.of(1f, 2f, 2f, 0f)),
                new LifetimeCurveModule.Range(BezierCurve.constant(1f), BezierCurve.constant(3f)),
                LifetimeCurveModule.Range.of(BezierCurve.constant(0.5f)));
    }

    @Test
    void gradientFollowsLifetimeAtOverHundredSamplePointsOfOneParticle() {
        VfxWorld world = world(1L);
        int handle = world.spawn(asset("one", false, burst(1), life(1f, 1f)), 0f, 0f, 0f);
        world.setLifetimeCurves(handle, curves(LifetimeCurveModule.ColorRange.of(gradient())));
        float[] data = new float[8];
        for (int k = 1; k <= 127; k++) {
            world.update(1f / 128f);
            assertEquals(1, world.writeRenderData(handle, data));
            double age = k / 128.0;
            for (int c = 0; c < 4; c++) {
                assertEquals(reference(age, c), data[4 + c], 1e-6, "Sample " + k + " Kanal " + c);
            }
        }
    }

    @Test
    void everyParticleUsesItsOwnLifetime() {
        VfxWorld world = world(2L);
        int handle = world.spawn(asset("many", false, burst(100), life(0.5f, 3f)), 0f, 0f, 0f);
        world.setLifetimeCurves(handle, curves(LifetimeCurveModule.ColorRange.of(gradient())));
        for (int f = 0; f < 20; f++) {
            world.update(1f / 64f);
        }
        float[] data = new float[800];
        float[] ages = new float[100];
        assertEquals(100, world.writeRenderData(handle, data));
        world.writeAges(handle, ages);
        assertTrue(java.util.stream.IntStream.range(0, 100).mapToObj(i -> ages[i]).distinct().count() > 90);
        for (int i = 0; i < 100; i++) {
            for (int c = 0; c < 4; c++) {
                assertEquals(reference(ages[i], c), data[i * 8 + 4 + c], 1e-6, "Partikel " + i);
            }
        }
    }

    @Test
    void sizeRotationSpeedAndRandomRangeAreApplied() {
        VfxWorld world = world(3L);
        int handle = world.spawn(asset("range", false, burst(200), life(1f, 1f), velocity(1f, 0f, 0f, 0f, 4f),
                VfxModule.of(VfxModuleType.INIT_SIZE, java.util.Map.of("min", new VfxParam.FloatValue(2f),
                        "max", new VfxParam.FloatValue(2f)))), 0f, 0f, 0f);
        ColorGradient black = new ColorGradient(List.of(new ColorGradient.Stop(0f, 0f, 0f, 0f, 1f)));
        ColorGradient white = new ColorGradient(List.of(new ColorGradient.Stop(0f, 1f, 1f, 1f, 1f)));
        world.setLifetimeCurves(handle, curves(new LifetimeCurveModule.ColorRange(black, white)));
        world.update(0.25f);
        float[] data = new float[1600];
        float[] rotation = new float[200];
        world.writeRenderData(handle, data);
        world.writeRotations(handle, rotation);
        float min = 1f;
        float max = 0f;
        for (int i = 0; i < 200; i++) {
            // Geschwindigkeit 4 · Faktor 0,5 · 0,25 s
            assertEquals(0.5f, data[i * 8], 1e-6f);
            // Bezier(1,2,2,0) bei t = 0,25: 0,421875 + 2·0,421875 + 2·0,140625 = 1,546875; mal Startgröße 2
            assertEquals(3.09375f, data[i * 8 + 3], 1e-5f);
            float blend = data[i * 8 + 4];
            assertEquals(1f + 2f * blend, rotation[i], 1e-5f, "ein Mischwert je Partikel");
            min = Math.min(min, blend);
            max = Math.max(max, blend);
        }
        assertTrue(min < 0.1f && max > 0.9f, "Streuung " + min + ".." + max);
    }
}
