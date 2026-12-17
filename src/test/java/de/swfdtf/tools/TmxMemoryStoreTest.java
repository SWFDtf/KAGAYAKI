package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Timeout(120)
class TmxMemoryStoreTest {

    private static final Instant CREATED = Instant.parse("2026-12-17T10:15:30Z");

    @TempDir
    Path dir;

    private static TmxMemoryStore corpus(int size) {
        TmxMemoryStore store = new TmxMemoryStore("de-DE");
        for (int i = 0; i < size; i++) {
            Map<String, String> texts = new LinkedHashMap<>();
            texts.put("de-DE", "Die Königin fragte den Spiegel zum " + i + ". Mal: \"Wer & wo?\" <leise>");
            texts.put("en-US", "The queen asked the mirror for the " + i + "th time.");
            store.add(TmxMemoryStore.Unit.of("tu-" + i, CREATED, Map.of("x-context", "kapitel1:zeile" + i), texts));
        }
        return store;
    }

    @Test
    void importsFiftyThousandUnitsFastAndValid() throws IOException {
        Path file = dir.resolve("corpus.tmx");
        corpus(50_000).save(file);
        assertEquals(List.of(), TmxMemoryStore.validate(file), "100 % gültig gegen tmx14.dtd");

        long bestImport = Long.MAX_VALUE;
        long bestValidation = Long.MAX_VALUE;
        TmxMemoryStore loaded = null;
        for (int i = 0; i < 6; i++) {
            long start = System.nanoTime();
            loaded = TmxMemoryStore.load(file);
            bestImport = Math.min(bestImport, System.nanoTime() - start);
            start = System.nanoTime();
            assertEquals(List.of(), TmxMemoryStore.validate(file));
            bestValidation = Math.min(bestValidation, System.nanoTime() - start);
        }
        System.out.printf("TMX 50k (%d KiB): Import %.1f ms, DTD-Validierung %.1f ms%n",
                Files.size(file) / 1024, bestImport / 1e6, bestValidation / 1e6);
        assertEquals(50_000, loaded.units().size());
        TmxMemoryStore.Unit unit = loaded.units().get(49_999);
        assertEquals(CREATED, unit.created().orElseThrow());
        assertEquals("kapitel1:zeile49999", unit.property("x-context").orElseThrow());
        assertEquals("Die Königin fragte den Spiegel zum 49999. Mal: \"Wer & wo?\" <leise>",
                unit.text("de-de").orElseThrow());
        assertEquals("de-DE", loaded.header().get("srclang"));

        Path exported = dir.resolve("export.tmx");
        loaded.save(exported);
        assertEquals(List.of(), TmxMemoryStore.validate(exported));
        assertEquals(-1, Files.mismatch(file, exported), "Roundtrip byte-identisch");

        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        int cores = Runtime.getRuntime().availableProcessors();
        if (cores >= 8 && load >= 0 && load < 0.5 * cores) {
            assertTrue(bestImport < 400_000_000L, "Import " + bestImport + " ns");
            System.out.println("TMX: harte 400-ms-Grenze geprüft (Last " + load + ")");
        }
    }

    @Test
    void preservesInlineCodesNotesAndSegmentMetadata() throws IOException {
        Path file = dir.resolve("inline.tmx");
        Files.writeString(file, """
                <?xml version="1.0" encoding="UTF-8"?>
                <!DOCTYPE tmx SYSTEM "tmx14.dtd">
                <tmx version="1.4">
                <header creationtool="x" creationtoolversion="1" segtype="sentence" o-tmf="x" adminlang="en"
                  srclang="de" datatype="plaintext"><prop type="x-project">Schneewittchen</prop></header>
                <body>
                <tu tuid="a" usagecount="3" creationdate="20261217T101530Z"><note>Kapitel 1</note>
                <tuv xml:lang="de" changeid="eva"><prop type="x-speaker">Jäger</prop>\
                <seg>Lauf <bpt i="1">&lt;b&gt;</bpt>\
                weg<ept i="1">&lt;/b&gt;</ept><ph x="2"/>!</seg></tuv>
                </tu>
                </body>
                </tmx>
                """);
        assertEquals(List.of(), TmxMemoryStore.validate(file));
        TmxMemoryStore loaded = TmxMemoryStore.load(file);
        Path exported = dir.resolve("inline-export.tmx");
        loaded.save(exported);
        assertEquals(List.of(), TmxMemoryStore.validate(exported));
        TmxMemoryStore.Unit unit = TmxMemoryStore.load(exported).units().getFirst();
        assertEquals(loaded.units().getFirst(), unit);
        assertEquals("3", unit.attributes().get("usagecount"));
        assertEquals("Kapitel 1", unit.metadata().getFirst().text());
        assertEquals("eva", unit.variants().getFirst().attributes().get("changeid"));
        assertEquals("Jäger", unit.variants().getFirst().metadata().getFirst().text());
        assertEquals(6, unit.variants().getFirst().segment().size());
        assertTrue(Files.readString(exported).contains("<prop type=\"x-project\">Schneewittchen</prop>"));
    }

    @Test
    void validatorAndImportRejectBrokenOrHostileFiles() throws IOException {
        Path file = dir.resolve("broken.tmx");
        corpus(1).save(file);
        String good = Files.readString(file);

        Files.writeString(file, good.replace(" adminlang=\"de-DE\"", ""));
        assertFalse(TmxMemoryStore.validate(file).isEmpty(), "fehlendes Pflichtattribut");
        Files.writeString(file, good.replace("</body>", "<extra/></body>"));
        assertFalse(TmxMemoryStore.validate(file).isEmpty(), "unbekanntes Element");
        assertThrows(IOException.class, () -> TmxMemoryStore.load(file));
        Files.writeString(file, good.replace("<!DOCTYPE tmx SYSTEM \"tmx14.dtd\">", ""));
        assertFalse(TmxMemoryStore.validate(file).isEmpty(), "ohne DOCTYPE");
        Files.writeString(file, good.replace("\"tmx14.dtd\"", "\"file:///etc/passwd\""));
        assertFalse(TmxMemoryStore.validate(file).isEmpty(), "fremde DTD");
        Files.writeString(file, good.replace("\"tmx14.dtd\">",
                "\"tmx14.dtd\" [<!ENTITY x SYSTEM \"file:///etc/passwd\">]>").replace("The queen", "&x;"));
        assertFalse(TmxMemoryStore.validate(file).isEmpty(), "XXE");
        assertThrows(IOException.class, () -> TmxMemoryStore.load(file));
    }
}
