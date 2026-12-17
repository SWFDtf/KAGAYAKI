package de.swfdtf.lsp;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Protokolltests der Server-Anbindung für {@code #5234}–{@code #5238} und {@code #5245}. */
@Timeout(value = 60, unit = TimeUnit.SECONDS)
class LspWorkspaceFeaturesTest {

    private static String message(String json) {
        return "Content-Length: " + json.getBytes(java.nio.charset.StandardCharsets.UTF_8).length + "\r\n\r\n"
                + json;
    }

    private static String request(int id, String method, String params) {
        return message("{\"jsonrpc\":\"2.0\",\"id\":" + id + ",\"method\":\"" + method + "\",\"params\":"
                + params + "}");
    }

    private static List<JsonObject> run(VJavaLanguageServer server, String... messages) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        server.run(LspTransport.of(new ByteArrayInputStream(
                String.join("", messages).getBytes(java.nio.charset.StandardCharsets.UTF_8)), out));
        List<JsonObject> responses = new ArrayList<>();
        for (String part : out.toString(java.nio.charset.StandardCharsets.UTF_8).split("Content-Length: \\d+")) {
            if (!part.isBlank()) {
                JsonObject o = JsonParser.parseString(part.strip()).getAsJsonObject();
                if (o.has("id")) {
                    responses.add(o);
                }
            }
        }
        return responses;
    }

    @Test
    void serverAnswersAllNewRequests(@TempDir Path dir) throws IOException {
        Path file = Files.writeString(dir.resolve("main.vjava"),
                "def f(a, b):\n    return a\nlabel start:   \n    jump wald\n    $ x = f(1, 2)\n");
        String doc = "{\"textDocument\":{\"uri\":\"" + file.toUri() + "\"}";
        VJavaLanguageServer server = new VJavaLanguageServer();
        List<JsonObject> r = run(server,
                request(1, "initialize", "{\"rootUri\":\"" + dir.toUri() + "\",\"capabilities\":{}}"),
                request(2, "textDocument/prepareRename", doc + ",\"position\":{\"line\":2,\"character\":7}}"),
                request(3, "textDocument/rename",
                        doc + ",\"position\":{\"line\":2,\"character\":7},\"newName\":\"los\"}"),
                request(4, "workspace/symbol", "{\"query\":\"sta\"}"),
                request(5, "textDocument/signatureHelp", doc + ",\"position\":{\"line\":4,\"character\":15}}"),
                request(6, "textDocument/codeAction", doc + ",\"range\":{\"start\":{\"line\":3,"
                        + "\"character\":10},\"end\":{\"line\":3,\"character\":10}}}"),
                request(7, "textDocument/formatting", doc + "}"),
                request(8, "textDocument/rename",
                        doc + ",\"position\":{\"line\":2,\"character\":7},\"newName\":\"if\"}"),
                request(9, "textDocument/documentSymbol", doc + "}"));

        assertEquals(9, r.size());
        assertTrue(r.get(0).toString().contains("renameProvider"));
        assertEquals("start", r.get(1).getAsJsonObject("result").get("placeholder").getAsString());
        assertTrue(r.get(2).toString().contains("\"newText\":\"los\""));
        assertTrue(r.get(3).toString().contains("\"name\":\"start\""));
        assertEquals(1, r.get(4).getAsJsonObject("result").get("activeParameter").getAsInt());
        assertTrue(r.get(5).toString().contains("Label 'wald' anlegen"));
        assertEquals(1, r.get(6).getAsJsonArray("result").size());
        assertTrue(r.get(7).has("error"));
        assertTrue(r.get(8).toString().contains("\"name\":\"start\""));
    }

    @Test
    void watchedProjectFileChangeUpdatesResolutionWithoutRestart(@TempDir Path dir) throws IOException {
        Files.createDirectories(dir.resolve("a"));
        Files.createDirectories(dir.resolve("b"));
        Files.writeString(dir.resolve("a/x.vjava"), "module x\n");
        String b = Files.writeString(dir.resolve("b/y.vjava"), "module y\n").toUri().toString();
        Path project = Files.writeString(dir.resolve("kagayaki.project"), "{\"sourceRoots\":[\"a\"]}");
        VJavaLanguageServer server = new VJavaLanguageServer();
        String init = request(1, "initialize", "{\"rootUri\":\"" + dir.toUri() + "\",\"capabilities\":{}}");
        String changed = message("{\"jsonrpc\":\"2.0\",\"method\":\"workspace/didChangeWatchedFiles\","
                + "\"params\":{\"changes\":[{\"uri\":\"" + project.toUri() + "\",\"type\":2}]}}");

        try (java.io.PipedOutputStream client = new java.io.PipedOutputStream();
             java.io.PipedInputStream in = new java.io.PipedInputStream(client, 1 << 16)) {
            Thread thread = new Thread(() -> {
                try {
                    server.run(LspTransport.of(in, java.io.OutputStream.nullOutputStream()));
                } catch (IOException e) {
                    throw new java.io.UncheckedIOException(e);
                }
            });
            thread.setDaemon(true);
            thread.start();
            client.write(init.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            client.flush();
            await(() -> server.database().moduleIndex().containsKey("x"));
            assertFalse(server.database().moduleIndex().containsKey("y"));

            Files.writeString(project, "{\"sourceRoots\":[\"a\",\"b\"]}");
            client.write(changed.getBytes(java.nio.charset.StandardCharsets.UTF_8));
            client.flush();
            await(() -> b.equals(server.database().moduleIndex().get("y")));
        }
    }

    private static void await(java.util.function.BooleanSupplier condition) {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        while (!condition.getAsBoolean()) {
            assertTrue(System.nanoTime() < end, "Zeitüberschreitung");
            Thread.onSpinWait();
        }
    }
}
