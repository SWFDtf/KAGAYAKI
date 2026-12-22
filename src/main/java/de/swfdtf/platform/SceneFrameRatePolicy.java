package de.swfdtf.platform;

/**
 * Wahl der Bildrate je Szenentyp für die Android-Bildwiederholraten-Wahl ({@code #5474}) und die
 * ProMotion-Unterstützung unter iOS ({@code #5477}). Reine Logik; die Übergabe an {@code Surface.setFrameRate} bzw.
 * {@code preferredFrameRateRange} erfolgt über {@link FrameRateRequester}.
 *
 * <p><b>Nicht belegt:</b> Beide Abnahmen verlangen ein echtes 120-Hz-Android-Gerät bzw. ein ProMotion-iPhone mit
 * gemessenem Frame-Zähler. Diese Klasse prüft nur die Auswahl gegen simulierte Gerätefähigkeiten.</p>
 */
public final class SceneFrameRatePolicy {

    /** Standardrate für Dialogszenen. */
    public static final int DIALOGUE_HZ = 60;
    /** Mindestrate für Dialogszenen auf adaptiven Displays. */
    static final int DIALOGUE_MIN_HZ = 30;
    /** Rate für statische Szenen auf adaptiven Displays. */
    static final int STATIC_HZ = 10;

    /** Szenentyp, der die Bildrate bestimmt. */
    public enum Scene {
        /** Dialogszene mit Text, ohne Bewegung. */
        DIALOGUE,
        /** Übergang oder Animation. */
        ANIMATION,
        /** Standbild ohne Eingabe. */
        STATIC
    }

    /**
     * Bildratenbereich für {@code preferredFrameRateRange} (iOS).
     *
     * @param minimum   unterste zulässige Rate
     * @param maximum   oberste zulässige Rate
     * @param preferred bevorzugte Rate
     */
    public record FrameRateRange(int minimum, int maximum, int preferred) {

        /** Prüft die Reihenfolge {@code minimum <= preferred <= maximum} und positive Werte. */
        public FrameRateRange {
            if (minimum <= 0 || preferred < minimum || maximum < preferred) {
                throw new IllegalArgumentException("ungültiger Bildratenbereich: " + minimum + "/"
                        + preferred + "/" + maximum);
            }
        }
    }

    private SceneFrameRatePolicy() {
    }

    /**
     * Android: wählt die Rate für eine Szene aus den vom Display unterstützten Raten.
     *
     * <p>Dialogszenen erhalten 60 Hz, wenn das Display 60 Hz kann; sonst die kleinste Rate über 60 Hz. Animationen
     * erhalten die höchste unterstützte Rate.</p>
     *
     * @param scene        Szenentyp
     * @param supportedHz  unterstützte Raten des Displays, nicht leer
     * @return angeforderte Rate in Hz
     */
    public static float androidRateHz(Scene scene, float[] supportedHz) {
        if (supportedHz == null || supportedHz.length == 0) {
            throw new IllegalArgumentException("supportedHz darf nicht leer sein");
        }
        float max = Float.NEGATIVE_INFINITY;
        float dialogue = Float.NaN;
        for (float hz : supportedHz) {
            max = Math.max(max, hz);
            if (hz >= DIALOGUE_HZ && (Float.isNaN(dialogue) || hz < dialogue)) {
                dialogue = hz;
            }
        }
        return switch (scene) {
            case ANIMATION -> max;
            case DIALOGUE, STATIC -> Float.isNaN(dialogue) ? max : dialogue;
        };
    }

    /**
     * iOS: liefert den Bildratenbereich für eine Szene, begrenzt auf die Höchstrate des Displays.
     *
     * @param scene  Szenentyp
     * @param maxHz  höchste Rate des Displays (120 auf ProMotion, 60 sonst); muss positiv sein
     * @return Bereich für {@code preferredFrameRateRange}
     */
    public static FrameRateRange iosRange(Scene scene, int maxHz) {
        if (maxHz <= 0) {
            throw new IllegalArgumentException("maxHz muss positiv sein: " + maxHz);
        }
        return switch (scene) {
            case ANIMATION -> new FrameRateRange(maxHz, maxHz, maxHz);
            case DIALOGUE -> {
                int preferred = Math.min(DIALOGUE_HZ, maxHz);
                yield new FrameRateRange(Math.min(DIALOGUE_MIN_HZ, preferred), preferred, preferred);
            }
            case STATIC -> new FrameRateRange(Math.min(STATIC_HZ, maxHz), Math.min(STATIC_HZ, maxHz),
                    Math.min(STATIC_HZ, maxHz));
        };
    }
}
