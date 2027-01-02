package de.swfdtf.core;

/**
 * Drosselt lange Volllast-Vibration über ein gleitendes Energie-Budget ({@code #2540}). Nicht thread-sicher.
 */
public final class RumbleThermalGuard {

    /** Verstärkung im gedrosselten Zustand. */
    public static final float THROTTLED_GAIN = 0.65f;

    private static final double BUDGET_SECONDS = 10.0;

    private double load;

    /** Erstellt den Wächter mit leerem Budget. */
    public RumbleThermalGuard() {
    }

    /**
     * Begrenzt eine angeforderte Stärke.
     *
     * @param intensity gewünschte Stärke in {@code [0, 1]}
     * @param dtSeconds Dauer seit dem letzten Aufruf
     * @return auszugebende Stärke
     */
    public float apply(float intensity, double dtSeconds) {
        float wanted = Math.clamp(intensity, 0.0f, 1.0f);
        // Quadrat der Stärke als Leistung; unter halber Leistung erholt sich der Motor.
        double power = wanted * wanted;
        load = Math.clamp(load + (power > 0.5 ? power : power - 0.5) * dtSeconds, 0.0, BUDGET_SECONDS + 1.0);
        return load > BUDGET_SECONDS ? Math.min(wanted, THROTTLED_GAIN) : wanted;
    }
}
