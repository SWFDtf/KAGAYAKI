package de.swfdtf.core;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Berechnet die wirksamen Konfigurationswerte für ein Ziel ({@code #5484}). Plattformabschnitte wie
 * {@code [platform.web]} überschreiben die Basiswerte; Schlüssel ohne Überschreibung bleiben unverändert.
 *
 * <p>Die Klasse arbeitet auf bereits geparsten Abschnitten. Das Einlesen aus {@code kagayaki.toml} ist nicht Teil
 * dieser Klasse.</p>
 */
public final class PlatformConfigMerger {

    private PlatformConfigMerger() {
    }

    /**
     * Liefert die Effektivwerte für eine Plattform.
     *
     * @param base     Basiswerte aus dem Hauptabschnitt
     * @param sections Plattformabschnitte, Schlüssel ist der Plattformname (z. B. {@code web}); darf leer sein
     * @param platform Zielplattform, z. B. {@code desktop} oder {@code web}
     * @return neue, unveränderliche Sicht mit den Effektivwerten in Schlüsselreihenfolge der Basis
     */
    public static Map<String, String> effective(
            Map<String, String> base,
            Map<String, Map<String, String>> sections,
            String platform) {
        Objects.requireNonNull(base, "base");
        Objects.requireNonNull(sections, "sections");
        Objects.requireNonNull(platform, "platform");
        Map<String, String> result = new LinkedHashMap<>(base);
        Map<String, String> override = sections.get(platform);
        if (override != null) {
            result.putAll(override);
        }
        return Map.copyOf(result);
    }
}
