package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5384}: Es werden nur Diagnosen auf neu hinzugefügten Zeilen des Diffs als
 * Review-Kommentar ausgewählt. Unveränderte Zeilen und Diagnosen anderer Dateien bleiben ohne Kommentar.
 */
class ReviewBotAdapterTest {

    private static final String DIFF = """
            diff --git a/scenes/a.vjava b/scenes/a.vjava
            index 111..222 100644
            --- a/scenes/a.vjava
            +++ b/scenes/a.vjava
            @@ -1,3 +1,4 @@
             label start:
            -    say "alt"
            +    say "neu"
            +    say "zusatz"
                 end
            diff --git a/other.vjava b/other.vjava
            --- a/other.vjava
            +++ b/other.vjava
            @@ -5 +5 @@
            -alt
            +neu
            """;

    @Test
    void addedLinesFollowHunkCountersAndSkipOtherFiles() {
        assertEquals(Set.of(2, 3), ReviewBotAdapter.addedLines(DIFF, "scenes/a.vjava"));
        assertEquals(Set.of(5), ReviewBotAdapter.addedLines(DIFF, "other.vjava"));
        assertTrue(ReviewBotAdapter.addedLines(DIFF, "fehlt.vjava").isEmpty());
    }

    @Test
    void onlyDiagnosticsOnAddedLinesBecomeComments() {
        Map<String, List<AnalysisDatabase.Diagnostic>> byPath = Map.of(
                "scenes/a.vjava", List.of(
                        diag(1, "ALT"),
                        diag(2, "NEU"),
                        diag(3, "ZUSATZ"),
                        diag(4, "KONTEXT")),
                "other.vjava", List.of(diag(4, "KONTEXT_ANDERE"), diag(5, "NEU_ANDERE")));

        List<ReviewBotAdapter.ReviewComment> comments = ReviewBotAdapter.newDiagnostics(byPath, DIFF);

        assertEquals(3, comments.size());
        assertEquals("other.vjava", comments.get(0).path());
        assertEquals(5, comments.get(0).line());
        assertEquals("scenes/a.vjava", comments.get(1).path());
        assertEquals(2, comments.get(1).line());
        assertEquals(3, comments.get(2).line());
        assertTrue(comments.get(1).body().startsWith("[NEU] "));
    }

    @Test
    void payloadsCarryPositionForGitHubAndGitLab() {
        List<ReviewBotAdapter.ReviewComment> comments = List.of(
                new ReviewBotAdapter.ReviewComment("scenes/a.vjava", 2, "[NEU] Meldung"));

        JsonArray github = ReviewBotAdapter.githubPayload(comments);
        assertEquals("RIGHT", github.get(0).getAsJsonObject().get("side").getAsString());
        assertEquals(2, github.get(0).getAsJsonObject().get("line").getAsInt());

        JsonArray gitlab = ReviewBotAdapter.gitlabPayload(comments);
        assertEquals(2, gitlab.get(0).getAsJsonObject().getAsJsonObject("position").get("new_line").getAsInt());
        assertEquals("scenes/a.vjava",
                gitlab.get(0).getAsJsonObject().getAsJsonObject("position").get("new_path").getAsString());
    }

    private static AnalysisDatabase.Diagnostic diag(int line, String code) {
        return new AnalysisDatabase.Diagnostic(AnalysisDatabase.Severity.WARNING, code, "Meldung " + code, line, 1);
    }
}
