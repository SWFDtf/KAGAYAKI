package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Zielauswahl mit AoE-Geometrie und Freund-Feind-Filter ({@code #4040}).
 *
 * <p>Der Ursprung ist die Position des Handelnden (Kegel, Linie, Reihe, Spalte) bzw. das Zentrum (Kreis). Der
 * Ursprungs-Teilnehmer selbst wird nie ausgewählt. Der Freund-Feind-Filter bezieht sich auf das Team des Handelnden.
 * Kegel ({@link Shape#CONE}) nutzt den vollen Öffnungswinkel in Grad; Linien ({@link Shape#LINE_PIERCE}) verwenden
 * den Radius als Länge und die Breite als Gesamtbreite.
 */
public final class TargetSelector {

    /** Geometrische Form der Auswahl. */
    public enum Shape {
        /** Genau ein benanntes Ziel. */
        SINGLE_TARGET,
        /** Alle Gegner ohne Geometrie. */
        ALL_ENEMIES,
        /** Alle Einheiten mit gleicher Zeile (y-Koordinate). */
        ROW,
        /** Alle Einheiten mit gleicher Spalte (x-Koordinate). */
        COLUMN,
        /** Alle Einheiten innerhalb des Radius um den Ursprung. */
        CIRCLE,
        /** Alle Einheiten innerhalb von Radius und Öffnungswinkel. */
        CONE,
        /** Alle Einheiten entlang einer Linie der Länge {@code radius} und Breite {@code width}. */
        LINE_PIERCE
    }

    /** Freund-Feind-Filter relativ zum Team des Handelnden. */
    public enum Relation {
        /** Nur Teams ungleich dem Handelnden. */
        ENEMIES,
        /** Nur das Team des Handelnden. */
        ALLIES,
        /** Keine Einschränkung. */
        ANY
    }

    /**
     * Teilnehmer mit Position auf dem Spielfeld.
     *
     * @param id   eindeutige ID
     * @param team Team-Nummer
     * @param x    X-Koordinate
     * @param y    Y-Koordinate
     */
    public record Unit(String id, int team, double x, double y) {
        /** Prüft die Komponenten. */
        public Unit {
            Objects.requireNonNull(id, "id");
        }
    }

    /**
     * Auswahlparameter.
     *
     * @param shape       Form
     * @param targetId    benanntes Ziel für {@link Shape#SINGLE_TARGET}, sonst {@code null}
     * @param radius      Radius bzw. Länge ({@code >= 0})
     * @param angleDegrees voller Öffnungswinkel für {@link Shape#CONE} in Grad ({@code 0..360})
     * @param width       Gesamtbreite für {@link Shape#LINE_PIERCE} ({@code >= 0})
     * @param relation    Freund-Feind-Filter
     */
    public record Query(Shape shape, String targetId, double radius, double angleDegrees, double width,
                        Relation relation) {
        /** Prüft die Komponenten. */
        public Query {
            Objects.requireNonNull(shape, "shape");
            Objects.requireNonNull(relation, "relation");
            if (radius < 0.0 || width < 0.0 || angleDegrees < 0.0 || angleDegrees > 360.0) {
                throw new IllegalArgumentException("Ungültige Auswahlparameter");
            }
        }
    }

    private TargetSelector() {
        // Nur statische Hilfsmethoden.
    }

    /**
     * Wählt die Einheiten aus, die zu {@code query} passen.
     *
     * @param query  Auswahlparameter
     * @param origin Handelnder bzw. Zentrum des Effekts
     * @param dirX   X-Komponente der Blickrichtung (Kegel, Linie; wird normiert)
     * @param dirY   Y-Komponente der Blickrichtung
     * @param units  alle Teilnehmer auf dem Feld
     * @return ausgewählte Einheiten in Eingabereihenfolge
     */
    public static List<Unit> select(Query query, Unit origin, double dirX, double dirY, List<Unit> units) {
        Objects.requireNonNull(query, "query");
        Objects.requireNonNull(origin, "origin");
        List<Unit> out = new ArrayList<>();
        double length = Math.hypot(dirX, dirY);
        boolean directional = query.shape() == Shape.CONE || query.shape() == Shape.LINE_PIERCE;
        if (directional && !(length > 0.0)) {
            throw new IllegalArgumentException("Blickrichtung darf nicht null sein");
        }
        for (Unit unit : units) {
            if (unit.id().equals(origin.id()) || !matchesRelation(query.relation(), origin, unit)) {
                continue;
            }
            if (matchesShape(query, origin, unit, dirX / length, dirY / length)) {
                out.add(unit);
            }
        }
        return List.copyOf(out);
    }

    private static boolean matchesShape(Query query, Unit origin, Unit unit, double dx, double dy) {
        double vx = unit.x() - origin.x();
        double vy = unit.y() - origin.y();
        double dist = Math.hypot(vx, vy);
        return switch (query.shape()) {
            case SINGLE_TARGET -> unit.id().equals(query.targetId());
            case ALL_ENEMIES -> true;
            case ROW -> unit.y() == origin.y();
            case COLUMN -> unit.x() == origin.x();
            case CIRCLE -> dist <= query.radius();
            case CONE -> dist > 0.0 && dist <= query.radius()
                    && (vx * dx + vy * dy) / dist >= Math.cos(Math.toRadians(query.angleDegrees()) / 2.0);
            case LINE_PIERCE -> {
                double along = vx * dx + vy * dy;
                double across = Math.abs(vx * dy - vy * dx);
                yield along > 0.0 && along <= query.radius() && across <= query.width() / 2.0;
            }
        };
    }

    private static boolean matchesRelation(Relation relation, Unit origin, Unit unit) {
        return switch (relation) {
            case ENEMIES -> unit.team() != origin.team();
            case ALLIES -> unit.team() == origin.team();
            case ANY -> true;
        };
    }
}
