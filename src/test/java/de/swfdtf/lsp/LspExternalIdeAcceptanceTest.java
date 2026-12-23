package de.swfdtf.lsp;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Abnahme {@code #1320}: LSP-Client gegen {@code initialize}, Vervollständigung und Go-to-Definition über TCP. */
class LspExternalIdeAcceptanceTest {

    private static final String URI = "file:///lsp-accept/main.vjava";

    @Test
    void initializeCompletionAndDefinitionConformOverTcp() throws IOException {
        try (LspLoopbackClient client = new LspLoopbackClient(new VJavaLanguageServer(), "{}")) {
            JsonObject init = client.request("initialize", "{\"capabilities\":{}}");
            assertTrue(init.has("error"), "zweites initialize ist laut Spezifikation ein Fehler");
            client.notify("textDocument/didOpen", JsonParser.parseString("{\"textDocument\":{\"uri\":\"" + URI
                    + "\",\"languageId\":\"vjava\",\"version\":1,\"text\":"
                    + "\"label start:\\n    jump ende\\n\\nlabel ende:\\n    return\\n\"}}").getAsJsonObject());
            String position = "{\"textDocument\":{\"uri\":\"" + URI
                    + "\"},\"position\":{\"line\":1,\"character\":10}}";

            JsonObject completion = client.request("textDocument/completion", position);
            assertTrue(completion.get("result").toString().contains("\"ende\""), completion.toString());

            JsonObject definition = client.request("textDocument/definition", position);
            String result = definition.get("result").toString();
            assertTrue(result.contains(URI), result);
            JsonObject location = definition.get("result").isJsonArray()
                    ? definition.getAsJsonArray("result").get(0).getAsJsonObject()
                    : definition.getAsJsonObject("result");
            JsonObject range = location.has("range") ? location.getAsJsonObject("range")
                    : location.getAsJsonObject("targetSelectionRange");
            assertEquals(3, range.getAsJsonObject("start").get("line").getAsInt());
        }
    }
}
