package de.swfdtf.tools;

import com.google.gson.JsonObject;
import com.sun.management.ThreadMXBean;
import de.swfdtf.core.ProjectDescriptor;
import de.swfdtf.ui.UiThemeTokenSheet;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt #3237: Parser für Projekt-Manifeste, Lokalisierung und UI-Themes brechen XXE-, Billion-Laughs-,
 * Zip-/Spalten-Bomb- und tief verschachtelte DoS-Payloads innerhalb von 50 ms mit begrenztem Speicher ab.
 */
class XxeAndBombProtectionTest {

    private static final long MAX_NANOS = 50_000_000L;
    private static final long MAX_ALLOC_SMALL = 8L * 1024 * 1024;
    private static final long MAX_ALLOC_ZIP_BOMB = 32L * 1024 * 1024;

    private static final String BILLION_LAUGHS_DTD = """
            <!DOCTYPE lolz [
              <!ENTITY lol "lol">
              <!ENTITY lol1 "&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;&lol;">
              <!ENTITY lol2 "&lol1;&lol1;&lol1;&lol1;&lol1;&lol1;&lol1;&lol1;&lol1;&lol1;">
              <!ENTITY lol3 "&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;&lol2;">
              <!ENTITY lol4 "&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;&lol3;">
              <!ENTITY lol5 "&lol4;&lol4;&lol4;&lol4;&lol4;&lol4;&lol4;&lol4;&lol4;&lol4;">
              <!ENTITY lol6 "&lol5;&lol5;&lol5;&lol5;&lol5;&lol5;&lol5;&lol5;&lol5;&lol5;">
              <!ENTITY lol7 "&lol6;&lol6;&lol6;&lol6;&lol6;&lol6;&lol6;&lol6;&lol6;&lol6;">
              <!ENTITY lol8 "&lol7;&lol7;&lol7;&lol7;&lol7;&lol7;&lol7;&lol7;&lol7;&lol7;">
              <!ENTITY lol9 "&lol8;&lol8;&lol8;&lol8;&lol8;&lol8;&lol8;&lol8;&lol8;&lol8;">
            ]>
            """;

    private static final String XXE_DTD =
            "<!DOCTYPE x [<!ENTITY e SYSTEM \"file:///etc/passwd\">]>";

    @Test
    void projectAndTemplateManifestsRejectDeepAndOversizedJsonWithin50Ms() throws IOException {
        ProjectDescriptor.parseJson("{\"title\":\"ok\"}");
        TemplateManifestValidator.validate(OfficialTemplateCatalog.manifestFor(
                ProjectTemplateGenerator.TemplateType.MINIMAL).toJson());
        JsonObject benignSchema = new JsonObject();
        benignSchema.addProperty("type", "object");
        JsonSchemaValidator.validate(new JsonObject(), benignSchema);

        String deepObj = "{\"a\":".repeat(5000) + "{}" + "}".repeat(5000);
        String deepArr = "[".repeat(5000) + "]".repeat(5000);
        String oversized = "{\"title\":\"" + "x".repeat(2_200_000) + "\"}";

        for (String payload : List.of(deepObj, deepArr, oversized)) {
            assertFastBounded("ProjectDescriptor", MAX_ALLOC_SMALL,
                    () -> assertThrows(IOException.class, () -> ProjectDescriptor.parseJson(payload)));
            assertFastBounded("TemplateManifestValidator", MAX_ALLOC_SMALL, () -> {
                TemplateManifestValidator.Result r = TemplateManifestValidator.validate(payload);
                assertFalse(r.valid());
                assertTrue(r.has(TemplateManifestValidator.BAD_SCHEMA));
            });
            assertFastBounded("VpakStreamManifest", MAX_ALLOC_SMALL,
                    () -> assertThrows(IllegalArgumentException.class, () -> VpakStreamManifest.parse(payload)));
        }

        JsonObject deepNode = new JsonObject();
        JsonObject deepSchema = new JsonObject();
        JsonObject curNode = deepNode;
        JsonObject curSchema = deepSchema;
        for (int i = 0; i < 80; i++) {
            JsonObject nextNode = new JsonObject();
            JsonObject nextSchema = new JsonObject();
            JsonObject props = new JsonObject();
            props.add("n", nextSchema);
            curSchema.addProperty("type", "object");
            curSchema.add("properties", props);
            curNode.add("n", nextNode);
            curNode = nextNode;
            curSchema = nextSchema;
        }
        curSchema.addProperty("type", "object");
        assertFastBounded("JsonSchemaValidator", MAX_ALLOC_SMALL,
                () -> assertThrows(IllegalArgumentException.class,
                        () -> JsonSchemaValidator.validate(deepNode, deepSchema)));
    }

