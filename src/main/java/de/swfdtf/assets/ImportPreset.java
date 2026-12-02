package de.swfdtf.assets;

import java.util.Objects;

/**
 * Benannte Gruppe von Importeinstellungen, die über Glob-Regeln ({@link ImportPresetRules}) zugeordnet wird
 * ({@code #5632}).
 *
 * @param name Name des Presets ({@code [A-Za-z0-9_-]+})
 * @param settings die Einstellungen des Presets
 */
public record ImportPreset(String name, ImportSettings settings) {

    /**
     * Prüft den Namen.
     *
     * @param name Name des Presets
     * @param settings Einstellungen
     * @throws IllegalArgumentException bei ungültigem Namen
     */
    public ImportPreset {
        Objects.requireNonNull(settings, "settings");
        if (name == null || !name.matches("[A-Za-z0-9_-]+")) {
            throw new IllegalArgumentException("Ungültiger Preset-Name: " + name);
        }
    }
}
