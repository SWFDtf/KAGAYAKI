package de.swfdtf.core;

/**
 * Adaptiver Gyro-Filter für zittrige Hände ({@code #2600}): Kleine, schnelle Schwankungen (4–12 Hz) werden stark
 * geglättet, gewollte Drehungen gehen unverändert durch.
 */
public final class TremorFilter {

    private static final double SLOW_CUTOFF_HZ = 2.0;
    private static final double SMOOTH_CUTOFF_HZ = 1.0;
    private static final float PASS_FROM = 3.0f;
    private static final float PASS_FULL = 10.0f;
    private static final float DEADBAND = 0.2f;

    private float slow;
    private float smooth;

    /** Erzeugt einen Filter im Ruhezustand. */
    public TremorFilter() {
    }

    /**
     * Liefert: gefilterte Drehrate.
     *
     * @param degreesPerSecond rohe Drehrate
     * @param dtSeconds        Zeit seit dem letzten Wert
     * @return gefilterte Drehrate
     */
    public float filter(float degreesPerSecond, double dtSeconds) {
        if (!Float.isFinite(degreesPerSecond) || !(dtSeconds > 0.0)) {
            return 0.0f;
        }
        slow += alpha(SLOW_CUTOFF_HZ, dtSeconds) * (degreesPerSecond - slow);
        smooth += alpha(SMOOTH_CUTOFF_HZ, dtSeconds) * (degreesPerSecond - smooth);
        float pass = Math.max(0.0f, Math.min(1.0f, (Math.abs(slow) - PASS_FROM) / (PASS_FULL - PASS_FROM)));
        float calm = Math.abs(smooth) <= DEADBAND ? 0.0f : smooth - Math.copySign(DEADBAND, smooth);
        return pass * degreesPerSecond + (1.0f - pass) * calm;
    }

    private static float alpha(double cutoffHz, double dtSeconds) {
        double tau = 1.0 / (2.0 * Math.PI * cutoffHz);
        return (float) (dtSeconds / (tau + dtSeconds));
    }
}