    @Test
    void xliffRejectsBillionLaughsXxeAndDeepNestingWithin50Ms() throws IOException {
        Xliff21Bridge bridge = new Xliff21Bridge();
        String benign = bridge.export(List.of(new Xliff21Bridge.Unit(
                "u1", "main.vjava", List.of(), "Hallo", "Hello", Xliff21Bridge.SegmentState.TRANSLATED)), "de", "en");
        assertEquals(1, bridge.importXliff(benign).size());

        String ns = Xliff21Bridge.NAMESPACE;
        String laughs = "<?xml version=\"1.0\"?>" + BILLION_LAUGHS_DTD
                + "<xliff xmlns=\"" + ns + "\" version=\"2.1\"><file id=\"f1\"><unit id=\"u1\">"
                + "<segment><source>&lol9;</source></segment></unit></file></xliff>";
        String xxe = "<?xml version=\"1.0\"?>" + XXE_DTD
                + "<xliff xmlns=\"" + ns + "\" version=\"2.1\"><file id=\"f1\"><unit id=\"u1\">"
                + "<segment><source>&e;</source></segment></unit></file></xliff>";
        String paramXxe = "<?xml version=\"1.0\"?>"
                + "<!DOCTYPE x [<!ENTITY % p SYSTEM \"file:///etc/passwd\"> %p;]>"
                + "<xliff xmlns=\"" + ns + "\" version=\"2.1\"/>";
        String deep = "<?xml version=\"1.0\"?><xliff xmlns=\"" + ns + "\" version=\"2.1\">"
                + "<a>".repeat(1000) + "</a>".repeat(1000) + "</xliff>";

        for (String payload : List.of(laughs, xxe, paramXxe, deep)) {
            assertFastBounded("Xliff21Bridge", MAX_ALLOC_SMALL,
                    () -> assertThrows(IOException.class, () -> bridge.importXliff(payload)));
        }
    }

