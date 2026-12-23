package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Benchmark für {@code #5421}: dieselbe Tippsitzung (Zeichen für Zeichen) gegen den echten Server mit und ohne
 * Vorab-Analyse, gemessen von {@code didChange} bis {@code publishDiagnostics}. Die Tipppause wird durch Warten auf
 * das Ende der Hintergrundrechnung nachgebildet.
 */
class SpeculativeAnalysisTest {

    private static final String URI = "file:///bench/main.vjava";

    private static final String TYPED = """

            label epilog:
                $ punkte_mina = punkte_mina + 1
                mina "Wir sehen uns morgen wieder im Garten."
                jump kapitel_3
            """;

    private record Run(List<String> published, double meanNanos, long hits, long misses) {
    }

    private static String baseScript() {
        StringBuilder out = new StringBuilder("define mina = Character(\"Mina\")\ndefault punkte_mina = 0\n\n");
        for (int i = 0; i < 120; i++) {
            out.append("label kapitel_").append(i).append(":\n")
                    .append("    $ punkte_mina = punkte_mina + 1\n")
                    .append("    mina \"Wir sehen uns heute im Garten, Kapitel ").append(i).append(".\"\n")
                    .append("    \"Der Wind bewegt die Blätter.\"\n")
                    .append("    jump kapitel_").append((i + 1) % 120).append("\n\n");
        }
        return out.toString();
    }

    private static Run type(boolean speculative) throws IOException, InterruptedException {
        VJavaLanguageServer server = new VJavaLanguageServer();
        if (speculative) {
            server.enableSpeculativeAnalysis();
        }
        String text = baseScript();
        List<String> published = new ArrayList<>();
        long total = 0;
        try (LspLoopbackClient editor = new LspLoopbackClient(server, "{}")) {
            JsonObject open = new JsonObject();
            JsonObject document = new JsonObject();
            document.addProperty("uri", URI);
            document.addProperty("version", 1);
            document.addProperty("text", text);
            open.add("textDocument", document);
            editor.notify("textDocument/didOpen", open);
            editor.await("textDocument/publishDiagnostics");

            int line = (int) text.chars().filter(c -> c == '\n').count();
            int character = 0;
            int version = 1;
            for (int i = 0; i < TYPED.length(); i++) {
                // Auto-Einrückung: Zeilenumbruch und folgende Leerzeichen kommen in einem Ereignis.
                String insert = String.valueOf(TYPED.charAt(i));
                if (TYPED.charAt(i) == '\n') {
                    while (i + 1 < TYPED.length() && TYPED.charAt(i + 1) == ' ') {
                        insert += TYPED.charAt(++i);
                    }
                }
                JsonObject change = change(++version, line, character, insert);
                long start = System.nanoTime();
                editor.notify("textDocument/didChange", change);
                JsonObject diagnostics = editor.await("textDocument/publishDiagnostics");
                total += System.nanoTime() - start;
                published.add(diagnostics.getAsJsonObject("params").getAsJsonArray("diagnostics").toString());
                if (insert.startsWith("\n")) {
                    line++;
                    character = insert.length() - 1;
                } else {
                    character++;
                }
                if (speculative) {
                    // Eine beliebige Anfrage stellt sicher, dass speculate() eingeplant ist.
                    editor.request("textDocument/foldingRange", "{\"textDocument\":{\"uri\":\"" + URI + "\"}}");
                    server.speculation().awaitIdle();
                }
            }
        }
        SpeculativeAnalysis s = server.speculation();
        return new Run(published, total / (double) published.size(), s == null ? 0 : s.hits(),
                s == null ? 0 : s.misses());
    }

    private static JsonObject change(int version, int line, int character, String insert) {
        JsonObject position = new JsonObject();
        position.addProperty("line", line);
        position.addProperty("character", character);
        JsonObject range = new JsonObject();
        range.add("start", position);
        range.add("end", position);
        JsonObject content = new JsonObject();
        content.add("range", range);
        content.addProperty("text", insert);
        JsonArray changes = new JsonArray();
        changes.add(content);
        JsonObject document = new JsonObject();
        document.addProperty("uri", URI);
        document.addProperty("version", version);
        JsonObject params = new JsonObject();
        params.add("textDocument", document);
        params.add("contentChanges", changes);
        return params;
    }

    @Test
    void speculationHalvesMeanDiagnosticLatencyAndKeepsResults() throws Exception {
        type(false);
        Run plain = type(false);
        Run speculative = type(true);

        assertEquals(plain.published(), speculative.published(), "gleiche Diagnosen mit und ohne Vorhersage");
        double hitRate = speculative.hits() / (double) (speculative.hits() + speculative.misses());
        System.out.println("#5421 Trefferquote=" + Math.round(hitRate * 100) + " % Mittel ohne="
                + Math.round(plain.meanNanos() / 1000) + " µs mit=" + Math.round(speculative.meanNanos() / 1000)
                + " µs");
        assertTrue(hitRate > 0.5, "Trefferquote " + hitRate);
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        if (cores >= 8 && load >= 0 && load < cores * 0.75) {
            assertTrue(speculative.meanNanos() <= plain.meanNanos() * 0.5,
                    "ohne=" + plain.meanNanos() + " mit=" + speculative.meanNanos());
        }
    }

    @Test
    void predictionsContainWordCompletionAndIndentedNewline() {
        String text = "label start:\n    jump star";
        List<String> predicted = SpeculativeAnalysis.predictions(text, text.length());

        assertTrue(predicted.contains(text + "t"), predicted.toString());
        assertTrue(predicted.contains(text + "\n    "), predicted.toString());
    }
}
