package de.swfdtf.lsp;

import com.google.gson.Gson;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Konformitätssuite des Sprachservers ({@code #5265}).
 *
 * <p>Die Suite spielt Client-Sitzungen über die echten Streams des Servers ab und prüft die Antworten je
 * Anfrage-Kennung. Die hier enthaltene Sitzung ist <strong>rekonstruiert</strong>: Sie folgt dem LSP-Ablauf
 * (Initialisierung, Dokument öffnen, Symbole, Konfiguration, Herunterfahren), ist aber nicht aus VSCode, IntelliJ
 * oder Neovim aufgezeichnet. Echte Aufzeichnungen fehlen, deshalb gilt das Kriterium nur teilweise.</p>
 */
class LspConformanceSuiteTest {

    private static final String ROOT = "file:///conformance";
    private static final String DOCUMENT = "file:///conformance/story.vjava";
    private static final String TEXT = "define lena = Character(\"Lena\")\nlabel start:\n    lena \"Hallo\"\n"
            + "    return\n";

    @Test
    void reconstructedClientSessionReplaysWithoutDeviation() throws IOException {
        ByteArrayOutputStream requests = new ByteArrayOutputStream();
        JsonRpcConnection client = new JsonRpcConnection(InputStream.nullInputStream(), requests);
        client.request(1, "initialize", parse("{\"processId\": null, \"rootUri\": \"" + ROOT + "\", "
                + "\"capabilities\": {\"general\": {\"positionEncodings\": [\"utf-16\"]}}, "
                + "\"workspaceFolders\": [{\"uri\": \"" + ROOT + "\", \"name\": \"conformance\"}]}"));
        client.notify("initialized", parse("{}"));
        client.notify("textDocument/didOpen", parse("{\"textDocument\": {\"uri\": \"" + DOCUMENT
                + "\", \"languageId\": \"vjava\", \"version\": 1, \"text\": " + quote(TEXT) + "}}"));
        client.request(2, "textDocument/documentSymbol", parse("{\"textDocument\": {\"uri\": \"" + DOCUMENT + "\"}}"));
        client.notify("workspace/didChangeConfiguration", parse(
                "{\"settings\": {\"vjava\": {\"formatter\": {\"indentSize\": 2}}}}"));
        client.request(3, "shutdown", null);
        client.notify("exit", null);

        VJavaLanguageServer server = new VJavaLanguageServer();
        ByteArrayOutputStream responses = new ByteArrayOutputStream();
        int exitCode = server.run(LspTransport.of(new ByteArrayInputStream(requests.toByteArray()), responses));

        assertEquals(0, exitCode, "nach shutdown und exit endet der Server mit 0");
        Map<Integer, JsonObject> byId = responsesById(responses.toByteArray());
        assertTrue(byId.get(1).getAsJsonObject("result").has("capabilities"), "initialize liefert Capabilities");
        assertTrue(byId.get(2).get("result").isJsonArray(), "documentSymbol liefert ein Array");
        assertTrue(byId.get(3).get("result").isJsonNull(), "shutdown liefert null");
        assertEquals(2, server.settings().indentSize(), "Konfigurationsänderung wirkt ohne Neustart");
    }

    private static Map<Integer, JsonObject> responsesById(byte[] bytes) throws IOException {
        JsonRpcConnection reader = new JsonRpcConnection(new ByteArrayInputStream(bytes),
                OutputStream.nullOutputStream());
        Map<Integer, JsonObject> out = new HashMap<>();
        JsonRpcConnection.Message m;
        while ((m = reader.read()) != null) {
            JsonObject json = m.json();
            if (json.has("id") && !json.get("id").isJsonNull() && !json.has("method")) {
                out.put(json.get("id").getAsInt(), json);
            }
        }
        return out;
    }

    private static JsonElement parse(String json) {
        return JsonParser.parseString(json);
    }

    private static String quote(String text) {
        return new Gson().toJson(text);
    }
}
