package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link LitSpriteMaterial} ({@code #1433}): Energieerhaltung und Monotonie der Specular-Keule über
 * {@code roughness} 0,05 bis 1,0 ohne NaN-Pixel.
 */
class LitSpriteMaterialTest {

    private static final double[] N = {0, 0, 1};
    private static final int ROUGHNESS_STEPS = 96;

    private static double roughnessAt(int i) {
        return 0.05 + 0.95 * i / ROUGHNESS_STEPS;
    }

    @Test
    void specularPeakDecreasesMonotonicallyWithRoughness() {
        double prev = Double.POSITIVE_INFINITY;
        for (int i = 0; i <= ROUGHNESS_STEPS; i++) {
            double peak = LitSpriteMaterial.specularBrdf(N, N, N, roughnessAt(i), 0.04);
            assertTrue(Double.isFinite(peak) && peak > 0, "Spitze endlich und positiv bei r=" + roughnessAt(i));
            assertTrue(peak < prev, "Spitze fällt streng monoton: r=" + roughnessAt(i) + " " + peak + " >= " + prev);
            prev = peak;
        }
    }

    /** Halbwertswinkel der Keule {@code f·cosθ} (Betrachter senkrecht, Licht unter θ), in Grad. */
    private static double halfWidthDegrees(double roughness) {
        double peak = LitSpriteMaterial.specularBrdf(N, N, N, roughness, 0.04);
        double lo = 0;
        double hi = 89.9;
        for (int k = 0; k < 80; k++) {
            double mid = 0.5 * (lo + hi);
            double t = Math.toRadians(mid);
            double[] l = {Math.sin(t), 0, Math.cos(t)};
            double f = LitSpriteMaterial.specularBrdf(N, l, N, roughness, 0.04) * Math.cos(t);
            if (f > 0.5 * peak) {
                lo = mid;
            } else {
                hi = mid;
            }
        }
        return 0.5 * (lo + hi);
    }

    @Test
    void specularLobeBroadensMonotonicallyWithRoughness() {
        double prev = 0;
        for (int i = 0; i <= ROUGHNESS_STEPS; i++) {
            double w = halfWidthDegrees(roughnessAt(i));
            assertTrue(w > prev, "Halbwertsbreite wächst streng monoton: r=" + roughnessAt(i) + " " + w);
            prev = w;
        }
        System.out.printf("[#1433] Halbwertsbreite der Keule: r=0,05 -> %.3f Grad, r=1,0 -> %.1f Grad%n",
                halfWidthDegrees(0.05), halfWidthDegrees(1.0));
    }

    /**
     * Richtungs-Albedo des Specular-Terms (Importance-Sampling der GGX-Halbvektoren, stratifiziert):
     * {@code E = mean( V·F·n·l·4·v·h / n·h )}.
     */
    private static double specularAlbedo(double roughness, double nDotV, double f0, boolean fresnel) {
        double alpha2 = Math.pow(Math.max(roughness, LitSpriteMaterial.MIN_ROUGHNESS), 4);
        double sv = Math.sqrt(1 - nDotV * nDotV);
        double[] v = {sv, 0, nDotV};
        int nu = 4000;
        int nphi = 64;
        double sum = 0;
        for (int iu = 0; iu < nu; iu++) {
            double u = (iu + 0.5) / nu;
            double tan2 = alpha2 * u / (1 - u);
            double cosH = 1 / Math.sqrt(1 + tan2);
            double sinH = Math.sqrt(1 - cosH * cosH);
            for (int ip = 0; ip < nphi; ip++) {
                double phi = 2 * Math.PI * (ip + 0.5) / nphi;
                double[] h = {sinH * Math.cos(phi), sinH * Math.sin(phi), cosH};
                double vh = v[0] * h[0] + v[1] * h[1] + v[2] * h[2];
                if (vh <= 0) {
                    continue;
                }
                double[] l = {2 * vh * h[0] - v[0], 2 * vh * h[1] - v[1], 2 * vh * h[2] - v[2]};
                double nl = l[2];
                if (nl <= 0) {
                    continue;
                }
                double f = fresnel ? LitSpriteMaterial.fresnelSchlick(vh, f0) : f0;
                sum += LitSpriteMaterial.smithVisibility(nl, nDotV, roughness) * f * nl * 4 * vh / cosH;
            }
        }
        return sum / (nu * nphi);
    }

    @Test
    void specularLobeConservesEnergyForAllRoughnessAndViewAngles() {
        double worst = 0;
        for (int i = 0; i <= 19; i++) {
            double r = 0.05 + 0.95 * i / 19;
            for (double nv : new double[]{1.0, 0.8, 0.5, 0.2, 0.05}) {
                double e = specularAlbedo(r, nv, 1.0, false);
                worst = Math.max(worst, e);
                assertTrue(e <= 1.001, "Specular-Albedo <= 1 bei r=" + r + ", n·v=" + nv + ": " + e);
                assertTrue(e > 0.2, "Specular-Albedo plausibel bei r=" + r + ", n·v=" + nv + ": " + e);
            }
        }
        System.out.printf("[#1433] größte Specular-Richtungsalbedo (F=1) über Raster: %.4f%n", worst);
    }

    @Test
    void diffusePlusSpecularNeverCreateEnergy() {
        for (double r : new double[]{0.05, 0.3, 0.7, 1.0}) {
            for (double nv : new double[]{1.0, 0.5, 0.1}) {
                double spec = specularAlbedo(r, nv, 0.04, true);
                // Lambert-Anteil mit blickwinkelabhängigem Gewicht (1 − F(n·v)): ∫ cosθ/π dω = 1
                double diff = 1.0 - LitSpriteMaterial.fresnelSchlick(nv, 0.04);
                assertTrue(spec + diff <= 1.0 + 2e-3, "Diffus+Specular <= 1: r=" + r + " n·v=" + nv + " "
                        + (spec + diff));
            }
        }
    }

    @Test
    void renderedSpriteHasNoNaNOrNegativePixelsAndEmissionIsHdr() {
        int size = 160;
        int bad = 0;
        double maxValue = 0;
        for (int y = 0; y < size; y++) {
            for (int x = 0; x < size; x++) {
                double u = (x + 0.5) / size * 2 - 1;
                double vv = (y + 0.5) / size * 2 - 1;
                double rr = u * u + vv * vv;
                double nz = rr < 1 ? Math.sqrt(1 - rr) : 0.0;
                double len = Math.sqrt(rr + nz * nz);
                double[] n = len > 0 ? new double[]{u / len, vv / len, nz / len} : new double[]{0, 0, 1};
                double rough = 1.0 * x / (size - 1);                       // 0 .. 1 (0 wird geklemmt)
                double ang = Math.PI * 2 * y / size;
                double[] l = {Math.cos(ang) * 0.95, Math.sin(ang) * 0.95, Math.sqrt(1 - 0.9025)};
                LitSpriteMaterial m = new LitSpriteMaterial(new float[]{0.8f, 0.5f, 0.2f}, (float) rough,
                        (x / 20) % 2 == 0 ? 0f : 1f, new float[]{0f, 0f, 0f});
                float[] c = m.shade(n, l, N, new float[]{3f, 3f, 3f});
                for (float f : c) {
                    if (Float.isNaN(f) || Float.isInfinite(f) || f < 0) {
                        bad++;
                    }
                    maxValue = Math.max(maxValue, f);
                }
            }
        }
        assertEquals(0, bad, "NaN-/Inf-/negative Pixel");
        assertTrue(maxValue > 1.0, "Specular-Spitzen liefern HDR-Werte > 1: " + maxValue);

        LitSpriteMaterial glow = new LitSpriteMaterial(new float[]{0.2f, 0.2f, 0.2f}, 0.5f, 0f,
                new float[]{8f, 4f, 2f});
        float[] dark = glow.shade(N, new double[]{0, 0, -1}, N, new float[]{5f, 5f, 5f});
        assertEquals(8f, dark[0], 1e-6, "Emission ist HDR und unbeleuchtet");
        assertEquals(4f, dark[1], 1e-6);
        assertEquals(2f, dark[2], 1e-6);
        assertEquals(LitSpriteMaterial.MIN_ROUGHNESS, new LitSpriteMaterial(new float[]{1, 1, 1}, 0f, 0f,
                new float[3]).roughness(), 0.0);
    }

    @Test
    void fresnelAndMetallicTintFollowSchlick() {
        assertEquals(1.0, LitSpriteMaterial.fresnelSchlick(0.0, 0.04), 1e-12);
        assertEquals(0.04, LitSpriteMaterial.fresnelSchlick(1.0, 0.04), 1e-12);
        assertEquals(0.04 + 0.96 * Math.pow(0.5, 5), LitSpriteMaterial.fresnelSchlick(0.5, 0.04), 1e-12);
        double[] l = {Math.sin(0.3), 0, Math.cos(0.3)};
        double[] v = {-Math.sin(0.3), 0, Math.cos(0.3)};
        float[] gold = new LitSpriteMaterial(new float[]{1f, 0.78f, 0.34f}, 0.2f, 1f, new float[3])
                .shade(N, l, v, new float[]{1f, 1f, 1f});
        assertTrue(gold[0] > gold[1] && gold[1] > gold[2], "Metall färbt die Spiegelung mit der Albedo");
    }
}
