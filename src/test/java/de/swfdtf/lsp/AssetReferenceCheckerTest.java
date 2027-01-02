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
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5267}: Existenz-, Typ-, Dateikopf-Format- und Dimensionsprüfung für referenzierte
 * Bilder, Sounds und Schriften.
 */
@Timeout(30)
class AssetReferenceCheckerTest {

    private static final String URI = "file:///ws/assets.vjava";

    private static List<AnalysisDatabase.Diagnostic> check(String text) {
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(URI, text);
        return AssetReferenceChecker.check(db, URI);
    }

    private static byte[] pngHeader(int width, int height) {
        ByteBuffer buf = ByteBuffer.allocate(24).order(ByteOrder.BIG_ENDIAN);
        buf.put(new byte[] {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A});
        buf.putInt(13);
        buf.put("IHDR".getBytes(StandardCharsets.US_ASCII));
        buf.putInt(width);
        buf.putInt(height);
        return buf.array();
    }

    private static byte[] wavHeader() {
        return "RIFF\0\0\0\0WAVEfmt ".getBytes(StandardCharsets.US_ASCII);
    }

    private static byte[] oggHeader() {
        return "OggS\0\2\0\0\0\0\0\0".getBytes(StandardCharsets.US_ASCII);
    }

    private static byte[] ttfHeader() {
        return new byte[] {0x00, 0x01, 0x00, 0x00, 0x00, 0x0C, 0x00, (byte) 0x80};
    }

    @Test
    void audioFileAtImageSpotIsTypeError() {
        List<AnalysisDatabase.Diagnostic> found = check("image bg_park = \"audio/theme.ogg\"\n");
        assertEquals(1, found.size(), found.toString());
        AnalysisDatabase.Diagnostic d = found.get(0);
        assertEquals(AssetReferenceChecker.TYPE_MISMATCH, d.code());
        assertEquals(AnalysisDatabase.Severity.ERROR, d.severity());
        assertEquals(1, d.line());
        assertEquals(18, d.column(), "Spalte des Pfads");
        assertTrue(d.message().contains("erwartet Bild"), d.message());
    }

    @Test
    void matchingTypesAreAccepted() {
        assertTrue(check("image bg = \"bg/park.png\"\nplay music \"audio/theme.ogg\"\n").isEmpty());
    }

    @Test
    void imageInPlayAndFontTagAreTypeErrors() {
        List<AnalysisDatabase.Diagnostic> found = check(
                "play sound \"bg/park.png\"\nlabel a:\n    \"{font=bg/park.png}Hallo\"\n");
        assertEquals(2, found.size(), found.toString());
        assertTrue(found.stream().allMatch(d -> d.code().equals(AssetReferenceChecker.TYPE_MISMATCH)));
    }

    @Test
    void unknownExtensionsAreNotJudged() {
        assertTrue(check("image x = \"bg/park.xyz\"\n").isEmpty());
    }

