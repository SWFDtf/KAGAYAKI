package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.List;

/**
 * Formationsbewegung mehrerer Begleiter um einen Anführer ({@code #1097}).
 *
 * <p>Slots liegen im Bezugssystem des Anführers ({@code back}: hinter ihm, {@code side}: rechts von ihm bei
 * Bildschirmkoordinaten). Die Formation dreht sich starr mit dem Bewegungsvektor; Abstände zwischen den Slots
 * bleiben damit erhalten.</p>
 */
public final class FormationMovement2D {

    /**
     * Anker-Slot relativ zum Anführer.
     *
     * @param back Abstand nach hinten
     * @param side seitlicher Versatz
     */
    public record Slot(double back, double side) {
    }

    /**
     * Zustand eines Begleiters.
     *
     * @param x       Position X
     * @param y       Position Y
     * @param heading Ausrichtung in rad
     */
    public record Pose(double x, double y, double heading) {
    }

    private final List<Slot> slots;
    private double heading;

    /**
     * Erzeugt eine Formation.
     *
     * @param slots          Slots
     * @param initialHeading Ausrichtung in rad, solange der Anführer steht
     */
    public FormationMovement2D(List<Slot> slots, double initialHeading) {
        this.slots = List.copyOf(slots);
        this.heading = initialHeading;
    }

    /**
     * Keil hinter dem Anführer, abwechselnd links und rechts.
     *
     * @param count   Begleiter
     * @param spacing Reihen- und Seitenabstand
     * @return Slots
     */
    public static List<Slot> wedge(int count, double spacing) {
        List<Slot> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            int rank = i / 2 + 1;
            out.add(new Slot(rank * spacing, (i % 2 == 0 ? -rank : rank) * spacing));
        }
        return out;
    }

    /**
     * Gleichmäßiger Kreis um den Anführer.
     *
     * @param count  Begleiter
     * @param radius Radius
     * @return Slots
     */
    public static List<Slot> circle(int count, double radius) {
        List<Slot> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            double a = 2.0 * Math.PI * i / count;
            out.add(new Slot(Math.cos(a) * radius, Math.sin(a) * radius));
        }
        return out;
    }

    /**
     * Eskorte in Zweierreihen neben und hinter dem Anführer.
     *
     * @param count   Begleiter
     * @param spacing Abstand
     * @return Slots
     */
    public static List<Slot> escort(int count, double spacing) {
        List<Slot> out = new ArrayList<>(count);
        for (int i = 0; i < count; i++) {
            out.add(new Slot(i / 2 * spacing, i % 2 == 0 ? -spacing : spacing));
        }
        return out;
    }

    /**
     * Berechnet die Posen der Begleiter.
     *
     * @param leaderX  Anführer X
     * @param leaderY  Anführer Y
     * @param leaderVx Geschwindigkeit X
     * @param leaderVy Geschwindigkeit Y
     * @return Posen in Slot-Reihenfolge
     */
    public List<Pose> update(double leaderX, double leaderY, double leaderVx, double leaderVy) {
        if (Math.hypot(leaderVx, leaderVy) > 1.0e-9) {
            heading = Math.atan2(leaderVy, leaderVx);
        }
        double cos = Math.cos(heading);
        double sin = Math.sin(heading);
        List<Pose> out = new ArrayList<>(slots.size());
        for (Slot s : slots) {
            out.add(new Pose(leaderX - s.back() * cos - s.side() * sin,
                    leaderY - s.back() * sin + s.side() * cos, heading));
        }
        return out;
    }
}
