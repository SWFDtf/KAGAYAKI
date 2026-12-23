package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5361}: Workspace-Diagnosen berechnen geöffnete Dateien vor allen anderen, und
 * Teilergebnisse werden ab der ersten Datei gestreamt (je Datei ein {@code $/progress}, bevor die nächste Datei
 * berechnet wird).
 */
class WorkspaceDiagnosticSchedulerTest {

    @Test
    void openDocumentsComeFirstInOpeningOrderThenAlphabetically() {
        List<String> files = List.of("file:///p/a.vjava", "file:///p/b.vjava", "file:///p/c.vjava",
                "file:///p/d.vjava");
        List<String> ordered = WorkspaceDiagnosticScheduler.order(files,
                List.of("file:///p/c.vjava", "file:///p/a.vjava", "file:///p/geschlossen-fehlt.vjava"));
        assertEquals(List.of("file:///p/c.vjava", "file:///p/a.vjava", "file:///p/b.vjava", "file:///p/d.vjava"),
                ordered);
    }

    @Test
    void partialResultIsReportedBeforeNextFileIsComputed() throws IOException {
        List<String> events = new ArrayList<>();
        List<String> ordered = List.of("file:///p/x.vjava", "file:///p/y.vjava");
        WorkspaceDiagnosticScheduler.run(ordered,
                uri -> {
                    events.add("compute " + uri);
                    return List.of();
                },
                report -> events.add("report " + report.uri()));
        assertEquals(List.of("compute file:///p/x.vjava", "report file:///p/x.vjava",
                "compute file:///p/y.vjava", "report file:///p/y.vjava"), events);
    }

    @Test
    void serverStreamsProgressForOpenDocumentFirstAndAnswersWithToken(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("a.vjava"), "label start:\n    say \"a\"\n");
        Files.writeString(dir.resolve("b.vjava"), "label start:\n    say \"b\"\n");
        Path c = Files.writeString(dir.resolve("c.vjava"), "label start:\n    say \"c\"\n");
        String init = request(1, "initialize", "{\"rootUri\":\"" + dir.toUri() + "\",\"capabilities\":{}}");
        JsonObject textDocument = new JsonObject();
        textDocument.addProperty("uri", c.toUri().toString());
        textDocument.addProperty("languageId", "vjava");
        textDocument.addProperty("version", 1);
        textDocument.addProperty("text", Files.readString(c, StandardCharsets.UTF_8));
        JsonObject didOpen = new JsonObject();
        didOpen.addProperty("jsonrpc", "2.0");
        didOpen.addProperty("method", "textDocument/didOpen");
        JsonObject openParams = new JsonObject();
        openParams.add("textDocument", textDocument);
        didOpen.add("params", openParams);
        String open = message(didOpen.toString());
        String withToken = request(2, "workspace/diagnostic", "{\"partialResultToken\":42,\"previousResultIds\":[]}");
        String withoutToken = request(3, "workspace/diagnostic", "{\"previousResultIds\":[]}");

        List<JsonObject> messages = runAll(new VJavaLanguageServer(), init, open, withToken, withoutToken);

        List<JsonObject> progress = messages.stream()
                .filter(m -> "$/progress".equals(m.has("method") ? m.get("method").getAsString() : ""))
                .toList();
        assertEquals(3, progress.size(), "je Datei ein Teilergebnis");
        for (JsonObject p : progress) {
            assertEquals(42, p.getAsJsonObject("params").get("token").getAsInt());
        }
        JsonArray firstItems = progress.get(0).getAsJsonObject("params").getAsJsonObject("value")
                .getAsJsonArray("items");
        assertEquals(c.toUri().toString(), firstItems.get(0).getAsJsonObject().get("uri").getAsString(),
                "geöffnetes Dokument muss als erstes Teilergebnis kommen");

        JsonObject tokenResponse = response(messages, 2);
        assertEquals(0, tokenResponse.getAsJsonObject("result").getAsJsonArray("items").size(),
                "mit Token bleibt die Abschlussantwort leer");
        JsonObject plainResponse = response(messages, 3);
        JsonArray all = plainResponse.getAsJsonObject("result").getAsJsonArray("items");
        assertEquals(3, all.size());
        assertEquals(c.toUri().toString(), all.get(0).getAsJsonObject().get("uri").getAsString());
        assertTrue(all.get(0).getAsJsonObject().get("items").isJsonArray());
    }

    private static JsonObject response(List<JsonObject> messages, int id) {
        return messages.stream()
                .filter(m -> m.has("id") && m.get("id").getAsInt() == id)
                .findFirst()
                .orElseThrow();
    }

    private static String message(String json) {
        return "Content-Length: " + json.getBytes(StandardCharsets.UTF_8).length + "\r\n\r\n" + json;
    }

    private static String request(int id, String method, String params) {
        return message("{\"jsonrpc\":\"2.0\",\"id\":" + id + ",\"method\":\"" + method + "\",\"params\":"
                + params + "}");
    }

    private static List<JsonObject> runAll(VJavaLanguageServer server, String... messages) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        server.run(LspTransport.of(new ByteArrayInputStream(
                String.join("", messages).getBytes(StandardCharsets.UTF_8)), out));
        List<JsonObject> all = new ArrayList<>();
        for (String part : out.toString(StandardCharsets.UTF_8).split("Content-Length: \\d+")) {
            if (!part.isBlank()) {
                all.add(JsonParser.parseString(part.strip()).getAsJsonObject());
            }
        }
        return all;
    }
}
