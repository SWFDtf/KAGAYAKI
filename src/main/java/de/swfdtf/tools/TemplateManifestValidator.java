package de.swfdtf.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import de.swfdtf.core.EngineVersion;
import de.swfdtf.gameplay.GenreSubsystemRegistry;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.SortedMap;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Pattern;

/**
 * Schema-Validator für Template-Manifest v2 ({@code template.vjava.json}, {@code #3022}). Prüft Pflichtfelder,
 * Typen, Engine-Mindestversion, DSL-Module (Genre-Kernel aus {@link GenreSubsystemRegistry} plus
 * {@code dialogue}/{@code render3d}), Input-Maps und Asset-Budgets und liefert stabile Diagnosecodes:
 *
 * <ul>
 *   <li>{@code TMPL_SCHEMA_001} – Pflichtfeld fehlt</li>
 *   <li>{@code TMPL_SCHEMA_002} – falscher JSON-Typ oder ungültiges Format</li>
 *   <li>{@code TMPL_SCHEMA_003} – unbekanntes DSL-Modul</li>
 *   <li>{@code TMPL_SCHEMA_004} – {@code engineMinVersion} ungültig oder höher als die laufende Engine</li>
 *   <li>{@code TMPL_SCHEMA_005} – ungültige Input-Map</li>
 *   <li>{@code TMPL_SCHEMA_006} – ungültiges Asset-Budget</li>
 *   <li>{@code TMPL_SCHEMA_007} – kein JSON-Objekt bzw. falsche Schema-Kennung</li>
 * </ul>
 */
public final class TemplateManifestValidator {

    /** Pflichtfeld fehlt. */
    public static final String MISSING_FIELD = "TMPL_SCHEMA_001";
    /** Falscher Typ/Format. */
    public static final String WRONG_TYPE = "TMPL_SCHEMA_002";
    /** Unbekanntes DSL-Modul. */
    public static final String UNKNOWN_MODULE = "TMPL_SCHEMA_003";
    /** Engine-Version ungültig/zu hoch. */
    public static final String ENGINE_VERSION = "TMPL_SCHEMA_004";
    /** Ungültige Input-Map. */
    public static final String INPUT_MAP = "TMPL_SCHEMA_005";
    /** Ungültiges Asset-Budget. */
    public static final String ASSET_BUDGET = "TMPL_SCHEMA_006";
    /** Kein Objekt bzw. falsches Schema. */
    public static final String BAD_SCHEMA = "TMPL_SCHEMA_007";

    /** Pflichtfelder in Prüfreihenfolge. */
    public static final List<String> REQUIRED_FIELDS = List.of(
            "schema", "id", "name", "engineMinVersion", "genre", "modules", "inputMaps", "assetBudgets");

    private static final int MAX_JSON_CHARS = 2 * 1024 * 1024;
    private static final int MAX_JSON_DEPTH = 64;
    private static final List<String> BUDGET_FIELDS = List.of("totalBytes", "textureBytes", "audioBytes", "maxFiles");
    private static final Pattern ID_PATTERN = Pattern.compile("[a-z][a-z0-9_]*");
    private static final Pattern KEY_PATTERN = Pattern.compile("[A-Z][A-Z0-9_]*");

    /**
     * Eine Diagnose.
     *
     * @param code    Diagnosecode ({@code TMPL_SCHEMA_xxx})
     * @param field   betroffenes Feld (JSON-Pfad)
     * @param message Beschreibung
     */
    public record Diagnostic(String code, String field, String message) {
    }

    /**
     * Ergebnis einer Validierung.
     *
     * @param diagnostics alle Diagnosen (leer = gültig)
     * @param manifest    geparstes Manifest, falls gültig
     */
    public record Result(List<Diagnostic> diagnostics, Optional<TemplateManifest> manifest) {

        /** Kopiert die Diagnosen. */
        public Result {
            diagnostics = List.copyOf(diagnostics);
        }

        /**
         * Gibt an, ob das Manifest gültig ist.
         *
         * @return {@code true} ohne Diagnosen
         */
        public boolean valid() {
            return diagnostics.isEmpty();
        }

        /**
         * Prüft, ob ein Diagnosecode vorkommt.
         *
         * @param code Diagnosecode
         * @return {@code true}, wenn vorhanden
         */
        public boolean has(String code) {
            return diagnostics.stream().anyMatch(d -> d.code().equals(code));
        }
    }

