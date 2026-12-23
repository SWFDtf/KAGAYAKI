package de.swfdtf.vjava.plugin.debug;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.BufferedInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

/**
 * Minimal client of the Debug Adapter Protocol over the streams of the adapter process ({@code #5356}).
 */
final class DapClient {

    private final InputStream in;
    private final OutputStream out;
    private final Map<Integer, CompletableFuture<JsonObject>> pending = new ConcurrentHashMap<>();
    private int seq;

    DapClient(InputStream in, OutputStream out) {
        this.in = new BufferedInputStream(in);
        this.out = out;
    }

    /** Reads messages on a daemon thread until the stream ends. */
    void listen(Consumer<JsonObject> events, Runnable closed) {
        Thread reader = new Thread(() -> {
            try {
                for (JsonObject message = read(); message != null; message = read()) {
                    if ("event".equals(message.get("type").getAsString())) {
                        events.accept(message);
                        continue;
                    }
                    CompletableFuture<JsonObject> future = pending.remove(message.get("request_seq").getAsInt());
                    if (future != null) {
                        future.complete(message);
                    }
                }
            } catch (IOException e) {
                // the process ended
            } finally {
                pending.values().forEach(f -> f.completeExceptionally(new IOException("Debug adapter closed")));
                closed.run();
            }
        }, "vjava-dap-reader");
        reader.setDaemon(true);
        reader.start();
    }

    /** @return the response message of the request */
    synchronized CompletableFuture<JsonObject> request(String command, JsonObject arguments) {
        JsonObject message = new JsonObject();
        message.addProperty("seq", ++seq);
        message.addProperty("type", "request");
        message.addProperty("command", command);
        if (arguments != null) {
            message.add("arguments", arguments);
        }
        CompletableFuture<JsonObject> response = new CompletableFuture<>();
        pending.put(seq, response);
        byte[] body = message.toString().getBytes(StandardCharsets.UTF_8);
        try {
            out.write(("Content-Length: " + body.length + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
            out.write(body);
            out.flush();
        } catch (IOException e) {
            pending.remove(seq);
            response.completeExceptionally(e);
        }
        return response;
    }

    private JsonObject read() throws IOException {
        int length = -1;
        StringBuilder line = new StringBuilder();
        for (int b = in.read(); b >= 0; b = in.read()) {
            if (b != '\n') {
                if (b != '\r') {
                    line.append((char) b);
                }
                continue;
            }
            if (line.length() == 0 && length >= 0) {
                return JsonParser.parseString(new String(in.readNBytes(length), StandardCharsets.UTF_8))
                        .getAsJsonObject();
            }
            if (line.toString().startsWith("Content-Length:")) {
                length = Integer.parseInt(line.substring("Content-Length:".length()).strip());
            }
            line.setLength(0);
        }
        return null;
    }
}
