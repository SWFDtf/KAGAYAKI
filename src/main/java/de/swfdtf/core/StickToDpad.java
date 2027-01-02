package de.swfdtf.core;

/**
 * Stick als 4- oder 8-Wege-Steuerkreuz mit einstellbarer Diagonalbreite ({@code #2532}).
 *
 * @param diagonalAngle Breite des Diagonal-Sektors in Grad, 0 für vier Wege, sonst 30 bis 60
 * @param threshold     Mindestausschlag
 */
public record StickToDpad(float diagonalAngle, float threshold) {

    /** Begrenzt die Diagonalbreite. */
    public StickToDpad {
        diagonalAngle = diagonalAngle <= 0.0f ? 0.0f : Math.clamp(diagonalAngle, 30.0f, 60.0f);
    }

    /**
     * Wandelt eine Stellung um.
     *
     * @param x rechts positiv
     * @param y oben positiv
     * @return Numpad-Richtung, 5 für neutral
     */
    public int toNumpad(float x, float y) {
        if (Math.hypot(x, y) < threshold) {
            return 5;
        }
        double angle = Math.toDegrees(Math.atan2(Math.abs(y), Math.abs(x)));
        boolean diagonal = diagonalAngle > 0.0f && Math.abs(angle - 45.0) <= diagonalAngle / 2.0 + 1e-4;
        boolean horizontal = diagonal || angle <= 45.0;
        boolean vertical = diagonal || angle > 45.0;
        return MotionInputMatcher.numpadFromCardinals(
                horizontal && x < 0, horizontal && x > 0, vertical && y < 0, vertical && y > 0);
    }
}
