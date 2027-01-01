package de.swfdtf.core;

import java.util.Objects;

/**
 * Antwortkurven für Stick-Ausschläge ({@code #2463}). Alle Kurven sind monoton mit {@code f(0) = 0} und
 * {@code f(1) = 1}; negative Eingaben werden punktgespiegelt.
 */
public final class StickCurveProfile {

    /** Kurvenart. */
    public enum Type {
        /** {@code x}. */
        LINEAR,
        /** {@code x^2}. */
        QUADRATIC,
        /** {@code x^3}. */
        CUBIC,
        /** Weiche S-Kurve {@code 3x^2 - 2x^3}. */
        S_CURVE,
        /** Exponentiell {@code (e^(3x) - 1) / (e^3 - 1)}. */
        EXPONENTIAL,
        /** Fünf Stützpunkte, dazwischen monoton kubisch. */
        SPLINE
    }

    private static final double EXPONENT = 3.0;
    private static final double STEP = 0.25;

    private final Type type;
    private final double[] points;
    private final double[] slopes;

    private StickCurveProfile(Type type, double[] points) {
        this.type = type;
        this.points = points;
        this.slopes = points == null ? null : slopes(points);
    }

    /**
     * Liefert eine feste Kurve.
     *
     * @param type Kurvenart außer {@link Type#SPLINE}
     * @return Kurvenprofil
     */
    public static StickCurveProfile of(Type type) {
        Objects.requireNonNull(type, "type");
        if (type == Type.SPLINE) {
            throw new IllegalArgumentException("SPLINE benötigt Stützpunkte: spline(...)");
        }
        return new StickCurveProfile(type, null);
    }

    /**
     * Baut eine eigene Kurve aus den Werten bei {@code x = 0,25 / 0,5 / 0,75}; die Endpunkte sind fest.
     *
     * @param y25 Wert bei 0,25
     * @param y50 Wert bei 0,5
     * @param y75 Wert bei 0,75
     * @return Kurvenprofil
     * @throws IllegalArgumentException wenn die Werte nicht aufsteigend in {@code [0, 1]} liegen
     */
    public static StickCurveProfile spline(double y25, double y50, double y75) {
        if (!(0.0 <= y25 && y25 <= y50 && y50 <= y75 && y75 <= 1.0)) {
            throw new IllegalArgumentException("Stützpunkte müssen in [0, 1] aufsteigen");
        }
        return new StickCurveProfile(Type.SPLINE, new double[] {0.0, y25, y50, y75, 1.0});
    }

    /**
     * Liefert die Kurvenart.
     *
     * @return Art
     */
    public Type type() {
        return type;
    }

    /**
     * Wertet die Kurve aus.
     *
     * @param value Eingabe, wird auf {@code [-1, 1]} begrenzt
     * @return Ausgabe in {@code [-1, 1]} mit dem Vorzeichen der Eingabe
     */
    public float apply(float value) {
        if (!Float.isFinite(value)) {
            return 0.0f;
        }
        double x = Math.min(1.0, Math.abs(value));
        double y = switch (type) {
            case LINEAR -> x;
            case QUADRATIC -> x * x;
            case CUBIC -> x * x * x;
            case S_CURVE -> x * x * (3.0 - 2.0 * x);
            case EXPONENTIAL -> Math.expm1(EXPONENT * x) / Math.expm1(EXPONENT);
            case SPLINE -> interpolate(x);
        };
        return (float) Math.copySign(y, value);
    }

    private double interpolate(double x) {
        int i = Math.min((int) (x / STEP), points.length - 2);
        double t = (x - i * STEP) / STEP;
        double t2 = t * t;
        double t3 = t2 * t;
        double y = (2 * t3 - 3 * t2 + 1) * points[i] + (t3 - 2 * t2 + t) * STEP * slopes[i]
                + (-2 * t3 + 3 * t2) * points[i + 1] + (t3 - t2) * STEP * slopes[i + 1];
        return Math.clamp(y, 0.0, 1.0);
    }

    /** Fritsch-Carlson-Steigungen: halten die kubische Interpolation monoton. */
    private static double[] slopes(double[] p) {
        int n = p.length;
        double[] d = new double[n - 1];
        for (int i = 0; i < n - 1; i++) {
            d[i] = (p[i + 1] - p[i]) / STEP;
        }
        double[] m = new double[n];
        m[0] = d[0];
        m[n - 1] = d[n - 2];
        for (int i = 1; i < n - 1; i++) {
            m[i] = d[i - 1] * d[i] <= 0.0 ? 0.0 : 2.0 * d[i - 1] * d[i] / (d[i - 1] + d[i]);
        }
        return m;
    }
}
