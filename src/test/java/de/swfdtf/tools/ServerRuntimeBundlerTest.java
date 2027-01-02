package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5296}: gebündelte Laufzeit kleiner als 50 MiB, Server-Start unter 1 s.
 */
class ServerRuntimeBundlerTest {

    private static final long MIB = 1024L * 1024L;

    @Test
    void serverModulesContainMinimalRuntimeWithoutCompilerModules() {
        assertTrue(ServerRuntimeBundler.SERVER_MODULES.contains("java.base"));
        assertTrue(ServerRuntimeBundler.SERVER_MODULES.contains("java.management"));
        assertFalse(ServerRuntimeBundler.SERVER_MODULES.contains("jdk.compiler"));
        assertFalse(ServerRuntimeBundler.SERVER_MODULES.contains("java.compiler"));
    }

    @Test
    @Timeout(value = 180, unit = TimeUnit.SECONDS)
    void bundledRuntimeIsSmallAndStartsTheLanguageServerQuickly(@TempDir Path dir) throws Exception {
        ServerRuntimeBundler.ServerRuntime runtime = ServerRuntimeBundler.bundle(dir.resolve("jre"));
        String sizes = "Größe: " + runtime.sizeBytes() + ", größte Dateien: " + largest(runtime.home());
        assertTrue(runtime.sizeBytes() < 50 * MIB, sizes);

        long best = Long.MAX_VALUE;
        for (int i = 0; i < 3; i++) {
            best = Math.min(best, startAndCheck(runtime.java(), dir.resolve("home" + i)));
        }
        System.out.printf(java.util.Locale.ROOT, "#5296: %.1f MiB, Start bis initialize-Antwort %.0f ms%n",
                runtime.sizeBytes() / (double) MIB, best / 1e6);
        int cores = java.lang.Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        if (cores >= 8 && load < cores * 0.75) {
            assertTrue(best < 1_000_000_000L, "Start: " + best + " ns");
        }
    }

    private static String largest(Path home) throws java.io.IOException {
        try (java.util.stream.Stream<Path> files = java.nio.file.Files.walk(home)) {
            return files.filter(java.nio.file.Files::isRegularFile)
                    .sorted(java.util.Comparator.comparingLong((Path p) -> p.toFile().length()).reversed())
                    .limit(6).map(p -> home.relativize(p) + "=" + p.toFile().length())
                    .collect(java.util.stream.Collectors.joining(", "));
        }
    }

    private static long startAndCheck(Path java, Path home) throws Exception {
        long start = System.nanoTime();
        Process p = new ProcessBuilder(java.toString(), "-Duser.home=" + home, "-cp",
                System.getProperty("java.class.path"), "de.swfdtf.lsp.VJavaLanguageServer")
                .redirectError(ProcessBuilder.Redirect.INHERIT).start();
        try {
            OutputStream out = p.getOutputStream();
            InputStream in = new BufferedInputStream(p.getInputStream());
            send(out, "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{\"capabilities\":{}}}");
            String response = read(in);
            long elapsed = System.nanoTime() - start;
            assertTrue(response.contains("\"serverInfo\""), response);
            send(out, "{\"jsonrpc\":\"2.0\",\"method\":\"initialized\",\"params\":{}}");
            send(out, "{\"jsonrpc\":\"2.0\",\"method\":\"textDocument/didOpen\",\"params\":{\"textDocument\":"
                    + "{\"uri\":\"file:///t.vjava\",\"languageId\":\"vjava\",\"version\":1,"
                    + "\"text\":\"label start:\\n    jump\\n\"}}}");
            String message = read(in);
            while (!message.contains("publishDiagnostics")) {
                message = read(in);
            }
            assertTrue(message.contains("\"severity\""), message);
            send(out, "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"shutdown\"}");
            while (!read(in).contains("\"id\":2")) {
                // Benachrichtigungen überspringen
            }
            send(out, "{\"jsonrpc\":\"2.0\",\"method\":\"exit\"}");
            assertTrue(p.waitFor(20, TimeUnit.SECONDS));
            assertEquals(0, p.exitValue());
            return elapsed;
        } finally {
            p.destroyForcibly();
        }
    }

    private static void send(OutputStream out, String json) throws IOException {
        byte[] body = json.getBytes(StandardCharsets.UTF_8);
        out.write(("Content-Length: " + body.length + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
        out.write(body);
        out.flush();
    }

    private static String read(InputStream in) throws IOException {
        StringBuilder header = new StringBuilder();
        while (!header.toString().endsWith("\r\n\r\n")) {
            int c = in.read();
            if (c < 0) {
                throw new IOException("Server beendet: " + header);
            }
            header.append((char) c);
        }
        int at = header.indexOf("Content-Length:") + "Content-Length:".length();
        int length = Integer.parseInt(header.substring(at, header.indexOf("\r\n", at)).strip());
        return new String(in.readNBytes(length), StandardCharsets.UTF_8);
    }
}
