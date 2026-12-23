package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanz {@code #1700}: Das Blau-Rausch-Spektrum zeigt eine Hochpass-Energieverteilung ohne Gitterspitzen.
 *
 * <p>Gemessen wird das Strukturfaktor-Spektrum {@code |S(k)|² / N} auf einem periodischen {@code 64 × 64}-Gebiet.
 * Für unkorrelierte Zufallspunkte ist es im Mittel flach (Wert 1). Blau-Rausch unterdrückt niedrige Frequenzen und
 * erzeugt keine scharfen Spitzen im Hochfrequenzbereich.</p>
 */
class BlueNoiseSpectrumTest {

    private static final int SIZE = 64;
    private static final int LOW_MIN = 1;
    private static final int LOW_MAX = 3;
    private static final int HIGH_MIN = 20;
    private static final int HIGH_MAX = 32;

    @Test
    void blueNoiseSuppressesLowFrequenciesAndHasNoLatticePeaks() {
        float[] xy = BlueNoiseScatter2D.scatter(SIZE, SIZE, 3.0f, 1700L, 4000);
        int n = xy.length / 2;
        assertTrue(n > 300, "zu wenige Punkte: " + n);
        Spectrum blue = spectrum(xy, n);
        assertTrue(blue.lowMean() < 0.25 * blue.highMean(),
                "niedrige Frequenzen nicht unterdrückt: low=" + blue.lowMean() + " high=" + blue.highMean());
        // Gitterspitzen wären scharfe Ausreißer über dem Zufallsniveau derselben Punktzahl; deshalb wird der
        // Quotient max/mean gegen eine Zufallsbasis gleicher Größe verglichen, nicht gegen eine feste Schwelle.
        Spectrum white = spectrum(uniform(n, 1700L), n);
        double blueRatio = blue.highMax() / blue.highMean();
        double whiteRatio = white.highMax() / white.highMean();
        assertTrue(blueRatio < 1.5 * whiteRatio,
                "Gitterspitze im Hochfrequenzbereich: blau=" + blueRatio + " weiss=" + whiteRatio);
    }

    private static float[] uniform(int n, long seed) {
        Random rnd = new Random(seed);
        float[] xy = new float[2 * n];
        for (int i = 0; i < 2 * n; i++) {
            xy[i] = (float) (rnd.nextDouble() * SIZE);
        }
        return xy;
    }

    @Test
    void uniformRandomBaselineHasFlatSpectrum() {
        Random rnd = new Random(1700L);
        int n = 500;
        float[] xy = new float[2 * n];
        for (int i = 0; i < 2 * n; i++) {
            xy[i] = (float) (rnd.nextDouble() * SIZE);
        }
        Spectrum white = spectrum(xy, n);
        assertTrue(white.lowMean() > 0.6 * white.highMean() && white.lowMean() < 1.6 * white.highMean(),
                "Zufallsbasis nicht flach: low=" + white.lowMean() + " high=" + white.highMean());
    }

    private static Spectrum spectrum(float[] xy, int n) {
        double lowSum = 0.0;
        int lowCount = 0;
        double highSum = 0.0;
        double highMax = 0.0;
        int highCount = 0;
        for (int kx = -SIZE / 2; kx < SIZE / 2; kx++) {
            for (int ky = -SIZE / 2; ky < SIZE / 2; ky++) {
                double radius = Math.sqrt(kx * kx + ky * ky);
                if (radius < LOW_MIN || radius > HIGH_MAX) {
                    continue;
                }
                double re = 0.0;
                double im = 0.0;
                for (int j = 0; j < n; j++) {
                    double phase = -2.0 * Math.PI * (kx * xy[2 * j] + ky * xy[2 * j + 1]) / SIZE;
                    re += Math.cos(phase);
                    im += Math.sin(phase);
                }
                double power = (re * re + im * im) / n;
                if (radius >= LOW_MIN && radius <= LOW_MAX) {
                    lowSum += power;
                    lowCount++;
                }
                if (radius >= HIGH_MIN && radius <= HIGH_MAX) {
                    highSum += power;
                    highMax = Math.max(highMax, power);
                    highCount++;
                }
            }
        }
        return new Spectrum(lowSum / lowCount, highSum / highCount, highMax);
    }

    private record Spectrum(double lowMean, double highMean, double highMax) {
    }
}
