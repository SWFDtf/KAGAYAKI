package de.swfdtf.tools;

import de.swfdtf.core.DesyncInspector;
import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.TransientVisual;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.state.ContentHash;
import de.swfdtf.state.MerkleTimelineDag;
import de.swfdtf.state.SaveManager;
import de.swfdtf.state.SaveSlotData;
import de.swfdtf.state.TimelineNode;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import javax.xml.parsers.DocumentBuilderFactory;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Memory profile ({@code #2324}), poster export ({@code #2366}) and cosmetic fields ({@code #2317}). */
class ProfilerPosterVisualTest {

    static class Sparks {
        int count = 3;
        @TransientVisual
        String buffer = "";
    }

    static class Plain {
        int count = 3;
    }

    @Test
    void aTenMegabyteListIsFoundByItsName(@TempDir Path dir) throws Exception {
        Files.createDirectories(dir.resolve("scripts"));
        Files.writeString(dir.resolve("scripts/game.vjava"), """
                default inventar.leck = []
                default gold = 5
                label start:
                    @->{
                        java.util.List<Object> leck = new java.util.ArrayList<>();
                        String block = "x".repeat(1024);
                        for (int i = 0; i < 10 * 1024; i++) {
                            leck.add(block);
                        }
                        state.set("inventar.leck", leck);
                    }<<
                    "Voll."
                    return
                """, StandardCharsets.UTF_8);
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir),
                new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build()));
        session.start("start");
        session.saveToSlot("slot_1", "Leck", 0, 0, null);

        TimelineMemoryProfiler.Entry top = TimelineMemoryProfiler.profile(dir.resolve("saves")).get(0);

        assertEquals("inventar.leck", top.key());
        assertEquals("inventar", top.namespace());
        assertTrue(top.bytes() >= 10L * 1024 * 1024, "bytes " + top.bytes());
    }

    @Test
    void twoHundredNodesBecomeAValidVectorPdfAndSvg() throws Exception {
        MerkleTimelineDag dag = new MerkleTimelineDag();
        byte[] png = Base64.getDecoder().decode("iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAYAAAAfFcSJAAAADUlEQVR42mP8z8Dw"
                + "HwAFBQIAX8jx0gAAAABJRU5ErkJggg==");
        TimelineNode last = dag.commit(new byte[] {0}, List.of(),
                new TimelineNode.ChoiceEdge("start", 0, "Anfang"));
        ContentHash first = last.id();
        for (int i = 1; i <= 220; i++) {
            last = dag.commit(new byte[] {(byte) i, (byte) (i >> 8)}, List.of(last.id()),
                    new TimelineNode.ChoiceEdge("m", i % 3, "Weg <" + i + "> & Ärger"));
        }

        byte[] pdf = TimelinePosterExporter.pdf(dag, Map.of(first, png));
        String text = new String(pdf, StandardCharsets.ISO_8859_1);

        assertTrue(text.startsWith("%PDF-1.4"));
        assertTrue(text.endsWith("%%EOF\n"));
        assertTrue(text.contains("/BaseFont /Helvetica"));
        assertTrue(text.contains("/Subtype /Image"));
        assertEquals(221, text.split(" Tj ET", -1).length - 1);
        int xref = Integer.parseInt(text.substring(text.lastIndexOf("startxref\n") + 10, text.lastIndexOf("\n%%EOF")));
        assertTrue(text.startsWith("xref\n", xref));
        String[] table = text.substring(xref).split("\n");
        for (int object = 1; object <= 6; object++) {
            int offset = Integer.parseInt(table[2 + object].substring(0, 10));
            assertTrue(text.startsWith(object + " 0 obj", offset), "object " + object);
        }
        DocumentBuilderFactory.newInstance().newDocumentBuilder().parse(new java.io.ByteArrayInputStream(
                TimelinePosterExporter.svg(dag, Map.of(first, png)).getBytes(StandardCharsets.UTF_8)));
    }

    @Test
    void cosmeticFieldsAreNeitherSavedNorChecksummed(@TempDir Path saves) throws Exception {
        Sparks sparks = new Sparks();
        long empty = savedSize(saves, sparks);
        sparks.buffer = new java.util.Random(1).ints(100_000, 'a', 'z')
                .collect(StringBuilder::new, StringBuilder::appendCodePoint, StringBuilder::append).toString();

        assertEquals(empty, savedSize(saves, sparks), 16);
        assertTrue(DesyncInspector.firstDifference(new Sparks(), sparks).isEmpty());
    }

    private static long savedSize(Path saves, Object value) throws Exception {
        new SaveManager(saves).saveSlot("slot_1", new SaveSlotData(null, Map.of("sparks", value), null, List.of(),
                null, List.of(), ""));
        return Files.size(saves.resolve("slot_1.ksav"));
    }
}