    private TemplateManifestValidator() {
    }

    /**
     * Liefert alle bekannten DSL-Module (Genre-Kernel-Module plus {@code dialogue} und {@code render3d}).
     *
     * @return sortierte Modulnamen
     */
    public static Set<String> knownModules() {
        Set<String> out = new TreeSet<>(GenreSubsystemRegistry.withDefaults().dslModules().keySet());
        out.add("dialogue");
        out.add("render3d");
        return out;
    }

    /**
     * Validiert eine Manifest-Datei.
     *
     * @param manifestFile Pfad zu {@code template.vjava.json}
     * @return Ergebnis; eine fehlende Datei ergibt {@code TMPL_SCHEMA_001}
     */
    public static Result validate(Path manifestFile) {
        if (!Files.isRegularFile(manifestFile)) {
            return new Result(List.of(new Diagnostic(MISSING_FIELD, TemplateManifest.FILE_NAME,
                    "Manifest fehlt: " + manifestFile)), Optional.empty());
        }
        try {
            if (Files.size(manifestFile) > MAX_JSON_CHARS) {
                return new Result(List.of(new Diagnostic(BAD_SCHEMA, "$", "Manifest überschreitet Größenlimit")),
                        Optional.empty());
            }
            return validate(Files.readString(manifestFile, StandardCharsets.UTF_8));
        } catch (IOException ex) {
            return new Result(List.of(new Diagnostic(BAD_SCHEMA, TemplateManifest.FILE_NAME,
                    "Manifest nicht lesbar: " + ex.getMessage())), Optional.empty());
        }
    }

    /**
     * Validiert Manifest-JSON.
     *
     * @param json JSON-Text
     * @return Ergebnis mit Diagnosen und – falls gültig – dem Manifest
     */
    public static Result validate(String json) {
        List<Diagnostic> out = new ArrayList<>();
        String input = json == null ? "" : json;
        String jsonLimitError = checkJsonLimits(input);
        if (jsonLimitError != null) {
            return new Result(List.of(new Diagnostic(BAD_SCHEMA, "$", jsonLimitError)), Optional.empty());
        }
        JsonObject root;
        try {
            JsonElement parsed = JsonParser.parseString(input);
            if (!parsed.isJsonObject()) {
                return new Result(List.of(new Diagnostic(BAD_SCHEMA, "$", "Manifest ist kein JSON-Objekt")),
                        Optional.empty());
            }
            root = parsed.getAsJsonObject();
        } catch (JsonParseException ex) {
            return new Result(List.of(new Diagnostic(BAD_SCHEMA, "$", "Kein gültiges JSON: " + ex.getMessage())),
                    Optional.empty());
        }
        for (String field : REQUIRED_FIELDS) {
            if (!root.has(field) || root.get(field).isJsonNull()) {
                out.add(new Diagnostic(MISSING_FIELD, field, "Pflichtfeld fehlt: " + field));
            }
        }
        String schema = string(root, "schema", out);
        if (schema != null && !TemplateManifest.SCHEMA_ID.equals(schema)) {
            out.add(new Diagnostic(BAD_SCHEMA, "schema", "Erwartet " + TemplateManifest.SCHEMA_ID + ", war " + schema));
        }
        String id = string(root, "id", out);
        if (id != null && !ID_PATTERN.matcher(id).matches()) {
            out.add(new Diagnostic(WRONG_TYPE, "id", "ID muss [a-z][a-z0-9_]* sein: " + id));
        }
        String name = string(root, "name", out);
        if (name != null && name.isBlank()) {
            out.add(new Diagnostic(WRONG_TYPE, "name", "Name darf nicht leer sein"));
        }
        String genre = string(root, "genre", out);
        String engineMin = string(root, "engineMinVersion", out);
        if (engineMin != null) {
            checkEngineVersion(engineMin, out);
        }
        List<String> modules = modules(root, out);
        SortedMap<String, List<String>> inputs = inputMaps(root, out);
        TemplateManifest.AssetBudget budget = budget(root, out);
        TemplateManifest.BotProfile bot = bot(root, out);
        if (!out.isEmpty()) {
            return new Result(out, Optional.empty());
        }
        return new Result(out, Optional.of(new TemplateManifest(schema, id, name, engineMin, genre, modules, inputs,
                budget, bot)));
    }

