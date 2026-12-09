package de.swfdtf.graphics;

import de.swfdtf.graphics.PcssShadow.Settings;
import de.swfdtf.graphics.PcssShadow.ShadowMap;
import org.junit.jupiter.api.Test;

import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1630}: Die Schattenschärfe nimmt messbar proportional zur Kontakt-Distanz zwischen Objekt und
 * Empfängerebene ab — die Penumbra-Breite wächst linear mit dem Abstand, der Kontaktschatten bleibt scharf, und das
 * Ergebnis stimmt mit einer unabhängigen Flächenlicht-Referenz überein.
 */
class PcssShadowTest {

    static final int SIZE = 512;
    static final float RECEIVER = 1.0f;
    static final float EDGE_U = 0.5f;
    static final Settings ORTHO = new Settings(0.1f, 0.12f, 32, 128, 0.0005f, false);

    /** Halbebenen-Okkluder bei {@code u < 0,5} in Tiefe {@code blockerDepth}; sonst leer (2,0). */
    static ShadowMap halfPlane(float blockerDepth) {
        float[] d = new float[SIZE * SIZE];
        for (int y = 0; y < SIZE; y++) {
            for (int x = 0; x < SIZE; x++) {
                d[y * SIZE + x] = (x + 0.5f) / SIZE < EDGE_U ? blockerDepth : 2.0f;
            }
        }
        return new ShadowMap(SIZE, d);
    }

    /** Schattenprofil entlang {@code u} auf der Empfängerebene bei {@code v = 0,5}. */
    static float[] profile(ShadowMap map, Settings settings, int samples) {
        float[] p = new float[samples];
        for (int i = 0; i < samples; i++) {
            float u = 0.2f + 0.6f * (i + 0.5f) / samples;
            p[i] = PcssShadow.shadow(map, settings, u, 0.5f, RECEIVER);
        }
        return p;
    }

    /** Breite des Übergangs 10 % → 90 % beleuchtet in UV (lineare Interpolation zwischen den Stützstellen). */
    static double width1090(float[] profile) {
        double du = 0.6 / profile.length;
        double u10 = crossing(profile, 0.1f, du);
        double u90 = crossing(profile, 0.9f, du);
        return u90 - u10;
    }

    private static double crossing(float[] p, float level, double du) {
        // Erste Stelle, ab der das Profil dauerhaft über dem Pegel bleibt (robust gegen Poisson-Rauschen).
        int last = p.length - 1;
        while (last > 0 && p[last - 1] >= level) {
            last--;
        }
        double a = p[Math.max(0, last - 1)];
        double b = p[last];
        double frac = b == a ? 0.0 : (level - a) / (b - a);
        return 0.2 + du * (Math.max(0, last - 1) + 0.5 + frac);
    }

    @Test
    void penumbraWidthGrowsProportionallyWithContactDistanceAndSharpnessFalls() {
        float[] distances = {0.05f, 0.1f, 0.2f, 0.4f, 0.8f};
        double[] widths = new double[distances.length];
        double[] ratios = new double[distances.length];
        for (int i = 0; i < distances.length; i++) {
            ShadowMap map = halfPlane(RECEIVER - distances[i]);
            widths[i] = width1090(profile(map, ORTHO, 2400));
            ratios[i] = widths[i] / distances[i];
        }
        double mean = Arrays.stream(ratios).average().orElseThrow();
        double maxDev = Arrays.stream(ratios).map(r -> Math.abs(r / mean - 1.0)).max().orElseThrow();
        // Lineare Regression durch den Ursprung und Bestimmtheitsmaß
        double sxy = 0;
        double sxx = 0;
        for (int i = 0; i < distances.length; i++) {
            sxy += distances[i] * widths[i];
            sxx += distances[i] * distances[i];
        }
        double slope = sxy / sxx;
        double ssRes = 0;
        double ssTot = 0;
        double meanW = Arrays.stream(widths).average().orElseThrow();
        for (int i = 0; i < distances.length; i++) {
            ssRes += Math.pow(widths[i] - slope * distances[i], 2);
            ssTot += Math.pow(widths[i] - meanW, 2);
        }
        double r2 = 1.0 - ssRes / ssTot;
        System.out.printf("[#1630 CPU] Penumbra-Breite (10-90 %%) je Kontakt-Distanz: %s; Breite/Distanz = %s; "
                        + "max. Abweichung vom Mittel %.1f %%, R^2 = %.5f%n", Arrays.toString(distances),
                Arrays.toString(ratios), maxDev * 100.0, r2);
        for (int i = 1; i < widths.length; i++) {
            assertTrue(widths[i] > widths[i - 1], "Penumbra wächst mit der Distanz");
            assertTrue(1.0 / widths[i] < 1.0 / widths[i - 1], "Schärfe nimmt mit der Distanz ab");
        }
        assertTrue(maxDev < 0.08, "Breite/Distanz konstant (max. Abweichung " + maxDev + ")");
        assertTrue(r2 > 0.995, "linear proportional, R^2 = " + r2);
    }

