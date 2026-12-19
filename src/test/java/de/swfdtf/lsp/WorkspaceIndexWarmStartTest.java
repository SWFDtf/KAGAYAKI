package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #5246} am echten Server: Ein warmer Start eines 5000-Dateien-Projekts ist in unter 2 s bereit
 * (Initialisierung plus erste projektweite Anfrage über alle Dateien), ohne eine Datei neu zu tokenisieren; die
 * Dateisystem-Beobachtung des Servers erkennt Änderungen ohne Client-Beobachtung.
 */
@Timeout(value = 300, unit = TimeUnit.SECONDS)
class WorkspaceIndexWarmStartTest {

    private static final int FILES = 5000;
    private static final int FILES_PER_DIR = 100;
    private static final long LIMIT_NANOS = TimeUnit.SECONDS.toNanos(2);
    private static final int WARM_RUNS = 3;

    private static String message(String json) {
        return "Content-Length: " + json.getBytes(StandardCharsets.UTF_8).length + "\r\n\r\n" + json;
    }

    private static String request(int id, String method, String params) {
        return message("{\"jsonrpc\":\"2.0\",\"id\":" + id + ",\"method\":\"" + method + "\",\"params\":"
                + params + "}");
    }

    private static String notification(String method, String params) {
        return message("{\"jsonrpc\":\"2.0\",\"method\":\"" + method + "\",\"params\":" + params + "}");
    }

    private static void writeProject(Path root) throws IOException {
        for (int i = 0; i < FILES; i++) {
            Path dir = root.resolve(String.format("dir_%03d", i / FILES_PER_DIR));
            Files.createDirectories(dir);
            String next = String.format("scene_%04d", (i + 1) % FILES);
            Files.writeString(dir.resolve(String.format("scene_%04d.vjava", i)),
                    "label " + String.format("scene_%04d", i) + ":\n    jump " + next + "\n    say \"text\"\n");
        }
    }

    private static JsonObject definitionResponse(Path index, Path project) throws IOException {
        VJavaLanguageServer server = new VJavaLanguageServer().withIndexDirectory(index);
        Path first = project.resolve("dir_000").resolve("scene_0000.vjava");
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        String in = request(1, "initialize", "{\"rootUri\":\"" + project.toUri() + "\",\"capabilities\":{}}")
                + request(2, "textDocument/definition", "{\"textDocument\":{\"uri\":\"" + first.toUri()
                + "\"},\"position\":{\"line\":1,\"character\":10}}");
        server.run(LspTransport.of(new ByteArrayInputStream(in.getBytes(StandardCharsets.UTF_8)), out));
        for (String part : out.toString(StandardCharsets.UTF_8).split("Content-Length: \\d+")) {
            if (!part.isBlank()) {
                JsonObject o = JsonParser.parseString(part.strip()).getAsJsonObject();
                if (o.has("id") && o.get("id").getAsInt() == 2) {
                    return o;
                }
            }
        }
        throw new AssertionError("keine Antwort auf definition");
    }

    private static void assertDefinitionOfScene1(JsonObject response) {
        assertTrue(response.toString().contains("scene_0001.vjava"), response.toString());
    }

    @Test
    void warmServerStartOf5000FilesIsReadyWithinTwoSecondsWithoutTokenizing(@TempDir Path tmp) throws IOException {
        Path project = tmp.resolve("project");
        writeProject(project);
        Path index = tmp.resolve("index");

        long tokenizedBefore = FileTokenIndex.tokenizations();
        long coldStart = System.nanoTime();
        assertDefinitionOfScene1(definitionResponse(index, project));
        long cold = System.nanoTime() - coldStart;
        long coldTokenized = FileTokenIndex.tokenizations() - tokenizedBefore;
        assertTrue(coldTokenized >= FILES && coldTokenized <= FILES + 1,
                "Kaltstart tokenisiert jede Datei einmal, war " + coldTokenized);

        long best = Long.MAX_VALUE;
        for (int run = 0; run < WARM_RUNS; run++) {
            long tokenizedWarmBefore = FileTokenIndex.tokenizations();
            long start = System.nanoTime();
            JsonObject response = definitionResponse(index, project);
            best = Math.min(best, System.nanoTime() - start);
            assertDefinitionOfScene1(response);
            // Nur die angefragte Datei lädt ihre Tokenliste für die Positionsabfrage nach; alle anderen nicht.
            assertTrue(FileTokenIndex.tokenizations() - tokenizedWarmBefore <= 1,
                    "Warmstart darf keine unveränderte Datei neu tokenisieren, war "
                            + (FileTokenIndex.tokenizations() - tokenizedWarmBefore));
        }
        System.out.println("[WorkspaceIndexWarmStartTest] Server, 5000 Dateien: kalt " + cold / 1_000_000
                + " ms, warm best-of-" + WARM_RUNS + " " + best / 1_000_000 + " ms (Kerne="
                + Runtime.getRuntime().availableProcessors() + ", Load="
                + java.lang.management.ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage() + ")");
        if (ProjectFixtures.timingEnforced()) {
            assertTrue(best < LIMIT_NANOS, "Warmstart dauerte " + best / 1_000_000 + " ms, Grenze 2000 ms");
        }
    }