    @Test
    void tmxAndTbxRejectBillionLaughsXxeAndDeepNestingWithin50Ms(@TempDir Path dir) throws IOException {
        Path benignTmx = dir.resolve("benign.tmx");
        TmxMemoryStore store = new TmxMemoryStore("de");
        store.save(benignTmx);
        TmxMemoryStore.load(benignTmx);
        TmxMemoryStore.validate(benignTmx);

        byte[] benignTbx = ("<martif><text><body><termEntry id=\"t1\"><langSet xml:lang=\"de\">"
                + "<tig><term>Wald</term></tig></langSet></termEntry></body></text></martif>")
                .getBytes(StandardCharsets.UTF_8);
        TbxGlossary.parse(new java.io.ByteArrayInputStream(benignTbx));

        String tmxHead = "<tmx version=\"1.4\"><header creationtool=\"x\" creationtoolversion=\"1\""
                + " segtype=\"sentence\" o-tmf=\"x\" adminlang=\"en\" srclang=\"de\" datatype=\"plaintext\"/>"
                + "<body>";
        String tmxLaughs = "<?xml version=\"1.0\"?>" + BILLION_LAUGHS_DTD + tmxHead
                + "<tu><tuv xml:lang=\"de\"><seg>&lol9;</seg></tuv></tu></body></tmx>";
        String tmxXxe = "<?xml version=\"1.0\"?>" + XXE_DTD + tmxHead
                + "<tu><tuv xml:lang=\"de\"><seg>&e;</seg></tuv></tu></body></tmx>";
        String tmxDeep = "<?xml version=\"1.0\"?><!DOCTYPE tmx SYSTEM \"tmx14.dtd\">" + tmxHead
                + "<tu><note>" + "<hi>".repeat(500) + "</hi>".repeat(500)
                + "</note><tuv xml:lang=\"de\"><seg>x</seg></tuv></tu></body></tmx>";

        for (String payload : List.of(tmxLaughs, tmxXxe, tmxDeep)) {
            Path f = Files.createTempFile(dir, "evil-", ".tmx");
            Files.writeString(f, payload, StandardCharsets.UTF_8);
            assertFastBounded("TmxMemoryStore.load", MAX_ALLOC_SMALL,
                    () -> assertThrows(IOException.class, () -> TmxMemoryStore.load(f)));
            assertFastBounded("TmxMemoryStore.validate", MAX_ALLOC_SMALL,
                    () -> assertFalse(TmxMemoryStore.validate(f).isEmpty()));
        }

        String tbxLaughs = "<?xml version=\"1.0\"?>" + BILLION_LAUGHS_DTD
                + "<martif><text><body>&lol9;</body></text></martif>";
        String tbxUnreferencedDtd = "<?xml version=\"1.0\"?>" + BILLION_LAUGHS_DTD
                + "<martif><text><body/></text></martif>";
        String tbxXxe = "<?xml version=\"1.0\"?>" + XXE_DTD
                + "<martif><text><body>&e;</body></text></martif>";
        String tbxDeep = "<?xml version=\"1.0\"?><martif>" + "<a>".repeat(500) + "</a>".repeat(500) + "</martif>";

        for (String payload : List.of(tbxLaughs, tbxUnreferencedDtd, tbxXxe, tbxDeep)) {
            byte[] bytes = payload.getBytes(StandardCharsets.UTF_8);
            assertFastBounded("TbxGlossary.parse", MAX_ALLOC_SMALL,
                    () -> assertThrows(IOException.class,
                            () -> TbxGlossary.parse(new java.io.ByteArrayInputStream(bytes))));
        }
    }

    @Test
    void xlsxRejectsZipBombColumnBombXxeAndDeepNestingWithin50Ms() throws IOException {
        byte[] benign = XlsxSheetCodec.write(List.of(List.of("id", "de"), List.of("a", "b")),
                new boolean[]{false, true});
        assertEquals(2, XlsxSheetCodec.read(benign).size());

        String ns = "http://schemas.openxmlformats.org/spreadsheetml/2006/main";
        byte[] zipBomb = zipOf(Map.of("xl/worksheets/sheet1.xml", new byte[10 * 1024 * 1024]));
        assertFastBounded("XLSX zip bomb", MAX_ALLOC_ZIP_BOMB,
                () -> assertThrows(IOException.class, () -> XlsxSheetCodec.read(zipBomb)));

        Map<String, byte[]> manyEntries = new LinkedHashMap<>();
        for (int i = 0; i < XlsxSheetCodec.MAX_ENTRIES + 4; i++) {
            manyEntries.put("e" + i + ".xml", "<x/>".getBytes(StandardCharsets.UTF_8));
        }
        byte[] entryBomb = zipOf(manyEntries);
        assertFastBounded("XLSX entry bomb", MAX_ALLOC_SMALL,
                () -> assertThrows(IOException.class, () -> XlsxSheetCodec.read(entryBomb)));

        String colBombXml = "<?xml version=\"1.0\"?><worksheet xmlns=\"" + ns + "\"><sheetData>"
                + "<row r=\"1\"><c r=\"ZZZZZZ1\" t=\"inlineStr\"><is><t>x</t></is></c></row>"
                + "</sheetData></worksheet>";
        byte[] colBomb = zipOf(Map.of("xl/worksheets/sheet1.xml", colBombXml.getBytes(StandardCharsets.UTF_8)));
        assertFastBounded("XLSX column bomb", MAX_ALLOC_SMALL,
                () -> assertThrows(IOException.class, () -> XlsxSheetCodec.read(colBomb)));

        String badRowXml = "<?xml version=\"1.0\"?><worksheet xmlns=\"" + ns + "\"><sheetData>"
                + "<row r=\"999999999999\"/></sheetData></worksheet>";
        byte[] badRow = zipOf(Map.of("xl/worksheets/sheet1.xml", badRowXml.getBytes(StandardCharsets.UTF_8)));
        assertFastBounded("XLSX bad row", MAX_ALLOC_SMALL,
                () -> assertThrows(IOException.class, () -> XlsxSheetCodec.read(badRow)));

        String laughsXml = "<?xml version=\"1.0\"?>" + BILLION_LAUGHS_DTD
                + "<worksheet xmlns=\"" + ns + "\"><sheetData>&lol9;</sheetData></worksheet>";
        byte[] laughs = zipOf(Map.of("xl/worksheets/sheet1.xml", laughsXml.getBytes(StandardCharsets.UTF_8)));
        assertFastBounded("XLSX billion laughs", MAX_ALLOC_SMALL,
                () -> assertThrows(IOException.class, () -> XlsxSheetCodec.read(laughs)));

        String deepXml = "<?xml version=\"1.0\"?><worksheet xmlns=\"" + ns + "\">"
                + "<a>".repeat(1000) + "</a>".repeat(1000) + "</worksheet>";
        byte[] deep = zipOf(Map.of("xl/worksheets/sheet1.xml", deepXml.getBytes(StandardCharsets.UTF_8)));
        assertFastBounded("XLSX deep XML", MAX_ALLOC_SMALL,
                () -> assertThrows(IOException.class, () -> XlsxSheetCodec.read(deep)));
    }

