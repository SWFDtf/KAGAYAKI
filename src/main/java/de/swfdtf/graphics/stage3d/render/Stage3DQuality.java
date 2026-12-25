package de.swfdtf.graphics.stage3d.render;

/**
 * Regelt Renderaufloesung und Schattenkarte der Buehne auf 60 Bilder je Sekunde. Gemessen wird der Abstand der
 * Bilder; weil VSync die Reserve verdeckt, wird nur selten wieder hochgestuft und nach einem Fehlversuch doppelt so
 * lange gewartet. Die Oberflaeche ist nicht betroffen.
 */
public final class Stage3DQuality {

    private static final float[] SCALES = {1f, 0.85f, 0.72f, 0.6f, 0.5f};
    private static final int[] SHADOWS = {2048, 1536, 1024, 1024, 512};
    private static final float WINDOW = 1f;
    /** Laengere Abstaende sind Laden oder Pause und zaehlen nicht. */
    private static final float GAP = 0.25f;
    private static final float TOO_SLOW = 1f / 54;
    private static final float FAST_ENOUGH = 1f / 58;
    private static final int UP_AFTER = 5;
    private static final int MAX_WAIT = 120;

    private int level;
    private float time;
    private int frames;
    private int good;
    private int wait = UP_AFTER;
    private int probation;
    private boolean settling;

    /** Beginnt in voller Aufloesung. */
    public Stage3DQuality() {
    }

    /**
     * Meldet ein gezeichnetes Bild.
     *
     * @param seconds Abstand zum vorigen Bild
     * @return {@code true}, wenn sich die Stufe geaendert hat
     */
    public boolean frame(float seconds) {
        if (seconds <= 0 || seconds > GAP) {
            time = 0;
            frames = 0;
            return false;
        }
        time += seconds;
        frames++;
        if (time < WINDOW) {
            return false;
        }
        float average = time / frames;
        time = 0;
        frames = 0;
        // Das Fenster nach einem Wechsel enthaelt das Anlegen der Ziele.
        if (settling) {
            settling = false;
            return false;
        }
        if (average > TOO_SLOW) {
            good = 0;
            if (level == SCALES.length - 1) {
                return false;
            }
            if (probation > 0) {
                wait = Math.min(wait * 2, MAX_WAIT);
                probation = 0;
            }
            level++;
            settling = true;
            return true;
        }
        probation = Math.max(0, probation - 1);
        good = average < FAST_ENOUGH ? good + 1 : 0;
        if (good < wait || level == 0) {
            return false;
        }
        level--;
        good = 0;
        probation = UP_AFTER;
        settling = true;
        return true;
    }

    /**
     * Anteil der Kantenlaenge, in dem die Buehne gerechnet wird.
     *
     * @return 0,5 bis 1
     */
    public float scale() {
        return SCALES[level];
    }

    /**
     * Kantenlaenge der Schattenkarte.
     *
     * @return 512 bis 2048
     */
    public int shadowSize() {
        return SHADOWS[level];
    }
}
