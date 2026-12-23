package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belege für {@code #5418}: echte Laufzeit und echter Server, Editor-Seite als LSP-Testclient. */
class LiveValueOverlayTest {

    private static final String SCRIPT = """
            default n = 0

            label start:
                $ n = n + 1
                "Runde [n]."
                jump start
            """;

    @Test
    void valuesRefreshOnEveryPassOfTheLine(@TempDir Path dir) throws IOException {
        Path file = dir.resolve("main.vjava");
        Files.writeString(file, SCRIPT, StandardCharsets.UTF_8);
        ScriptRuntime runtime = new ScriptRuntime(ProjectScanner.scan(dir));
        LiveValueOverlay overlay = new LiveValueOverlay();
        overlay.attach(runtime);
        VJavaLanguageServer server = new VJavaLanguageServer().liveValues(overlay);
        String uri = file.toUri().toString();
        String hintParams = "{\"textDocument\":{\"uri\":\"" + uri + "\"},\"range\":{\"start\":{\"line\":0,"
                + "\"character\":0},\"end\":{\"line\":9,\"character\":0}}}";

        try (LspLoopbackClient editor = new LspLoopbackClient(server,
                "{\"workspace\":{\"inlayHint\":{\"refreshSupport\":true}}}")) {
            JsonObject open = new JsonObject();
            JsonObject document = new JsonObject();
            document.addProperty("uri", uri);
            document.addProperty("languageId", "vjava");
            document.addProperty("version", 1);
            document.addProperty("text", SCRIPT);
            open.add("textDocument", document);
            editor.notify("textDocument/didOpen", open);
            editor.await("textDocument/publishDiagnostics");

            for (int pass = 1; pass <= 3; pass++) {
                if (pass == 1) {
                    runtime.start();
                } else {
                    runtime.advance();
                }
                editor.await("workspace/inlayHint/refresh");
                JsonArray hints = editor.request("textDocument/inlayHint", hintParams).getAsJsonArray("result");
                JsonObject assignment = hintOnLine(hints, 3);
                assertEquals("n = " + pass + " (" + pass + "×)", assignment.get("label").getAsString());
                assertEquals("n = " + pass + " (" + pass + "×)", hintOnLine(hints, 4).get("label").getAsString());
                assertEquals(pass, assignment.get("tooltip").getAsString().lines().count());
                assertEquals(assignment, editor.request("inlayHint/resolve", assignment.toString()).get("result"));
            }
        }
        assertEquals(3, overlay.timeline(file, 4).size());
        assertTrue(overlay.timeline(file, 4).get(0).sequence() < overlay.timeline(file, 4).get(2).sequence());
    }

    private static JsonObject hintOnLine(JsonArray hints, int line) {
        for (var element : hints) {
            JsonObject hint = element.getAsJsonObject();
            if (hint.getAsJsonObject("position").get("line").getAsInt() == line && hint.has("tooltip")) {
                return hint;
            }
        }
        throw new AssertionError("kein Live-Hint in Zeile " + line + ": " + JsonParser.parseString(hints.toString()));
    }
}
