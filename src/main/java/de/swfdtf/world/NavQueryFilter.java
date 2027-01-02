package de.swfdtf.world;

import java.util.Arrays;
import java.util.Objects;

/**
 * Kostenfaktoren und Ausschlüsse je Flächenart für eine Pfadsuche ({@code #4461}). Unveränderlich.
 */
public final class NavQueryFilter {

    /** Alle Flächen erlaubt, Faktor 1. */
    public static final NavQueryFilter DEFAULT = new NavQueryFilter(0, ones());

    private final int excluded;
    private final double[] costs;

    private NavQueryFilter(int excluded, double[] costs) {
        this.excluded = excluded;
        this.costs = costs;
    }

    private static double[] ones() {
        double[] c = new double[NavArea.values().length];
        Arrays.fill(c, 1.0);
        return c;
    }

    /**
     * Schließt eine Flächenart aus.
     *
     * @param area Flächenart
     * @return neuer Filter
     */
    public NavQueryFilter exclude(NavArea area) {
        return new NavQueryFilter(excluded | 1 << area.ordinal(), costs);
    }

    /**
     * Setzt den Kostenfaktor einer Flächenart.
     *
     * @param area   Flächenart
     * @param factor Faktor {@code > 0}
     * @return neuer Filter
     */
    public NavQueryFilter withCost(NavArea area, double factor) {
        if (!(factor > 0)) {
            throw new IllegalArgumentException("cost factor must be positive");
        }
        double[] next = costs.clone();
        next[Objects.requireNonNull(area, "area").ordinal()] = factor;
        return new NavQueryFilter(excluded, next);
    }

    /**
     * Ob die Flächenart gesperrt ist.
     *
     * @param area Flächenart
     * @return {@code true} wenn gesperrt
     */
    public boolean excludes(NavArea area) {
        return (excluded & 1 << area.ordinal()) != 0;
    }

    /**
     * Kostenfaktor.
     *
     * @param area Flächenart
     * @return Faktor
     */
    public double cost(NavArea area) {
        return costs[area.ordinal()];
    }

    double cheapest() {
        double min = Double.MAX_VALUE;
        for (NavArea area : NavArea.values()) {
            if (!excludes(area)) {
                min = Math.min(min, cost(area));
            }
        }
        return min == Double.MAX_VALUE ? 1.0 : min;
    }
}
