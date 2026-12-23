package de.swfdtf.ui;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Magnetische Einrastkanten und Kacheln für frei positionierte Studio-Fenster ({@code #1339}). Alle Rechnungen sind
 * ganzzahlig auf den sichtbaren Außenrahmen; eingerastete Kanten liegen exakt aufeinander.
 */
public final class WindowSnapGrid {

    /** Standard-Toleranz in Pixeln. */
    public static final int TOLERANCE = 8;

    private static final int NONE = Integer.MAX_VALUE;

    /** Fensterkante. */
    public enum Edge {
        /** Links. */
        LEFT,
        /** Oben. */
        TOP,
        /** Rechts. */
        RIGHT,
        /** Unten. */
        BOTTOM
    }

    /**
     * Ergebnis des Einrastens.
     *
     * @param rect          neues Außenrechteck
     * @param hiddenBorders Kanten, an denen das bewegte Fenster keinen Rahmen zeichnet, weil der Nachbar ihn stellt
     */
    public record Snap(DockLayoutEngine.PixelRect rect, Set<Edge> hiddenBorders) {
    }

    private WindowSnapGrid() {
    }

    /**
     * Rastet ein bewegtes Fenster an Nachbarn und Arbeitsbereich ein; die Größe bleibt gleich.
     *
     * @param moving   bewegtes Fenster
     * @param others   übrige Fenster
     * @param workArea Arbeitsbereich des Monitors
     * @return eingerastete Lage
     */
    public static Snap snap(DockLayoutEngine.PixelRect moving, List<DockLayoutEngine.PixelRect> others,
            DockLayoutEngine.PixelRect workArea) {
        int dx = best(NONE, workArea.x() - moving.x());
        dx = best(dx, right(workArea) - right(moving));
        int dy = best(NONE, workArea.y() - moving.y());
        dy = best(dy, bottom(workArea) - bottom(moving));
        for (DockLayoutEngine.PixelRect other : others) {
            if (near(moving.y(), bottom(moving), other.y(), bottom(other))) {
                dx = best(dx, right(other) - moving.x());
                dx = best(dx, other.x() - right(moving));
                dx = best(dx, other.x() - moving.x());
                dx = best(dx, right(other) - right(moving));
            }
            if (near(moving.x(), right(moving), other.x(), right(other))) {
                dy = best(dy, bottom(other) - moving.y());
                dy = best(dy, other.y() - bottom(moving));
                dy = best(dy, other.y() - moving.y());
                dy = best(dy, bottom(other) - bottom(moving));
            }
        }
        int x = moving.x() + (dx == NONE ? 0 : dx);
        int y = moving.y() + (dy == NONE ? 0 : dy);
        DockLayoutEngine.PixelRect rect = new DockLayoutEngine.PixelRect(x, y, moving.width(), moving.height());
        return new Snap(rect, sharedEdges(rect, others));
    }

    /**
     * Liefert die linke oder rechte Hälfte des Arbeitsbereichs; bei ungerader Breite erhält die rechte Hälfte das
     * zusätzliche Pixel, sodass keine Lücke entsteht.
     *
     * @param workArea Arbeitsbereich
     * @param side     {@link Edge#LEFT} oder {@link Edge#RIGHT}
     * @return Rechteck
     */
    public static DockLayoutEngine.PixelRect tile(DockLayoutEngine.PixelRect workArea, Edge side) {
        int half = workArea.width() / 2;
        return switch (side) {
            case LEFT -> new DockLayoutEngine.PixelRect(workArea.x(), workArea.y(), half, workArea.height());
            case RIGHT -> new DockLayoutEngine.PixelRect(workArea.x() + half, workArea.y(),
                    workArea.width() - half, workArea.height());
            default -> throw new IllegalArgumentException("Nur LEFT oder RIGHT");
        };
    }

    /**
     * Liefert die Kanten, die bündig an einem Nachbarn anliegen.
     *
     * @param rect   Fenster
     * @param others übrige Fenster
     * @return Kanten
     */
    public static Set<Edge> sharedEdges(DockLayoutEngine.PixelRect rect, List<DockLayoutEngine.PixelRect> others) {
        Set<Edge> edges = EnumSet.noneOf(Edge.class);
        for (DockLayoutEngine.PixelRect other : others) {
            boolean besideY = rect.y() < bottom(other) && other.y() < bottom(rect);
            boolean besideX = rect.x() < right(other) && other.x() < right(rect);
            if (besideY && rect.x() == right(other)) {
                edges.add(Edge.LEFT);
            }
            if (besideY && right(rect) == other.x()) {
                edges.add(Edge.RIGHT);
            }
            if (besideX && rect.y() == bottom(other)) {
                edges.add(Edge.TOP);
            }
            if (besideX && bottom(rect) == other.y()) {
                edges.add(Edge.BOTTOM);
            }
        }
        return edges;
    }

    private static int best(int current, int candidate) {
        if (Math.abs(candidate) > TOLERANCE) {
            return current;
        }
        return current == NONE || Math.abs(candidate) < Math.abs(current) ? candidate : current;
    }

    private static boolean near(int a0, int a1, int b0, int b1) {
        return a0 <= b1 + TOLERANCE && b0 <= a1 + TOLERANCE;
    }

    private static int right(DockLayoutEngine.PixelRect r) {
        return r.x() + r.width();
    }

    private static int bottom(DockLayoutEngine.PixelRect r) {
        return r.y() + r.height();
    }
}