    @Test
    void changedFileIsTokenizedAgainOnWarmStart(@TempDir Path tmp) throws IOException {
        Path project = tmp.resolve("project");
        for (int i = 0; i < 20; i++) {
            Files.createDirectories(project);
            Files.writeString(project.resolve("s" + i + ".vjava"), "label s" + i + ":\n    jump s0\n");
        }
        Path index = tmp.resolve("index");
        definitionResponse(index, project);
        Files.writeString(project.resolve("s3.vjava"), "label s3:\n    jump s0\nlabel extra:\n    jump s0\n");
        long before = FileTokenIndex.tokenizations();
        definitionResponse(index, project);
        assertEquals(1, FileTokenIndex.tokenizations() - before, "nur die geänderte Datei wird neu tokenisiert");
    }

    @Test
    void serverWatchesFileSystemWithoutClientWatchers(@TempDir Path tmp) throws Exception {
        Path project = tmp.resolve("project");
        Files.createDirectories(project);
        Files.writeString(project.resolve("a.vjava"), "label alpha:\n    say \"a\"\n");
        PipedOutputStream clientToServer = new PipedOutputStream();
        PipedInputStream serverIn = new PipedInputStream(clientToServer, 1 << 16);
        PipedOutputStream serverToClient = new PipedOutputStream();
        PipedInputStream clientIn = new PipedInputStream(serverToClient, 1 << 20);
        VJavaLanguageServer server = new VJavaLanguageServer();
        CompletableFuture<Integer> done = CompletableFuture.supplyAsync(() -> {
            try {
                return server.run(LspTransport.of(serverIn, serverToClient));
            } catch (IOException e) {
                throw new IllegalStateException(e);
            }
        });
        try {
            send(clientToServer, request(1, "initialize",
                    "{\"rootUri\":\"" + project.toUri() + "\",\"capabilities\":{}}"));
            readResponse(clientIn, 1);
            send(clientToServer, notification("initialized", "{}"));
            assertTrue(symbolNames(clientToServer, clientIn, 2).contains("alpha"));

            Files.writeString(project.resolve("b.vjava"), "label beta:\n    say \"b\"\n");
            assertTrue(awaitSymbol(clientToServer, clientIn, "beta", true), "neue Datei wird beobachtet");

            Files.writeString(project.resolve("a.vjava"), "label gamma:\n    say \"c\"\n");
            assertTrue(awaitSymbol(clientToServer, clientIn, "gamma", true), "Änderung wird beobachtet");

            Files.delete(project.resolve("b.vjava"));
            assertTrue(awaitSymbol(clientToServer, clientIn, "beta", false), "gelöschte Datei fällt heraus");
        } finally {
            send(clientToServer, request(900, "shutdown", "null"));
            send(clientToServer, notification("exit", "null"));
            clientToServer.close();
            done.get(30, TimeUnit.SECONDS);
        }
    }

    private int nextId = 100;

    private boolean awaitSymbol(PipedOutputStream out, PipedInputStream in, String name, boolean present)
            throws IOException, InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(60);
        while (System.nanoTime() < deadline) {
            if (symbolNames(out, in, nextId++).contains(name) == present) {
                return true;
            }
            Thread.sleep(500);
        }
        return false;
    }

    private static List<String> symbolNames(PipedOutputStream out, PipedInputStream in, int id) throws IOException {
        send(out, request(id, "workspace/symbol", "{\"query\":\"\"}"));
        JsonArray result = readResponse(in, id).getAsJsonArray("result");
        List<String> names = new ArrayList<>();
        result.forEach(e -> names.add(e.getAsJsonObject().get("name").getAsString()));
        return names;
    }

    private static void send(PipedOutputStream out, String text) throws IOException {
        out.write(text.getBytes(StandardCharsets.UTF_8));
        out.flush();
    }

    /** Liest Nachrichten, bis die Antwort mit der Kennung eintrifft (Benachrichtigungen werden übersprungen). */
    private static JsonObject readResponse(InputStream in, int id) throws IOException {
        while (true) {
            int length = -1;
            StringBuilder header = new StringBuilder();
            int c;
            while ((c = in.read()) >= 0) {
                header.append((char) c);
                if (header.toString().endsWith("\r\n\r\n")) {
                    break;
                }
            }
            if (c < 0) {
                throw new IOException("Verbindung beendet");
            }
            for (String line : header.toString().split("\r\n")) {
                if (line.startsWith("Content-Length:")) {
                    length = Integer.parseInt(line.substring("Content-Length:".length()).trim());
                }
            }
            byte[] body = in.readNBytes(length);
            JsonObject o = JsonParser.parseString(new String(body, StandardCharsets.UTF_8)).getAsJsonObject();
            if (o.has("id") && !o.has("method") && o.get("id").getAsInt() == id) {
                return o;
            }
        }
    }
}
