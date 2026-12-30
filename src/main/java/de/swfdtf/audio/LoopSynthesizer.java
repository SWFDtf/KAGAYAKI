package de.swfdtf.audio;

/**
 * Macht aus einer Aufnahme ohne Loop-Marker eine nahtlose Schleife ({@code #2097}): Das Ende wird über
 * den Anfang geblendet. Die Überblendung sucht zuerst die phasenrichtigste Stelle und hält die Leistung
 * konstant, auch wenn beide Teile ähnlich sind.
 */
public final class LoopSynthesizer {

    private LoopSynthesizer() {
    }

    /**
     * Erzeugt die Schleife.
     *
     * @param mono    Quellsignal (ein Kanal)
     * @param overlap Überblendlänge in Frames
     * @param search  zusätzliche Frames, die für die Phasensuche am Ende wegfallen dürfen
     * @return Schleife, um höchstens {@code overlap + search} Frames kürzer als die Quelle
     */
    public static float[] makeSeamless(float[] mono, int overlap, int search) {
        if (overlap <= 0 || search < 0 || mono.length < 2 * overlap + search) {
            throw new IllegalArgumentException("source too short for the requested overlap");
        }
        int tail = mono.length - overlap;
        double best = -2;
        for (int shift = 0; shift <= search; shift++) {
            double c = correlation(mono, mono.length - overlap - shift, overlap);
            if (c > best) {
                best = c;
                tail = mono.length - overlap - shift;
            }
        }
        double rho = Math.max(0, best);
        float[] loop = java.util.Arrays.copyOf(mono, tail);
        for (int i = 0; i < overlap; i++) {
            double t = (double) i / overlap;
            double in = Math.sin(t * Math.PI / 2);
            double out = Math.cos(t * Math.PI / 2);
            double norm = Math.sqrt(1 + 2 * in * out * rho);
            loop[i] = (float) ((mono[i] * in + mono[tail + i] * out) / norm);
        }
        return loop;
    }

    private static double correlation(float[] x, int start, int length) {
        double dot = 0;
        double a = 1e-12;
        double b = 1e-12;
        for (int i = 0; i < length; i++) {
            dot += (double) x[i] * x[start + i];
            a += (double) x[i] * x[i];
            b += (double) x[start + i] * x[start + i];
        }
        return dot / Math.sqrt(a * b);
    }
}
