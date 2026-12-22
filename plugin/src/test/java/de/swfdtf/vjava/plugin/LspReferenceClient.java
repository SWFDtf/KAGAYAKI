package de.swfdtf.vjava.plugin;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.lsp.JsonRpcConnection;
import de.swfdtf.lsp.LspTransport;
import de.swfdtf.lsp.VJavaLanguageServer;

import java.io.IOException;
import java.io.PipedInputStream;
import java.io.PipedOutputStream;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** The real language server of the engine, talked to over JSON-RPC. */
final class LspReferenceClient implements AutoCloseable {

    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final JsonRpcConnection connection;
    private int nextId = 1;

    LspReferenceClient() throws IOException {
        PipedOutputStream toServer = new PipedOutputStream();
        PipedInputStream serverIn = new PipedInputStream(toServer, 1 << 22);
        PipedOutputStream toClient = new PipedOutputStream();
        PipedInputStream clientIn = new PipedInputStream(toClient, 1 << 22);
        VJavaLanguageServer server = new VJavaLanguageServer();
        executor.submit(() -> server.run(LspTransport.of(serverIn, toClient)));
        connection = new JsonRpcConnection(clientIn, toServer);
        request("initialize", "{\"capabilities\": {}}");
        notify("initialized", "{}");
    }

    void open(String uri, String text) throws IOException {
        notify("textDocument/didOpen", "{\"textDocument\": {\"uri\": " + new Gson().toJson(uri)
                + ", \"languageId\": \"vjava\", \"version\": 1, \"text\": " + new Gson().toJson(text) + "}}");
    }

    JsonElement references(String uri, int line, int character) throws IOException {
        return request("textDocument/references", "{\"textDocument\": {\"uri\": " + new Gson().toJson(uri)
                + "}, \"position\": {\"line\": " + line + ", \"character\": " + character
                + "}, \"context\": {\"includeDeclaration\": false}}").get("result");
    }

    private void notify(String method, String params) throws IOException {
        connection.write(message(method, params));
    }

    private JsonObject request(String method, String params) throws IOException {
        int id = nextId++;
        JsonObject message = message(method, params);
        message.addProperty("id", id);
        connection.write(message);
        while (true) {
            JsonObject answer = connection.read().json();
            if (answer.has("id") && !answer.has("method") && answer.get("id").getAsInt() == id) {
                return answer;
            }
        }
    }

    private static JsonObject message(String method, String params) {
        JsonObject message = new JsonObject();
        message.addProperty("jsonrpc", "2.0");
        message.addProperty("method", method);
        message.add("params", JsonParser.parseString(params));
        return message;
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }
}
