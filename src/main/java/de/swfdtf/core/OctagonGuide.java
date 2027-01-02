package de.swfdtf.core;

/**
 * Meldet, wann der Stick eine der 45°-Achsen überquert, damit ein 5-ms-Tick vibriert ({@code #2534}).
 */
public final class OctagonGuide {

    /** Dauer des Ticks in Millisekunden. */
    public static final int TICK_MILLIS = 5;

    private static final float MIN_MAGNITUDE = 0.5f;

    private boolean enabled = true;
    private int sector = -1;

    /** Erzeugt die eingeschaltete Führung. */
    public OctagonGuide() {
    }

    /**
     * Schaltet die Führung.
     *
     * @param value eingeschaltet
     */
    public void setEnabled(boolean value) {
        enabled = value;
        sector = -1;
    }

    /**
     * Wertet die Stellung aus.
     *
     * @param x Stick X
     * @param y Stick Y
     * @return ob gerade eine Achse überquert wurde
     */
    public boolean update(float x, float y) {
        if (!enabled || !(Math.hypot(x, y) >= MIN_MAGNITUDE)) {
            sector = -1;
            return false;
        }
        int now = Math.floorMod((int) Math.floor(Math.atan2(y, x) / (Math.PI / 4.0)), 8);
        boolean crossed = sector >= 0 && now != sector;
        sector = now;
        return crossed;
    }
}
