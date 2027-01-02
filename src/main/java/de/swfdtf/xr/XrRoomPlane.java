package de.swfdtf.xr;

import java.util.Objects;

/**
 * Erkannte ebene Raumfläche aus dem Szenenverständnis (Boden, Tisch, Wand, Decke) ({@code #6064}).
 *
 * @param id          eindeutige Kennung der Fläche
 * @param kind        Flächenart
 * @param centerX     Mittelpunkt X in Metern
 * @param centerY     Mittelpunkt Y in Metern
 * @param centerZ     Mittelpunkt Z in Metern
 * @param widthMeters Ausdehnung entlang X in Metern (&gt; 0)
 * @param depthMeters Ausdehnung entlang Z in Metern (&gt; 0)
 * @param normalX     Normale X
 * @param normalY     Normale Y
 * @param normalZ     Normale Z
 */
public record XrRoomPlane(String id, Kind kind, float centerX, float centerY, float centerZ,
                          float widthMeters, float depthMeters,
                          float normalX, float normalY, float normalZ) {

    /** Art einer erkannten Raumfläche. */
    public enum Kind {
        /** Bodenfläche. */
        FLOOR,
        /** Waagerechte Ablage oder Tischfläche. */
        TABLE,
        /** Senkrechte Wandfläche. */
        WALL,
        /** Deckenfläche. */
        CEILING
    }

    /**
     * Prüft die Flächenparameter.
     *
     * @param id          Kennung (nicht leer)
     * @param kind        Flächenart
     * @param centerX     Mittelpunkt X
     * @param centerY     Mittelpunkt Y
     * @param centerZ     Mittelpunkt Z
     * @param widthMeters Breite (&gt; 0)
     * @param depthMeters Tiefe (&gt; 0)
     * @param normalX     Normale X
     * @param normalY     Normale Y
     * @param normalZ     Normale Z
     * @throws IllegalArgumentException bei ungültigen Maßen oder leerer Kennung
     */
    public XrRoomPlane {
        Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("Flächenkennung darf nicht leer sein");
        }
        Objects.requireNonNull(kind, "kind");
        if (!(widthMeters > 0.0f) || !(depthMeters > 0.0f)) {
            throw new IllegalArgumentException("Flächenmaße müssen positiv sein");
        }
        if (!Float.isFinite(centerX) || !Float.isFinite(centerY) || !Float.isFinite(centerZ)
                || !Float.isFinite(normalX) || !Float.isFinite(normalY) || !Float.isFinite(normalZ)) {
            throw new IllegalArgumentException("Koordinaten und Normalen müssen endlich sein");
        }
    }

    /**
     * Gibt an, ob die Fläche als waagerechte Standfläche (Boden oder Tisch) taugt.
     *
     * @return {@code true} für nach oben zeigende Boden- oder Tischflächen
     */
    public boolean isHorizontalSupport() {
        return (kind == Kind.FLOOR || kind == Kind.TABLE) && normalY > 0.8f;
    }

    /**
     * Prüft, ob die XZ-Position innerhalb der Flächengrenzen liegt.
     *
     * @param x Zielkoordinate X
     * @param z Zielkoordinate Z
     * @return {@code true}, wenn innerhalb der Fläche
     */
    public boolean containsXZ(float x, float z) {
        return Math.abs(x - centerX) <= widthMeters * 0.5f
                && Math.abs(z - centerZ) <= depthMeters * 0.5f;
    }
}