    @Test
    void matchesAnIndependentAreaLightReference() {
        float h = 0.4f;
        ShadowMap map = halfPlane(RECEIVER - h);
        float r = ORTHO.lightSizeUv() * h;
        float[] p = profile(map, ORTHO, 800);
        double sumAbs = 0;
        double maxAbs = 0;
        for (int i = 0; i < p.length; i++) {
            float u = 0.2f + 0.6f * (i + 0.5f) / p.length;
            // Anteil des Lichtkreises (Radius r), der die Kante nicht verdeckt: Kreissegment
            double t = Math.max(-1.0, Math.min(1.0, (u - EDGE_U) / r));
            double lit = 0.5 + (t * Math.sqrt(1 - t * t) + Math.asin(t)) / Math.PI;
            double diff = Math.abs(p[i] - lit);
            sumAbs += diff;
            maxAbs = Math.max(maxAbs, diff);
        }
        System.out.printf("[#1630 CPU] gegen Flächenlicht-Referenz: mittlere Abweichung %.4f, max. %.4f%n",
                sumAbs / p.length, maxAbs);
        assertTrue(sumAbs / p.length < 0.02, "mittlere Abweichung " + sumAbs / p.length);
        assertTrue(maxAbs < 0.08, "max. Abweichung " + maxAbs);
    }

    @Test
    void contactShadowStaysHardAndUnoccludedPointsAreLit() {
        ShadowMap contact = halfPlane(RECEIVER - 0.001f);
        double width = width1090(profile(contact, ORTHO, 2400));
        assertTrue(width <= 3.0 / SIZE, "Kontaktschatten scharf: Breite " + width * SIZE + " Texel");
        assertEquals(1.0f, PcssShadow.shadow(contact, ORTHO, 0.9f, 0.5f, RECEIVER), 0.0f, "weit entfernt: beleuchtet");
        assertEquals(0.0f, PcssShadow.shadow(contact, ORTHO, 0.1f, 0.5f, RECEIVER), 0.0f, "tief im Kern: Schatten");
        // Empfänger vor dem Okkluder (kleinere Tiefe) wird nicht verschattet
        assertEquals(1.0f, PcssShadow.shadow(halfPlane(0.9f), ORTHO, 0.1f, 0.5f, 0.5f), 0.0f);
    }

    @Test
    void perspectiveLightScalesThePenumbraWithTheDistanceRatio() {
        Settings perspective = new Settings(0.1f, 0.15f, 32, 128, 0.0005f, true);
        double[] ratios = new double[3];
        float[] blockerDepths = {0.8f, 0.6f, 0.4f};
        for (int i = 0; i < 3; i++) {
            double width = width1090(profile(halfPlane(blockerDepths[i]), perspective, 2400));
            double expected = (RECEIVER - blockerDepths[i]) / blockerDepths[i];
            ratios[i] = width / expected;
        }
        double mean = Arrays.stream(ratios).average().orElseThrow();
        for (double r : ratios) {
            assertEquals(1.0, r / mean, 0.08, "Breite ∝ (dR − dB) / dB");
        }
    }

    @Test
    void poissonDiskIsDeterministicAndInsideTheUnitDisk() {
        float[] a = PcssShadow.poissonDisk();
        float[] b = PcssShadow.poissonDisk();
        assertEquals(PcssShadow.MAX_SAMPLES * 2, a.length);
        assertTrue(Arrays.equals(a, b));
        for (int i = 0; i < a.length; i += 2) {
            assertTrue(a[i] * a[i] + a[i + 1] * a[i + 1] <= 1.0001f);
        }
        assertTrue(PcssShadow.glsl(ORTHO).contains("pcssShadow"));
    }

    @Test
    void invalidSettingsAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Settings(-1f, 0.1f, 8, 8, 0f, false));
        assertThrows(IllegalArgumentException.class, () -> new Settings(0.1f, 0f, 8, 8, 0f, false));
        assertThrows(IllegalArgumentException.class, () -> new Settings(0.1f, 0.1f, 0, 8, 0f, false));
        assertThrows(IllegalArgumentException.class, () -> new Settings(0.1f, 0.1f, 8, 129, 0f, false));
        assertThrows(IllegalArgumentException.class, () -> new ShadowMap(4, new float[3]));
    }
}
