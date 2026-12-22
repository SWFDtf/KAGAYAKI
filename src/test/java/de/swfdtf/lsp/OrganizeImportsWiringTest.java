package de.swfdtf.lsp;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Protokolltest der Server-Anbindung für {@code #5273}: {@code source.organizeImports} als Code-Action. */
@Timeout(value = 60, unit = TimeUnit.SECONDS)
class OrganizeImportsWiringTest {

    private static String message(String json) {
        return "Content-Length: " + json.getBytes(StandardCharsets.UTF_8).length + "\r\n\r\n" + json;
    }

    private static String request(int id, String method, String params) {
        return message("{\"jsonrpc\":\"2.0\",\"id\":" + id + ",\"method\":\"" + method + "\",\"params\":"
                + params + "}");
    }

    private static List<JsonObject> run(String... messages) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        new VJavaLanguageServer().run(LspTransport.of(new ByteArrayInputStream(
                String.join("", messages).getBytes(StandardCharsets.UTF_8)), out));
        List<JsonObject> responses = new ArrayList<>();
        for (String part : out.toString(StandardCharsets.UTF_8).split("Content-Length: \\d+")) {
            if (!part.isBlank()) {
                JsonObject o = JsonParser.parseString(part.strip()).getAsJsonObject();
                if (o.has("id")) {
                    responses.add(o);
                }
            }
        }
        return responses;
    }

    @Test
    void organizeImportsIsOfferedWhenItChangesSomethingAndHonoursTheOnlyFilter(@TempDir Path dir)
            throws IOException {
        String text = "module main\nimport unused.thing\nfrom lib import used\n\ndef run() -> Int = used()\n";
        Path file = Files.writeString(dir.resolve("main.vjava"), text);
        String doc = "{\"textDocument\":{\"uri\":\"" + file.toUri() + "\"}";
        String range = ",\"range\":{\"start\":{\"line\":0,\"character\":0},\"end\":{\"line\":4,\"character\":0}}";
        List<JsonObject> r = run(
                request(1, "initialize", "{\"rootUri\":\"" + dir.toUri() + "\",\"capabilities\":{}}"),
                request(2, "textDocument/codeAction", doc + range + ",\"context\":{\"diagnostics\":[]}}"),
                request(3, "textDocument/codeAction", doc + range
                        + ",\"context\":{\"diagnostics\":[],\"only\":[\"source.organizeImports\"]}}"),
                request(4, "textDocument/codeAction", doc + range
                        + ",\"context\":{\"diagnostics\":[],\"only\":[\"quickfix\"]}}"));

        JsonObject caps = r.get(0).getAsJsonObject("result").getAsJsonObject("capabilities")
                .getAsJsonObject("codeActionProvider");
        assertTrue(caps.getAsJsonArray("codeActionKinds").toString().contains(OrganizeImportsAction.KIND));

        for (int i : new int[]{1, 2}) {
            JsonArray actions = r.get(i).getAsJsonArray("result");
            JsonObject organize = null;
            for (JsonElement e : actions) {
                if (OrganizeImportsAction.KIND.equals(e.getAsJsonObject().get("kind").getAsString())) {
                    organize = e.getAsJsonObject();
                }
            }
            assertTrue(organize != null, actions.toString());
            assertTrue(organize.get("edit").toString().contains("import unused.thing") || organize.get("edit")
                    .toString().contains("\"newText\":\"\""), organize.toString());
        }
        assertEquals(0, r.get(3).getAsJsonArray("result").size(), r.get(3).toString());
    }
}
