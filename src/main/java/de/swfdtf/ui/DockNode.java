package de.swfdtf.ui;

import java.util.Objects;

/**
 * Knoten des binären BSP-Docking-Baums ({@code #1222}): entweder eine Teilung {@link SplitNode} mit genau zwei
 * Kindern oder ein Blatt {@link TabWellNode} mit Reitern.
 */
public abstract sealed class DockNode permits SplitNode, TabWellNode {

    private final String id;

    /**
     * Erzeugt einen Knoten.
     *
     * @param id eindeutige Knoten-ID
     */
    protected DockNode(String id) {
        this.id = Objects.requireNonNull(id, "id");
        if (id.isBlank()) {
            throw new IllegalArgumentException("id darf nicht leer sein");
        }
    }

    /**
     * Liefert die Knoten-ID.
     *
     * @return ID
     */
    public final String id() {
        return id;
    }

    /**
     * Minimale Breite des Teilbaums in Pixeln.
     *
     * @param splitterThickness Dicke der Splitter-Griffe
     * @return Mindestbreite
     */
    public abstract int minWidth(int splitterThickness);

    /**
     * Minimale Höhe des Teilbaums in Pixeln.
     *
     * @param splitterThickness Dicke der Splitter-Griffe
     * @return Mindesthöhe
     */
    public abstract int minHeight(int splitterThickness);

    /**
     * Liefert die Tiefe des Teilbaums (Blatt = 0).
     *
     * @return Tiefe
     */
    public abstract int depth();
}
