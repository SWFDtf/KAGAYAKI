package de.swfdtf.ai;

/**
 * Einfluss der Beleuchtung am Ziel auf Sichtweite und Erkennungstempo ({@code #4470}).
 */
public final class LightLevel {

    /** Darunter gilt das Ziel als im Schatten. */
    public static final double SHADOW = 0.15;
    /** Darüber gilt es als voll ausgeleuchtet. */
    public static final double FULL = 0.6;

    private LightLevel() {
    }

    /**
     * Faktor für Sichtweite und Erkennungstempo.
     *
     * @param lux Beleuchtungsstärke {@code 0..1}
     * @return {@code 0,5} im Schatten, {@code 1} im vollen Licht, dazwischen linear
     */
    public static double factor(double lux) {
        if (lux < SHADOW) {
            return 0.5;
        }
        return Math.min(1.0, 0.5 + 0.5 * (lux - SHADOW) / (FULL - SHADOW));
    }
}
