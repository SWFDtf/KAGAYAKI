package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.Collection;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/**
 * Projektweite Diagnosezusammenfassung ({@code #5399}) als LSP-Erweiterung für Dashboards.
 *
 * <p>Anfrage {@code vjava/problemsSummary} ohne Parameter. Gezählt werden genau die Diagnosen, die der Server für
 * die geöffneten Dokumente veröffentlicht. Antwort: {@code total} sowie die Aufteilungen {@code bySeverity},
 * {@code byCategory} (Diagnosecode) und {@code byFile} (Dokument-URI). Jede Aufteilung summiert sich zu
 * {@code total}.</p>
 */
final class ProblemsSummaryProvider {

    /** Anfrage-Methode des Sprachservers. */
    static final String METHOD = "vjava/problemsSummary";

    private ProblemsSummaryProvider() {
    }

    /**
     * Beantwortet eine {@code vjava/problemsSummary}-Anfrage.
     *
     * @param uris        Dokument-URIs, deren Diagnosen veröffentlicht werden
     * @param diagnostics Diagnosen je Dokument als LSP-Diagnose-Array
     * @return Zusammenfassung als JSON
     */
    static JsonObject summarize(Collection<String> uris, Map<String, JsonArray> diagnostics) {
        Objects.requireNonNull(uris, "uris must not be null");
        Objects.requireNonNull(diagnostics, "diagnostics must not be null");
        TreeMap<String, Integer> severities = new TreeMap<>();
        TreeMap<String, Integer> categories = new TreeMap<>();
        TreeMap<String, Integer> files = new TreeMap<>();
        int total = 0;
        for (String uri : uris) {
            JsonArray items = diagnostics.getOrDefault(uri, new JsonArray());
            files.put(uri, items.size());
            for (var element : items) {
                JsonObject item = element.getAsJsonObject();
                severities.merge(severityName(item), 1, Integer::sum);
                categories.merge(categoryOf(item), 1, Integer::sum);
                total++;
            }
        }
        JsonObject result = new JsonObject();
        result.addProperty("total", total);
        result.add("bySeverity", counts(severities));
        result.add("byCategory", counts(categories));
        result.add("byFile", counts(files));
        return result;
    }

    private static String severityName(JsonObject item) {
        if (!item.has("severity") || item.get("severity").isJsonNull()) {
            return "unknown";
        }
        return switch (item.get("severity").getAsInt()) {
            case 1 -> "error";
            case 2 -> "warning";
            case 3 -> "information";
            case 4 -> "hint";
            default -> "unknown";
        };
    }

    private static String categoryOf(JsonObject item) {
        if (!item.has("code") || item.get("code").isJsonNull()) {
            return "unknown";
        }
        return item.get("code").getAsString();
    }

    private static JsonObject counts(Map<String, Integer> map) {
        JsonObject json = new JsonObject();
        map.forEach(json::addProperty);
        return json;
    }
}
