package de.swfdtf.ui;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.reflect.TypeToken;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Token-Editor für Studio-Themes ({@code #1289}): Farben, Abstände, Rundungen und Schriftgewichte mit sofortigem
 * Refresh über {@link UiThemeTokenSheet}, Speichern als JSON mit automatischer Kontrastprüfung.
 */
public final class ThemeTokenEditor {

    /**
     * Kontrastprüfung eines Farbpaars.
     *
     * @param foreground Token des Vordergrunds
     * @param background Token des Hintergrunds
     * @param ratio      WCAG-Verhältnis
     * @param required   Mindestverhältnis
     */
    public record Contrast(String foreground, String background, double ratio, double required) {
        /**
         * Prüft die Mindestanforderung.
         *
         * @return {@code true}, falls erfüllt
         */
        public boolean passes() {
            return ratio >= required;
        }
    }

    private static final String[][] PAIRS = {
            {"--text-primary", "--canvas-bg"}, {"--text-primary", "--panel-surface"},
            {"--text-primary", "--elevated"}, {"--text-muted", "--canvas-bg"},
            {"--text-muted", "--panel-surface"},
    };
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final String name;
    private final UiThemeTokenSheet sheet;
    private final Map<String, String> tokens = new LinkedHashMap<>();

    /**
     * Erzeugt einen Editor mit den Dark-Slate-Vorgaben.
     *
     * @param name  Theme-Name (Buchstaben, Ziffern, {@code -}, {@code _})
     * @param sheet Token-Blatt der Oberfläche
     */
    public ThemeTokenEditor(String name, UiThemeTokenSheet sheet) {
        if (!name.matches("[\\p{L}\\p{N}_-]+")) {
            throw new IllegalArgumentException("ungültiger Theme-Name: " + name);
        }
        this.name = name;
        this.sheet = sheet;
        tokens.putAll(defaults());
        apply();
    }

    /**
     * Liefert alle editierbaren Tokens mit Vorgabewerten.
     *
     * @return Token zu Wert
     */
    public static Map<String, String> defaults() {
        ThemePalette.ThemeVariant v = ThemePalette.ThemeVariant.DARK_SLATE;
        Map<String, String> map = new LinkedHashMap<>();
        map.put("--canvas-bg", v.canvasBg());
        map.put("--panel-surface", v.panelSurface());
        map.put("--panel-glass", v.panelGlass());
        map.put("--elevated", v.elevated());
        map.put("--border", v.border());
        map.put("--accent-idle", v.accentIdle());
        map.put("--accent-hover", v.accentHover());
        map.put("--active-selected", v.activeSelected());
        map.put("--text-primary", v.textPrimary());
        map.put("--text-muted", v.textMuted());
        map.put("--success", v.success());
        map.put("--warning", v.warning());
        map.put("--error", v.error());
        map.put("--spacing-small", "4");
        map.put("--spacing-medium", "8");
        map.put("--spacing-large", "16");
        map.put("--corner-radius", "8");
        map.put("--font-weight-regular", "400");
        map.put("--font-weight-bold", "700");
        return map;
    }

    /**
     * Liefert den aktuellen Token-Stand.
     *
     * @return unveränderliche Kopie
     */
    public Map<String, String> tokens() {
        return Map.copyOf(tokens);
    }

    /**
     * Ändert ein Token und aktualisiert die Oberfläche sofort.
     *
     * @param token bekanntes Token
     * @param value Farbe {@code #rrggbb[aa]} bzw. Zahl
     * @return {@code false}, falls Token unbekannt oder Wert ungültig
     */
    public boolean set(String token, String value) {
        String fallback = defaults().get(token);
        if (fallback == null || value == null || !(fallback.startsWith("#")
                ? value.matches("#[0-9a-fA-F]{6}([0-9a-fA-F]{2})?") : value.matches("\\d{1,4}(\\.\\d+)?"))) {
            return false;
        }
        tokens.put(token, value);
        apply();
        return true;
    }

    private void apply() {
        sheet.defineTheme(name, null, tokens);
        sheet.activate(name);
    }

    /**
     * Prüft die Kontrastpaare des Themes.
     *
     * @return Ergebnis je Paar (WCAG AA, 4,5:1)
     */
    public List<Contrast> contrasts() {
        List<Contrast> result = new ArrayList<>();
        for (String[] pair : PAIRS) {
            result.add(new Contrast(pair[0], pair[1], ThemePalette.contrastRatio(
                    tokens.get(pair[0]).substring(0, 7), tokens.get(pair[1]).substring(0, 7)), 4.5));
        }
        return result;
    }

    /**
     * Liefert das Standardverzeichnis {@code ~/.kagayaki/themes}.
     *
     * @return Verzeichnis
     */
    public static Path defaultDirectory() {
        return Path.of(System.getProperty("user.home"), ".kagayaki", "themes");
    }

    /**
     * Speichert das Theme und prüft dabei die Kontraste.
     *
     * @param directory Zielverzeichnis, üblicherweise {@link #defaultDirectory()}
     * @return nicht erfüllte Kontrastpaare
     * @throws IOException bei Schreibfehlern
     */
    public List<Contrast> save(Path directory) throws IOException {
        Files.createDirectories(directory);
        Files.writeString(directory.resolve(name + ".json"), GSON.toJson(tokens), StandardCharsets.UTF_8);
        return contrasts().stream().filter(c -> !c.passes()).toList();
    }

    /**
     * Lädt gespeicherte Token-Werte; unbekannte oder ungültige Einträge werden übergangen.
     *
     * @param directory Quellverzeichnis
     * @throws IOException bei Lesefehlern
     */
    public void load(Path directory) throws IOException {
        Map<String, String> stored = GSON.fromJson(
                Files.readString(directory.resolve(name + ".json"), StandardCharsets.UTF_8),
                new TypeToken<Map<String, String>>() { }.getType());
        stored.forEach(this::set);
    }

    /**
     * Baut das Bedienfeld: je Token ein Eingabefeld, Änderungen wirken sofort.
     *
     * @return Wurzelknoten
     */
    public UiNode createPanel() {
        VBox box = new VBox();
        tokens.forEach((token, value) -> {
            HBox row = new HBox();
            row.addChild(new TextWidget(token));
            TextInput input = new TextInput(value, entered -> set(token, entered));
            input.setId(token);
            row.addChild(input);
            box.addChild(row);
        });
        return box;
    }
}
