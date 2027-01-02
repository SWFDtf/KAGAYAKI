package de.swfdtf.core;

/**
 * Rhythmus-Gitarre ({@code #2565}): fünf Bünde, Anschlagleiste in beide Richtungen mit Entprellung, Whammy und
 * Neigungssensor für Star Power.
 */
public final class StrumFretMapper {

    /** Anschlagrichtung. */
    public enum Strum {
        /** Kein neuer Anschlag. */
        NONE,
        /** Aufschlag. */
        UP,
        /** Abschlag. */
        DOWN
    }

    /** Standard-Entprellzeit in Millisekunden. */
    public static final long DEFAULT_DEBOUNCE_MS = 20L;

    /** Neigung, ab der Star Power auslöst. */
    public static final float TILT_STAR_POWER = 0.7f;

    private final long debounceMs;
    private boolean upHeld;
    private boolean downHeld;
    private long lastUpMs = Long.MIN_VALUE / 2;
    private long lastDownMs = Long.MIN_VALUE / 2;

    /** Erzeugt einen Mapper mit Standard-Entprellung. */
    public StrumFretMapper() {
        this(DEFAULT_DEBOUNCE_MS);
    }

    /**
     * Erzeugt die Instanz.
     *
     * @param debounceMs Zeit, in der ein erneutes Schließen derselben Richtung als Prellen gilt
     */
    public StrumFretMapper(long debounceMs) {
        this.debounceMs = Math.max(0L, debounceMs);
    }

    /**
     * Liefert: neuer Anschlag oder {@link Strum#NONE}.
     *
     * @param up     Leiste oben
     * @param down   Leiste unten
     * @param timeMs monotone Zeit
     * @return neuer Anschlag oder {@link Strum#NONE}
     */
    public Strum strum(boolean up, boolean down, long timeMs) {
        Strum result = Strum.NONE;
        if (up && !upHeld && timeMs - lastUpMs >= debounceMs) {
            result = Strum.UP;
        }
        if (down && !downHeld && timeMs - lastDownMs >= debounceMs) {
            result = Strum.DOWN;
        }
        if (up || upHeld) {
            lastUpMs = timeMs;
        }
        if (down || downHeld) {
            lastDownMs = timeMs;
        }
        upHeld = up;
        downHeld = down;
        return result;
    }

    /**
     * Liefert: Bitmaske der gegriffenen Bünde, Bit 0 = Grün.
     *
     * @param green  Bund 1
     * @param red    Bund 2
     * @param yellow Bund 3
     * @param blue   Bund 4
     * @param orange Bund 5
     * @return Bitmaske der gegriffenen Bünde, Bit 0 = Grün
     */
    public static int frets(boolean green, boolean red, boolean yellow, boolean blue, boolean orange) {
        return (green ? 1 : 0) | (red ? 2 : 0) | (yellow ? 4 : 0) | (blue ? 8 : 0) | (orange ? 16 : 0);
    }

    /**
     * Liefert: Wert in {@code [0, 1]}.
     *
     * @param rawAxis Whammy-Achse, Ruhe {@code -1}
     * @return Wert in {@code [0, 1]}
     */
    public static float whammy(float rawAxis) {
        return Float.isNaN(rawAxis) ? 0.0f : Math.max(0.0f, Math.min(1.0f, (rawAxis + 1.0f) * 0.5f));
    }

    /**
     * Liefert: ob Star Power auslöst.
     *
     * @param tilt Neigungssensor, {@code 1} = Hals senkrecht
     * @return ob Star Power auslöst
     */
    public static boolean starPower(float tilt) {
        return tilt >= TILT_STAR_POWER;
    }
}
