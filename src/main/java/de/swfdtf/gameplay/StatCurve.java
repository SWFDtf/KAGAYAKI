package de.swfdtf.gameplay;

import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Stat-Kurve für Level {@value #MIN_LEVEL} bis {@value #MAX_LEVEL} ({@code #4032}). Polynome und Exponentialfunktionen
 * sowie stückweise lineare Lookup-Tabellen werden beim Erzeugen einmal in ein dichtes Array über alle Level
 * ausgewertet. Danach ist {@link #valueAt(int)} ein Array-Zugriff ohne Suche, also O(1) und unabhängig vom Level.
 * Unveränderlich und thread-sicher.
 */
public final class StatCurve {

    /** Kleinstes unterstütztes Level. */
    public static final int MIN_LEVEL = 1;
    /** Größtes unterstütztes Level. */
    public static final int MAX_LEVEL = 99;

    private final double[] values;

    private StatCurve(double[] values) {
        this.values = values;
    }

    /**
     * Polynom {@code c0 + c1·L + c2·L² + …} (Horner-Schema).
     *
     * @param coefficients Koeffizienten, Index = Potenz von L (mindestens einer)
     * @return Kurve
     */
    public static StatCurve polynomial(double... coefficients) {
        if (coefficients.length == 0) {
            throw new IllegalArgumentException("Polynom braucht mindestens einen Koeffizienten");
        }
        double[] c = coefficients.clone();
        return tabulate(level -> {
            double v = 0.0;
            for (int i = c.length - 1; i >= 0; i--) {
                v = v * level + c[i];
            }
            return v;
        });
    }

    /**
     * Exponentialfunktion {@code scale·e^(rate·L) + offset}.
     *
     * @param scale  Skalierung
     * @param rate   Wachstumsrate je Level
     * @param offset additiver Versatz
     * @return Kurve
     */
    public static StatCurve exponential(double scale, double rate, double offset) {
        return tabulate(level -> scale * Math.exp(rate * level) + offset);
    }

    /**
     * Stückweise lineare Tabelle aus Stützpunkten; zwischen Stützpunkten linear interpoliert, außerhalb konstant.
     *
     * @param keyframes Stützpunkte {@code Level → Wert}, Level innerhalb {@value #MIN_LEVEL}..{@value #MAX_LEVEL}
     * @return Kurve
     */
    public static StatCurve lookupTable(Map<Integer, Double> keyframes) {
        if (keyframes.isEmpty()) {
            throw new IllegalArgumentException("Lookup-Tabelle braucht mindestens einen Stützpunkt");
        }
        TreeMap<Integer, Double> points = new TreeMap<>();
        for (Map.Entry<Integer, Double> entry : keyframes.entrySet()) {
            checkLevel(entry.getKey());
            points.put(entry.getKey(), Objects.requireNonNull(entry.getValue(), "wert"));
        }
        Integer firstLevel = points.firstKey();
        Integer lastLevel = points.lastKey();
        return tabulate(level -> {
            if (level <= firstLevel) {
                return points.get(firstLevel);
            }
            if (level >= lastLevel) {
                return points.get(lastLevel);
            }
            Map.Entry<Integer, Double> low = points.floorEntry(level);
            Map.Entry<Integer, Double> high = points.higherEntry(level);
            if (low.getKey() == level) {
                return low.getValue();
            }
            double t = (double) (level - low.getKey()) / (high.getKey() - low.getKey());
            return low.getValue() + t * (high.getValue() - low.getValue());
        });
    }

    /**
     * Liefert den Wert einer Kurve für ein Level.
     *
     * @param level Level ({@value #MIN_LEVEL}..{@value #MAX_LEVEL})
     * @return Wert
     * @throws IllegalArgumentException bei Level außerhalb des Bereichs
     */
    public double valueAt(int level) {
        checkLevel(level);
        return values[level - MIN_LEVEL];
    }

    /** Auswertung einer Kurve für ein einzelnes Level. */
    @FunctionalInterface
    private interface LevelFunction {
        /**
         * Wertet die Funktion aus.
         *
         * @param level Level
         * @return Wert
         */
        double apply(int level);
    }

    private static StatCurve tabulate(LevelFunction function) {
        double[] table = new double[MAX_LEVEL - MIN_LEVEL + 1];
        for (int level = MIN_LEVEL; level <= MAX_LEVEL; level++) {
            table[level - MIN_LEVEL] = function.apply(level);
        }
        return new StatCurve(table);
    }

    private static void checkLevel(int level) {
        if (level < MIN_LEVEL || level > MAX_LEVEL) {
            throw new IllegalArgumentException("Level außerhalb " + MIN_LEVEL + ".." + MAX_LEVEL + ": " + level);
        }
    }
}
