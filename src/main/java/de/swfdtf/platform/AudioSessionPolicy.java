package de.swfdtf.platform;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Konfigurierbare iOS-Audiositzungs-Kategorie ({@code #5475}).
 *
 * <p>Die Kategorie wird aus den wirksamen Plattformwerten gelesen (Schlüssel {@value #CONFIG_KEY}, Werte
 * {@code ambient} oder {@code playback}; Standard {@code playback}). Nach iOS-Regel verstummt nur die Kategorie
 * {@link Category#AMBIENT} beim Umlegen des Stummschalters, {@link Category#PLAYBACK} spielt weiter.</p>
 *
 * <p><b>Nicht belegt:</b> Die Abnahme verlangt, dass Musik auf einem echten iPhone beim Umlegen des Schalters
 * verstummt. Die Konfiguration landet über {@code tools.IosProjectGenerator} in der iOS-Hülle
 * ({@code AVAudioSession} und {@code navigator.audioSession}); ein Testgerät mit Stummschalter fehlt.</p>
 */
public final class AudioSessionPolicy {

    /** Konfigurationsschlüssel im Abschnitt {@code [platform.ios]} bzw. in den Basiswerten. */
    public static final String CONFIG_KEY = "audio_session";

    /** Audiositzungs-Kategorie von {@code AVAudioSession}. */
    public enum Category {
        /** Respektiert den Stummschalter; mischt sich mit fremder Audioausgabe. */
        AMBIENT,
        /** Ignoriert den Stummschalter; für Spielmusik mit eigener Audioausgabe. */
        PLAYBACK
    }

    private AudioSessionPolicy() {
    }

    /**
     * Liest die Kategorie aus den wirksamen Plattformwerten.
     *
     * @param effective wirksame Plattformwerte, z. B. das Ergebnis von {@code core.PlatformConfigMerger}
     * @return Kategorie, Standard {@link Category#PLAYBACK}
     * @throws IllegalArgumentException bei unbekanntem Wert
     */
    public static Category fromConfig(Map<String, String> effective) {
        Objects.requireNonNull(effective, "effective");
        String value = effective.get(CONFIG_KEY);
        if (value == null || value.isBlank()) {
            return Category.PLAYBACK;
        }
        return switch (value.trim().toLowerCase(Locale.ROOT)) {
            case "ambient" -> Category.AMBIENT;
            case "playback" -> Category.PLAYBACK;
            default -> throw new IllegalArgumentException(CONFIG_KEY + " ist unbekannt: " + value);
        };
    }

    /**
     * Ob die Musik bei gegebener Kategorie und Schalterstellung hörbar bleibt.
     *
     * @param category      Kategorie der Audiositzung
     * @param muteSwitchOn  {@code true}, wenn der Stummschalter umgelegt ist
     * @return {@code false}, wenn die Ambient-Kategorie den Stummschalter respektiert
     */
    public static boolean musicAudible(Category category, boolean muteSwitchOn) {
        return !(category == Category.AMBIENT && muteSwitchOn);
    }
}
