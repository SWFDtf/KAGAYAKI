package de.swfdtf.ai;

import java.util.Objects;

/**
 * Normierte Antwortkurve einer Consideration ({@code #4432}): Eingabe und Ausgabe liegen in {@code [0, 1]}.
 *
 * <ul>
 * <li>{@code LINEAR}: {@code m·(x−c)+b}</li>
 * <li>{@code QUADRATIC}: {@code m·(x−c)²+b}</li>
 * <li>{@code LOGISTIC}: {@code 1/(1+e^(−m·(x−c)))+b}</li>
 * <li>{@code SINE}: {@code m·sin((x−c)·π/2)+b}</li>
 * </ul>
 *
 * @param type  Kurvenform
 * @param slope Steigung {@code m}
 * @param shift Verschiebung in x ({@code c})
 * @param bias  Verschiebung in y ({@code b})
 */
public record UtilityCurve(Type type, double slope, double shift, double bias) {

    /** Kurvenform. */
    public enum Type {
        /** Gerade. */
        LINEAR,
        /** Parabel. */
        QUADRATIC,
        /** S-Kurve. */
        LOGISTIC,
        /** Sinusbogen. */
        SINE
    }

    /**
     * Prüft die Parameter.
     *
     * @param type  Kurvenform
     * @param slope Steigung
     * @param shift x-Verschiebung
     * @param bias  y-Verschiebung
     */
    public UtilityCurve {
        Objects.requireNonNull(type, "type");
        if (!Double.isFinite(slope) || !Double.isFinite(shift) || !Double.isFinite(bias)) {
            throw new IllegalArgumentException("curve parameters must be finite");
        }
    }

    /**
     * Wertet die Kurve aus.
     *
     * @param x Eingabe (wird auf {@code [0, 1]} begrenzt)
     * @return Antwort in {@code [0, 1]}
     */
    public double apply(double x) {
        return evaluate(type, slope, shift, bias, x);
    }

    static double evaluate(Type type, double slope, double shift, double bias, double x) {
        double d = clamp(x) - shift;
        double y = switch (type) {
            case LINEAR -> slope * d + bias;
            case QUADRATIC -> slope * d * d + bias;
            case LOGISTIC -> 1.0 / (1.0 + StrictMath.exp(-slope * d)) + bias;
            case SINE -> slope * StrictMath.sin(d * (Math.PI / 2)) + bias;
        };
        return clamp(y);
    }

    private static double clamp(double v) {
        return v > 0 ? Math.min(v, 1.0) : 0.0;
    }
}
