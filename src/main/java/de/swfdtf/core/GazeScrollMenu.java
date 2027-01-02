package de.swfdtf.core;

import java.util.Objects;

/**
 * Auswahl der Dwell-Aktion über ein kleines Menü ({@code #2548}). Im Modus {@link Mode#SCROLL} verschiebt die
 * senkrechte Blickposition die Liste, statt zu klicken.
 */
public final class GazeScrollMenu {

    /** Wählbare Aktionen. */
    public enum Mode {
        /** Linksklick. */
        LEFT_CLICK,
        /** Rechtsklick. */
        RIGHT_CLICK,
        /** Doppelklick. */
        DOUBLE_CLICK,
        /** Blickgesteuertes Scrollen. */
        SCROLL
    }

    private static final float EDGE_FRACTION = 0.25f;
    private static final float PIXELS_PER_SECOND = 600.0f;

    private Mode mode = Mode.LEFT_CLICK;

    /** Erzeugt das Menü mit Linksklick als Vorgabe. */
    public GazeScrollMenu() {
    }

    /**
     * Wählt die Aktion.
     *
     * @param selected gewählte Aktion
     */
    public void select(Mode selected) {
        mode = Objects.requireNonNull(selected, "selected");
    }

    /**
     * Liefert: gewählte Aktion.
     *
     * @return gewählte Aktion
     */
    public Mode mode() {
        return mode;
    }

    /**
     * Liefert: Scroll-Strecke in Pixeln: negativ am oberen Rand, positiv am unteren, sonst {@code 0}.
     *
     * @param gazeY      Blickposition
     * @param viewTop    Oberkante der Liste
     * @param viewHeight Höhe der Liste
     * @param dtSeconds  Zeit seit dem letzten Aufruf
     * @return Scroll-Strecke in Pixeln: negativ am oberen Rand, positiv am unteren, sonst {@code 0}
     */
    public float scrollDelta(float gazeY, float viewTop, float viewHeight, double dtSeconds) {
        if (mode != Mode.SCROLL || !(viewHeight > 0.0f) || !(dtSeconds > 0.0)) {
            return 0.0f;
        }
        float local = (gazeY - viewTop) / viewHeight;
        if (!(local >= 0.0f && local <= 1.0f)) {
            return 0.0f;
        }
        float strength = local < EDGE_FRACTION ? -(EDGE_FRACTION - local) / EDGE_FRACTION
                : local > 1.0f - EDGE_FRACTION ? (local - 1.0f + EDGE_FRACTION) / EDGE_FRACTION : 0.0f;
        return strength * PIXELS_PER_SECOND * (float) dtSeconds;
    }
}
