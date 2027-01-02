package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@link StructuralSearchService} ({@code #5313}): LSP-Erweiterung {@code vjava/structuralSearch}
 * findet {@code show $c at left} über 1000 Dateien in unter 500 ms und ignoriert Kommentare und Java-Blöcke.
 */
@Timeout(60)
class StructuralSearchServiceTest {

    private static final int FILE_COUNT = 1_000;
    private static final int LINES_PER_FILE = 40;

    @Test
    void lspStructuralSearchFindsShowPlaceholderAcross1000FilesUnder500Ms(@TempDir Path workspace) throws Exception {
        int expected = writeProject(workspace);

        PipedOutputStream toServer = new PipedOutputStream();
        PipedInputStream serverIn = new PipedInputStream(toServer, 1 << 20);
        PipedOutputStream toClient = new PipedOutputStream();
        PipedInputStream clientIn = new PipedInputStream(toClient, 1 << 20);
        VJavaLanguageServer server = new VJavaLanguageServer();
        ExecutorService exec = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> exit = exec.submit(() -> server.run(LspTransport.of(serverIn, toClient)));
            JsonRpcConnection conn = new JsonRpcConnection(clientIn, toServer);

            JsonObject init = request(conn, 1, "initialize",
                    "{\"processId\": null, \"rootUri\": \"" + workspace.toUri() + "\", \"capabilities\": {}}");
            assertFalse(init.has("error"), init.toString());
            conn.notify("initialized", new JsonObject());

            // Ein Aufwärmlauf, danach Messung (best-of-3).
            JsonObject warm = request(conn, 2, StructuralSearchService.METHOD,
                    "{\"pattern\": \"show $c at left\"}");
            assertEquals(expected, warm.getAsJsonArray("result").size());

            long bestNanos = Long.MAX_VALUE;
            JsonArray lastMatches = null;
            for (int run = 0; run < 3; run++) {
                long start = System.nanoTime();
                JsonObject resp = request(conn, 10 + run, StructuralSearchService.METHOD,
                        "{\"pattern\": \"show $c at left\"}");
                bestNanos = Math.min(bestNanos, System.nanoTime() - start);
                lastMatches = resp.getAsJsonArray("result");
            }
            long bestMillis = TimeUnit.NANOSECONDS.toMillis(bestNanos);
            assertEquals(expected, lastMatches.size());
            assertTrue(bestMillis < 500,
                    "vjava/structuralSearch über 1000 Dateien dauerte " + bestMillis + " ms");

            request(conn, 99, "shutdown", null);
            conn.notify("exit", null);
            assertEquals(0, exit.get(10, TimeUnit.SECONDS));
        } finally {
            exec.shutdownNow();
        }
    }

    @Test
    void repeatedPlaceholderRequiresSameBindingAndIgnoresCommentsAndJavaBlocks(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("sample.vjava"), """
                label start:
                    # show ghost at left
                    // show phantom at left
                    @->{
                        show java_code at left
                    }<<
                    show alice at left // Kommentar
                    on_collide hero hero
                    on_collide hero star
                """, StandardCharsets.UTF_8);

        List<StructuralSearchService.Match> shows =
                StructuralSearchService.search(List.of(dir), "show $c at left");
        assertEquals(1, shows.size(), shows.toString());
        assertEquals(7, shows.get(0).line());
        assertEquals("show alice at left", shows.get(0).text());

        List<StructuralSearchService.Match> samePair =
                StructuralSearchService.search(List.of(dir), "on_collide $a $a");
        assertEquals(1, samePair.size(), samePair.toString());
        assertEquals(8, samePair.get(0).line());
    }

    private static int writeProject(Path root) throws IOException {
        int expected = 0;
        for (int f = 0; f < FILE_COUNT; f++) {
            StringBuilder body = new StringBuilder("label scene_" + f + ":\n");
            for (int line = 0; line < LINES_PER_FILE; line++) {
                switch (line % 4) {
                    case 0 -> {
                        body.append("    show alice at left\n");
                        expected++;
                    }
                    case 1 -> body.append("    show bob at right\n");
                    case 2 -> body.append("    $ counter = ").append(line).append("\n");
                    default -> body.append("    jump scene_").append(f).append("\n");
                }
            }
            Path dir = root.resolve("chapter_" + (f / 100));
            Files.createDirectories(dir);
            Files.writeString(dir.resolve("scene_" + f + ".vjava"), body.toString(), StandardCharsets.UTF_8);
        }
        return expected;
    }

    private static JsonObject request(JsonRpcConnection conn, int id, String method, String params)
            throws IOException {
        conn.request(id, method, params == null ? null : JsonParser.parseString(params));
        while (true) {
            JsonRpcConnection.Message msg = conn.read();
            if (msg == null) {
                throw new IOException("Server beendet");
            }
            JsonObject obj = msg.json();
            if (obj != null && obj.has("id") && !obj.has("method") && !obj.get("id").isJsonNull()
                    && obj.get("id").getAsInt() == id) {
                return obj;
            }
        }
    }
}