    private static void checkEngineVersion(String engineMin, List<Diagnostic> out) {
        try {
            SemVer.Version required = SemVer.Version.parse(engineMin);
            SemVer.Version running = SemVer.Version.parse(EngineVersion.VERSION);
            if (required.comparePrecedence(running) > 0) {
                out.add(new Diagnostic(ENGINE_VERSION, "engineMinVersion",
                        "Vorlage benötigt Engine " + engineMin + ", laufend ist " + EngineVersion.VERSION));
            }
        } catch (IllegalArgumentException ex) {
            out.add(new Diagnostic(ENGINE_VERSION, "engineMinVersion", "Keine gültige SemVer: " + engineMin));
        }
    }

    private static List<String> modules(JsonObject root, List<Diagnostic> out) {
        List<String> modules = new ArrayList<>();
        if (!root.has("modules") || root.get("modules").isJsonNull()) {
            return modules;
        }
        if (!root.get("modules").isJsonArray()) {
            out.add(new Diagnostic(WRONG_TYPE, "modules", "modules muss ein Array sein"));
            return modules;
        }
        Set<String> known = knownModules();
        JsonArray array = root.getAsJsonArray("modules");
        if (array.isEmpty()) {
            out.add(new Diagnostic(MISSING_FIELD, "modules", "Mindestens ein DSL-Modul erforderlich"));
        }
        for (int i = 0; i < array.size(); i++) {
            JsonElement el = array.get(i);
            if (!el.isJsonPrimitive() || !el.getAsJsonPrimitive().isString()) {
                out.add(new Diagnostic(WRONG_TYPE, "modules[" + i + "]", "Modulname muss ein String sein"));
            } else if (!known.contains(el.getAsString())) {
                out.add(new Diagnostic(UNKNOWN_MODULE, "modules[" + i + "]",
                        "Unbekanntes DSL-Modul '" + el.getAsString() + "', bekannt: " + known));
            } else {
                modules.add(el.getAsString());
            }
        }
        return modules;
    }

    private static SortedMap<String, List<String>> inputMaps(JsonObject root, List<Diagnostic> out) {
        SortedMap<String, List<String>> maps = new TreeMap<>();
        if (!root.has("inputMaps") || root.get("inputMaps").isJsonNull()) {
            return maps;
        }
        if (!root.get("inputMaps").isJsonObject()) {
            out.add(new Diagnostic(WRONG_TYPE, "inputMaps", "inputMaps muss ein Objekt sein"));
            return maps;
        }
        JsonObject obj = root.getAsJsonObject("inputMaps");
        if (obj.isEmpty()) {
            out.add(new Diagnostic(INPUT_MAP, "inputMaps", "Mindestens eine Aktion erforderlich"));
        }
        for (Map.Entry<String, JsonElement> e : obj.entrySet()) {
            String path = "inputMaps." + e.getKey();
            if (!ID_PATTERN.matcher(e.getKey()).matches()) {
                out.add(new Diagnostic(INPUT_MAP, path, "Aktionsname muss [a-z][a-z0-9_]* sein"));
                continue;
            }
            if (!e.getValue().isJsonArray() || e.getValue().getAsJsonArray().isEmpty()) {
                out.add(new Diagnostic(INPUT_MAP, path, "Aktion braucht ein nicht-leeres Tasten-Array"));
                continue;
            }
            List<String> keys = new ArrayList<>();
            for (JsonElement key : e.getValue().getAsJsonArray()) {
                if (!key.isJsonPrimitive() || !KEY_PATTERN.matcher(key.getAsString()).matches()) {
                    out.add(new Diagnostic(INPUT_MAP, path, "Ungültiger Tastenname: " + key));
                } else {
                    keys.add(key.getAsString());
                }
            }
            maps.put(e.getKey(), keys);
        }
        return maps;
    }

