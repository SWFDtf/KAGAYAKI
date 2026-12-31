package de.swfdtf.audio;

/**
 * Ambisonics dritter Ordnung ({@code #2112}): 16 Kanäle in ACN-Reihenfolge mit SN3D-Normierung, dekodiert auf 32
 * virtuelle Lautsprecher (vier Gauß-Legendre-Ringe zu je acht) mit max-rE-Gewichtung. X zeigt nach vorn, Y nach
 * links, Z nach oben; Azimut positiv nach links.
 */
public final class HoaDecoder {

    /** Kanäle dritter Ordnung. */
    public static final int CHANNELS = 16;
    /** Virtuelle Lautsprecher. */
    public static final int SPEAKERS = 32;

    private static final double[] RING_Z = {-0.8611363115940526, -0.3399810435848563, 0.3399810435848563,
        0.8611363115940526};
    private static final double[] RING_WEIGHT = {0.3478548451374538, 0.6521451548625461, 0.6521451548625461,
        0.3478548451374538};

    private final int order;
    private final float[][] matrix = new float[SPEAKERS][];

    /**
     * Erzeugt einen Decoder.
     *
     * @param order genutzte Ordnung {@code 1..3}
     */
    public HoaDecoder(int order) {
        if (order < 1 || order > 3) {
            throw new IllegalArgumentException("order must be 1..3, got " + order);
        }
        this.order = order;
        for (int s = 0; s < SPEAKERS; s++) {
            double[] y = harmonics(azimuth(s), elevation(s));
            float[] row = new float[(order + 1) * (order + 1)];
            // max-rE: Legendre-Polynom der Ordnung n an der größten Nullstelle von P(order+1).
            double root = Math.cos(Math.toRadians(137.9 / (order + 1.51)));
            double[] maxRe = {1, root, 0.5 * (3 * root * root - 1), 0.5 * (5 * root * root * root - 3 * root)};
            for (int c = 0; c < row.length; c++) {
                int n = (int) Math.sqrt(c);
                row[c] = (float) ((2 * n + 1) * maxRe[n] * y[c] * RING_WEIGHT[s / 8] / 16);
            }
            matrix[s] = row;
        }
    }

    /**
     * Richtung eines Lautsprechers.
     *
     * @param speaker {@code 0..31}
     * @return Azimut in Grad
     */
    public static double azimuth(int speaker) {
        return (speaker % 8) * 45.0 - 180 + (speaker / 8 % 2) * 22.5;
    }

    /**
     * Höhe eines Lautsprechers.
     *
     * @param speaker {@code 0..31}
     * @return Elevation in Grad
     */
    public static double elevation(int speaker) {
        return Math.toDegrees(Math.asin(RING_Z[speaker / 8]));
    }

    /**
     * Kugelfunktionen einer Richtung; zugleich die Kodier-Faktoren einer Punktquelle.
     *
     * @param azimuthDeg   Grad
     * @param elevationDeg Grad
     * @return 16 Werte
     */
    public static double[] harmonics(double azimuthDeg, double elevationDeg) {
        double a = Math.toRadians(azimuthDeg);
        double e = Math.toRadians(elevationDeg);
        double x = Math.cos(a) * Math.cos(e);
        double y = Math.sin(a) * Math.cos(e);
        double z = Math.sin(e);
        double r3 = Math.sqrt(3);
        double r58 = Math.sqrt(5.0 / 8);
        double r15 = Math.sqrt(15);
        double r38 = Math.sqrt(3.0 / 8);
        return new double[] {
            1,
            y, z, x,
            r3 * x * y, r3 * y * z, (3 * z * z - 1) / 2, r3 * x * z, r3 / 2 * (x * x - y * y),
            r58 * y * (3 * x * x - y * y), r15 * x * y * z, r38 * y * (5 * z * z - 1), z * (5 * z * z - 3) / 2,
            r38 * x * (5 * z * z - 1), r15 / 2 * z * (x * x - y * y), r58 * x * (x * x - 3 * y * y)
        };
    }

    /**
     * Dekodiert einen Block auf die Lautsprecher.
     *
     * @param bformat  mindestens {@code (order+1)²} Kanäle
     * @param speakers 32 Ausgänge, werden überschrieben
     * @param frames   Anzahl Frames
     */
    public void decode(float[][] bformat, float[][] speakers, int frames) {
        for (int s = 0; s < SPEAKERS; s++) {
            float[] out = speakers[s];
            java.util.Arrays.fill(out, 0, frames, 0);
            for (int c = 0; c < (order + 1) * (order + 1); c++) {
                float gain = matrix[s][c];
                for (int i = 0; i < frames; i++) {
                    out[i] += gain * bformat[c][i];
                }
            }
        }
    }

    /**
     * Binaurale Wiedergabe über die virtuellen Lautsprecher.
     *
     * @param speakers  Ergebnis von {@link #decode}
     * @param renderers je Lautsprecher ein eigener Renderer
     * @param left      linker Ausgang, wird überschrieben
     * @param right     rechter Ausgang, wird überschrieben
     * @param frames    Anzahl Frames
     */
    public static void binaural(float[][] speakers, BinauralRenderer[] renderers, float[] left, float[] right,
            int frames) {
        float[] l = new float[frames];
        float[] r = new float[frames];
        java.util.Arrays.fill(left, 0, frames, 0);
        java.util.Arrays.fill(right, 0, frames, 0);
        for (int s = 0; s < SPEAKERS; s++) {
            // SOFA zählt wie Ambisonics gegen den Uhrzeigersinn.
            renderers[s].render(speakers[s], frames, azimuth(s), elevation(s), l, r);
            for (int i = 0; i < frames; i++) {
                left[i] += l[i];
                right[i] += r[i];
            }
        }
    }
}
