package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Wandelt Linter-Diagnosen in Review-Kommentare für GitHub und GitLab um ({@code #5384}).
 *
 * <p>Ein Kommentar entsteht nur für Diagnosen auf Zeilen, die der Diff neu hinzufügt; unveränderte Zeilen bleiben
 * ohne Kommentar. Diagnosezeilen sind 1-basiert und beziehen sich auf die neue Dateiversion. Die Klasse erzeugt nur
 * die Nutzdaten; das Senden an die API übernimmt der Aufrufer mit seinem Token. Für GitLab fehlen die Diff-SHAs
 * ({@code base_sha}, {@code head_sha}, {@code start_sha}), die der Aufrufer aus der Merge-Anfrage ergänzt.</p>
 */
final class ReviewBotAdapter {

    private static final Pattern HUNK = Pattern.compile("^@@ -\\d+(?:,(\\d+))? \\+(\\d+)(?:,(\\d+))? @@.*");

    private ReviewBotAdapter() {
    }

    /**
     * Ein Review-Kommentar an einer Zeile der neuen Dateiversion.
     *
     * @param path Repository-relativer Dateipfad
     * @param line 1-basierte Zeile in der neuen Dateiversion
     * @param body Kommentartext
     */
    record ReviewComment(String path, int line, String body) {
    }

    /**
     * Liefert die neu hinzugefügten Zeilen einer Datei aus einem unified Diff.
     *
     * @param unifiedDiff Diff im Format {@code git diff}
     * @param path        Repository-relativer Dateipfad, wie im Diff nach {@code +++ b/} angegeben
     * @return 1-basierte Zeilennummern der neuen Dateiversion, die der Diff hinzufügt
     */
    static Set<Integer> addedLines(String unifiedDiff, String path) {
        Objects.requireNonNull(unifiedDiff, "unifiedDiff must not be null");
        Objects.requireNonNull(path, "path must not be null");
        Set<Integer> added = new TreeSet<>();
        String currentPath = null;
        boolean wanted = false;
        int oldLeft = 0;
        int newLeft = 0;
        int newLine = 0;
        for (String raw : unifiedDiff.split("\n", -1)) {
            String text = raw.endsWith("\r") ? raw.substring(0, raw.length() - 1) : raw;
            if (oldLeft == 0 && newLeft == 0) {
                if (text.startsWith("+++ ")) {
                    currentPath = text.equals("+++ /dev/null") ? null : text.substring(4).replaceFirst("^b/", "");
                    continue;
                }
                Matcher hunk = HUNK.matcher(text);
                if (hunk.matches()) {
                    oldLeft = hunk.group(1) == null ? 1 : Integer.parseInt(hunk.group(1));
                    newLeft = hunk.group(3) == null ? 1 : Integer.parseInt(hunk.group(3));
                    newLine = Integer.parseInt(hunk.group(2));
                    wanted = path.equals(currentPath);
                }
                continue;
            }
            if (text.startsWith("\\")) {
                continue;
            }
            if (text.startsWith("+")) {
                newLeft--;
                if (wanted) {
                    added.add(newLine);
                }
                newLine++;
            } else if (text.startsWith("-")) {
                oldLeft--;
            } else {
                oldLeft--;
                newLeft--;
                newLine++;
            }
        }
        return added;
    }

    /**
     * Wählt die Diagnosen aus, die auf neu hinzugefügten Zeilen liegen, und formuliert sie als Kommentare.
     *
     * @param diagnosticsByPath Diagnosen je Repository-relativem Pfad
     * @param unifiedDiff       Diff der Änderung
     * @return Kommentare, sortiert nach Pfad und Zeile
     */
    static List<ReviewComment> newDiagnostics(Map<String, List<AnalysisDatabase.Diagnostic>> diagnosticsByPath,
                                              String unifiedDiff) {
        Objects.requireNonNull(diagnosticsByPath, "diagnosticsByPath must not be null");
        List<ReviewComment> comments = new ArrayList<>();
        for (String path : new TreeSet<>(diagnosticsByPath.keySet())) {
            Set<Integer> added = addedLines(unifiedDiff, path);
            List<AnalysisDatabase.Diagnostic> sorted = new ArrayList<>(diagnosticsByPath.get(path));
            sorted.sort((a, b) -> a.line() != b.line() ? Integer.compare(a.line(), b.line())
                    : Integer.compare(a.column(), b.column()));
            for (AnalysisDatabase.Diagnostic d : sorted) {
                if (added.contains(d.line())) {
                    comments.add(new ReviewComment(path, d.line(), "[" + d.code() + "] " + d.message()));
                }
            }
        }
        return comments;
    }

    /**
     * Nutzdaten für die GitHub-Pull-Request-Review-API ({@code comments}-Feld).
     *
     * @param comments Kommentare
     * @return Array mit {@code path}, {@code line}, {@code side} und {@code body}
     */
    static JsonArray githubPayload(List<ReviewComment> comments) {
        JsonArray arr = new JsonArray();
        for (ReviewComment c : comments) {
            JsonObject o = new JsonObject();
            o.addProperty("path", c.path());
            o.addProperty("line", c.line());
            o.addProperty("side", "RIGHT");
            o.addProperty("body", c.body());
            arr.add(o);
        }
        return arr;
    }

    /**
     * Nutzdaten für GitLab-Diskussionen an Merge-Anfragen ({@code position} mit Text-Position).
     *
     * @param comments Kommentare
     * @return Array mit {@code body} und {@code position}
     */
    static JsonArray gitlabPayload(List<ReviewComment> comments) {
        JsonArray arr = new JsonArray();
        for (ReviewComment c : comments) {
            JsonObject position = new JsonObject();
            position.addProperty("position_type", "text");
            position.addProperty("new_path", c.path());
            position.addProperty("new_line", c.line());
            JsonObject o = new JsonObject();
            o.addProperty("body", c.body());
            o.add("position", position);
            arr.add(o);
        }
        return arr;
    }
}
