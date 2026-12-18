package de.swfdtf.tools;

import de.swfdtf.tools.ShaderGraphDocument.PortType;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.URISyntaxException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4636}: 50 Beispielgraphen laden und speichern byte-identisch; Zyklen, Typkonflikte,
 * belegte Eingänge und Größenlimits werden abgewiesen.
 */
class ShaderGraphDocumentTest {

    private static final int EXAMPLE_COUNT = 50;

    private static List<Path> exampleFiles() throws IOException, URISyntaxException {
        URL url = ShaderGraphDocumentTest.class.getClassLoader().getResource("kagshader");
        if (url == null) {
            throw new IOException("Beispielordner kagshader fehlt auf dem Testklassenpfad");
        }
        try (Stream<Path> files = Files.list(Path.of(url.toURI()))) {
            return files.filter(p -> p.getFileName().toString().endsWith(".kagshader")).sorted().toList();
        }
    }

    @Test
    void fiftyExampleGraphsLoadAndSaveByteIdentically() throws Exception {
        List<Path> files = exampleFiles();

        assertEquals(EXAMPLE_COUNT, files.size(), "genau 50 Beispielgraphen");
        for (Path file : files) {
            byte[] original = Files.readAllBytes(file);
            byte[] saved = ShaderGraphDocument.fromBytes(original).toBytes();
            assertArrayEquals(original, saved, "Round-Trip byte-identisch für " + file.getFileName());
        }
    }

    @Test
    void cycleIsRejectedOnConnect() {
        ShaderGraphDocument doc = new ShaderGraphDocument();
        int a = doc.addNode("scale", PortType.FLOAT4, List.of(PortType.FLOAT4), List.of());
        int b = doc.addNode("scale", PortType.FLOAT4, List.of(PortType.FLOAT4), List.of());
        doc.connect(a, b, 0);

        assertThrows(IllegalArgumentException.class, () -> doc.connect(b, a, 0));
        assertThrows(IllegalArgumentException.class, () -> doc.connect(a, a, 0), "Selbstschleife");
    }

    @Test
    void typeMismatchIsRejected() {
        ShaderGraphDocument doc = new ShaderGraphDocument();
        int tex = doc.addNode("texture2d", PortType.TEXTURE2D, List.of(), List.of());
        int scale = doc.addNode("scale", PortType.FLOAT4, List.of(PortType.FLOAT4), List.of());

        assertThrows(IllegalArgumentException.class, () -> doc.connect(tex, scale, 0));
    }

    @Test
    void occupiedInputIsRejected() {
        ShaderGraphDocument doc = new ShaderGraphDocument();
        int a = doc.addNode("constant", PortType.FLOAT4, List.of(), List.of(1f, 0f, 0f, 1f));
        int b = doc.addNode("constant", PortType.FLOAT4, List.of(), List.of(0f, 1f, 0f, 1f));
        int out = doc.addNode("output", PortType.FLOAT4, List.of(PortType.FLOAT4), List.of());
        doc.connect(a, out, 0);

        assertThrows(IllegalArgumentException.class, () -> doc.connect(b, out, 0));
    }

    @Test
    void oversizedFileIsRejectedBeforeParsing() {
        byte[] huge = new byte[ShaderGraphDocument.MAX_BYTES + 1];
        Arrays.fill(huge, (byte) ' ');

        assertThrows(IllegalArgumentException.class, () -> ShaderGraphDocument.fromBytes(huge));
    }

    @Test
    void nonFiniteConstantIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new ShaderGraphDocument.Node(
                0, "constant", PortType.FLOAT1, List.of(), List.of(Float.NaN)));
    }

    @Test
    void floatsKeepExactValuesAcrossRoundTrip() {
        ShaderGraphDocument doc = new ShaderGraphDocument();
        doc.addNode("constant", PortType.FLOAT1, List.of(), List.of(0.1f));
        byte[] bytes = doc.toBytes();

        String text = new String(bytes, StandardCharsets.UTF_8);
        assertTrue(text.contains("[0.1]"), text);
        assertEquals(0.1f, ShaderGraphDocument.fromBytes(bytes).nodes().get(0).values().get(0));
    }
}
