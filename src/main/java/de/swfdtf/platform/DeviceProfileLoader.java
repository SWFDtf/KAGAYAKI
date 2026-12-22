package de.swfdtf.platform;

import de.swfdtf.core.PlatformConfigMerger;

import java.util.Map;
import java.util.Objects;

/**
 * Lädt beim Start automatisch das zum Gerät passende Profil ({@code #5452}).
 *
 * <p>Die wirksame Konfiguration entsteht in drei Schichten: Basiswerte, Standardwerte des erkannten Profils
 * ({@link DeviceProfile#toConfig()}) und zuletzt der gleichnamige Abschnitt der Projektkonfiguration
 * (z. B. {@code [platform.steamdeck]}), der die Profilstandards überschreibt.</p>
 */
public final class DeviceProfileLoader {

    private DeviceProfileLoader() {
    }

    /**
     * Ergebnis des Ladens.
     *
     * @param profile   erkanntes Profil
     * @param effective wirksame Konfigurationswerte
     */
    public record Loaded(DeviceProfile profile, Map<String, String> effective) {
    }

    /**
     * Erkennt das Profil und führt die Konfiguration zusammen.
     *
     * @param env      Umgebungsvariablen
     * @param dmi      DMI-Zugriff
     * @param base     Basiswerte der Projektkonfiguration
     * @param sections Plattformabschnitte der Projektkonfiguration, Schlüssel ist der Profilname
     * @return erkanntes Profil und wirksame Werte
     */
    public static Loaded load(Map<String, String> env, DeviceProfileSelector.Dmi dmi, Map<String, String> base,
                              Map<String, Map<String, String>> sections) {
        Objects.requireNonNull(base, "base");
        Objects.requireNonNull(sections, "sections");
        DeviceProfile profile = DeviceProfileSelector.select(env, dmi);
        Map<String, String> withProfile = PlatformConfigMerger.effective(base,
                Map.of(profile.name(), profile.toConfig()), profile.name());
        return new Loaded(profile, PlatformConfigMerger.effective(withProfile, sections, profile.name()));
    }

    /**
     * Lädt das Profil für den laufenden Prozess ohne Projektkonfiguration.
     *
     * @return erkanntes Profil und dessen Werte
     */
    public static Loaded loadForCurrentProcess() {
        return load(System.getenv(), DeviceProfileSelector.Dmi.system(), Map.of(), Map.of());
    }

    /**
     * Gibt den Namen des automatisch geladenen Profils aus.
     *
     * @param args ohne Bedeutung
     */
    public static void main(String[] args) {
        System.out.println(loadForCurrentProcess().profile().name());
    }
}