    private static TemplateManifest.AssetBudget budget(JsonObject root, List<Diagnostic> out) {
        if (!root.has("assetBudgets") || root.get("assetBudgets").isJsonNull()) {
            return null;
        }
        if (!root.get("assetBudgets").isJsonObject()) {
            out.add(new Diagnostic(WRONG_TYPE, "assetBudgets", "assetBudgets muss ein Objekt sein"));
            return null;
        }
        JsonObject obj = root.getAsJsonObject("assetBudgets");
        Map<BudgetField, Long> values = new EnumMap<>(BudgetField.class);
        for (BudgetField field : BudgetField.values()) {
            String key = BUDGET_FIELDS.get(field.ordinal());
            String path = "assetBudgets." + key;
            if (!obj.has(key)) {
                out.add(new Diagnostic(MISSING_FIELD, path, "Pflichtfeld fehlt: " + path));
                continue;
            }
            JsonElement el = obj.get(key);
            if (!el.isJsonPrimitive() || !el.getAsJsonPrimitive().isNumber()) {
                out.add(new Diagnostic(WRONG_TYPE, path, path + " muss eine Zahl sein"));
                continue;
            }
            long value = el.getAsLong();
            if (value <= 0) {
                out.add(new Diagnostic(ASSET_BUDGET, path, path + " muss > 0 sein"));
            }
            values.put(field, value);
        }
        if (values.size() != BudgetField.values().length) {
            return null;
        }
        long total = values.get(BudgetField.TOTAL);
        if (values.get(BudgetField.TEXTURE) > total || values.get(BudgetField.AUDIO) > total) {
            out.add(new Diagnostic(ASSET_BUDGET, "assetBudgets", "Teilbudgets dürfen totalBytes nicht übersteigen"));
        }
        return new TemplateManifest.AssetBudget(total, values.get(BudgetField.TEXTURE), values.get(BudgetField.AUDIO),
                (int) Math.min(Integer.MAX_VALUE, values.get(BudgetField.FILES)));
    }

    private static TemplateManifest.BotProfile bot(JsonObject root, List<Diagnostic> out) {
        if (!root.has("bot")) {
            return null;
        }
        if (!root.get("bot").isJsonObject()) {
            out.add(new Diagnostic(WRONG_TYPE, "bot", "bot muss ein Objekt sein"));
            return null;
        }
        JsonObject obj = root.getAsJsonObject("bot");
        try {
            long seed = obj.has("seed") ? obj.get("seed").getAsLong() : 3023L;
            int ticks = obj.has("ticks") ? obj.get("ticks").getAsInt() : 3000;
            if (ticks <= 0) {
                out.add(new Diagnostic(WRONG_TYPE, "bot.ticks", "bot.ticks muss > 0 sein"));
            }
            return new TemplateManifest.BotProfile(seed, ticks);
        } catch (RuntimeException ex) {
            out.add(new Diagnostic(WRONG_TYPE, "bot", "bot.seed/bot.ticks müssen Zahlen sein"));
            return null;
        }
    }

    private static String string(JsonObject root, String field, List<Diagnostic> out) {
        if (!root.has(field) || root.get(field).isJsonNull()) {
            return null;
        }
        JsonElement el = root.get(field);
        if (!el.isJsonPrimitive() || !el.getAsJsonPrimitive().isString()) {
            out.add(new Diagnostic(WRONG_TYPE, field, field + " muss ein String sein"));
            return null;
        }
        return el.getAsString();
    }

    private static String checkJsonLimits(String json) {
        if (json.length() > MAX_JSON_CHARS) {
            return "Manifest überschreitet Größenlimit (" + MAX_JSON_CHARS + " Zeichen)";
        }
        int depth = 0;
        boolean inString = false;
        boolean escaped = false;
        for (int i = 0; i < json.length(); i++) {
            char c = json.charAt(i);
            if (inString) {
                if (escaped) {
                    escaped = false;
                } else if (c == '\\') {
                    escaped = true;
                } else if (c == '"') {
                    inString = false;
                }
                continue;
            }
            if (c == '"') {
                inString = true;
            } else if (c == '{' || c == '[') {
                if (++depth > MAX_JSON_DEPTH) {
                    return "Manifest überschreitet maximale Verschachtelungstiefe (" + MAX_JSON_DEPTH + ")";
                }
            } else if ((c == '}' || c == ']') && depth > 0) {
                depth--;
            }
        }
        return null;
    }

    private enum BudgetField {
        TOTAL, TEXTURE, AUDIO, FILES
    }
}
