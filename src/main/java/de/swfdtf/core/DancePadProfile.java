package de.swfdtf.core;

import java.util.EnumSet;
import java.util.Objects;
import java.util.Set;

/**
 * Tanzmatten-Slot mit vier oder acht Feldern ({@code #2564}): Gegenüberliegende Richtungen bleiben gleichzeitig aktiv,
 * es läuft also kein {@link SimultaneousOppositeCardinalFilter}.
 */
public final class DancePadProfile {

    /** Trittfelder. */
    public enum Panel {
        /** Links. */
        LEFT,
        /** Rechts. */
        RIGHT,
        /** Unten. */
        DOWN,
        /** Oben. */
        UP,
        /** Oben links. */
        UP_LEFT,
        /** Oben rechts. */
        UP_RIGHT,
        /** Unten links. */
        DOWN_LEFT,
        /** Unten rechts. */
        DOWN_RIGHT
    }

    private final int panelCount;
    private final EnumSet<Panel> active = EnumSet.noneOf(Panel.class);

    /**
     * Erzeugt die Instanz.
     *
     * @param panelCount 4 oder 8
     */
    public DancePadProfile(int panelCount) {
        if (panelCount != 4 && panelCount != 8) {
            throw new IllegalArgumentException("Nur 4 oder 8 Felder: " + panelCount);
        }
        this.panelCount = panelCount;
    }

    /**
     * Übernimmt die aktuell betretenen Felder. Diagonalfelder zählen nur auf der 8er-Matte.
     *
     * @param pressed betretene Felder
     */
    public void update(Set<Panel> pressed) {
        Objects.requireNonNull(pressed, "pressed");
        active.clear();
        for (Panel panel : pressed) {
            if (panel.ordinal() < panelCount) {
                active.add(panel);
            }
        }
    }

    /**
     * Liefert: ob es gerade betreten ist.
     *
     * @param panel Feld
     * @return ob es gerade betreten ist
     */
    public boolean isActive(Panel panel) {
        return active.contains(panel);
    }
}
