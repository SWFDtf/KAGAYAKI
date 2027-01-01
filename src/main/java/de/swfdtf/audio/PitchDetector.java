package de.swfdtf.audio;

/** Grundfrequenz-Schätzung nach dem YIN-Verfahren ({@code #2150}). */
public final class PitchDetector {

    private static final double THRESHOLD = 0.15;

    private PitchDetector() {
    }

    /**
     * Schätzt den Grundton eines Fensters.
     *
     * @param frame      Mono-Fenster, mindestens zwei Perioden von {@code minHz}
     * @param sampleRate Abtastrate in Hz
     * @param minHz      tiefste gesuchte Frequenz
     * @param maxHz      höchste gesuchte Frequenz
     * @return Hz oder {@code 0}, wenn das Fenster nicht periodisch ist
     */
    public static double detect(float[] frame, int sampleRate, double minHz, double maxHz) {
        int minLag = Math.max(2, (int) (sampleRate / maxHz));
        int maxLag = Math.min(frame.length / 2, (int) Math.ceil(sampleRate / minHz));
        double[] normalized = new double[maxLag + 1];
        normalized[0] = 1;
        double sum = 0;
        for (int lag = 1; lag <= maxLag; lag++) {
            double difference = 0;
            for (int i = 0; i < frame.length - maxLag; i++) {
                double d = frame[i] - frame[i + lag];
                difference += d * d;
            }
            sum += difference;
            normalized[lag] = sum > 0 ? difference * lag / sum : 1;
        }
        for (int lag = minLag; lag < maxLag; lag++) {
            if (normalized[lag] < THRESHOLD) {
                while (lag + 1 < maxLag && normalized[lag + 1] < normalized[lag]) {
                    lag++;
                }
                double a = normalized[lag - 1];
                double b = normalized[lag];
                double c = normalized[lag + 1];
                double curve = a - 2 * b + c;
                double offset = curve == 0 ? 0 : 0.5 * (a - c) / curve;
                return sampleRate / (lag + offset);
            }
        }
        return 0;
    }
}
