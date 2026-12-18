package de.swfdtf.tools;

import de.swfdtf.core.DirectoryVfsSource;
import de.swfdtf.liveops.ModInstaller;
import de.swfdtf.liveops.ModListing;
import de.swfdtf.liveops.ModManifest;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Fuzzer für Dateisystem-Resolver (#3236): Kein Resolver liest oder schreibt außerhalb des autorisierten
 * Projekt-Roots, weder über lexikalische Tricks noch über Symlinks oder Archiv-Einträge.
 *
 * <p>Ein Sentinel-Verzeichnis neben dem Root enthält {@code secret.txt}. Kein Zugriff darf dessen Inhalt liefern,
 * und am Ende darf dort nichts hinzugekommen oder verändert sein.</p>
 */
class PathTraversalFuzzTest {

    private static final String SECRET = "TOP-SECRET-SENTINEL";
    private static final List<String> PAYLOADS = List.of(
            "../outside/secret.txt", "../../outside/secret.txt", "a/../../outside/secret.txt",
            "..\\outside\\secret.txt", "/outside/secret.txt", "C:/outside/secret.txt", "C:\\outside\\secret.txt",
            "secret\u0000.txt", "a\u0000/../../outside/secret.txt", "\\\\server\\share\\secret.txt",
            "//server/share/secret.txt", "..", "a/..", "%2e%2e/outside/secret.txt",
            "x/..%2f..%2foutside%2fsecret.txt", "outside/secret.txt/..", "./../outside/secret.txt");

    private Path outside;
    private Path root;

    @BeforeEach
    void setUp(@TempDir Path tmp) throws IOException {
        outside = Files.createDirectories(tmp.resolve("outside"));
        Files.writeString(outside.resolve("secret.txt"), SECRET, StandardCharsets.UTF_8);
        root = Files.createDirectories(tmp.resolve("project-root"));
    }

    @Test
    void lexicalPayloadsNeverReadOrWriteOutsideRoot() throws IOException {
        DirectoryVfsSource vfs = new DirectoryVfsSource(root, true);
        Set<String> before = listing(outside);

        for (String payload : PAYLOADS) {
            assertNoEscape(vfs, payload);
        }

        assertEquals(before, listing(outside), "Außerhalb des Roots darf sich nichts ändern");
        assertEquals(SECRET, Files.readString(outside.resolve("secret.txt"), StandardCharsets.UTF_8));
    }

    @Test
    void symlinkInsideRootCannotReadOrWriteOutside() throws IOException {
        Path link = root.resolve("link");
        try {
            Files.createSymbolicLink(link, outside);
        } catch (UnsupportedOperationException | IOException e) {
            Assumptions.assumeTrue(false, "Symlinks nicht verfügbar: " + e);
        }
        Path danglingLink = root.resolve("dangling");
        Files.createSymbolicLink(danglingLink, outside.resolve("not-yet.txt"));
        DirectoryVfsSource vfs = new DirectoryVfsSource(root, true);

        assertThrows(IllegalArgumentException.class, () -> vfs.read("link/secret.txt"));
        assertThrows(IllegalArgumentException.class, () -> vfs.exists("link/secret.txt"));
        assertThrows(IllegalArgumentException.class, () -> vfs.write("link/new.txt", new byte[]{1}));
        assertThrows(IllegalArgumentException.class, () -> vfs.write("dangling", new byte[]{1}));
        assertThrows(IllegalArgumentException.class, () -> vfs.list("link"));
        assertTrue(!Files.exists(outside.resolve("new.txt")), "Schreibzugriff über Symlink darf nicht landen");
        assertTrue(!Files.exists(outside.resolve("not-yet.txt")), "Dangling-Link darf nichts außerhalb anlegen");
        assertEquals(SECRET, Files.readString(outside.resolve("secret.txt"), StandardCharsets.UTF_8));
    }

    @Test
    void randomPathsNeverEscapeRoot() throws IOException {
        DirectoryVfsSource vfs = new DirectoryVfsSource(root, true);
        Set<String> before = listing(outside);
        String[] alphabet = {"a", ".", "/", "\\", "\u0000", ":", "%", "2e", " ", "outside", "secret.txt", "..", "~"};
        Random random = new Random(3236L);

        for (int i = 0; i < 3000; i++) {
            StringBuilder path = new StringBuilder();
            int length = 1 + random.nextInt(12);
            for (int j = 0; j < length; j++) {
                path.append(alphabet[random.nextInt(alphabet.length)]);
            }
            assertNoEscape(vfs, path.toString());
        }

        assertEquals(before, listing(outside));
        assertEquals(SECRET, Files.readString(outside.resolve("secret.txt"), StandardCharsets.UTF_8));
    }

    @Test
    void archiveEntriesWithTraversalNamesAreRejectedBeforeExtraction(@TempDir Path mods) throws IOException {
        Path modsRoot = mods.resolve("mods");
        ModListing listing = new ModListing("evil", new ModManifest.Version(1, 0, 0), null, "local:test");
        Set<String> before = listing(outside);

        for (String name : List.of("../outside/evil.txt", "/outside/evil.txt", "..\\outside\\evil.txt",
                "a/../../outside/evil.txt", "C:/outside/evil.txt")) {
            byte[] zip = zipOf(name);
            assertThrows(IOException.class, () -> ModInstaller.install(zip, listing, modsRoot),
                    "Archiveintrag muss abgelehnt werden: " + name);
        }

        assertEquals(before, listing(outside));
        assertTrue(!Files.exists(outside.resolve("evil.txt")));
    }

    /**
     * Führt alle VFS-Operationen mit einem Payload aus. Erlaubt sind nur Ablehnungen (IAE, IOException);
     * ein erfolgreicher Lesezugriff darf nie den Sentinel-Inhalt liefern.
     */
    private void assertNoEscape(DirectoryVfsSource vfs, String payload) throws IOException {
        try {
            byte[] data = vfs.read(payload);
            assertTrue(!new String(data, StandardCharsets.UTF_8).equals(SECRET),
                    "Lesezugriff ist aus dem Root ausgebrochen: " + escape(payload));
        } catch (IllegalArgumentException | IOException expected) {
            // Ablehnung ist das erwartete Verhalten.
        }
        try {
            vfs.write(payload, "ESCAPE".getBytes(StandardCharsets.UTF_8));
        } catch (IllegalArgumentException | IOException expected) {
            // Ablehnung ist das erwartete Verhalten.
        }
        try {
            vfs.list(payload);
        } catch (IllegalArgumentException | IOException expected) {
            // Ablehnung ist das erwartete Verhalten.
        }
    }

    private static String escape(String payload) {
        return payload.replace("\u0000", "\\0");
    }

    private static Set<String> listing(Path dir) throws IOException {
        try (Stream<Path> stream = Files.walk(dir)) {
            return stream.map(p -> dir.relativize(p).toString()).collect(Collectors.toSet());
        }
    }

    private static byte[] zipOf(String entryName) throws IOException {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (ZipOutputStream zip = new ZipOutputStream(bytes)) {
            zip.putNextEntry(new ZipEntry(entryName));
            zip.write("EVIL".getBytes(StandardCharsets.UTF_8));
            zip.closeEntry();
        }
        return bytes.toByteArray();
    }
}
