package de.swfdtf.core;

import java.util.OptionalDouble;

/**
 * Erkennt einen driftenden Stick aus Ruhewerten und schlägt eine Totzone vor ({@code #2552}).
 */
public final class DriftDetector {

    private static final float DRIFT_FROM = 0.08f;
    private static final float DRIFT_MAX = 0.35f;
    private static final float MARGIN = 0.04f;
    private static final int SAMPLES = 120;

    private int count;
    private float peak;

    /** Erzeugt einen Detektor ohne Proben. */
    public DriftDetector() {
    }

    /**
     * Nimmt eine Probe je Frame auf.
     *
     * @param x Stick X
     * @param y Stick Y
     * @return vorgeschlagene Totzone, sobald der Stick zwei Sekunden lang leicht ausgelenkt ruht
     */
    public OptionalDouble sample(float x, float y) {
        float magnitude = (float) Math.hypot(x, y);
        if (!(magnitude >= DRIFT_FROM && magnitude <= DRIFT_MAX)) {
            count = 0;
            peak = 0.0f;
            return OptionalDouble.empty();
        }
        peak = Math.max(peak, magnitude);
        if (++count != SAMPLES) {
            return OptionalDouble.empty();
        }
        return OptionalDouble.of(Math.round((peak + MARGIN) * 100.0f) / 100.0);
    }
}
