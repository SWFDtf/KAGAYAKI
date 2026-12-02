package de.swfdtf.audio;

/** Gemeinsame Messhilfen für DSP-Tests (Wave P1-18). */
final class DspTestSupport {

    private DspTestSupport() {
    }

    /**
     * Amplitude der Frequenz {@code hz} im Abschnitt {@code [from, to)} per komplexer Projektion; exakt, wenn der
     * Abschnitt eine ganze Zahl Perioden enthält.
     */
    static double amplitude(float[] x, int from, int to, double hz, double fs) {
        double re = 0;
        double im = 0;
        for (int n = from; n < to; n++) {
            double ph = 2.0 * Math.PI * hz * n / fs;
            re += x[n] * Math.cos(ph);
            im -= x[n] * Math.sin(ph);
        }
        return 2.0 * Math.hypot(re, im) / (to - from);
    }

    static float[] sine(double hz, double amp, int frames, double fs) {
        float[] s = new float[frames];
        for (int n = 0; n < frames; n++) {
            s[n] = (float) (amp * Math.sin(2.0 * Math.PI * hz * n / fs));
        }
        return s;
    }

    static double db(double ratio) {
        return 20.0 * Math.log10(ratio);
    }
}
