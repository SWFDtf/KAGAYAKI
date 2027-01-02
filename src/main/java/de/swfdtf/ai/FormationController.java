package de.swfdtf.ai;

import java.util.Objects;
import java.util.function.UnaryOperator;

/**
 * Formationen relativ zu einem Führungs-Agenten ({@code #4469}). Die Ebene ist x/z; Richtung {@code 0} zeigt nach +x.
 */
public final class FormationController {

    /** Formationsarten. */
    public enum Shape {
        /** Keil. */
        WEDGE,
        /** Linie quer zur Laufrichtung. */
        LINE,
        /** Kolonne hintereinander. */
        COLUMN,
        /** Kreis um den Führenden. */
        CIRCLE
    }

    /**
     * Punkt in der Ebene.
     *
     * @param x x
     * @param z z
     */
    public record Point(double x, double z) {
    }

    private final Shape shape;
    private final double spacing;
    private final UnaryOperator<Point> terrain;

    /**
     * Formation.
     *
     * @param shape   Art
     * @param spacing Abstand der Plätze
     * @param terrain Projektion eines Platzes auf begehbares Gelände, etwa über {@code NavMeshIndex.closestPoint}
     */
    public FormationController(Shape shape, double spacing, UnaryOperator<Point> terrain) {
        this.shape = Objects.requireNonNull(shape, "shape");
        if (!(spacing > 0)) {
            throw new IllegalArgumentException("spacing must be positive");
        }
        this.spacing = spacing;
        this.terrain = Objects.requireNonNull(terrain, "terrain");
    }

    /**
     * Platz eines Folgers.
     *
     * @param follower  Folger ab {@code 0}
     * @param followers Anzahl der Folger
     * @param leader    Position des Führenden
     * @param heading   Laufrichtung in Radiant
     * @return Platz auf dem Gelände
     */
    public Point slot(int follower, int followers, Point leader, double heading) {
        Objects.checkIndex(follower, followers);
        int rank = follower / 2 + 1;
        double side = follower % 2 == 0 ? 1 : -1;
        double back;
        double left;
        switch (shape) {
            case WEDGE -> {
                back = rank * spacing;
                left = side * rank * spacing;
            }
            case LINE -> {
                back = 0;
                left = side * rank * spacing;
            }
            case COLUMN -> {
                back = (follower + 1) * spacing;
                left = 0;
            }
            default -> {
                double angle = 2 * Math.PI * follower / followers;
                back = spacing * StrictMath.cos(angle);
                left = spacing * StrictMath.sin(angle);
            }
        }
        double fx = StrictMath.cos(heading);
        double fz = StrictMath.sin(heading);
        return terrain.apply(new Point(leader.x() - back * fx - left * fz, leader.z() - back * fz + left * fx));
    }

    /**
     * Bewegt einen Folger auf seinen Platz: Er läuft das Tempo des Platzes und holt zusätzlich den Rückstand auf.
     * Innere Plätze werden so in Kurven langsamer, äußere schneller.
     *
     * @param position    jetzige Position
     * @param slotBefore  Platz im letzten Schritt
     * @param slotNow     Platz jetzt
     * @param maxSpeed    Höchsttempo
     * @param dt          Schrittweite
     * @return neue Position
     */
    public Point follow(Point position, Point slotBefore, Point slotNow, double maxSpeed, double dt) {
        double dx = slotNow.x() - slotBefore.x() + (slotNow.x() - position.x()) * 0.2;
        double dz = slotNow.z() - slotBefore.z() + (slotNow.z() - position.z()) * 0.2;
        double length = Math.hypot(dx, dz);
        double limit = maxSpeed * dt;
        double scale = length > limit ? limit / length : 1;
        return new Point(position.x() + dx * scale, position.z() + dz * scale);
    }
}
