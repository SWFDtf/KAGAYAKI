package de.swfdtf.core;

/**
 * Schubregler mit Nullpunkt-Raste, Schubumkehr und Nachbrenner sowie Dreh-Seitenruder ({@code #2483}).
 *
 * @param reverseDetent Rohwert der Raste in {@code (-1, 1)}
 * @param detentZone    Totzone beiderseits der Raste
 * @param afterburner   Vorwärtsschub, ab dem der Nachbrenner zündet, in {@code (0, 1]}
 */
public record HotasThrottleMapper(float reverseDetent, float detentZone, float afterburner) {

    /**
     * Ausgewerteter Schub.
     *
     * @param forward     Vorwärtsschub in {@code [0, 1]}
     * @param reverse     Rückwärtsschub in {@code [0, 1]}
     * @param afterburner {@code true} über der Nachbrenner-Schwelle
     */
    public record Thrust(float forward, float reverse, boolean afterburner) {
    }

    /** Prüft die Wertebereiche. */
    public HotasThrottleMapper {
        if (!(detentZone >= 0.0f && reverseDetent - detentZone > -1.0f && reverseDetent + detentZone < 1.0f)
                || !(afterburner > 0.0f && afterburner <= 1.0f)) {
            throw new IllegalArgumentException("Ungültige Schubregler-Kalibrierung");
        }
    }

    /**
     * Wertet den Schubregler aus.
     *
     * @param raw Rohwert in {@code [-1, 1]}
     * @return Schub
     */
    public Thrust thrust(float raw) {
        float value = Float.isFinite(raw) ? Math.clamp(raw, -1.0f, 1.0f) : reverseDetent;
        float upper = reverseDetent + detentZone;
        float lower = reverseDetent - detentZone;
        float forward = value > upper ? (value - upper) / (1.0f - upper) : 0.0f;
        float reverse = value < lower ? (lower - value) / (lower + 1.0f) : 0.0f;
        return new Thrust(forward, reverse, forward >= afterburner);
    }

    /**
     * Bereinigt die Drehachse des Sticks (Seitenruder).
     *
     * @param raw      Rohwert in {@code [-1, 1]}
     * @param deadzone Totzone in {@code [0, 1)}
     * @return Seitenruder in {@code [-1, 1]}
     */
    public static float rudder(float raw, float deadzone) {
        float magnitude = Math.min(1.0f, Math.abs(raw));
        if (!(magnitude > deadzone)) {
            return 0.0f;
        }
        return Math.copySign((magnitude - deadzone) / (1.0f - deadzone), raw);
    }
}
