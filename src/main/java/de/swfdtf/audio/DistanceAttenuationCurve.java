package de.swfdtf.audio;

import java.util.Arrays;

/**
 * Konfigurierbare Distanz-Dämpfungskurve als vorberechnete Lookup-Tabelle ({@code #2034}). Ersetzt die starren
 * OpenAL-Distanzmodelle durch eine monotone kubische Spline- oder kubische Bezier-Kurve (Distanz in m →
 * lineare Verstärkung). Die Abfrage {@link #gainAt(double)} ist allokationsfrei.
 */
public final class DistanceAttenuationCurve {

    /** Anzahl Stützstellen der Lookup-Tabelle. */
    public static final int LUT_SIZE = 1024;

    private final double maxDistance;
    private final float[] lut;

    private DistanceAttenuationCurve(double maxDistance, float[] lut) {
        this.maxDistance = maxDistance;
        this.lut = lut;
    }

    /**
     * Baut die Kurve aus Stützpunkten mit monotoner kubischer Hermite-Interpolation (Fritsch-Carlson,
     * kein Überschwingen).
     *
     * @param distances streng aufsteigende Distanzen in m, erste = 0
     * @param gains     lineare Verstärkung je Distanz ({@code >= 0})
     * @return Kurve
     * @throws IllegalArgumentException bei ungültigen Stützpunkten
     */
    public static DistanceAttenuationCurve ofSpline(double[] distances, double[] gains) {
        int n = distances.length;
        if (n < 2 || gains.length != n || distances[0] != 0.0) {
            throw new IllegalArgumentException("need >= 2 points starting at distance 0");
        }
        double[] delta = new double[n - 1];
        for (int i = 0; i < n - 1; i++) {
            if (!(distances[i + 1] > distances[i]) || gains[i] < 0.0) {
                throw new IllegalArgumentException("distances must ascend and gains must be >= 0");
            }
            delta[i] = (gains[i + 1] - gains[i]) / (distances[i + 1] - distances[i]);
        }
        double[] m = new double[n];
        m[0] = delta[0];
        m[n - 1] = delta[n - 2];
        for (int i = 1; i < n - 1; i++) {
            m[i] = delta[i - 1] * delta[i] <= 0.0 ? 0.0 : 0.5 * (delta[i - 1] + delta[i]);
        }
        for (int i = 0; i < n - 1; i++) {
            if (delta[i] == 0.0) {
                m[i] = 0.0;
                m[i + 1] = 0.0;
                continue;
            }
            double a = m[i] / delta[i];
            double b = m[i + 1] / delta[i];
            double h = Math.hypot(a, b);
            if (h > 3.0) {
                m[i] = 3.0 * a / h * delta[i];
                m[i + 1] = 3.0 * b / h * delta[i];
            }
        }
        double max = distances[n - 1];
        float[] table = new float[LUT_SIZE];
        int seg = 0;
        for (int i = 0; i < LUT_SIZE; i++) {
            double d = max * i / (LUT_SIZE - 1);
            while (seg < n - 2 && d > distances[seg + 1]) {
                seg++;
            }
            double h = distances[seg + 1] - distances[seg];
            double t = (d - distances[seg]) / h;
            double t2 = t * t;
            double t3 = t2 * t;
            double v = (2 * t3 - 3 * t2 + 1) * gains[seg] + (t3 - 2 * t2 + t) * h * m[seg]
                    + (-2 * t3 + 3 * t2) * gains[seg + 1] + (t3 - t2) * h * m[seg + 1];
            table[i] = (float) Math.max(0.0, v);
        }
        return new DistanceAttenuationCurve(max, table);
    }

    /**
     * Baut die Kurve aus einer kubischen Bezier-Kurve; die x-Koordinaten (Distanzen) der Kontrollpunkte
     * müssen nicht-fallend sein, {@code p0} liegt bei Distanz 0.
     *
     * @param x Distanzen der vier Kontrollpunkte in m ({@code x[0] == 0})
     * @param y lineare Verstärkungen der vier Kontrollpunkte
     * @return Kurve
     * @throws IllegalArgumentException bei ungültigen Kontrollpunkten
     */
    public static DistanceAttenuationCurve ofBezier(double[] x, double[] y) {
        if (x.length != 4 || y.length != 4 || x[0] != 0.0 || x[3] <= 0.0) {
            throw new IllegalArgumentException("need 4 control points with x[0] == 0 and x[3] > 0");
        }
        for (int i = 0; i < 3; i++) {
            if (x[i + 1] < x[i]) {
                throw new IllegalArgumentException("x must not decrease");
            }
        }
        int samples = 8 * LUT_SIZE;
        double[] bx = new double[samples + 1];
        double[] by = new double[samples + 1];
        for (int i = 0; i <= samples; i++) {
            double t = (double) i / samples;
            double u = 1.0 - t;
            double w0 = u * u * u;
            double w1 = 3 * u * u * t;
            double w2 = 3 * u * t * t;
            double w3 = t * t * t;
            bx[i] = w0 * x[0] + w1 * x[1] + w2 * x[2] + w3 * x[3];
            by[i] = w0 * y[0] + w1 * y[1] + w2 * y[2] + w3 * y[3];
        }
        float[] table = new float[LUT_SIZE];
        int j = 0;
        for (int i = 0; i < LUT_SIZE; i++) {
            double d = x[3] * i / (LUT_SIZE - 1);
            while (j < samples - 1 && bx[j + 1] < d) {
                j++;
            }
            double span = bx[j + 1] - bx[j];
            double f = span <= 0.0 ? 0.0 : Math.min(1.0, Math.max(0.0, (d - bx[j]) / span));
            table[i] = (float) Math.max(0.0, by[j] + (by[j + 1] - by[j]) * f);
        }
        return new DistanceAttenuationCurve(x[3], table);
    }

    /**
     * Liefert die lineare Verstärkung bei einer Distanz (linear zwischen Tabellenwerten; jenseits der
     * letzten Stützstelle konstant).
     *
     * @param distance Distanz in m
     * @return lineare Verstärkung {@code >= 0}
     */
    public float gainAt(double distance) {
        if (!(distance > 0.0)) {
            return lut[0];
        }
        if (distance >= maxDistance) {
            return lut[LUT_SIZE - 1];
        }
        double pos = distance / maxDistance * (LUT_SIZE - 1);
        int i = (int) pos;
        float f = (float) (pos - i);
        return lut[i] + (lut[i + 1] - lut[i]) * f;
    }

    /**
     * Liefert die größte Stützdistanz.
     *
     * @return Distanz in m
     */
    public double maxDistance() {
        return maxDistance;
    }

    /**
     * Liefert eine Kopie der Lookup-Tabelle.
     *
     * @return {@link #LUT_SIZE} Verstärkungswerte
     */
    public float[] table() {
        return Arrays.copyOf(lut, lut.length);
    }
}
