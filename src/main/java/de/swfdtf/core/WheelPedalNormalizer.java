package de.swfdtf.core;

/**
 * Normalisierung von Lenkrad, Gas-, Brems- und Kupplungspedal ({@code #2482}).
 */
public final class WheelPedalNormalizer {

    /**
     * Kalibrierung eines Pedals oder einer Achse. Bei invertierten Pedalen ist {@code released > pressed}.
     *
     * @param released Rohwert in Ruhestellung
     * @param pressed  Rohwert bei Vollausschlag
     */
    public record Pedal(float released, float pressed) {

        /** Prüft die Kalibrierung. */
        public Pedal {
            if (!Float.isFinite(released) || !Float.isFinite(pressed) || released == pressed) {
                throw new IllegalArgumentException("Ungültige Pedal-Kalibrierung: " + released + "/" + pressed);
            }
        }

        /**
         * Normiert einen Rohwert.
         *
         * @param raw Rohwert
         * @return Weg in {@code [0, 1]}
         */
        public float normalize(float raw) {
            float travel = (raw - released) / (pressed - released);
            return Float.isNaN(travel) ? 0.0f : Math.clamp(travel, 0.0f, 1.0f);
        }
    }

    /**
     * Gas und Bremse.
     *
     * @param throttle Gas in {@code [0, 1]}
     * @param brake    Bremse in {@code [0, 1]}
     */
    public record Pedals(float throttle, float brake) {
    }

    private WheelPedalNormalizer() {
    }

    /**
     * Zerlegt eine kombinierte Pedalachse: positiv ist Gas, negativ Bremse.
     *
     * @param axis Achse in {@code [-1, 1]}
     * @return Gas und Bremse
     */
    public static Pedals splitCombined(float axis) {
        float value = Float.isFinite(axis) ? Math.clamp(axis, -1.0f, 1.0f) : 0.0f;
        return new Pedals(Math.max(0.0f, value), Math.max(0.0f, -value));
    }

    /**
     * Rechnet die Lenkachse in einen Winkel um.
     *
     * @param axis          Achse in {@code [-1, 1]}
     * @param rotationRange Drehbereich des Lenkrads in Grad, z. B. 900
     * @return Lenkwinkel in Grad, positiv nach rechts
     */
    public static float steeringDegrees(float axis, float rotationRange) {
        float value = Float.isFinite(axis) ? Math.clamp(axis, -1.0f, 1.0f) : 0.0f;
        return value * rotationRange * 0.5f;
    }
}
