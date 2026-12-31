package de.swfdtf.audio;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Headless-Messung der Audio-Bausteine ({@code #2201}):
 * {@code java -cp kagayaki.jar de.swfdtf.audio.AudioBenchmark} gibt JSON aus und endet mit {@code 0}.
 */
public final class AudioBenchmark {

    private static final int FS = 48_000;
    private static final int BLOCK = 512;

    private AudioBenchmark() {
    }

    /**
     * Programmstart.
     *
     * @param args ungenutzt
     */
    public static void main(String[] args) {
        System.out.println(toJson(run(FS * 10)));
    }

    /**
     * Misst alle Größen.
     *
     * @param frames Länge des Testsignals
     * @return Messwerte je Name
     */
    public static Map<String, Double> run(int frames) {
        float[] tone = new float[frames];
        for (int i = 0; i < frames; i++) {
            tone[i] = (float) (0.5 * Math.sin(2 * Math.PI * 997 * i / FS));
        }
        Map<String, Double> results = new LinkedHashMap<>();
        results.put("dsp_realtime_factor", realtimeFactor(frames, new PeakingEq(FS, 1000, 6, 1), tone));
        float[] ir = new float[FS / 2];
        ir[0] = 1;
        ZeroLatencyConvolver convolver = new ZeroLatencyConvolver(ir);
        float[] wet = new float[frames];
        long before = System.nanoTime();
        convolver.process(tone, wet, frames);
        results.put("fft_convolution_realtime_factor", factor(frames, before));
        float[] resampled = new float[frames / 2];
        LagrangeResampler.resampleBlock(tone, 0, 44_100.0 / FS, resampled, resampled.length, false);
        results.put("resampler_thdn_db", thdn(resampled, 997 * 44_100.0 / FS));
        float[] left = new float[BLOCK];
        float[] right = new float[BLOCK];
        NearFieldCompensator head = new NearFieldCompensator(FS);
        head.setSource(0.5, 0.5);
        long start = System.nanoTime();
        for (int at = 0; at + BLOCK <= frames; at += BLOCK) {
            head.process(tone, left, right, BLOCK);
        }
        results.put("nearfield_hrtf_cpu_percent", (System.nanoTime() - start) / 1e9 / ((double) frames / FS) * 100);
        return results;
    }

    /**
     * Messwerte als flaches JSON-Objekt.
     *
     * @param results Werte
     * @return JSON
     */
    public static String toJson(Map<String, Double> results) {
        return results.entrySet().stream()
                .map(e -> String.format(Locale.ROOT, "\"%s\":%.4f", e.getKey(), e.getValue()))
                .collect(java.util.stream.Collectors.joining(",", "{", "}"));
    }

    private static double realtimeFactor(int frames, DspNode node, float[] input) {
        float[] out = new float[frames];
        long start = System.nanoTime();
        node.process(input, out, frames);
        return factor(frames, start);
    }

    private static double factor(int frames, long start) {
        return (double) frames / FS / Math.max(1e-9, (System.nanoTime() - start) / 1e9);
    }

    // Rest nach Abzug der angepassten Grundwelle.
    private static double thdn(float[] x, double hz) {
        double s = 0;
        double c = 0;
        int n = x.length;
        for (int i = 0; i < n; i++) {
            s += x[i] * Math.sin(2 * Math.PI * hz * i / FS);
            c += x[i] * Math.cos(2 * Math.PI * hz * i / FS);
        }
        s *= 2.0 / n;
        c *= 2.0 / n;
        double residual = 0;
        for (int i = 0; i < n; i++) {
            double r = x[i] - s * Math.sin(2 * Math.PI * hz * i / FS) - c * Math.cos(2 * Math.PI * hz * i / FS);
            residual += r * r;
        }
        return 10 * Math.log10(Math.max(1e-20, residual / n) / ((s * s + c * c) / 2));
    }
}
