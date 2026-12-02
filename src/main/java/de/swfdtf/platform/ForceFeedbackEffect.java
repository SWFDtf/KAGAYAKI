package de.swfdtf.platform;

/**
 * Ein Force-Feedback-Effekt für Lenkräder und Joysticks ({@code #2440}): {@link ConstantForce}, {@link Spring},
 * {@link Damper}, {@link PeriodicSine} und {@link Ramp}. Jeder Effekt berechnet seine Kraft zum Zeitpunkt
 * {@code t} (Millisekunden seit Start) normiert auf {@code [-1.0, 1.0]}; die {@link Envelope} (Attack, Sustain,
 * Fade) skaliert die Stärke. Ungültige Werte (NaN, unendlich, außerhalb des Bereichs) werden niemals
 * weitergegeben, sondern sicher geklammert.
 */
public sealed interface ForceFeedbackEffect {

    /** Dauer eines Effekts, der erst per {@link ForceFeedbackDriver#stop(long)} endet. */
    long INFINITE = -1;

    /**
     * Hüllkurve eines Effekts: Anstieg (Attack), Plateau (Sustain), Abfall (Fade).
     *
     * @param attackLevel  Startstärke des Anstiegs in {@code [0, 1]}
     * @param attackMillis Dauer des Anstiegs in Millisekunden ({@code 0} = kein Anstieg)
     * @param fadeLevel    Endstärke des Abfalls in {@code [0, 1]}
     * @param fadeMillis   Dauer des Abfalls am Effektende in Millisekunden ({@code 0} = kein Abfall)
     */
    record Envelope(double attackLevel, long attackMillis, double fadeLevel, long fadeMillis) {

        /** Hüllkurve ohne Anstieg und Abfall. */
        public static final Envelope NONE = new Envelope(1.0, 0, 1.0, 0);

        /**
         * Klammert Pegel auf {@code [0, 1]} und negative Dauern auf {@code 0}.
         *
         * @param attackLevel  Startstärke
         * @param attackMillis Anstiegsdauer
         * @param fadeLevel    Endstärke
         * @param fadeMillis   Abfalldauer
         */
        public Envelope {
            attackLevel = clampUnit(attackLevel);
            fadeLevel = clampUnit(fadeLevel);
            attackMillis = Math.max(0, attackMillis);
            fadeMillis = Math.max(0, fadeMillis);
        }

        /**
         * Berechnet den Skalierungsfaktor der Hüllkurve.
         *
         * @param elapsedMillis  Zeit seit Effektstart
         * @param durationMillis Effektdauer oder {@link ForceFeedbackEffect#INFINITE}
         * @return Faktor in {@code [0, 1]}
         */
        public double gain(long elapsedMillis, long durationMillis) {
            long t = Math.max(0, elapsedMillis);
            double gain = 1.0;
            if (attackMillis > 0 && t < attackMillis) {
                gain = attackLevel + (1.0 - attackLevel) * t / attackMillis;
            }
            if (durationMillis != INFINITE && fadeMillis > 0) {
                long fadeStart = Math.max(0, durationMillis - fadeMillis);
                if (t > fadeStart) {
                    long into = Math.min(t - fadeStart, fadeMillis);
                    double fade = 1.0 + (fadeLevel - 1.0) * into / fadeMillis;
                    gain = Math.min(gain, fade);
                }
            }
            return clampUnit(gain);
        }
    }

    /**
     * Liefert die Effektdauer.
     *
     * @return Millisekunden oder {@link #INFINITE}
     */
    long durationMillis();

    /**
     * Liefert die Hüllkurve.
     *
     * @return Hüllkurve
     */
    Envelope envelope();

    /**
     * Berechnet die Kraft ohne Hüllkurve.
     *
     * @param elapsedMillis Zeit seit Start
     * @param position      Achsposition in {@code [-1, 1]} (nur für Federn)
     * @param velocity      Achsgeschwindigkeit in Einheiten/s (nur für Dämpfer)
     * @return Rohkraft (kann außerhalb von {@code [-1, 1]} liegen)
     */
    double rawForce(long elapsedMillis, double position, double velocity);

