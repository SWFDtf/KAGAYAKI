package de.swfdtf.narrative;

import java.util.Objects;

/**
 * Änderung einer Beziehungsachse in Festkomma-Einheiten ({@code #4223}). Ein Punkt entspricht
 * {@link RelationshipGraph#UNITS_PER_POINT} Einheiten; Werte werden als {@code long} addiert, daher entsteht beim
 * Vor- und Zurückspulen kein Rundungs- oder Drift-Fehler.
 *
 * @param from   Quellcharakter (wer empfindet)
 * @param to     Zielcharakter (für wen)
 * @param axis   Achse
 * @param amount Änderung in Festkomma-Einheiten
 */
public record RelationDelta(CharacterId from, CharacterId to, RelationAxis axis, long amount) {

    /** Prüft die Komponenten. */
    public RelationDelta {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        Objects.requireNonNull(axis, "axis");
        if (from.equals(to)) {
            throw new IllegalArgumentException("Selbstbeziehung nicht erlaubt: " + from);
        }
    }

    /**
     * Erzeugt eine Änderung aus Punkten; die Quantisierung auf Festkomma-Einheiten erfolgt einmalig und
     * deterministisch ({@link Math#round(double)}).
     *
     * @param from   Quellcharakter
     * @param to     Zielcharakter
     * @param axis   Achse
     * @param points Änderung in Punkten
     * @return Änderung
     */
    public static RelationDelta ofPoints(CharacterId from, CharacterId to, RelationAxis axis, double points) {
        if (!Double.isFinite(points)) {
            throw new IllegalArgumentException("points muss endlich sein: " + points);
        }
        return new RelationDelta(from, to, axis, Math.round(points * RelationshipGraph.UNITS_PER_POINT));
    }
}
