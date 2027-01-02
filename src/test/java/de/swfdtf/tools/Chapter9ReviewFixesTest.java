package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.tools.PoPotBridge.PoEntry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Fehler aus dem Gegenlesen von Kapitel 9. */
class Chapter9ReviewFixesTest {

    @TempDir
    Path dir;

    @Test
    void nextPageNeverLeavesTheConfiguredServerOrScheme() throws IOException {
        String home = "https://weblate.example/api/translations/p/c";
        String first = home + "/de/units/";
        assertEquals(home + "/de/units/?page=2", RemoteLocSyncCli.nextPage(home, first, "?page=2"));
        assertThrows(IOException.class,
                () -> RemoteLocSyncCli.nextPage(home, first, "http://weblate.example/api/x"));
        assertThrows(IOException.class, () -> RemoteLocSyncCli.nextPage(home, first, "https://evil.example/x"));
    }

    @Test
    void sheetSyncKeepsOtherFilesAndExtraColumns() throws IOException {
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    \"Hallo\"\n");
        Path folder = Files.createDirectories(dir.resolve("tl/english"));
        Files.writeString(folder.resolve("hand.vjava"), "translate english hand:\n    # \"x\"\n    \"y\"\n");
        Path csv = Files.writeString(dir.resolve("b.csv"), "key,source_de,en,owner\nk,Ja,Yes,Mia\n");
        SheetSyncBridge.importSheet(csv, dir, Map.of("en", "english"));
        assertTrue(!Files.readString(folder.resolve("sheet.vjava")).contains("hand"));
        SheetSyncBridge.exportSheet(dir, csv, Map.of("en", "english"));
        assertEquals("key,source_de,en,lqa_status,notes,owner\nk,Ja,Yes,,,Mia\n", Files.readString(csv));
    }

    @Test
    void mergeKeepsTrailingCommentsAndDuplicates() throws IOException {
        String text = "translate english strings:\n    old \"a\"\n    new \"1\"\n    old \"a\"\n    new \"2\"\n"
                + "    # Ende\n";
        Path base = Files.writeString(dir.resolve("o"), text);
        Path ours = Files.writeString(dir.resolve("a"), text);
        Path theirs = Files.writeString(dir.resolve("b"), text);
        assertEquals(0, VJavaLocMergeDriver.merge(base, ours, theirs));
        assertEquals(text, Files.readString(ours));
    }

    @Test
    void pluralWithNumberSignAroundItStaysOneString() throws IOException {
        Files.writeString(dir.resolve("main.vjava"),
                "label start:\n    \"Nr. #1: {n, plural, one {# Apfel} other {# Äpfel}}\"\n");
        List<PoEntry> entries = PoProjectExchange.export(ProjectScanner.scan(dir), "english", "en");
        assertEquals(null, entries.get(0).msgidPlural());
    }

    @Test
    void doubleDotBecomesOneAndUnknownStatusIsAnIoError() throws IOException {
        assertEquals("Warte. Los", PunctuationQaCheck.normalize("Warte.. Los", "de"));
        Path status = Files.writeString(dir.resolve("status.tsv"), "line_1\tLOKCED\n");
        assertThrows(IOException.class, () -> TranslationStatusStore.load(status));
    }
}
