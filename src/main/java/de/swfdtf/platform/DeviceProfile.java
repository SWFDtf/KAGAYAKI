package de.swfdtf.platform;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Geräteprofil mit den Standardwerten, die beim automatischen Laden gelten ({@code #5452}).
 *
 * <p>Die Werte werden als Konfigurationsschlüssel geliefert und können über einen Abschnitt gleichen Namens in der
 * Projektkonfiguration überschrieben werden (siehe {@link DeviceProfileLoader}).</p>
 *
 * @param name              Profilname, z. B. {@code steamdeck} oder {@code desktop}
 * @param windowWidth       Fensterbreite in Pixeln
 * @param windowHeight      Fensterhöhe in Pixeln
 * @param fontScale         Schriftskalierung (1,0 = unverändert)
 * @param refreshRatesHz    wählbare Bildwiederholraten in aufsteigender Reihenfolge
 */
public record DeviceProfile(String name, int windowWidth, int windowHeight, float fontScale,
                            List<Integer> refreshRatesHz) {

    /** Profilname des Steam Decks. */
    public static final String STEAM_DECK_NAME = "steamdeck";

    /** Profilname ohne Gerätebesonderheiten. */
    public static final String DESKTOP_NAME = "desktop";

    /** Steam Deck: 1280×800, 25 % größere Schrift, 40-Hz-Option neben 60 Hz. */
    public static final DeviceProfile STEAM_DECK =
            new DeviceProfile(STEAM_DECK_NAME, 1280, 800, 1.25f, List.of(40, 60));

    /** Profilname einer Streaming-Sitzung. */
    public static final String REMOTE_NAME = "remote";

    /** Streaming-Sitzung: 35 % größere Schrift, damit Text die Videokompression übersteht. */
    public static final DeviceProfile REMOTE =
            new DeviceProfile(REMOTE_NAME, 1920, 1080, 1.35f, List.of(60));

    /** Standardprofil für Desktop-Rechner. */
    public static final DeviceProfile DESKTOP = new DeviceProfile(DESKTOP_NAME, 1920, 1080, 1.0f, List.of(60));

    /** Prüft die Werte und kopiert die Raten. */
    public DeviceProfile {
        Objects.requireNonNull(name, "name");
        if (name.isBlank() || windowWidth <= 0 || windowHeight <= 0 || !(fontScale > 0.0f)) {
            throw new IllegalArgumentException("Ungültiges Geräteprofil: " + name);
        }
        refreshRatesHz = List.copyOf(refreshRatesHz);
    }

    /**
     * Prüft, ob die Bildwiederholrate 40 Hz wählbar ist.
     *
     * @return {@code true}, wenn 40 Hz zu den Optionen gehört
     */
    public boolean supports40Hz() {
        return refreshRatesHz.contains(40);
    }

    /**
     * Liefert die Profilwerte als Konfigurationsschlüssel.
     *
     * @return Schlüssel {@code window.width}, {@code window.height}, {@code ui.font_scale},
     *         {@code display.refresh_options_hz}
     */
    public Map<String, String> toConfig() {
        StringBuilder rates = new StringBuilder();
        for (int hz : refreshRatesHz) {
            if (rates.length() > 0) {
                rates.append(',');
            }
            rates.append(hz);
        }
        return Map.of(
                "window.width", Integer.toString(windowWidth),
                "window.height", Integer.toString(windowHeight),
                "ui.font_scale", Float.toString(fontScale),
                "display.refresh_options_hz", rates.toString());
    }
}
