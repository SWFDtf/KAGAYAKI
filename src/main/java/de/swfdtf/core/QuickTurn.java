package de.swfdtf.core;

/**
 * 180°-Drehung mit abbremsender Kurve in genau 180 ms ({@code #2580}).
 */
public final class QuickTurn {

    private static final double DURATION_SECONDS = 0.180;
    private static final float ANGLE = 180.0f;

    private double elapsed = -1.0;
    private float start;

    /** Erzeugt den Zustand ohne laufende Drehung. */
    public QuickTurn() {
    }

    /**
     * Startet die Drehung, wenn keine läuft.
     *
     * @param yawDegrees aktueller Yaw
     */
    public void trigger(float yawDegrees) {
        if (!isTurning()) {
            start = yawDegrees;
            elapsed = 0.0;
        }
    }

    /**
     * Liefert den Drehzustand.
     *
     * @return ob gedreht wird
     */
    public boolean isTurning() {
        return elapsed >= 0.0;
    }

    /**
     * Rechnet die Drehung weiter.
     *
     * @param yawDegrees aktueller Yaw, falls nicht gedreht wird
     * @param dtSeconds  Tick-Dauer
     * @return neuer Yaw
     */
    public float update(float yawDegrees, double dtSeconds) {
        if (!isTurning()) {
            return yawDegrees;
        }
        elapsed += Math.max(0.0, dtSeconds);
        double t = Math.min(1.0, elapsed / DURATION_SECONDS);
        if (t >= 1.0 - 1e-9) {
            elapsed = -1.0;
            return start + ANGLE;
        }
        return (float) (start + ANGLE * (1.0 - (1.0 - t) * (1.0 - t) * (1.0 - t)));
    }
}
