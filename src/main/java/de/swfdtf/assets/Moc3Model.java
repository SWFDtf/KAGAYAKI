package de.swfdtf.assets;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Aus einem Live2D-Cubism-Modell ({@code .moc3} und optional {@code model3.json}) extrahierte Metadaten
 * ({@code #5636}).
 *
 * @param formatVersion Versionsbyte der moc3-Datei (1 = Cubism 3.0 … 5 = Cubism 5.0)
 * @param cubismVersion lesbare Cubism-Version, z. B. {@code 4.0}
 * @param parameters vollständige Parameterliste in Dateireihenfolge
 * @param parts Part-IDs
 * @param drawables Drawable-(Art-Mesh-)IDs in Dateireihenfolge
 * @param mocFile Dateiname der moc3 laut {@code model3.json} (leer ohne model3)
 * @param textures Texturdateien laut {@code model3.json}
 */
public record Moc3Model(int formatVersion, String cubismVersion, List<Parameter> parameters, List<String> parts,
        List<String> drawables, String mocFile, List<String> textures) {

    /**
     * Ein Cubism-Parameter.
     *
     * @param id Parameter-ID, z. B. {@code ParamAngleX}
     * @param min Minimalwert
     * @param max Maximalwert
     * @param defaultValue Standardwert
     */
    public record Parameter(String id, float min, float max, float defaultValue) {
    }

    /**
     * Kopiert die Listen.
     *
     * @param formatVersion Versionsbyte
     * @param cubismVersion Cubism-Version
     * @param parameters Parameter
     * @param parts Parts
     * @param drawables Drawables
     * @param mocFile moc3-Dateiname
     * @param textures Texturen
     */
    public Moc3Model {
        parameters = List.copyOf(parameters);
        parts = List.copyOf(parts);
        drawables = List.copyOf(drawables);
        textures = List.copyOf(textures);
    }

    /**
     * Erzeugt die flachen Einstellungswerte für die {@code .vmeta} (Schlüssel wie {@code parameter.0.id}).
     *
     * @return sortierte Einstellungen
     */
    public ImportSettings toSettings() {
        Map<String, String> values = new TreeMap<>();
        values.put("cubism.version", cubismVersion);
        values.put("moc3.format", Integer.toString(formatVersion));
        if (!mocFile.isEmpty()) {
            values.put("moc.file", mocFile);
        }
        values.put("parameters.count", Integer.toString(parameters.size()));
        for (int i = 0; i < parameters.size(); i++) {
            Parameter p = parameters.get(i);
            values.put("parameter." + i + ".id", p.id());
            values.put("parameter." + i + ".min", Float.toString(p.min()));
            values.put("parameter." + i + ".max", Float.toString(p.max()));
            values.put("parameter." + i + ".default", Float.toString(p.defaultValue()));
        }
        values.put("parts.count", Integer.toString(parts.size()));
        for (int i = 0; i < parts.size(); i++) {
            values.put("part." + i, parts.get(i));
        }
        values.put("drawables.count", Integer.toString(drawables.size()));
        for (int i = 0; i < drawables.size(); i++) {
            values.put("drawable." + i, drawables.get(i));
        }
        values.put("textures.count", Integer.toString(textures.size()));
        for (int i = 0; i < textures.size(); i++) {
            values.put("texture." + i, textures.get(i));
        }
        return ImportSettings.of(values);
    }

    /**
     * Schreibt die extrahierten Werte in eine Sidecar (bestehende Schlüssel gleichen Namens werden ersetzt, übrige
     * Einstellungen bleiben).
     *
     * @param meta bisheriger Sidecar-Inhalt
     * @return neue Sidecar mit denselben GUID und Importer-ID
     */
    public AssetMeta applyTo(AssetMeta meta) {
        Map<String, String> merged = new TreeMap<>(meta.settings().asMap());
        merged.keySet().removeIf(key -> key.startsWith("parameter.") || key.startsWith("part.")
                || key.startsWith("drawable.") || key.startsWith("texture."));
        merged.putAll(toSettings().asMap());
        return new AssetMeta(meta.guid(), meta.importerId(), ImportSettings.of(merged));
    }
}
