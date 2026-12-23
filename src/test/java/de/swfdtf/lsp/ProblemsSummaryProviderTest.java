package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5399}: Die Summen der Problemübersicht stimmen mit der Gesamtzahl der veröffentlichten
 * Diagnosen überein, sowohl an echten Diagnosen als auch an synthetischen Eingaben mit allen Schweregraden.
 */
class ProblemsSummaryProviderTest {

    private static final String FIRST = "file:///proj/a.vjava";
    private static final String SECOND = "file:///proj/b.vjava";

    @Test
    void totalsEqualPublishedDiagnosticCountOnRealDiagnostics() {
        AnalysisDatabase db = new AnalysisDatabase();
        DiagnosticsProvider provider = new DiagnosticsProvider(db, new ProjectIndex(db), asset -> false);
        String text = "image bg_fehlt = \"assets/images/fehlt.png\"\nlabel start:\n    say \"hallo\"\n";
        db.setFileText(FIRST, text);
        db.setFileText(SECOND, text);

        Map<String, JsonArray> published = new LinkedHashMap<>();
        int publishedCount = 0;
        for (String uri : List.of(FIRST, SECOND)) {
            JsonArray items = DiagnosticsProvider.toJson(db.fileText(uri), provider.compute(uri));
            published.put(uri, items);
            publishedCount += items.size();
        }
        assertTrue(publishedCount > 0, "Testdokumente müssen Diagnosen liefern");

        JsonObject summary = ProblemsSummaryProvider.summarize(List.of(FIRST, SECOND), published);
        assertEquals(publishedCount, summary.get("total").getAsInt());
        assertEquals(publishedCount, sum(summary.getAsJsonObject("bySeverity")));
        assertEquals(publishedCount, sum(summary.getAsJsonObject("byCategory")));
        assertEquals(publishedCount, sum(summary.getAsJsonObject("byFile")));
    }

    @Test
    void syntheticInputCountsEverySeverityAndCategoryBucket() {
        JsonArray items = JsonParser.parseString("""
                [{"severity":1,"code":"A"},{"severity":2,"code":"A"},{"code":"B"},{"severity":4,"code":"C"}]
                """).getAsJsonArray();
        String uri = "file:///proj/c.vjava";

        JsonObject summary = ProblemsSummaryProvider.summarize(List.of(uri), Map.of(uri, items));

        assertEquals(4, summary.get("total").getAsInt());
        assertEquals(1, summary.getAsJsonObject("bySeverity").get("error").getAsInt());
        assertEquals(1, summary.getAsJsonObject("bySeverity").get("warning").getAsInt());
        assertEquals(1, summary.getAsJsonObject("bySeverity").get("unknown").getAsInt());
        assertEquals(1, summary.getAsJsonObject("bySeverity").get("hint").getAsInt());
        assertEquals(2, summary.getAsJsonObject("byCategory").get("A").getAsInt());
        assertEquals(4, summary.getAsJsonObject("byFile").get(uri).getAsInt());
    }

    @Test
    void emptyWorkspaceYieldsZeroTotals() {
        JsonObject summary = ProblemsSummaryProvider.summarize(List.of(), Map.of());

        assertEquals(0, summary.get("total").getAsInt());
        assertEquals(0, summary.getAsJsonObject("byFile").size());
    }

    private static int sum(JsonObject counts) {
        int total = 0;
        for (Map.Entry<String, JsonElement> e : counts.entrySet()) {
            total += e.getValue().getAsInt();
        }
        return total;
    }
}