    @Test
    void detectsDisguisedAudioHeaderCorruptFormatMissingFilesAndDimensionMismatch(@TempDir Path dir)
            throws IOException {
        Files.createDirectories(dir.resolve("bg"));
        Files.createDirectories(dir.resolve("audio"));
        Files.createDirectories(dir.resolve("fonts"));
        Files.write(dir.resolve("bg/valid.png"), pngHeader(1920, 1080));
        Files.write(dir.resolve("bg/small.png"), pngHeader(640, 360));
        Files.write(dir.resolve("bg/zero.png"), pngHeader(0, 100));
        Files.write(dir.resolve("bg/fake_audio.png"), oggHeader());
        Files.write(dir.resolve("bg/corrupt.png"), "NOT_A_VALID_FILE_HEADER".getBytes(StandardCharsets.UTF_8));
        Files.write(dir.resolve("audio/bgm.wav"), wavHeader());
        Files.write(dir.resolve("fonts/ui.ttf"), ttfHeader());

        String text = """
                # @expect-size 1920x1080
                image bg_ok = "bg/valid.png"
                # @expect-size 1920x1080
                image bg_wrong_size = "bg/small.png"
                image bg_zero = "bg/zero.png"
                image bg_fake = "bg/fake_audio.png"
                image bg_bad = "bg/corrupt.png"
                label start:
                    play music "audio/bgm.wav"
                    voice "audio/missing.ogg"
                    "{font=fonts/ui.ttf}OK {font=fonts/missing.ttf}Fehlt"
                """;
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(URI, text);

        List<AnalysisDatabase.Diagnostic> diags = AssetReferenceChecker.check(db, URI, dir::resolve);
        assertEquals(6, diags.size(), diags.toString());
        assertTrue(diags.stream().anyMatch(d -> d.line() == 4
                && AssetReferenceChecker.INVALID_DIMENSIONS.equals(d.code())));
        assertTrue(diags.stream().anyMatch(d -> d.line() == 5
                && AssetReferenceChecker.INVALID_DIMENSIONS.equals(d.code())));
        assertTrue(diags.stream().anyMatch(d -> d.line() == 6
                && AssetReferenceChecker.TYPE_MISMATCH.equals(d.code())));
        assertTrue(diags.stream().anyMatch(d -> d.line() == 7
                && AssetReferenceChecker.INVALID_FORMAT.equals(d.code())));
        assertTrue(diags.stream().anyMatch(d -> d.line() == 10
                && AssetReferenceChecker.MISSING.equals(d.code())));
        assertTrue(diags.stream().anyMatch(d -> d.line() == 11
                && AssetReferenceChecker.MISSING.equals(d.code())));
    }

    @Test
    void languageServerPublishesHeaderTypeMismatchAndDimensionErrors(@TempDir Path dir) throws Exception {
        Files.createDirectories(dir.resolve("bg"));
        Files.write(dir.resolve("bg/disguised.png"), oggHeader());
        Path script = dir.resolve("main.vjava");
        String src = "image bg_park = \"bg/disguised.png\"\nlabel start:\n    return\n";
        Files.writeString(script, src, StandardCharsets.UTF_8);

        PipedOutputStream toServer = new PipedOutputStream();
        PipedInputStream serverIn = new PipedInputStream(toServer, 1 << 20);
        PipedOutputStream toClient = new PipedOutputStream();
        PipedInputStream clientIn = new PipedInputStream(toClient, 1 << 20);
        VJavaLanguageServer server = new VJavaLanguageServer();
        ExecutorService exec = Executors.newSingleThreadExecutor();
        try {
            Future<Integer> exit = exec.submit(() -> server.run(LspTransport.of(serverIn, toClient)));
            JsonRpcConnection conn = new JsonRpcConnection(clientIn, toServer);

            request(conn, 1, "initialize",
                    "{\"processId\": null, \"rootUri\": \"" + dir.toUri() + "\", \"capabilities\": {}}");
            conn.notify("initialized", new JsonObject());

            String uri = script.toUri().toString();
            JsonObject diagResp = request(conn, 2, "textDocument/diagnostic",
                    "{\"textDocument\": {\"uri\": \"" + uri + "\"}}");
            JsonArray items = diagResp.getAsJsonObject("result").getAsJsonArray("items");
            boolean foundMismatch = false;
            for (int i = 0; i < items.size(); i++) {
                JsonObject item = items.get(i).getAsJsonObject();
                if (AssetReferenceChecker.TYPE_MISMATCH.equals(item.get("code").getAsString())) {
                    foundMismatch = true;
                }
            }
            assertTrue(foundMismatch, "Server muss ASSET_TYPE_MISMATCH melden: " + items);

            request(conn, 3, "shutdown", null);
            conn.notify("exit", null);
            assertEquals(0, exit.get(10, TimeUnit.SECONDS));
        } finally {
            exec.shutdownNow();
        }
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
