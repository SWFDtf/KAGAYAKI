package de.swfdtf.audio;

/**
 * Decoder für B-Format erster Ordnung in ACN-Reihenfolge (W, Y, Z, X) mit SN3D-Normierung
 * ({@code #2052}). Das Schallfeld wird gegen die Blickrichtung gedreht und über virtuelle Nieren
 * auf Stereo abgebildet. Drehungen werden innerhalb eines Blocks stetig überblendet.
 */
public final class AmbisonicDecoder {

    /** Erzeugt eine neue Instanz. */
    public AmbisonicDecoder() {
        // Nichts zu initialisieren.
    }

    private final double[] matrix = {1, 0, 0, 0, 1, 0, 0, 0, 1};
    private final double[] target = matrix.clone();

    /**
     * Setzt die Kopfdrehung.
     *
     * @param yaw   Drehung nach links in Radiant
     * @param pitch Blick nach oben in Radiant
     * @param roll  Neigung nach rechts in Radiant
     */
    public void setHeadRotation(double yaw, double pitch, double roll) {
        double cy = Math.cos(yaw);
        double sy = Math.sin(yaw);
        double cp = Math.cos(pitch);
        double sp = Math.sin(pitch);
        double cr = Math.cos(roll);
        double sr = Math.sin(roll);
        // Zeilen sind die Kopfachsen vorne, links, oben im Weltsystem.
        double[] m = {
            cy * cp, sy * cp, sp,
            -sy * cr - cy * sp * sr, cy * cr - sy * sp * sr, cp * sr,
            sy * sr - cy * sp * cr, -cy * sr - sy * sp * cr, cp * cr
        };
        System.arraycopy(m, 0, target, 0, m.length);
    }

    /**
     * Dreht und dekodiert einen Block.
     *
     * @param bformat vier Kanäle W, Y, Z, X; werden an Ort und Stelle gedreht
     * @param left    linker Ausgang
     * @param right   rechter Ausgang
     * @param frames  Anzahl Frames
     */
    public void process(float[][] bformat, float[] left, float[] right, int frames) {
        if (bformat.length != 4) {
            throw new IllegalArgumentException("first order B-format needs 4 channels");
        }
        double[] m = new double[9];
        for (int i = 0; i < frames; i++) {
            double t = (i + 1.0) / frames;
            for (int k = 0; k < 9; k++) {
                m[k] = matrix[k] + (target[k] - matrix[k]) * t;
            }
            double x = bformat[3][i];
            double y = bformat[1][i];
            double z = bformat[2][i];
            bformat[3][i] = (float) (m[0] * x + m[1] * y + m[2] * z);
            bformat[1][i] = (float) (m[3] * x + m[4] * y + m[5] * z);
            bformat[2][i] = (float) (m[6] * x + m[7] * y + m[8] * z);
            left[i] = 0.5f * (bformat[0][i] + bformat[1][i]);
            right[i] = 0.5f * (bformat[0][i] - bformat[1][i]);
        }
        System.arraycopy(target, 0, matrix, 0, 9);
    }
}
