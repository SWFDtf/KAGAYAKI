package de.swfdtf.parser;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Teil von {@code #5387}: Der CST-JSON-Export ist für den gesamten Demo-Korpus verlustfrei (die Token-Texte ergeben
 * den Quelltext). Die JSON-Schema-Validierung fehlt noch, siehe Abschlussbericht.
 */
class AstJsonSerializerCstTest {

    @Test
    void cstJsonIsLosslessForTheDemoCorpus() throws IOException {
        Path demo = Path.of("demo");
        assumeTrue(Files.isDirectory(demo), "Demo-Korpus nicht vorhanden");
        List<Path> files;
        try (Stream<Path> walk = Files.walk(demo)) {
            files = walk.filter(p -> p.toString().endsWith(".vjava")).sorted().toList();
        }
        assertFalse(files.isEmpty(), "im Demo-Korpus fehlen .vjava-Dateien");

        for (Path file : files) {
            String source = SourceDecoder.decode(Files.readAllBytes(file)).text();
            JsonObject root = JsonParser.parseString(AstJsonSerializer.cstToJson(source)).getAsJsonObject();

            assertEquals("SOURCE_FILE", root.get("kind").getAsString(), file.toString());
            assertEquals(source.length(), root.get("endOffset").getAsInt(), file.toString());
            StringBuilder rebuilt = new StringBuilder();
            appendTokenText(root, rebuilt);
            assertEquals(source, rebuilt.toString(), "CST-Export verliert Text: " + file);
        }
    }

    private static void appendTokenText(JsonObject node, StringBuilder out) {
        if (node.has("text")) {
            out.append(node.get("text").getAsString());
            return;
        }
        for (JsonElement child : node.getAsJsonArray("children")) {
            appendTokenText(child.getAsJsonObject(), out);
        }
    }
}
