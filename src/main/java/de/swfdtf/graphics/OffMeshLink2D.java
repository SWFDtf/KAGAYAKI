package de.swfdtf.graphics;

/**
 * Gerichtete Spezialkante eines NavMeshs ({@code #1141}).
 *
 * @param startX Absprung X
 * @param startY Absprung Y
 * @param endX Landung X
 * @param endY Landung Y
 * @param state Bewegungs-State, der beim Erreichen des Startpunkts gilt
 */
public record OffMeshLink2D(double startX, double startY, double endX, double endY, State state) {

    /** Bewegungs-States. */
    public enum State {
        /** Normales Gehen. */
        WALK,
        /** Sprung. */
        JUMP,
        /** Leiter. */
        CLIMB,
        /** Teleport (ohne Laufweg). */
        TELEPORT
    }

    /**
     * Wegkosten.
     *
     * @return Länge, beim Teleport {@code 0}
     */
    public double cost() {
        return state == State.TELEPORT ? 0.0 : Math.hypot(endX - startX, endY - startY);
    }
}
