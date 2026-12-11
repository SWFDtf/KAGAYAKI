package de.swfdtf.ui;

import java.util.EnumMap;
import java.util.Map;
import java.util.Objects;

/**
 * Anker eines Kindes in einem {@link AnchorLayout} ({@code #1830}): Kanten und Mitten werden an die Safe-Zone oder
 * an ein Geschwister (per {@link UiNode#getId()}) gebunden, jeweils mit gemischtem Prozent- und DP-Offset.
 * Offsets zählen in Koordinatenrichtung (rechts/unten positiv); Prozentwerte beziehen sich auf die Safe-Zone.
 */
public final class AnchorConstraints {

    /** Kante oder Mitte eines Ziels bzw. des verankerten Kindes. */
    public enum Edge {
        /** Linke Kante. */
        LEFT,
        /** Waagerechte Mitte. */
        CENTER_X,
        /** Rechte Kante. */
        RIGHT,
        /** Obere Kante. */
        TOP,
        /** Senkrechte Mitte. */
        CENTER_Y,
        /** Untere Kante. */
        BOTTOM;

        boolean horizontal() {
            return ordinal() <= RIGHT.ordinal();
        }
    }

    /**
     * Gemischter Abstand.
     *
     * @param percent Anteil der Safe-Zone in Prozent
     * @param dp      dichteunabhängige Pixel
     */
    public record Offset(float percent, float dp) {

        /** Kein Abstand. */
        public static final Offset ZERO = new Offset(0.0f, 0.0f);

        /**
         * Reiner DP-Abstand.
         *
         * @param dp Pixel
         * @return Abstand
         */
        public static Offset dp(float dp) {
            return new Offset(0.0f, dp);
        }

        /**
         * Reiner Prozent-Abstand.
         *
         * @param percent Prozent
         * @return Abstand
         */
        public static Offset percent(float percent) {
            return new Offset(percent, 0.0f);
        }

        float resolve(float extent, float dpScale) {
            return extent * percent / 100.0f + dp * dpScale;
        }
    }

    /**
     * Ein einzelner Anker.
     *
     * @param siblingId  Geschwister-ID oder {@code null} für die Safe-Zone
     * @param targetEdge Kante des Ziels
     * @param offset     Abstand
     */
    public record Anchor(String siblingId, Edge targetEdge, Offset offset) {
        /** Prüft die Pflichtfelder. */
        public Anchor {
            Objects.requireNonNull(targetEdge, "targetEdge");
            Objects.requireNonNull(offset, "offset");
        }
    }

    private final Map<Edge, Anchor> anchors = new EnumMap<>(Edge.class);
    private Offset width;
    private Offset height;

    /** Erzeugt leere Constraints (Kind liegt oben links in der Safe-Zone). */
    public AnchorConstraints() {
    }

    /**
     * Verankert eine eigene Kante an der Safe-Zone.
     *
     * @param own    eigene Kante
     * @param target Zielkante gleicher Achse
     * @param offset Abstand
     * @return {@code this}
     */
    public AnchorConstraints toParent(Edge own, Edge target, Offset offset) {
        return put(own, new Anchor(null, target, offset));
    }

    /**
     * Verankert eine eigene Kante an einem Geschwister.
     *
     * @param own       eigene Kante
     * @param siblingId ID des Geschwisters
     * @param target    Zielkante gleicher Achse
     * @param offset    Abstand
     * @return {@code this}
     */
    public AnchorConstraints toSibling(Edge own, String siblingId, Edge target, Offset offset) {
        return put(own, new Anchor(Objects.requireNonNull(siblingId, "siblingId"), target, offset));
    }

    /**
     * Feste Größe; ohne Angabe gilt die gemessene Größe des Kindes. Zwei gegenüberliegende Anker haben Vorrang.
     *
     * @param newWidth  Breite oder {@code null}
     * @param newHeight Höhe oder {@code null}
     * @return {@code this}
     */
    public AnchorConstraints size(Offset newWidth, Offset newHeight) {
        this.width = newWidth;
        this.height = newHeight;
        return this;
    }

    private AnchorConstraints put(Edge own, Anchor anchor) {
        if (own.horizontal() != anchor.targetEdge().horizontal()) {
            throw new IllegalArgumentException("Achsen passen nicht: " + own + " -> " + anchor.targetEdge());
        }
        anchors.put(own, anchor);
        return this;
    }

    Map<Edge, Anchor> anchors() {
        return anchors;
    }

    Offset width() {
        return width;
    }

    Offset height() {
        return height;
    }
}
