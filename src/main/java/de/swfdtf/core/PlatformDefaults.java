package de.swfdtf.core;

import java.util.Objects;
import java.util.Optional;

/**
 * Plattformabhängige Startwerte für Textgeschwindigkeit, Schriftgröße und Lautstärke ({@code #5593}).
 *
 * <p>Sie gelten nur beim Erststart, also solange keine Einstellungsdatei existiert. Maßgeblich ist ein registrierter
 * Dienst dieses Typs, sonst die Plattform eines registrierten {@link SafeAreaProvider}.</p>
 *
 * @param textSpeedCps Zeichen pro Sekunde
 * @param uiTextScale  globaler Schriftfaktor
 * @param masterVolume Gesamtlautstärke in {@code [0, 1]}
 * @param musicVolume  Musiklautstärke in {@code [0, 1]}
 * @param soundVolume  Effektlautstärke in {@code [0, 1]}
 * @param voiceVolume  Sprachlautstärke in {@code [0, 1]}
 */
public record PlatformDefaults(float textSpeedCps, float uiTextScale, float masterVolume, float musicVolume,
                               float soundVolume, float voiceVolume) {

    /** Desktop: entspricht den bisherigen Engine-Standardwerten. */
    public static final PlatformDefaults DESKTOP = new PlatformDefaults(40.0f, 1.0f, 1.0f, 0.8f, 0.9f, 1.0f);

    /** Mobilgeräte: größere Schrift, ruhigeres Tempo, leisere Musik für kleine Lautsprecher. */
    public static final PlatformDefaults MOBILE = new PlatformDefaults(35.0f, 1.25f, 1.0f, 0.6f, 0.8f, 1.0f);

    /**
     * Wählt die Startwerte zur Plattform.
     *
     * @param platform Plattformfamilie
     * @return {@link #MOBILE} für iOS und Android, sonst {@link #DESKTOP}
     */
    public static PlatformDefaults forPlatform(SafeAreaProvider.Platform platform) {
        Objects.requireNonNull(platform, "platform");
        return platform == SafeAreaProvider.Platform.DESKTOP ? DESKTOP : MOBILE;
    }

    /**
     * Ermittelt die Startwerte der laufenden Engine.
     *
     * @param api Engine-API
     * @return Startwerte oder leer, wenn weder Dienst noch Geräteprofil registriert ist
     */
    public static Optional<PlatformDefaults> resolve(EngineAPI api) {
        PlatformDefaults explicit = api.getService(PlatformDefaults.class);
        if (explicit != null) {
            return Optional.of(explicit);
        }
        SafeAreaProvider device = api.getService(SafeAreaProvider.class);
        return Optional.ofNullable(device).map(d -> forPlatform(d.profile().platform()));
    }
}
