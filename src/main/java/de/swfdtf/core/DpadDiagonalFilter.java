package de.swfdtf.core;

/**
 * Macht aus einem schwammigen D-Pad- oder Stick-Vektor eine Numpad-Richtung; Diagonalen zählen nur in einem
 * Sektor um 45°, der mit der Strenge schmaler wird ({@code #2503}).
 */
public final class DpadDiagonalFilter {

    private final double halfAngleDegrees;

    /**
     * Erstellt einen Filter.
     *
     * @param diagonalStrictness {@code 0} = acht gleich breite Sektoren, {@code 1} = nur exakte Diagonalen
     */
    public DpadDiagonalFilter(float diagonalStrictness) {
        if (!(diagonalStrictness >= 0.0f && diagonalStrictness <= 1.0f)) {
            throw new IllegalArgumentException("diagonalStrictness muss in [0, 1] liegen: " + diagonalStrictness);
        }
        this.halfAngleDegrees = 22.5 * (1.0 - diagonalStrictness) + 1e-6;
    }

    /**
     * Bestimmt die Richtung.
     *
     * @param x rechts positiv
     * @param y oben positiv
     * @return Numpad-Richtung 1–9, 5 für neutral
     */
    public int toNumpad(float x, float y) {
        double ax = Math.abs(x);
        double ay = Math.abs(y);
        if (Math.hypot(ax, ay) < 0.5) {
            return 5;
        }
        double angle = Math.toDegrees(Math.atan2(ay, ax));
        boolean diagonal = Math.abs(angle - 45.0) <= halfAngleDegrees;
        boolean horizontal = diagonal || angle < 45.0;
        boolean vertical = diagonal || angle > 45.0;
        return MotionInputMatcher.numpadFromCardinals(
                horizontal && x < 0, horizontal && x > 0, vertical && y < 0, vertical && y > 0);
    }
}
