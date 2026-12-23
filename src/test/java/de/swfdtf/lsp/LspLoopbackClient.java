package de.swfdtf.lsp;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;

/** Testhelfer: echter {@link VJavaLanguageServer} hinter einem Loopback-Socket. */
final class LspLoopbackClient implements AutoCloseable {

    private final Socket client;
    private final Socket accepted;
    private final JsonRpcConnection connection;
    private int nextId;

    LspLoopbackClient(VJavaLanguageServer server, String capabilities) throws IOException {
        try (ServerSocket listener = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
            client = new Socket(InetAddress.getLoopbackAddress(), listener.getLocalPort());
            accepted = listener.accept();
        }
        client.setTcpNoDelay(true);
        accepted.setTcpNoDelay(true);
        client.setSoTimeout(30_000);
        LspTransport transport = LspTransport.of(accepted.getInputStream(), accepted.getOutputStream());
        Thread thread = new Thread(() -> {
            try {
                server.run(transport);
            } catch (IOException e) {
                // Verbindung geschlossen.
            }
        }, "lsp-test-server");
        thread.setDaemon(true);
        thread.start();
        connection = new JsonRpcConnection(client.getInputStream(), client.getOutputStream());
        request("initialize", "{\"capabilities\":" + capabilities + "}");
    }

    JsonObject request(String method, String params) throws IOException {
        int id = ++nextId;
        connection.request(id, method, JsonParser.parseString(params));
        while (true) {
            JsonObject message = read();
            if (!message.has("method") && message.has("id") && message.get("id").getAsInt() == id) {
                return message;
            }
        }
    }

    void notify(String method, JsonObject params) throws IOException {
        connection.notify(method, params);
    }

    JsonObject await(String method) throws IOException {
        while (true) {
            JsonObject message = read();
            if (message.has("method") && method.equals(message.get("method").getAsString())) {
                return message;
            }
        }
    }

    private JsonObject read() throws IOException {
        JsonRpcConnection.Message message = connection.read();
        if (message == null || message.json() == null) {
            throw new IOException("Verbindung beendet");
        }
        return message.json();
    }

    @Override
    public void close() throws IOException {
        client.close();
        accepted.close();
    }
}