    /**
     * Berechnet die endgültige, geklammerte Kraft inklusive Hüllkurve.
     *
     * @param elapsedMillis Zeit seit Start
     * @param position      Achsposition
     * @param velocity      Achsgeschwindigkeit
     * @return Kraft in {@code [-1.0, 1.0]} (NaN wird zu {@code 0})
     */
    default double force(long elapsedMillis, double position, double velocity) {
        double raw = rawForce(elapsedMillis, position, velocity);
        return clamp(raw * envelope().gain(elapsedMillis, durationMillis()));
    }

    /**
     * Klammert auf {@code [-1.0, 1.0]}; NaN wird zu {@code 0}.
     *
     * @param value Wert
     * @return geklammerter Wert
     */
    static double clamp(double value) {
        if (Double.isNaN(value)) {
            return 0.0;
        }
        return Math.max(-1.0, Math.min(1.0, value));
    }

    private static double clampUnit(double value) {
        return Double.isNaN(value) ? 0.0 : Math.max(0.0, Math.min(1.0, value));
    }

    /**
     * Konstante Kraft.
     *
     * @param level          Stärke (wird beim Auswerten geklammert)
     * @param durationMillis Dauer
     * @param envelope       Hüllkurve
     */
    record ConstantForce(double level, long durationMillis, Envelope envelope) implements ForceFeedbackEffect {
        @Override
        public double rawForce(long elapsedMillis, double position, double velocity) {
            return level;
        }
    }

    /**
     * Federkraft zur Mittelstellung, mit Totzone.
     *
     * @param coefficient    Federkonstante (Kraft je Auslenkung)
     * @param deadBand       Totzone um die Mitte
     * @param center         Mittelstellung
     * @param durationMillis Dauer
     * @param envelope       Hüllkurve
     */
    record Spring(double coefficient, double deadBand, double center, long durationMillis, Envelope envelope)
            implements ForceFeedbackEffect {
        @Override
        public double rawForce(long elapsedMillis, double position, double velocity) {
            double offset = position - center;
            double dead = Math.abs(deadBand);
            if (Math.abs(offset) <= dead) {
                return 0.0;
            }
            return -coefficient * (offset - Math.signum(offset) * dead);
        }
    }

    /**
     * Dämpfung proportional zur Geschwindigkeit.
     *
     * @param coefficient    Dämpfungskonstante
     * @param durationMillis Dauer
     * @param envelope       Hüllkurve
     */
    record Damper(double coefficient, long durationMillis, Envelope envelope) implements ForceFeedbackEffect {
        @Override
        public double rawForce(long elapsedMillis, double position, double velocity) {
            return -coefficient * velocity;
        }
    }

    /**
     * Sinusschwingung.
     *
     * @param magnitude      Amplitude
     * @param offset         Gleichanteil
     * @param phaseDegrees   Startphase in Grad
     * @param periodMillis   Periodendauer (muss positiv sein, sonst Kraft {@code offset})
     * @param durationMillis Dauer
     * @param envelope       Hüllkurve
     */
    record PeriodicSine(double magnitude, double offset, double phaseDegrees, long periodMillis,
                        long durationMillis, Envelope envelope) implements ForceFeedbackEffect {
        @Override
        public double rawForce(long elapsedMillis, double position, double velocity) {
            if (periodMillis <= 0) {
                return offset;
            }
            double cycles = (double) elapsedMillis / periodMillis + phaseDegrees / 360.0;
            double sine = Math.sin(2.0 * Math.PI * cycles);
            return offset + magnitude * envelope.gain(elapsedMillis, durationMillis) * sine;
        }

        @Override
        public double force(long elapsedMillis, double position, double velocity) {
            return ForceFeedbackEffect.clamp(rawForce(elapsedMillis, position, velocity));
        }
    }

    /**
     * Linearer Verlauf von {@code start} nach {@code end} über die Effektdauer.
     *
     * @param start          Stärke am Anfang
     * @param end            Stärke am Ende
     * @param durationMillis Dauer (muss positiv sein)
     * @param envelope       Hüllkurve
     */
    record Ramp(double start, double end, long durationMillis, Envelope envelope)
            implements ForceFeedbackEffect {
        @Override
        public double rawForce(long elapsedMillis, double position, double velocity) {
            if (durationMillis <= 0) {
                return start;
            }
            double fraction = Math.max(0.0, Math.min(1.0, (double) elapsedMillis / durationMillis));
            return start + (end - start) * fraction;
        }
    }
}
