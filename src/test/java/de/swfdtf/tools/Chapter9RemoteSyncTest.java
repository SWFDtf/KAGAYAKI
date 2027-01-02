package de.swfdtf.tools;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2680}: Abgleich gegen einen nachgestellten Weblate-Server. */
class Chapter9RemoteSyncTest {

    @TempDir
    Path dir;

    @Test
    void uploadsChangedSourcesAndTakesOnlyApprovedStrings() throws IOException, InterruptedException {
        List<String> uploads = new ArrayList<>();
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        String base = "http://127.0.0.1:" + server.getAddress().getPort() + "/api/translations/p/c";
        server.createContext("/", exchange -> {
            String path = exchange.getRequestURI().getPath();
            assertEquals("Token t", exchange.getRequestHeaders().getFirst("Authorization"));
            String answer = "{}";
            if (path.endsWith("/file/")) {
                uploads.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            } else if (exchange.getRequestURI().getQuery().contains("page=2")) {
                answer = "{\"next\":null,\"results\":[{\"context\":\"start#2\",\"source\":[\"Zwei\"],"
                        + "\"target\":[\"Two\"],\"state\":20}]}";
            } else {
                answer = "{\"next\":\"" + base + "/en/units/?page=2\",\"results\":[{\"context\":\"start#1\","
                        + "\"source\":[\"Eins\"],\"target\":[\"One\"],\"state\":30}]}";
            }
            byte[] bytes = answer.getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
        server.start();
        try {
            Files.writeString(dir.resolve("main.vjava"), "label start:\n    \"Eins\"\n    \"Zwei\"\n");
            RemoteLocSyncCli cli = new RemoteLocSyncCli(base, "t");

            assertEquals(2, cli.push(dir, "de", true).size());
            assertTrue(uploads.isEmpty());
            cli.push(dir, "de", false);
            assertTrue(cli.push(dir, "de", false).isEmpty());
            assertEquals(1, uploads.size());
            Files.writeString(dir.resolve("main.vjava"), "label start:\n    \"Eins\"\n    \"Drei\"\n");
            assertEquals(List.of("- start#2 Zwei", "+ start#2 Drei"), cli.push(dir, "de", false));
            assertEquals(2, uploads.size());
            assertTrue(uploads.get(1).contains("msgid \"Drei\""));

            Files.writeString(dir.resolve("main.vjava"), "label start:\n    \"Eins\"\n    \"Zwei\"\n");
            assertFalse(cli.pull(dir, "en", "english", false).isEmpty());
            String pulled = Files.readString(dir.resolve("tl/english/weblate.vjava"));
            assertTrue(pulled.contains("new \"One\""));
            assertFalse(pulled.contains("Two"));
        } finally {
            server.stop(0);
        }
    }
}
