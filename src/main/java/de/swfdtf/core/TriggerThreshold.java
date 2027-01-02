package de.swfdtf.core;

/**
 * Digitaler Auslösepunkt eines analogen Triggers mit Hysterese ({@code #2496}). Erwartet den normierten Weg in
 * {@code [0, 1]}, siehe
 * {@link InputDeviceAndAccessibilityServices.GamepadDeviceProfiles#normalizeTrigger(float)}. Nicht thread-sicher.
 */
public final class TriggerThreshold {

    /** Kleinster einstellbarer Auslösepunkt (Hair-Trigger). */
    public static final float MIN_THRESHOLD = 0.05f;

    /** Größter einstellbarer Auslösepunkt. */
    public static final float MAX_THRESHOLD = 0.90f;

    private final float threshold;
    private final float hysteresis;
    private boolean pressed;

    /**
     * Erstellt einen Auslösepunkt.
     *
     * @param threshold  Auslöseschwelle, wird auf {@code [0.05, 0.90]} begrenzt
     * @param hysteresis Rückstellweg; losgelassen wird erst unter {@code threshold - hysteresis}
     */
    public TriggerThreshold(float threshold, float hysteresis) {
        if (!Float.isFinite(threshold) || !(hysteresis >= 0.0f)) {
            throw new IllegalArgumentException("Ungültige Trigger-Schwelle: " + threshold + "/" + hysteresis);
        }
        this.threshold = Math.clamp(threshold, MIN_THRESHOLD, MAX_THRESHOLD);
        this.hysteresis = Math.min(hysteresis, this.threshold);
    }

    /**
     * Verarbeitet den aktuellen Trigger-Weg.
     *
     * @param travel Weg in {@code [0, 1]}
     * @return {@code true}, solange der Trigger digital gedrückt ist
     */
    public boolean update(float travel) {
        pressed = pressed ? travel >= threshold - hysteresis && travel > 0.0f : travel > threshold;
        return pressed;
    }

    /**
     * Liefert den digitalen Zustand.
     *
     * @return {@code true}, wenn gedrückt
     */
    public boolean isPressed() {
        return pressed;
    }
}
