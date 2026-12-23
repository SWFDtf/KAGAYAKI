package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import javax.xml.parsers.DocumentBuilderFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft Eclipse-Plugin-Dateien und das Serverkommando ({@code #5394}); Eclipse selbst wird nicht gestartet.
 */
class AdditionalIdeClientsTest {

    @Test
    void writesWellFormedPlugin(@TempDir Path dir) throws Exception {
        AdditionalIdeClients.writeEclipsePlugin(dir, "/opt/java", "a \"b\".jar");

        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(dir.resolve("plugin.xml").toFile());
        assertTrue(Files.readString(dir.resolve("META-INF/MANIFEST.MF")).contains("org.eclipse.lsp4e"));
        assertTrue(Files.readString(dir.resolve("src/de/swfdtf/eclipse/vjava/VJavaConnectionProvider.java"))
                .contains("\"a \\\"b\\\".jar\", \"de.swfdtf.lsp.VJavaLanguageServer\", \"--stdio\""));
    }

    @Test
    @Timeout(value = 60, unit = TimeUnit.SECONDS)
    void serverCommandAnswersWithDiagnosticsAndCompletion(@TempDir Path home) throws Exception {
        List<String> command = new ArrayList<>(AdditionalIdeClients.serverCommand(
                Path.of(System.getProperty("java.home"), "bin", "java").toString(),
                System.getProperty("java.class.path")));
        command.add(1, "-Duser.home=" + home);
        Process process = new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.DISCARD).start();
        // Blockierendes Lesen ignoriert @Timeout: der Wächter beendet den Server, das Lesen endet dann mit EOF.
        CompletableFuture.delayedExecutor(30, TimeUnit.SECONDS).execute(process::destroyForcibly);
        try {
            OutputStream out = process.getOutputStream();
            InputStream in = process.getInputStream();
            send(out, "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"capabilities\":{}}}");
            assertTrue(await(in, "\"id\":1").contains("completionProvider"));
            send(out, "{\"jsonrpc\":\"2.0\",\"method\":\"initialized\",\"params\":{}}");
            send(out, "{\"jsonrpc\":\"2.0\",\"method\":\"textDocument/didOpen\",\"params\":{\"textDocument\":"
                    + "{\"uri\":\"file:///tmp/a.vjava\",\"languageId\":\"vjava\",\"version\":1,"
                    + "\"text\":\"label start:\\n    menu:\\n    \"}}}");
            assertTrue(await(in, "publishDiagnostics").contains("Expected indented block"));
            send(out, "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"textDocument/completion\",\"params\":"
                    + "{\"textDocument\":{\"uri\":\"file:///tmp/a.vjava\"},"
                    + "\"position\":{\"line\":2,\"character\":4}}}");
            assertTrue(await(in, "\"id\":2").contains("\"label\""));
        } finally {
            process.destroyForcibly();
            assertEquals(true, process.waitFor(10, TimeUnit.SECONDS));
        }
    }

    private static void send(OutputStream out, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        out.write(("Content-Length: " + body.length + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        out.write(body);
        out.flush();
    }

    private static String await(InputStream in, String marker) throws IOException {
        while (true) {
            StringBuilder header = new StringBuilder();
            while (header.indexOf("\r\n\r\n") < 0) {
                int b = in.read();
                if (b < 0) {
                    throw new IOException("Server beendet, erwartet: " + marker);
                }
                header.append((char) b);
            }
            int length = Integer.parseInt(header.toString().replaceAll("(?s).*Content-Length: (\\d+).*", "$1"));
            String message = new String(in.readNBytes(length), StandardCharsets.UTF_8);
            if (message.contains(marker)) {
                return message;
            }
        }
    }
}
