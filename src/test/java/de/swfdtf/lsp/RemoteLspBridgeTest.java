package de.swfdtf.lsp;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.WebSocket;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.CompletionStage;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;
import java.util.function.Predicate;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5326}: Der Server ist über WebSocket erreichbar, und ein
 * WebSocket-Client erhält Diagnosen.
 * Der Test nutzt den JDK-WebSocket-Client gegen den Loopback-Bridge-Server. Ein Monaco-Editor in einem Browser ist
 * nicht Teil des Tests.
 */
@Timeout(60)
class RemoteLspBridgeTest {

    @Test
    void acceptKeyMatchesRfc6455Example() {
        assertEquals("s3pPLMBiTxaQ9kYGzzhZRbK+xOo=", RemoteLspBridge.acceptKey("dGhlIHNhbXBsZSBub25jZQ=="));
    }

    @Test
    void serverFramesRoundTripAcrossLengthClasses() throws IOException {
        for (int len : new int[] {0, 5, 125, 126, 300, 70_000}) {
            byte[] payload = new byte[len];
            for (int i = 0; i < len; i++) {
                payload[i] = (byte) ('a' + i % 26);
            }
            byte[] frame = RemoteLspBridge.encodeFrame(0x1, payload);
            assertEquals(0x81, frame[0] & 0xFF);
            RemoteLspBridge.Frame read = RemoteLspBridge.readFrame(new ByteArrayInputStream(frame));
            assertEquals(0x1, read.opcode());
            assertArrayEquals(payload, read.payload());
        }
    }

    @Test
    void clientMaskedFrameIsUnmasked() throws IOException {
        byte[] text = "{\"id\":1}".getBytes(StandardCharsets.UTF_8);
        byte[] mask = {0x11, 0x22, 0x33, 0x44};
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.write(0x81);
        out.write(0x80 | text.length);
        out.write(mask, 0, 4);
        for (int i = 0; i < text.length; i++) {
            out.write(text[i] ^ mask[i & 3]);
        }
        RemoteLspBridge.Frame read = RemoteLspBridge.readFrame(new ByteArrayInputStream(out.toByteArray()));
        assertArrayEquals(text, read.payload());
    }

    @Test
    void diagnosticsArriveOverWebSocket() throws Exception {
        try (RemoteLspBridge bridge = new RemoteLspBridge(0)) {
            BlockingQueue<JsonObject> received = new LinkedBlockingQueue<>();
            WebSocket.Listener listener = new WebSocket.Listener() {
                private final StringBuilder buffer = new StringBuilder();

                @Override
                public CompletionStage<?> onText(WebSocket ws, CharSequence data, boolean last) {
                    buffer.append(data);
                    if (last) {
                        received.add(JsonParser.parseString(buffer.toString()).getAsJsonObject());
                        buffer.setLength(0);
                    }
                    ws.request(1);
                    return null;
                }
            };
            WebSocket ws = HttpClient.newHttpClient().newWebSocketBuilder()
                    .buildAsync(URI.create("ws://127.0.0.1:" + bridge.port() + "/lsp"), listener)
                    .get(10, TimeUnit.SECONDS);
            try {
                ws.sendText("{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{}}", true).join();
                JsonObject init = await(received, o -> o.has("id") && o.get("id").getAsInt() == 1);
                assertTrue(init.getAsJsonObject("result").has("capabilities"));

                ws.sendText("{\"jsonrpc\":\"2.0\",\"method\":\"initialized\",\"params\":{}}", true).join();
                String uri = "file:///proj/ws.vjava";
                String body = "{\"jsonrpc\":\"2.0\",\"method\":\"textDocument/didOpen\",\"params\":{"
                        + "\"textDocument\":{\"uri\":\"" + uri + "\",\"languageId\":\"vjava\",\"version\":1,"
                        + "\"text\":\"define = = ) (\\n\"}}}";
                ws.sendText(body, true).join();

                JsonObject diag = await(received, o -> o.has("method")
                        && o.get("method").getAsString().equals("textDocument/publishDiagnostics")
                        && o.getAsJsonObject("params").get("uri").getAsString().equals(uri));
                assertNotNull(diag.getAsJsonObject("params").getAsJsonArray("diagnostics"));
                assertTrue(diag.getAsJsonObject("params").getAsJsonArray("diagnostics").size() > 0,
                        "fehlerhafte Datei muss mindestens eine Diagnose erhalten");

                ws.sendText("{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"shutdown\"}", true).join();
                await(received, o -> o.has("id") && o.get("id").getAsInt() == 2);
            } finally {
                ws.sendClose(WebSocket.NORMAL_CLOSURE, "fertig").join();
            }
        }
    }

    private static JsonObject await(BlockingQueue<JsonObject> queue, Predicate<JsonObject> wanted)
            throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
        while (System.nanoTime() < deadline) {
            JsonObject o = queue.poll(500, TimeUnit.MILLISECONDS);
            if (o != null && wanted.test(o)) {
                return o;
            }
        }
        throw new AssertionError("Erwartete Nachricht nicht innerhalb von 20 s");
    }
}
