package de.swfdtf.graphics;

import de.swfdtf.graphics.SplitSumIbl.PrefilteredCube;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1636}: White-Furnace-Test bei {@code metallic = 1.0} und {@code roughness = 0.0..1.0} hält die
 * Energierückgabe der Split-Sum-IBL (vorgefilterte Cubemap + DFG-Tabelle) innerhalb von ±2 % von {@code 1.0}.
 */
class SplitSumIblTest {

    private static final int LUT_SIZE = 32;
    private static final int LUT_SAMPLES = 512;

    private static final SplitSumIbl.EnvSampler WHITE = (x, y, z) -> new double[]{1.0, 1.0, 1.0};

    @Test
    void whiteFurnaceReturnsOneWithinTwoPercentForMetallicOneAcrossAllRoughnessAndViewAngles() {
        float[] lut = SplitSumIbl.buildDfgLut(LUT_SIZE, LUT_SAMPLES);
        PrefilteredCube cube = SplitSumIbl.prefilter(WHITE, 16, 6, 64);
        double worst = 0.0;
        double worstSingle = 1.0;
        int checked = 0;
        for (int r = 0; r <= 20; r++) {
            double roughness = r / 20.0;
            for (int v = 1; v <= 20; v++) {
                double nDotV = v / 20.0;
                double[] ab = SplitSumIbl.lookup(lut, LUT_SIZE, nDotV, roughness);
                double sinV = Math.sqrt(1 - nDotV * nDotV);
                // Reflexionsrichtung für N = +y: spiegelt V = (sinV, nDotV, 0) -> R = (-sinV, nDotV, 0)
                int mip = (int) Math.round(roughness * (cube.mipCount() - 1));
                double[] env = cube.sample(-sinV, nDotV, 0.0, mip);
                double furnace = env[1] * SplitSumIbl.specular(ab[0], ab[1], 1.0, true);
                worst = Math.max(worst, Math.abs(furnace - 1.0));
                worstSingle = Math.min(worstSingle, env[1] * SplitSumIbl.specular(ab[0], ab[1], 1.0, false));
                checked++;
            }
        }
        System.out.printf("[#1636] White-Furnace: %d Punkte, maximale Abweichung %.5f; reines Single-Scattering "
                + "faellt bis auf %.3f%n", checked, worst, worstSingle);
        assertEquals(420, checked, "Raster 21 Rauheiten x 20 Blickwinkel");
        assertTrue(worst <= 0.02, "Energierückgabe muss in ±2 % liegen: " + worst);
        assertTrue(worstSingle < 0.98, "Kontrolle: ohne Mehrfachstreuung wäre der Test verletzt: " + worstSingle);
    }

    @Test
    void dfgLutAgreesWithAnIndependentHighSampleIntegrationAndIsHalfFloatExact() {
        float[] lut = SplitSumIbl.buildDfgLut(LUT_SIZE, LUT_SAMPLES);
        assertEquals(LUT_SIZE * LUT_SIZE * 2, lut.length);
        double worst = 0.0;
        for (int y = 0; y < LUT_SIZE; y += 5) {
            for (int x = 0; x < LUT_SIZE; x += 5) {
                double[] ref = SplitSumIbl.integrateBrdf((x + 0.5) / LUT_SIZE, (y + 0.5) / LUT_SIZE, 16384);
                int i = (y * LUT_SIZE + x) * 2;
                worst = Math.max(worst, Math.max(Math.abs(lut[i] - ref[0]), Math.abs(lut[i + 1] - ref[1])));
            }
        }
        assertTrue(worst < 0.01, "LUT = hochaufgelöste Referenz: " + worst);
        for (float value : lut) {
            assertEquals(value, Float.float16ToFloat(Float.floatToFloat16(value)), 0.0f, "RG16F-darstellbar");
            assertTrue(value >= 0.0f && value <= 1.0001f, "A und B liegen in [0,1]: " + value);
        }
        short[] half = SplitSumIbl.toHalfFloat(lut);
        assertEquals(Float.floatToFloat16(lut[7]), half[7]);
    }

    @Test
    void singleScatteringEnergyIsAtMostOneAndShrinksWithRoughness() {
        double smooth = SplitSumIbl.integrateBrdf(0.8, 0.0, 256)[0] + SplitSumIbl.integrateBrdf(0.8, 0.0, 256)[1];
        double rough = SplitSumIbl.integrateBrdf(0.8, 1.0, 4096)[0] + SplitSumIbl.integrateBrdf(0.8, 1.0, 4096)[1];
        assertEquals(1.0, smooth, 1e-6, "Spiegel: keine Verluste");
        assertTrue(rough < 0.95 && rough > 0.3, "Single-Scattering verliert bei Rauheit 1 Energie: " + rough);
    }

    @Test
    void prefilteredMipZeroIsTheEnvironmentAndBlurIncreasesWithRoughness() {
        SplitSumIbl.EnvSampler sun = (x, y, z) -> {
            double d = x * 0.0 + y * 0.8 + z * 0.6;
            double v = Math.pow(Math.max(d, 0.0), 64.0) * 20.0 + 0.1;
            return new double[]{v, v, v};
        };
        PrefilteredCube cube = SplitSumIbl.prefilter(sun, 16, 5, 128);
        double[] spread = new double[5];
        for (int mip = 0; mip < 5; mip++) {
            int size = cube.sizeOf(mip);
            double max = 0.0;
            double min = Double.MAX_VALUE;
            for (int face = 0; face < SplitSumIbl.FACES; face++) {
                float[] texels = cube.data()[mip][face];
                for (int i = 0; i < size * size; i++) {
                    max = Math.max(max, texels[i * 3]);
                    min = Math.min(min, texels[i * 3]);
                }
            }
            spread[mip] = max - min;
        }
        for (int mip = 1; mip < 5; mip++) {
            assertTrue(spread[mip] < spread[mip - 1], "Kontrast sinkt mit der Rauheit: mip " + mip);
        }
        double[] d = SplitSumIbl.cubeDirection(2, 2.0 * 9.5 / 16 - 1.0, 2.0 * 3.5 / 16 - 1.0);
        assertEquals(sun.radiance(d[0], d[1], d[2])[0], cube.data()[0][2][(3 * 16 + 9) * 3], 1e-5,
                "Mip 0 enthält die ungefilterte Umgebung");
    }

    @Test
    void cubeSamplingRoundTripsTheTexelDirection() {
        SplitSumIbl.EnvSampler dirEncoded = (x, y, z) -> new double[]{x, y, z};
        PrefilteredCube cube = SplitSumIbl.prefilter(dirEncoded, 8, 2, 4);
        for (int face = 0; face < SplitSumIbl.FACES; face++) {
            for (int y = 0; y < 8; y++) {
                for (int x = 0; x < 8; x++) {
                    double[] d = SplitSumIbl.cubeDirection(face, 2.0 * (x + 0.5) / 8 - 1, 2.0 * (y + 0.5) / 8 - 1);
                    double[] s = cube.sample(d[0], d[1], d[2], 0);
                    assertEquals(d[0], s[0], 1e-6);
                    assertEquals(d[1], s[1], 1e-6);
                    assertEquals(d[2], s[2], 1e-6);
                }
            }
        }
    }
}
