package de.swfdtf.lsp;

import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.BufferedInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft den {@link VJavaDebugAdapter} im Socket-Modus ({@code --socket <port>}, #1310): Ein DAP-Client auf
 * Loopback-TCP steuert {@code launch}, {@code setBreakpoints}, {@code stepIn} und {@code evaluate} vollständig
 * über den Socket. Der Adapter läuft wie in {@code main} über {@code run(in, out)} auf den Socket-Streams.
 */
@Timeout(60)
class VJavaDebugAdapterSocketTest {

    private static final String SCRIPT = """
            label start:
                $score = 1
                "Erste Zeile"
                $score = 2
                "Zweite Zeile"
                "Ende"
            """;

    /** DAP-Client über einen TCP-Socket mit Hintergrundleser für Antworten und Ereignisse. */
    private static final class SocketClient implements AutoCloseable {
        private static final Gson GSON = new Gson();
        private final Socket socket;
        private final OutputStream out;
        private final BlockingQueue<JsonObject> responses = new LinkedBlockingQueue<>();
        private final BlockingQueue<JsonObject> events = new LinkedBlockingQueue<>();
        private int seq;

        SocketClient(Socket socket) throws IOException {
            this.socket = socket;
            this.out = socket.getOutputStream();
            Thread reader = new Thread(() -> readLoop(socket), "dap-socket-client");
            reader.setDaemon(true);
            reader.start();
        }

        private void readLoop(Socket s) {
            try (InputStream in = new DataInputStream(new BufferedInputStream(s.getInputStream()))) {
                JsonObject msg;
                while ((msg = readMessage(in)) != null) {
                    if ("response".equals(msg.get("type").getAsString())) {
                        responses.add(msg);
                    } else {
                        events.add(msg);
                    }
                }
            } catch (IOException ignored) {
                // Socket geschlossen: Lesen endet.
            }
        }

        private static JsonObject readMessage(InputStream in) throws IOException {
            int length = -1;
            while (true) {
                StringBuilder line = new StringBuilder();
                int b;
                while ((b = in.read()) >= 0 && b != '\n') {
                    if (b != '\r') {
                        line.append((char) b);
                    }
                }
                if (b < 0) {
                    return null;
                }
                String s = line.toString().strip();
                if (s.isEmpty()) {
                    break;
                }
                if (s.toLowerCase().startsWith("content-length:")) {
                    length = Integer.parseInt(s.substring(15).trim());
                }
            }
            return JsonParser.parseString(new String(in.readNBytes(length), StandardCharsets.UTF_8))
                    .getAsJsonObject();
        }

        JsonObject request(String command, JsonObject args) throws Exception {
            JsonObject r = new JsonObject();
            int id = ++seq;
            r.addProperty("seq", id);
            r.addProperty("type", "request");
            r.addProperty("command", command);
            r.add("arguments", args == null ? new JsonObject() : args);
            byte[] body = GSON.toJson(r).getBytes(StandardCharsets.UTF_8);
            out.write(("Content-Length: " + body.length + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
            out.write(body);
            out.flush();
            JsonObject resp = responses.poll(20, TimeUnit.SECONDS);
            assertNotNull(resp, "Antwort auf " + command);
            assertEquals(id, resp.get("request_seq").getAsInt());
            return resp;
        }

        JsonObject event(String name) throws Exception {
            long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(20);
            while (System.nanoTime() < deadline) {
                JsonObject e = events.poll(100, TimeUnit.MILLISECONDS);
                if (e != null && name.equals(e.get("event").getAsString())) {
                    return e;
                }
            }
            throw new AssertionError("Ereignis " + name + " blieb aus");
        }

        @Override
        public void close() throws IOException {
            socket.close();
        }
    }

    private static JsonObject obj(Object... kv) {
        JsonObject o = new JsonObject();
        for (int i = 0; i < kv.length; i += 2) {
            Object v = kv[i + 1];
            if (v instanceof JsonElement e) {
                o.add((String) kv[i], e);
            } else if (v instanceof Number n) {
                o.addProperty((String) kv[i], n);
            } else {
                o.addProperty((String) kv[i], String.valueOf(v));
            }
        }
        return o;
    }

    @Test
    void launchBreakpointStepInAndEvaluateRunOverSocket(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("main.vjava");
        Files.writeString(file, SCRIPT, StandardCharsets.UTF_8);

        try (ServerSocket server = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            Thread adapterThread = new Thread(() -> {
                try (Socket accepted = server.accept()) {
                    new VJavaDebugAdapter().run(accepted.getInputStream(), accepted.getOutputStream());
                } catch (IOException ignored) {
                    // Verbindung beendet.
                }
            }, "dap-socket-adapter");
            adapterThread.setDaemon(true);
            adapterThread.start();

            try (SocketClient client = new SocketClient(new Socket(InetAddress.getLoopbackAddress(),
                    server.getLocalPort()))) {
                assertTrue(client.request("initialize", obj("adapterID", "vjava")).get("success").getAsBoolean());
                client.event("initialized");
                assertTrue(client.request("launch", obj("program", file.toString())).get("success").getAsBoolean());

                JsonObject bp = client.request("setBreakpoints", obj("source", obj("path", file.toString()),
                        "breakpoints", arrayOf(obj("line", 4))));
                assertTrue(bp.getAsJsonObject("body").getAsJsonArray("breakpoints").get(0).getAsJsonObject()
                        .get("verified").getAsBoolean());

                client.request("configurationDone", null);
                JsonObject stopped = client.event("stopped");
                assertEquals("breakpoint", stopped.getAsJsonObject("body").get("reason").getAsString());
                assertEquals(4, topFrameLine(client), "angehalten an der Breakpoint-Zeile");

                JsonObject eval = client.request("evaluate", obj("expression", "$score + 10", "context", "watch"));
                assertTrue(eval.get("success").getAsBoolean(), eval.toString());
                assertTrue(eval.getAsJsonObject("body").get("result").getAsString().startsWith("11"));

                client.request("stepIn", obj("threadId", 1));
                assertEquals("step", client.event("stopped").getAsJsonObject("body").get("reason").getAsString());
                assertEquals(5, topFrameLine(client), "stepIn stoppt auf der nächsten Zeile");

                client.request("continue", obj("threadId", 1));
                client.event("terminated");
            }
        }
    }

    private static JsonArray arrayOf(JsonElement item) {
        JsonArray a = new JsonArray();
        a.add(item);
        return a;
    }

    private static int topFrameLine(SocketClient client) throws Exception {
        JsonObject st = client.request("stackTrace", obj("threadId", 1));
        return st.getAsJsonObject("body").getAsJsonArray("stackFrames").get(0).getAsJsonObject()
                .get("line").getAsInt();
    }
}
