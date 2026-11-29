package de.swfdtf.audio;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für den ITU-R-BS.1770-4-LUFS-Meter und den True-Peak-Master-Limiter ({@code #2027}).
 *
 * <p>Die Testsignale bilden die synthetischen Fälle der EBU-Tech-3341-Konformitätssuite prozedural nach
 * (1-kHz-Sinus, 48 kHz; keine Audiodateien). Erwartete Werte und Toleranzen laut EBU Tech 3341.</p>
 */
class LoudnessMeterTest {

    private static final int RATE = 48_000;
    private static final double TOLERANCE_LU = 0.1;

    /** Segment: Dauer in Sekunden und Pegel pro Kanal in dBFS (Sinus-Spitzenwert). */
    private record Segment(double seconds, double... dbfs) {
    }

    private static float[][] sineProgram(int channels, Segment... segments) {
        long total = 0;
        for (Segment s : segments) {
            total += Math.round(s.seconds() * RATE);
        }
        float[][] out = new float[channels][(int) total];
        int pos = 0;
        double w = 2.0 * Math.PI * 1000.0 / RATE;
        for (Segment s : segments) {
            int len = (int) Math.round(s.seconds() * RATE);
            for (int c = 0; c < channels; c++) {
                double amp = Math.pow(10.0, s.dbfs()[c] / 20.0);
                for (int i = 0; i < len; i++) {
                    out[c][pos + i] = (float) (amp * Math.sin(w * (pos + i)));
                }
            }
            pos += len;
        }
        return out;
    }

    private static LoudnessMeter measure(float[][] signal) {
        LoudnessMeter m = new LoudnessMeter(RATE, signal.length);
        int block = 1024;
        for (int off = 0; off < signal[0].length; off += block) {
            m.processPlanar(signal, off, Math.min(block, signal[0].length - off));
        }
        return m;
    }

    @Test
    void kWeightingMatchesRecommendationTableAt48kHz() {
        double[][] k = LoudnessMeter.kWeightingCoefficients(RATE);
        assertEquals(1.53512485958697, k[0][0], 1e-9);
        assertEquals(-2.69169618940638, k[0][1], 1e-9);
        assertEquals(1.19839281085285, k[0][2], 1e-9);
        assertEquals(-1.69065929318241, k[0][3], 1e-9);
        assertEquals(0.73248077421585, k[0][4], 1e-9);
        assertEquals(-1.99004745483398, k[1][3], 1e-9);
        assertEquals(0.99007225036621, k[1][4], 1e-9);
    }

    /**
     * Akzeptanz {@code #2027} (Lautheit): EBU-Tech-3341-Fälle 1–6 und 9 werden mit höchstens 0,1 LU
     * Abweichung gemessen.
     */
    @Test
    void ebuTech3341ConformanceCasesWithinPointOneLu() {
        // Fall 1: Stereo-Sinus -23 dBFS, 20 s → M = S = I = -23,0
        LoudnessMeter c1 = measure(sineProgram(2, new Segment(20, -23, -23)));
        assertEquals(-23.0, c1.integratedLufs(), TOLERANCE_LU, "case 1 I");
        assertEquals(-23.0, c1.momentaryLufs(), TOLERANCE_LU, "case 1 M");
        assertEquals(-23.0, c1.shortTermLufs(), TOLERANCE_LU, "case 1 S");
        // Fall 2: -33 dBFS → -33,0
        LoudnessMeter c2 = measure(sineProgram(2, new Segment(20, -33, -33)));
        assertEquals(-33.0, c2.integratedLufs(), TOLERANCE_LU, "case 2 I");
        assertEquals(-33.0, c2.maxShortTermLufs(), TOLERANCE_LU, "case 2 S");
        // Fall 3: -36/-23/-36 dBFS (10/60/10 s) → I = -23,0 (relatives Gate)
        LoudnessMeter c3 = measure(sineProgram(2, new Segment(10, -36, -36), new Segment(60, -23, -23),
                new Segment(10, -36, -36)));
        assertEquals(-23.0, c3.integratedLufs(), TOLERANCE_LU, "case 3 I");
        // Fall 4: -72/-36/-23/-36/-72 dBFS (10/10/60/10/10 s) → I = -23,0 (absolutes + relatives Gate)
        LoudnessMeter c4 = measure(sineProgram(2, new Segment(10, -72, -72), new Segment(10, -36, -36),
                new Segment(60, -23, -23), new Segment(10, -36, -36), new Segment(10, -72, -72)));
        assertEquals(-23.0, c4.integratedLufs(), TOLERANCE_LU, "case 4 I");
        // Fall 5: -26/-20/-26 dBFS (20/20,1/20 s) → I = -23,0
        LoudnessMeter c5 = measure(sineProgram(2, new Segment(20, -26, -26), new Segment(20.1, -20, -20),
                new Segment(20, -26, -26)));
        assertEquals(-23.0, c5.integratedLufs(), TOLERANCE_LU, "case 5 I");
        // Fall 6: 5.0-Kanal L/R -28, C -24, Ls/Rs -30 dBFS, 20 s → I = -23,0
        LoudnessMeter c6 = measure(sineProgram(5, new Segment(20, -28, -28, -24, -30, -30)));
        assertEquals(-23.0, c6.integratedLufs(), TOLERANCE_LU, "case 6 I");
        // Fall 9: 20 × (1,34 s -20 dBFS / 1,66 s -30 dBFS) → Short-Term konstant -23,0 nach 3 s
        Segment[] alternating = new Segment[40];
        for (int i = 0; i < 20; i++) {
            alternating[2 * i] = new Segment(1.34, -20, -20);
            alternating[2 * i + 1] = new Segment(1.66, -30, -30);
        }
        float[][] sig9 = sineProgram(2, alternating);
        LoudnessMeter c9 = new LoudnessMeter(RATE, 2);
        int step = RATE / 10;
        for (int off = 0; off + step <= sig9[0].length; off += step) {
            c9.processPlanar(sig9, off, step);
            if (off >= 3 * RATE) {
                assertEquals(-23.0, c9.shortTermLufs(), TOLERANCE_LU, "case 9 S at " + off);
            }
        }
    }

    @Test
    void truePeakDetectsInterSamplePeaks() {
        // Sinus bei fs/4 mit 45° Phase: Samples nur ±A/√2, wahre Spitze A (= -6,02 dBTP bei A = 0,5).
        int n = RATE;
        float[] x = new float[n];
        for (int i = 0; i < n; i++) {
            x[i] = (float) (0.5 * Math.sin(Math.PI / 2.0 * i + Math.PI / 4.0));
        }
        double samplePeakDb = 20.0 * Math.log10(0.5 / Math.sqrt(2.0));
        double tp = TruePeakDetector.measureDbtp(new float[][] {x});
        assertEquals(-6.02, tp, 0.2, "true peak at fs/4");
        assertTrue(tp > samplePeakDb + 2.5, "true peak must exceed sample peak");
        // 997-Hz-Sinus: True-Peak ≈ Spitzenwert.
        float[] y = new float[n];
        for (int i = 0; i < n; i++) {
            y[i] = (float) (0.5 * Math.sin(2.0 * Math.PI * 997.0 * i / RATE));
        }
        assertEquals(-6.02, TruePeakDetector.measureDbtp(new float[][] {y}), 0.1);
    }

    /**
     * Akzeptanz {@code #2027} (Limiter): heiße Testtöne mit Intersample-Überschwingern (+3 dBTP) laufen durch
     * den 4x-Oversampling-Lookahead-Limiter und bleiben ≤ -1,0 dBTP; ein -23-LUFS-Ton bleibt unverändert.
     */
    @Test
    void masterLimiterHoldsMinusOneDbtpAndLeavesQuietMaterialUntouched() {
        int n = 5 * RATE;
        float[][] hot = new float[2][n];
        for (int i = 0; i < n; i++) {
            double fs4 = 1.4142 * Math.sin(Math.PI / 2.0 * i + Math.PI / 4.0);
            double tone = 1.6 * Math.sin(2.0 * Math.PI * 1000.0 * i / RATE);
            hot[0][i] = (float) (i < n / 2 ? fs4 : tone);
            hot[1][i] = (float) (i < n / 2 ? tone : fs4);
        }
        assertTrue(TruePeakDetector.measureDbtp(hot) > 2.5, "input must be hot");
        TruePeakLimiter limiter = new TruePeakLimiter(RATE, 2);
        float[][] out = runLimiter(limiter, hot);
        double outTp = TruePeakDetector.measureDbtp(out);
        assertTrue(outTp <= -1.0, "limited true peak " + outTp + " dBTP");
        assertTrue(outTp > -2.0, "limiter must not over-attenuate: " + outTp);

        float[][] quiet = sineProgram(2, new Segment(10, -23, -23));
        float[][] quietOut = runLimiter(new TruePeakLimiter(RATE, 2), quiet);
        assertEquals(measure(quiet).integratedLufs(), measure(quietOut).integratedLufs(), TOLERANCE_LU);
        assertEquals(-23.0, measure(quietOut).integratedLufs(), TOLERANCE_LU);
    }

    /** Lässt das Signal (plus Latenz-Nullen) blockweise durch den Limiter laufen und entfernt die Latenz. */
    private static float[][] runLimiter(TruePeakLimiter limiter, float[][] in) {
        int lat = limiter.latencyFrames();
        int n = in[0].length;
        float[][] buf = new float[in.length][n + lat];
        for (int c = 0; c < in.length; c++) {
            System.arraycopy(in[c], 0, buf[c], 0, n);
        }
        for (int off = 0; off < n + lat; off += 512) {
            limiter.processPlanar(buf, off, Math.min(512, n + lat - off));
        }
        float[][] out = new float[in.length][n];
        for (int c = 0; c < in.length; c++) {
            System.arraycopy(buf[c], lat, out[c], 0, n);
        }
        return out;
    }
}