    @Test
    void uiThemeTokenSheetBlocksBillionLaughsExpansionWithin50Ms() throws IOException {
        UiThemeTokenSheet benign = new UiThemeTokenSheet();
        benign.defineTheme("ok", null, Map.of(
                "--base", "#112233",
                "--mid", "var(--base)",
                "--top", "var(--mid)"));
        assertEquals("#112233", benign.resolve("var(--top)"));

        Map<String, String> bomb = new LinkedHashMap<>();
        bomb.put("--l0", "AAAAAAAAAA");
        for (int i = 1; i <= 9; i++) {
            bomb.put("--l" + i, ("var(--l" + (i - 1) + ")").repeat(10));
        }
        UiThemeTokenSheet sheet = new UiThemeTokenSheet();
        sheet.defineTheme("bomb", null, bomb);

        assertFastBounded("UiThemeTokenSheet billion laughs", 2L * 1024 * 1024,
                () -> assertNull(sheet.resolve("var(--l9)")));
    }

    @FunctionalInterface
    private interface ThrowingCheck {
        void run() throws IOException;
    }

    private static void assertFastBounded(String label, long maxAllocatedBytes, ThrowingCheck action)
            throws IOException {
        long allocBefore = threadAllocatedBytes();
        long start = System.nanoTime();
        action.run();
        long elapsed = System.nanoTime() - start;
        long allocAfter = threadAllocatedBytes();
        assertTrue(elapsed < MAX_NANOS,
                () -> label + " brauchte " + (elapsed / 1_000_000.0) + " ms (Limit 50 ms)");
        if (allocBefore >= 0 && allocAfter >= 0) {
            long allocated = allocAfter - allocBefore;
            assertTrue(allocated <= maxAllocatedBytes,
                    () -> label + " allozierte " + allocated + " Bytes (Limit " + maxAllocatedBytes + ")");
        }
    }

    private static long threadAllocatedBytes() {
        if (ManagementFactory.getThreadMXBean() instanceof ThreadMXBean sun
                && sun.isThreadAllocatedMemorySupported()) {
            return sun.getThreadAllocatedBytes(Thread.currentThread().threadId());
        }
        return -1L;
    }

    private static byte[] zipOf(Map<String, byte[]> files) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(out)) {
            for (Map.Entry<String, byte[]> entry : files.entrySet()) {
                zip.putNextEntry(new ZipEntry(entry.getKey()));
                zip.write(entry.getValue());
                zip.closeEntry();
            }
        }
        return out.toByteArray();
    }
}
