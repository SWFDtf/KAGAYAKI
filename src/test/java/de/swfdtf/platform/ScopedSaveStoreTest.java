package de.swfdtf.platform;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.w3c.dom.Document;
import org.w3c.dom.NodeList;
import org.xml.sax.InputSource;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import javax.xml.parsers.DocumentBuilderFactory;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Prüft {@link ScopedSaveStore} und {@link AndroidBackupRules} ({@code #5471}). Die Neuinstallation wird über ein
 * Backup/Restore-Modell nachgestellt, das nur die generierten Regeln befolgt; ein Instrumentierungstest auf
 * Android ist hier nicht möglich.
 */
class ScopedSaveStoreTest {

    private static List<String> includePaths(String xml) throws Exception {
        Document doc = DocumentBuilderFactory.newInstance().newDocumentBuilder()
                .parse(new InputSource(new StringReader(xml)));
        NodeList includes = doc.getElementsByTagName("include");
        List<String> paths = new ArrayList<>();
        for (int i = 0; i < includes.getLength(); i++) {
            paths.add(includes.item(i).getAttributes().getNamedItem("path").getNodeValue());
        }
        return paths;
    }

    private static void copyIncluded(Path from, Path to, List<String> paths) throws IOException {
        for (String p : paths) {
            Path src = from.resolve(p);
            if (!Files.isDirectory(src)) {
                continue;
            }
            try (Stream<Path> files = Files.walk(src)) {
                for (Path f : (Iterable<Path>) files.filter(Files::isRegularFile)::iterator) {
                    Path dst = to.resolve(from.relativize(f));
                    Files.createDirectories(dst.getParent());
                    Files.copy(f, dst);
                }
            }
        }
    }

    @Test
    void reinstallAfterAutoBackupRestoresSaves(@TempDir Path root) throws Exception {
        Path oldFiles = Files.createDirectories(root.resolve("old/files"));
        ScopedSaveStore before = new ScopedSaveStore(oldFiles);
        before.save("slot-1", new byte[] {1, 2, 3});
        before.save("auto", new byte[] {9, 8});
        Files.writeString(Files.createDirectories(oldFiles.resolve("cache")).resolve("tmp.bin"), "x");
        List<String> rules = includePaths(AndroidBackupRules.fullBackupContentXml());
        assertEquals(rules, includePaths(AndroidBackupRules.dataExtractionRulesXml()).stream().distinct().toList());
        Path backup = Files.createDirectories(root.resolve("cloud"));
        copyIncluded(oldFiles, backup, rules);
        Path newFiles = Files.createDirectories(root.resolve("new/files"));
        copyIncluded(backup, newFiles, rules);
        ScopedSaveStore after = new ScopedSaveStore(newFiles);
        assertEquals(List.of("auto", "slot-1"), after.slots());
        assertArrayEquals(new byte[] {1, 2, 3}, after.load("slot-1"));
        assertNull(after.load("missing"));
        assertEquals(false, Files.exists(newFiles.resolve("cache")));
    }

    @Test
    void exportWritesZipAndSlotNamesCannotEscape(@TempDir Path root) throws Exception {
        ScopedSaveStore store = new ScopedSaveStore(root);
        store.save("a", new byte[] {5});
        ByteArrayOutputStream sink = new ByteArrayOutputStream();
        store.exportTo(sink);
        try (ZipInputStream zip = new ZipInputStream(new ByteArrayInputStream(sink.toByteArray()))) {
            ZipEntry entry = zip.getNextEntry();
            assertEquals("a.sav", entry.getName());
            assertArrayEquals(new byte[] {5}, zip.readAllBytes());
        }
        assertThrows(IllegalArgumentException.class, () -> store.save("../x", new byte[0]));
    }
}
