package de.swfdtf.assets;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.regex.Pattern;

/**
 * Glob-basierte Zuordnung von {@link ImportPreset}s zu Asset-Pfaden ({@code #5632}).
 *
 * <p>Regeln wie {@code assets/bg/** -> preset:background} werden in Definitionsreihenfolge ausgewertet; passen
 * mehrere Regeln, überschreiben spätere Presets schlüsselweise frühere. Zuletzt überschreiben die Werte der
 * {@code .vmeta}-Sidecar ({@link AssetMeta#settings()}) gezielt einzelne Schlüssel. Ein neu angelegtes Asset mit leerer
 * {@code .vmeta} erhält damit automatisch genau die Einstellungen seines Presets; Änderungen am Preset ändern den
 * Einstellungs-Hash und lösen deshalb in der {@link AssetImportPipeline} einen Reimport aus.</p>
 *
 * <p>Glob-Syntax über Pfade mit {@code /}: {@code *} (innerhalb eines Segments), {@code **} (über Segmente
 * hinweg; {@code a/**} passt auf alles unterhalb von {@code a}, {@code **}{@code /x} auch auf {@code x} an der Wurzel)
 * und {@code ?}.</p>
 *
 * <p>Textformat ({@link #parse(String)}): Zeilen {@code preset.<name>.<schlüssel> = <wert>},
 * {@code rule <glob> -> preset:<name>} (auch mit Pfeil {@code →}) und {@code #}-Kommentare.</p>
 */
public final class ImportPresetRules {

    private final Map<String, ImportPreset> presets = new LinkedHashMap<>();
    private final List<Rule> rules = new ArrayList<>();

    private record Rule(String glob, Pattern pattern, String preset) {
    }

    /** Erzeugt einen leeren Regelsatz. */
    public ImportPresetRules() {
    }

    /**
     * Parst einen Regelsatz aus Text.
     *
     * @param text Textformat (siehe Klassenbeschreibung)
     * @return Regelsatz
     * @throws IllegalArgumentException bei Syntaxfehlern oder Regeln auf unbekannte Presets
     */
    public static ImportPresetRules parse(String text) {
        Map<String, Map<String, String>> values = new LinkedHashMap<>();
        List<String[]> ruleLines = new ArrayList<>();
        int lineNo = 0;
        for (String raw : text.split("\\R", -1)) {
            lineNo++;
            String line = raw.strip();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            if (line.startsWith("preset.")) {
                int eq = line.indexOf('=');
                String path = eq < 0 ? "" : line.substring("preset.".length(), eq).strip();
                int dot = path.indexOf('.');
                if (eq < 0 || dot <= 0 || dot == path.length() - 1) {
                    throw new IllegalArgumentException("Zeile " + lineNo + ": preset.<name>.<schlüssel> = <wert>");
                }
                values.computeIfAbsent(path.substring(0, dot), k -> new TreeMap<>())
                        .put(path.substring(dot + 1), line.substring(eq + 1).strip());
            } else if (line.startsWith("rule ")) {
                String body = line.substring(5).strip();
                String[] sides = body.split("\\s*(->|→)\\s*", 2);
                if (sides.length != 2 || !sides[1].startsWith("preset:")) {
                    throw new IllegalArgumentException("Zeile " + lineNo + ": rule <glob> -> preset:<name>");
                }
                ruleLines.add(new String[] {sides[0], sides[1].substring("preset:".length()).strip()});
            } else {
                throw new IllegalArgumentException("Zeile " + lineNo + ": unbekannte Anweisung '" + line + "'");
            }
        }
        ImportPresetRules result = new ImportPresetRules();
        for (Map.Entry<String, Map<String, String>> preset : values.entrySet()) {
            result.definePreset(new ImportPreset(preset.getKey(), ImportSettings.of(preset.getValue())));
        }
        for (String[] rule : ruleLines) {
            result.addRule(rule[0], rule[1]);
        }
        return result;
    }

    /**
     * Definiert (oder ersetzt) ein Preset.
     *
     * @param preset Preset
     */
    public void definePreset(ImportPreset preset) {
        presets.put(preset.name(), Objects.requireNonNull(preset, "preset"));
    }

    /**
     * Fügt eine Regel hinzu.
     *
     * @param glob Glob-Muster auf relativen Pfaden mit {@code /}
     * @param presetName Name eines definierten Presets
     * @throws IllegalArgumentException wenn das Preset nicht definiert ist
     */
    public void addRule(String glob, String presetName) {
        if (!presets.containsKey(presetName)) {
            throw new IllegalArgumentException("Unbekanntes Preset: " + presetName);
        }
        rules.add(new Rule(glob, Pattern.compile(globToRegex(glob)), presetName));
    }

    /**
     * Liefert die Namen aller auf den Pfad passenden Presets in Regelreihenfolge.
     *
     * @param relativePath relativer Pfad (Trenner {@code /} oder {@code \})
     * @return Presetnamen (ohne Duplikate)
     */
    public List<String> matchingPresets(String relativePath) {
        String normalized = relativePath.replace('\\', '/');
        List<String> names = new ArrayList<>();
        for (Rule rule : rules) {
            if (rule.pattern().matcher(normalized).matches()) {
                names.remove(rule.preset());
                names.add(rule.preset());
            }
        }
        return Collections.unmodifiableList(names);
    }

    /**
     * Berechnet die wirksamen Einstellungen: Presets der passenden Regeln, darüber die expliziten
     * {@code .vmeta}-Werte.
     *
     * @param relativePath relativer Asset-Pfad
     * @param metaSettings Einstellungen aus der {@code .vmeta}
     * @return wirksame Einstellungen
     */
    public ImportSettings effective(String relativePath, ImportSettings metaSettings) {
        Map<String, String> merged = new TreeMap<>();
        for (String name : matchingPresets(relativePath)) {
            merged.putAll(presets.get(name).settings().asMap());
        }
        merged.putAll(metaSettings.asMap());
        return ImportSettings.of(merged);
    }

    /**
     * Berechnet die wirksamen Einstellungen für eine Sidecar.
     *
     * @param relativePath relativer Asset-Pfad
     * @param meta Sidecar-Inhalt
     * @return wirksame Einstellungen
     */
    public ImportSettings effective(String relativePath, AssetMeta meta) {
        return effective(relativePath, meta.settings());
    }

    /**
     * Liefert die Anzahl der Regeln.
     *
     * @return Regelanzahl
     */
    public int ruleCount() {
        return rules.size();
    }

    static String globToRegex(String glob) {
        StringBuilder regex = new StringBuilder();
        int i = 0;
        while (i < glob.length()) {
            char c = glob.charAt(i);
            if (c == '*') {
                if (i + 1 < glob.length() && glob.charAt(i + 1) == '*') {
                    boolean slashAfter = i + 2 < glob.length() && glob.charAt(i + 2) == '/';
                    regex.append(slashAfter ? "(?:.*/)?" : ".*");
                    i += slashAfter ? 3 : 2;
                } else {
                    regex.append("[^/]*");
                    i++;
                }
            } else if (c == '?') {
                regex.append("[^/]");
                i++;
            } else {
                regex.append(Pattern.quote(String.valueOf(c)));
                i++;
            }
        }
        return regex.toString();
    }
}
