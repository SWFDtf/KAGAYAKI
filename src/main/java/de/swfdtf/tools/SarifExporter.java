package de.swfdtf.tools;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.List;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Exportiert VJava-Diagnosen als SARIF 2.1.0 (für GitHub Code-Scanning und andere CI-Werkzeuge) oder als einfaches
 * JSON-Array.
 *
 * <p>Jede Diagnose wird zu einem SARIF-{@code result} mit physischem Ort (projektrelativer URI, 1-basierte Zeile und
 * Spalte). Die Regeldefinitionen stammen aus dem {@link DiagnosticCatalog}.
 */
public final class SarifExporter {

    /** Schema-URI des SARIF-2.1.0-Formats. */
    public static final String SCHEMA = "https://json.schemastore.org/sarif-2.1.0.json";
    /** Versionsnummer des SARIF-Formats. */
    public static final String VERSION = "2.1.0";
    /** Name des Werkzeugs im SARIF-Bericht. */
    public static final String TOOL_NAME = "vjavalint";

    private static final Gson PRETTY = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    private static final Gson COMPACT = new GsonBuilder().disableHtmlEscaping().create();

    private SarifExporter() {
    }

    /**
     * Erzeugt einen SARIF-2.1.0-Bericht.
     *
     * @param diagnostics Diagnosen in Ausgabereihenfolge
     * @param toolVersion Version des Werkzeugs für {@code tool.driver.version}
     * @return formatiertes JSON-Dokument
     */
    public static String toSarif(List<VJavaDiagnostic> diagnostics, String toolVersion) {
        Objects.requireNonNull(diagnostics, "diagnostics");
        Objects.requireNonNull(toolVersion, "toolVersion");
        JsonObject root = new JsonObject();
        root.addProperty("$schema", SCHEMA);
        root.addProperty("version", VERSION);
        JsonArray runs = new JsonArray();
        JsonObject run = new JsonObject();
        JsonObject driver = new JsonObject();
        driver.addProperty("name", TOOL_NAME);
        driver.addProperty("version", toolVersion);
        driver.add("rules", rules(diagnostics));
        JsonObject tool = new JsonObject();
        tool.add("driver", driver);
        run.add("tool", tool);
        JsonArray results = new JsonArray();
        for (VJavaDiagnostic d : diagnostics) {
            results.add(result(d));
        }
        run.add("results", results);
        runs.add(run);
        root.add("runs", runs);
        return PRETTY.toJson(root);
    }

    /**
     * Erzeugt ein einfaches JSON-Array der Diagnosen für Skripte und Editoren.
     *
     * @param diagnostics Diagnosen in Ausgabereihenfolge
     * @return kompaktes JSON-Array
     */
    public static String toJson(List<VJavaDiagnostic> diagnostics) {
        JsonArray array = new JsonArray();
        for (VJavaDiagnostic d : diagnostics) {
            JsonObject o = new JsonObject();
            o.addProperty("code", d.code());
            o.addProperty("ruleId", d.ruleId());
            o.addProperty("severity", d.severity().name());
            o.addProperty("message", d.message());
            o.addProperty("file", d.file());
            o.addProperty("startLine", d.span().startLine());
            o.addProperty("startColumn", d.span().startColumn());
            o.addProperty("endLine", d.span().endLine());
            o.addProperty("endColumn", d.span().endColumn());
            array.add(o);
        }
        return COMPACT.toJson(array);
    }

    private static JsonArray rules(List<VJavaDiagnostic> diagnostics) {
        TreeMap<String, JsonObject> byCode = new TreeMap<>();
        for (VJavaDiagnostic d : diagnostics) {
            byCode.computeIfAbsent(d.code(), code -> rule(d));
        }
        JsonArray rules = new JsonArray();
        byCode.values().forEach(rules::add);
        return rules;
    }

    private static JsonObject rule(VJavaDiagnostic d) {
        JsonObject rule = new JsonObject();
        rule.addProperty("id", d.code());
        rule.addProperty("name", d.ruleId());
        DiagnosticCatalog.Entry entry = DiagnosticCatalog.byCode(d.code()).orElse(null);
        String title = entry == null ? d.message() : entry.title();
        String explanation = entry == null ? d.message() : entry.explanation();
        rule.add("shortDescription", text(title));
        rule.add("fullDescription", text(explanation));
        if (entry != null) {
            rule.add("help", text(entry.solution()));
        }
        JsonObject configuration = new JsonObject();
        configuration.addProperty("level", level(d.severity()));
        rule.add("defaultConfiguration", configuration);
        return rule;
    }

    private static JsonObject result(VJavaDiagnostic d) {
        JsonObject result = new JsonObject();
        result.addProperty("ruleId", d.code());
        result.addProperty("level", level(d.severity()));
        result.add("message", text(d.message()));
        JsonObject region = new JsonObject();
        region.addProperty("startLine", d.span().startLine());
        region.addProperty("startColumn", d.span().startColumn());
        region.addProperty("endLine", d.span().endLine());
        region.addProperty("endColumn", d.span().endColumn());
        JsonObject artifact = new JsonObject();
        artifact.addProperty("uri", uri(d.file()));
        JsonObject physical = new JsonObject();
        physical.add("artifactLocation", artifact);
        physical.add("region", region);
        JsonObject location = new JsonObject();
        location.add("physicalLocation", physical);
        JsonArray locations = new JsonArray();
        locations.add(location);
        result.add("locations", locations);
        return result;
    }

    private static JsonObject text(String value) {
        JsonObject o = new JsonObject();
        o.addProperty("text", value);
        return o;
    }

    private static String level(VJavaLinter.Severity severity) {
        return switch (severity) {
            case ERROR -> "error";
            case WARNING -> "warning";
            case INFO -> "note";
        };
    }

    /**
     * Macht einen Dateipfad zu einer relativen URI mit {@code /} als Trenner.
     *
     * @param file Dateipfad
     * @return URI-Pfad ohne führendes {@code ./}
     */
    static String uri(String file) {
        String normalized = file.replace('\\', '/');
        while (normalized.startsWith("./")) {
            normalized = normalized.substring(2);
        }
        return normalized;
    }
}
