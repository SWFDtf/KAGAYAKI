package de.swfdtf.core;

/**
 * Mischt Yaw (Lenkrad) und Roll (Steuerhorn) zur horizontalen Drehung ({@code #2545}).
 */
public final class GyroRollYawMix {

    private float mix;

    /**
     * Erzeugt die Instanz.
     *
     * @param mix {@code 0} = nur Yaw, {@code 1} = nur Roll
     */
    public GyroRollYawMix(float mix) {
        setMix(mix);
    }

    /**
     * Legt die Mischung fest.
     *
     * @param mix Anteil von Roll in {@code [0, 1]}
     */
    public void setMix(float mix) {
        if (!(mix >= 0.0f && mix <= 1.0f)) {
            throw new IllegalArgumentException("Mischung muss in [0, 1] liegen: " + mix);
        }
        this.mix = mix;
    }

    /**
     * Liefert: Anteil von Roll.
     *
     * @return Anteil von Roll
     */
    public float mix() {
        return mix;
    }

    /**
     * Liefert: horizontale Drehung in Grad.
     *
     * @param yawDegrees  Drehung um die Hochachse
     * @param rollDegrees Kippen um die Blickachse
     * @return horizontale Drehung in Grad
     */
    public float horizontal(float yawDegrees, float rollDegrees) {
        return (1.0f - mix) * yawDegrees + mix * rollDegrees;
    }
}
