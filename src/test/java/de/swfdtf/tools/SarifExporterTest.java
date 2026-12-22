package de.swfdtf.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link SarifExporter} (Ziel #5310) gegen die Pflichtfelder von SARIF 2.1.0, die GitHub Code-Scanning
 * verlangt. Ein echter Import in GitHub Code-Scanning ist hier nicht möglich.
 */
class SarifExporterTest {

    private static final VJavaDiagnostic ERROR = new VJavaDiagnostic("VJ0024", "missing-jump-target",
            VJavaLinter.Severity.ERROR, "Sprungziel fehlt", "main.vjava",
            new VJavaDiagnostic.Span(2, 10, 2, 16), List.of(), List.of());

    private static final VJavaDiagnostic INFO = new VJavaDiagnostic("VJ0042", "unused",
            VJavaLinter.Severity.INFO, "Charakter ungenutzt", "kapitel\\szene.vjava",
            VJavaDiagnostic.Span.line(3), List.of(), List.of());

    @Test
    void reportHasSarifHeaderAndOneRunWithDriver() {
        JsonObject root = parse(SarifExporter.toSarif(List.of(ERROR, INFO), "1.0.0"));

        assertEquals("2.1.0", root.get("version").getAsString());
        assertTrue(root.get("$schema").getAsString().contains("sarif-2.1.0"));
        JsonArray runs = root.getAsJsonArray("runs");
        assertEquals(1, runs.size());
        JsonObject driver = runs.get(0).getAsJsonObject().getAsJsonObject("tool").getAsJsonObject("driver");
        assertEquals("vjavalint", driver.get("name").getAsString());
        assertEquals("1.0.0", driver.get("version").getAsString());
    }

    @Test
    void rulesAreDefinedOncePerCodeWithCatalogDescription() {
        JsonObject root = parse(SarifExporter.toSarif(List.of(ERROR, ERROR, INFO), "1.0.0"));

        JsonArray rules = driver(root).getAsJsonArray("rules");
        assertEquals(2, rules.size());
        JsonObject first = rules.get(0).getAsJsonObject();
        assertEquals("VJ0024", first.get("id").getAsString());
        assertTrue(first.getAsJsonObject("help").get("text").getAsString().length() > 0);
    }

    @Test
    void resultsCarryLevelRegionAndRelativeUri() {
        JsonObject root = parse(SarifExporter.toSarif(List.of(ERROR, INFO), "1.0.0"));

        JsonArray results = root.getAsJsonArray("runs").get(0).getAsJsonObject().getAsJsonArray("results");
        JsonObject error = results.get(0).getAsJsonObject();
        assertEquals("VJ0024", error.get("ruleId").getAsString());
        assertEquals("error", error.get("level").getAsString());
        assertEquals("Sprungziel fehlt", error.getAsJsonObject("message").get("text").getAsString());
        JsonObject physical = error.getAsJsonArray("locations").get(0).getAsJsonObject()
                .getAsJsonObject("physicalLocation");
        assertEquals("main.vjava", physical.getAsJsonObject("artifactLocation").get("uri").getAsString());
        JsonObject region = physical.getAsJsonObject("region");
        assertEquals(2, region.get("startLine").getAsInt());
        assertEquals(10, region.get("startColumn").getAsInt());
        assertEquals(16, region.get("endColumn").getAsInt());

        JsonObject info = results.get(1).getAsJsonObject();
        assertEquals("note", info.get("level").getAsString());
        String uri = info.getAsJsonArray("locations").get(0).getAsJsonObject().getAsJsonObject("physicalLocation")
                .getAsJsonObject("artifactLocation").get("uri").getAsString();
        assertEquals("kapitel/szene.vjava", uri);
        assertFalse(uri.contains("\\"));
    }

    @Test
    void warningMapsToWarningLevel() {
        VJavaDiagnostic warning = new VJavaDiagnostic("VJ0040", "unreachable-label", VJavaLinter.Severity.WARNING,
                "Label nicht erreichbar", "main.vjava", VJavaDiagnostic.Span.line(1), List.of(), List.of());

        JsonObject root = parse(SarifExporter.toSarif(List.of(warning), "1.0.0"));

        assertEquals("warning", root.getAsJsonArray("runs").get(0).getAsJsonObject().getAsJsonArray("results")
                .get(0).getAsJsonObject().get("level").getAsString());
    }

    @Test
    void plainJsonCarriesSpanAndSeverity() {
        JsonArray array = JsonParser.parseString(SarifExporter.toJson(List.of(ERROR))).getAsJsonArray();

        JsonObject item = array.get(0).getAsJsonObject();
        assertEquals("ERROR", item.get("severity").getAsString());
        assertEquals(16, item.get("endColumn").getAsInt());
        assertEquals("main.vjava", item.get("file").getAsString());
    }

    private static JsonObject parse(String json) {
        return JsonParser.parseString(json).getAsJsonObject();
    }

    private static JsonObject driver(JsonObject root) {
        return root.getAsJsonArray("runs").get(0).getAsJsonObject().getAsJsonObject("tool")
                .getAsJsonObject("driver");
    }
}
