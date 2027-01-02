package de.swfdtf.core;

import java.util.Optional;

/**
 * Erkennt einen senkrechten Schwertschlag aus der Nickrate des Gyrosensors ({@code #2516}).
 */
public final class VerticalSlashDetector {

    /** Erkannte Geste. */
    public enum MotionGesture {
        /** Schlag von oben nach unten. */
        VERTICAL_SLASH
    }

    private static final float RATE_THRESHOLD = -300.0f;
    private static final double MIN_SECONDS = 0.030;

    private double above;
    private boolean fired;

    /** Erzeugt den Erkenner. */
    public VerticalSlashDetector() {
    }

    /**
     * Wertet eine Probe aus.
     *
     * @param pitchDegreesPerSecond Nickrate, negativ nach unten
     * @param dtSeconds             Abstand zur letzten Probe
     * @return Geste, einmal je Schlag
     */
    public Optional<MotionGesture> sample(float pitchDegreesPerSecond, double dtSeconds) {
        if (!(pitchDegreesPerSecond <= RATE_THRESHOLD)) {
            above = 0.0;
            fired = false;
            return Optional.empty();
        }
        above += Math.max(0.0, dtSeconds);
        if (fired || above < MIN_SECONDS - 1e-9) {
            return Optional.empty();
        }
        fired = true;
        return Optional.of(MotionGesture.VERTICAL_SLASH);
    }
}
