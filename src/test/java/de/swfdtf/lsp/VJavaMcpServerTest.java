package de.swfdtf.lsp;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Protokoll-Belege für {@code #5404}: ein MCP-Client fragt den Story-Ablauf über die Werkzeuge ab. */
class VJavaMcpServerTest {

    private static final String STORY = """
            define m = Character("Mina")

            label start:
                m "Wohin gehen wir?"
                menu:
                    "In den Wald":
                        jump wald
                    "Ins Dorf":
                        jump dorf

            label wald:
                m "Es ist dunkel."
                jump ende_wald

            label dorf:
                m "Hier ist es warm."

            label ende_wald:
                m "Geschafft."
            """;

    private static List<JsonObject> talk(Path root, String... requests) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        new VJavaMcpServer(root).serve(new ByteArrayInputStream(
                (String.join("\n", requests) + "\n").getBytes(StandardCharsets.UTF_8)), out);
        return out.toString(StandardCharsets.UTF_8).lines().map(l -> JsonParser.parseString(l).getAsJsonObject())
                .toList();
    }

    private static String call(int id, String tool, String arguments) {
        return "{\"jsonrpc\":\"2.0\",\"id\":" + id + ",\"method\":\"tools/call\",\"params\":{\"name\":\"" + tool
                + "\",\"arguments\":" + arguments + "}}";
    }

    private static String text(JsonObject response) {
        return response.getAsJsonObject("result").getAsJsonArray("content").get(0).getAsJsonObject().get("text")
                .getAsString();
    }

    @Test
    void storyFlowQuestionsAreAnsweredThroughMcpTools(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), STORY, StandardCharsets.UTF_8);
        List<JsonObject> replies = talk(dir,
                "{\"jsonrpc\":\"2.0\",\"id\":1,\"method\":\"initialize\",\"params\":{}}",
                "{\"jsonrpc\":\"2.0\",\"method\":\"notifications/initialized\"}",
                "{\"jsonrpc\":\"2.0\",\"id\":2,\"method\":\"tools/list\"}",
                call(3, "story_paths", "{\"from\":\"start\",\"to\":\"ende_wald\"}"),
                call(4, "story_paths", "{\"from\":\"start\"}"),
                call(5, "label_source", "{\"label\":\"dorf\"}"),
                call(6, "search_symbols", "{\"query\":\"mina\"}"),
                call(7, "story_graph", "{}"),
                call(8, "label_source", "{\"label\":\"fehlt\"}"));

        assertEquals(8, replies.size(), "Benachrichtigungen erhalten keine Antwort");
        assertTrue(replies.get(0).getAsJsonObject("result").getAsJsonObject("capabilities").has("tools"));
        assertEquals(5, replies.get(1).getAsJsonObject("result").getAsJsonArray("tools").size());
        String toWald = text(replies.get(2));
        assertTrue(toWald.contains("\"In den Wald\""), toWald);
        assertTrue(toWald.contains("wald") && toWald.endsWith("ende_wald"), toWald);
        assertFalse(toWald.contains("Ins Dorf"), toWald);
        String all = text(replies.get(3));
        assertEquals(2, all.lines().count(), all);
        assertTrue(all.contains("dorf (Ende)") && all.contains("ende_wald (Ende)"), all);
        assertEquals("label dorf:\n    m \"Hier ist es warm.\"", text(replies.get(4)));
        assertTrue(text(replies.get(5)).contains("character m (Mina) main.vjava:1"), text(replies.get(5)));
        assertTrue(text(replies.get(6)).contains("ende_wald"));
        ScriptRuntime runtime = new ScriptRuntime(ProjectScanner.scan(dir));
        runtime.start();
        runtime.advance();
        runtime.choose(1);
        assertEquals("Hier ist es warm.", runtime.getActiveDialogue().interpolatedText());
        runtime.advance();
        assertEquals(ScriptRuntime.Status.ENDED, runtime.getStatus(), "Laufzeit fällt nicht ins nächste Label");
        assertTrue(replies.get(7).getAsJsonObject("result").get("isError").getAsBoolean());
    }
}
