package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Vergleicht zwei gerenderte Signale je Frequenzband ({@code #2123}): Log-Energie pro Zeitfenster, gemittelte
 * Abweichung je Band. Geänderte Pegel und fehlende Hallfahnen fallen so auf.
 */
public final class SpectralRegression {

    /** Erlaubte mittlere Abweichung je Band in dB. */
    public static final double TOLERANCE_DB = 0.4;

    private static final int FRAME = 1024;
    private static final double[] EDGES = {0, 150, 300, 600, 1200, 2400, 4800, 9600, 24_000};
    private static final double FLOOR_DB = -80;

    private SpectralRegression() {
    }

    /**
     * Vergleicht Referenz und Kandidat.
     *
     * @param reference  Referenz
     * @param candidate  neuer Stand
     * @param sampleRate Abtastrate in Hz
     * @return eine Zeile je abweichendem Band, leer wenn gleich
     */
    public static List<String> compare(float[] reference, float[] candidate, int sampleRate) {
        int length = Math.max(reference.length, candidate.length);
        double[] total = new double[EDGES.length - 1];
        int[] counted = new int[EDGES.length - 1];
        for (int from = 0; from < length; from += FRAME / 2) {
            double[] a = bands(reference, from, sampleRate);
            double[] b = bands(candidate, from, sampleRate);
            for (int band = 0; band < total.length; band++) {
                if (a[band] > FLOOR_DB || b[band] > FLOOR_DB) {
                    total[band] += Math.abs(a[band] - b[band]);
                    counted[band]++;
                }
            }
        }
        List<String> findings = new ArrayList<>();
        for (int band = 0; band < total.length; band++) {
            double mean = counted[band] == 0 ? 0 : total[band] / counted[band];
            if (mean > TOLERANCE_DB) {
                findings.add(String.format(Locale.ROOT, "%.0f-%.0f Hz: %.1f dB Abweichung", EDGES[band],
                        EDGES[band + 1], mean));
            }
        }
        return findings;
    }

    private static double[] bands(float[] signal, int from, int sampleRate) {
        double[] power = new double[EDGES.length - 1];
        for (int bin = 0; bin <= FRAME / 2; bin++) {
            double hz = (double) bin * sampleRate / FRAME;
            double coefficient = 2 * Math.cos(2 * Math.PI * bin / FRAME);
            double s1 = 0;
            double s2 = 0;
            for (int i = 0; i < FRAME; i++) {
                double window = 0.5 - 0.5 * Math.cos(2 * Math.PI * i / FRAME);
                double x = from + i < signal.length ? signal[from + i] * window : 0;
                double s = x + coefficient * s1 - s2;
                s2 = s1;
                s1 = s;
            }
            int band = 0;
            while (band < power.length - 1 && hz >= EDGES[band + 1]) {
                band++;
            }
            power[band] += (s1 * s1 + s2 * s2 - coefficient * s1 * s2) / ((double) FRAME * FRAME);
        }
        for (int band = 0; band < power.length; band++) {
            power[band] = Math.max(FLOOR_DB, 10 * Math.log10(power[band] + 1e-20));
        }
        return power;
    }
}
