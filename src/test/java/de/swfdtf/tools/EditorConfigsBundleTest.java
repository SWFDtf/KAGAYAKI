package de.swfdtf.tools;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Konfigurationen für Zed/Helix ({@code #5351}) und Emacs/Sublime ({@code #5352}). Die Editoren selbst werden
 * nicht gestartet; belegt ist, dass der in den Dateien eingetragene Befehl den echten Sprachserver startet und
 * dieser Diagnosen bzw. Vervollständigungen liefert.
 */
class EditorConfigsBundleTest {

    private static final Pattern QUOTED = Pattern.compile("\"((?:[^\"\\\\]++|\\\\.)*+)\"");

    @Test
    void generatesAllFilesWithServerCommand(@TempDir Path dir) throws IOException {
        List<String> command = List.of("java", "-cp", "/pfad mit \"x\"/*", "Server", "--stdio");
        EditorConfigsBundle.write(dir, command, dir.resolve("grammar"));
        LegacyEditorPackages.write(dir, command);
        for (String file : List.of("helix/languages.toml", "zed/extension.toml", "zed/Cargo.toml",
                "zed/src/lib.rs", "zed/languages/vjava/config.toml", "zed/languages/vjava/highlights.scm",
                "emacs/vjava-mode.el", "sublime/LSP.sublime-settings", "sublime/vJava.sublime-syntax")) {
            assertTrue(Files.size(dir.resolve(file)) > 0, file);
        }
        String helix = Files.readString(dir.resolve("helix/languages.toml"));
        assertTrue(helix.contains("language-servers = [\"vjava-lsp\"]"), helix);
        assertEquals(command, strings(line(helix, "command = ") + line(helix, "args = ")));
        String rust = Files.readString(dir.resolve("zed/src/lib.rs"));
        assertTrue(rust.contains("command: \"java\".into()"), rust);
        assertFalse(rust.contains("ARGS"), rust);
        JsonObject client = JsonParser.parseString(Files.readString(dir.resolve("sublime/LSP.sublime-settings")))
                .getAsJsonObject().getAsJsonObject("clients").getAsJsonObject("vjava");
        assertEquals(command.size(), client.getAsJsonArray("command").size());
        String emacs = Files.readString(dir.resolve("emacs/vjava-mode.el"));
        assertTrue(emacs.contains("eglot-server-programs"), emacs);
        assertEquals(command, strings(line(emacs, "(defvar vjava-server-command ")));
    }

    @Test
    @Timeout(120)
    void configuredCommandStartsServerWithDiagnosticsAndCompletion(@TempDir Path dir) throws Exception {
        String helix = EditorConfigsBundle.files(List.of("java"), dir).get("helix/languages.toml");
        assertTrue(helix.contains("command = \"java\""));
        List<String> command = new ArrayList<>(List.of(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                "-Duser.home=" + dir, "-cp", System.getProperty("java.class.path"),
                "de.swfdtf.lsp.VJavaLanguageServer", "--stdio"));
        String emacs = LegacyEditorPackages.files(command).get("emacs/vjava-mode.el");
        Process server = new ProcessBuilder(strings(line(emacs, "(defvar vjava-server-command ")))
                .redirectError(ProcessBuilder.Redirect.DISCARD).start();
        try {
            OutputStream out = server.getOutputStream();
            InputStream in = new BufferedInputStream(server.getInputStream());
            String uri = dir.resolve("main.vjava").toUri().toString();
            send(out, "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"capabilities\":{}}}");
            send(out, "{\"jsonrpc\":\"2.0\",\"method\":\"initialized\",\"params\":{}}");
            send(out, "{\"jsonrpc\":\"2.0\",\"method\":\"textDocument/didOpen\",\"params\":{\"textDocument\":"
                    + "{\"uri\":\"" + uri + "\",\"languageId\":\"vjava\",\"version\":1,"
                    + "\"text\":\"label start:\\n    jump nirgendwo\\n    ju\\n\"}}}");
            JsonObject diagnostics = await(in, "textDocument/publishDiagnostics");
            assertFalse(diagnostics.getAsJsonObject("params").getAsJsonArray("diagnostics").isEmpty());
            send(out, "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"textDocument/completion\",\"params\":"
                    + "{\"textDocument\":{\"uri\":\"" + uri + "\"},\"position\":{\"line\":2,\"character\":6}}}");
            JsonObject completion = await(in, null);
            assertTrue(completion.get("result").toString().contains("\"jump\""), completion.toString());
        } finally {
            server.destroy();
            assertTrue(server.waitFor(20, TimeUnit.SECONDS));
        }
    }

    private static String line(String text, String prefix) {
        return text.lines().filter(l -> l.startsWith(prefix)).findFirst().orElseThrow();
    }

    private static List<String> strings(String text) {
        List<String> result = new ArrayList<>();
        for (Matcher m = QUOTED.matcher(text); m.find(); ) {
            result.add(m.group(1).replace("\\\"", "\"").replace("\\\\", "\\"));
        }
        return result;
    }

    private static void send(OutputStream out, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        out.write(("Content-Length: " + body.length + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        out.write(body);
        out.flush();
    }

    /** Liest bis zur genannten Benachrichtigung, bei {@code null} bis zur Antwort 2. */
    private static JsonObject await(InputStream in, String method) throws IOException {
        while (true) {
            StringBuilder header = new StringBuilder();
            while (!header.toString().endsWith("\r\n\r\n")) {
                int b = in.read();
                if (b < 0) {
                    throw new IOException("Server beendet");
                }
                header.append((char) b);
            }
            Matcher length = Pattern.compile("Content-Length: (\\d+)").matcher(header);
            assertTrue(length.find());
            JsonObject message = JsonParser.parseString(new String(in.readNBytes(Integer.parseInt(length.group(1))),
                    StandardCharsets.UTF_8)).getAsJsonObject();
            if (method == null ? message.has("id") && message.get("id").getAsInt() == 2
                    : message.has("method") && method.equals(message.get("method").getAsString())) {
                return message;
            }
        }
    }
}
