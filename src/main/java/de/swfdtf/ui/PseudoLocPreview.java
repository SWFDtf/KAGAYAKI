package de.swfdtf.ui;

/**
 * Pseudo-Lokalisierung der laufenden Vorschau im Studio ({@code #2752}): ändert nur die Anzeige von
 * {@link TextWidget} und {@link TextButton}, keine Dateien und keinen Spielstand.
 */
public final class PseudoLocPreview {

    /** Anzeigearten. */
    public enum Mode {
        /** Originaltext. */
        OFF,
        /** Akzente und 40 % länger. */
        EXPANDED,
        /** Rechts-nach-links erzwungen. */
        RTL
    }

    private static volatile Mode mode = Mode.OFF;
    private static volatile int revision;

    private PseudoLocPreview() {
    }

    /**
     * Aktuelle Art.
     *
     * @return Art
     */
    public static Mode mode() {
        return mode;
    }

    /**
     * Setzt die Art; Widgets bauen sich beim nächsten Bild neu auf.
     *
     * @param value Art
     */
    public static synchronized void setMode(Mode value) {
        mode = value;
        revision++;
    }

    /** Schaltet aus, erweitert und rechts-nach-links reihum. */
    public static void cycle() {
        setMode(Mode.values()[(mode.ordinal() + 1) % Mode.values().length]);
    }

    static int revision() {
        return revision;
    }

    static String apply(String text) {
        if (mode == Mode.OFF || text.isEmpty()) {
            return text;
        }
        return mode == Mode.EXPANDED ? "[" + PseudoLocaleStressMode.pseudo(text) : "\u202E" + text + "\u202C";
    }
}
