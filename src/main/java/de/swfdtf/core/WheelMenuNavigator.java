package de.swfdtf.core;

/**
 * Menüführung mit dem Lenkrad ({@code #2550}): je 15° ein Schritt, die Federmitte rückt mit.
 */
public final class WheelMenuNavigator {

    private static final float STEP_DEGREES = 15.0f;

    private float center;

    /** Erzeugt die Navigation mit Mitte {@code 0}. */
    public WheelMenuNavigator() {
    }

    /**
     * Wertet den Lenkwinkel aus.
     *
     * @param wheelDegrees Winkel des Lenkrads
     * @return Menüschritte, positiv nach rechts
     */
    public int update(float wheelDegrees) {
        if (!Float.isFinite(wheelDegrees)) {
            return 0;
        }
        int steps = (int) ((wheelDegrees - center) / STEP_DEGREES);
        center += steps * STEP_DEGREES;
        return steps;
    }

    /**
     * Liefert die Mitte für den Federeffekt.
     *
     * @return Winkel in Grad
     */
    public float springCenterDegrees() {
        return center;
    }
}
