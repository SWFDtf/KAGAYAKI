package de.swfdtf.tools;

import com.sun.net.httpserver.HttpServer;
import de.swfdtf.assets.AssetReachability;
import de.swfdtf.core.DirectoryVfsSource;
import de.swfdtf.liveops.ModInstaller;
import de.swfdtf.liveops.ModListing;
import de.swfdtf.liveops.ModManifest;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Optional;
import java.util.Random;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import java.util.zip.CRC32;
import java.util.zip.Deflater;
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
        Path fileLink = root.resolve("secret_link.txt");
        Files.createSymbolicLink(fileLink, outside.resolve("secret.txt"));
        DirectoryVfsSource vfs = new DirectoryVfsSource(root, true);

        assertThrows(IllegalArgumentException.class, () -> vfs.read("link/secret.txt"));
        assertThrows(IllegalArgumentException.class, () -> vfs.exists("link/secret.txt"));
        assertThrows(IllegalArgumentException.class, () -> vfs.read("secret_link.txt"));
        assertThrows(IllegalArgumentException.class, () -> vfs.write("link/new.txt", new byte[]{1}));
        assertThrows(IllegalArgumentException.class, () -> vfs.write("dangling", new byte[]{1}));
        assertThrows(IllegalArgumentException.class, () -> vfs.list("link"));
        assertTrue(!vfs.list("").contains("secret_link.txt"),
                "list() darf keinen Symlink nach außerhalb als Projektdatei melden");
        assertTrue(!Files.exists(outside.resolve("new.txt")), "Schreibzugriff über Symlink darf nicht landen");
        assertTrue(!Files.exists(outside.resolve("not-yet.txt")), "Dangling-Link darf nichts außerhalb anlegen");
        assertEquals(SECRET, Files.readString(outside.resolve("secret.txt"), StandardCharsets.UTF_8));
    }

    @Test
    void gameVfsAndModuleResolverBlockTraversalNullBytesAndSymlinks(@TempDir Path modDir) throws IOException {
        GameVfsAndModServices.GameVfs gameVfs = new GameVfsAndModServices.GameVfs();
        gameVfs.mountModDirectory(modDir);
        gameVfs.mountBaseDirectory(root);
        // Percent-enkodierte Zeichen werden weder von GameVfs/PluginHotReloader noch von java.nio.file dekodiert;
        // sie bleiben literale Pfadsegmente unterhalb des Roots. Echte Traversal-/Absolut-/Null-Byte-Payloads
        // müssen weiter eine SecurityException werfen.
        Set<String> percentEncodedLiterals = Set.of(
                "%2e%2e/outside/secret.txt", "x/..%2f..%2foutside%2fsecret.txt");
        for (String payload : PAYLOADS) {
            if (percentEncodedLiterals.contains(payload)) {
                try {
                    assertTrue(gameVfs.readBytes(payload).isEmpty(),
                            "GameVfs darf nichts außerhalb lesen: " + escape(payload));
                } catch (SecurityException expected) {
                    // Ablehnung ist ebenfalls zulässig.
                }
                try {
                    assertTrue(GameVfsAndModServices.PluginHotReloader
                                    .resolveModuleScript(List.of(root), payload).isEmpty(),
                            "ModuleResolver darf nichts außerhalb auflösen: " + escape(payload));
                } catch (SecurityException expected) {
                    // Ablehnung ist ebenfalls zulässig.
                }
            } else {
                assertThrows(SecurityException.class, () -> gameVfs.readBytes(payload),
                        "GameVfs muss ablehnen: " + escape(payload));
                assertThrows(SecurityException.class,
                        () -> GameVfsAndModServices.PluginHotReloader.resolveModuleScript(List.of(root), payload),
                        "ModuleResolver muss ablehnen: " + escape(payload));
            }
        }

        Random random = new Random(32360L);
        String[] alphabet = {"a", ".", "/", "\\", "\u0000", ":", "outside", "secret.txt", ".."};
        for (int i = 0; i < 3000; i++) {
            StringBuilder path = new StringBuilder();
            int len = 1 + random.nextInt(10);
            for (int j = 0; j < len; j++) {
                path.append(alphabet[random.nextInt(alphabet.length)]);
            }
            try {
                Optional<byte[]> data = gameVfs.readBytes(path.toString());
                data.ifPresent(bytes -> assertTrue(!new String(bytes, StandardCharsets.UTF_8).equals(SECRET),
                        "GameVfs brach aus: " + escape(path.toString())));
            } catch (SecurityException expected) {
                // Ablehnung ist erwartet.
            }
        }

        Path link = root.resolve("escape");
        try {
            Files.createSymbolicLink(link, outside);
        } catch (UnsupportedOperationException | IOException e) {
            Assumptions.assumeTrue(false, "Symlinks nicht verfügbar: " + e);
        }
        Path modFileLink = modDir.resolve("evil.png");
        Files.createSymbolicLink(modFileLink, outside.resolve("secret.txt"));
        assertThrows(SecurityException.class, () -> gameVfs.readBytes("escape/secret.txt"));
        assertThrows(SecurityException.class, () -> gameVfs.readBytes("evil.png"));
        assertThrows(SecurityException.class,
                () -> GameVfsAndModServices.PluginHotReloader.resolveModuleScript(List.of(root), "escape/secret"));
    }

    @Test
    void vpakArchiverBlocksTraversalAndSymlinkExtraction(@TempDir Path work) throws IOException {
        Set<String> before = listing(outside);
        for (String bad : List.of("../outside/evil.txt", "/outside/evil.txt", "..\\outside\\evil.txt",
                "a/../../outside/evil.txt", "C:/outside/evil.txt", "a\u0000b.txt")) {
            Path vpak = work.resolve("bad-" + Math.abs(bad.hashCode()) + ".vpak");
            writeCraftedVpak(vpak, bad, "EVIL".getBytes(StandardCharsets.UTF_8));
            assertThrows(IOException.class, () -> {
                try (VpakArchiver.VpakArchive archive = VpakArchiver.open(vpak)) {
                    archive.extractAll(work.resolve("out"));
                }
            }, "VPAK-Eintrag muss abgelehnt werden: " + escape(bad));
        }

        Path target = Files.createDirectories(work.resolve("extract-target"));
        Path linkDir = target.resolve("sub");
        try {
            Files.createSymbolicLink(linkDir, outside);
        } catch (UnsupportedOperationException | IOException e) {
            Assumptions.assumeTrue(false, "Symlinks nicht verfügbar: " + e);
        }
        Path dirEscapeVpak = work.resolve("dir-escape.vpak");
        writeCraftedVpak(dirEscapeVpak, "sub/new.txt", "EVIL".getBytes(StandardCharsets.UTF_8));
        assertThrows(IOException.class, () -> {
            try (VpakArchiver.VpakArchive archive = VpakArchiver.open(dirEscapeVpak)) {
                archive.extractAll(target);
            }
        });

        Path fileLink = target.resolve("secret.txt");
        Files.createSymbolicLink(fileLink, outside.resolve("secret.txt"));
        Path fileEscapeVpak = work.resolve("file-escape.vpak");
        writeCraftedVpak(fileEscapeVpak, "secret.txt", "OVERWRITE".getBytes(StandardCharsets.UTF_8));
        assertThrows(IOException.class, () -> {
            try (VpakArchiver.VpakArchive archive = VpakArchiver.open(fileEscapeVpak)) {
                archive.extractAll(target);
            }
        });

        assertEquals(before, listing(outside));
        assertEquals(SECRET, Files.readString(outside.resolve("secret.txt"), StandardCharsets.UTF_8));
    }

    @Test
    void vpakStreamInstallerBlocksTraversalAndSymlinkEscape(@TempDir Path work) throws IOException {
        Set<String> before = listing(outside);
        for (String bad : List.of("../outside/evil.txt", "/outside/evil.txt", "..\\outside\\evil.txt",
                "C:/outside/evil.txt", "a\u0000b.txt")) {
            Path vpak = work.resolve("stream-bad-" + Math.abs(bad.hashCode()) + ".vpak");
            try (VpakV3Writer writer = new VpakV3Writer(vpak, new DeflateFrameCodec(), 4096)) {
                writer.addEntry(bad, "EVIL".getBytes(StandardCharsets.UTF_8));
            }
            assertThrows(RuntimeException.class, () -> installOverLoopback(vpak, work.resolve("install-bad")),
                    "VpakStreamInstaller muss ablehnen: " + escape(bad));
        }

        Path installDir = Files.createDirectories(work.resolve("install-sym"));
        Path linkDir = installDir.resolve("sub");
        try {
            Files.createSymbolicLink(linkDir, outside);
        } catch (UnsupportedOperationException | IOException e) {
            Assumptions.assumeTrue(false, "Symlinks nicht verfügbar: " + e);
        }
        Path escapeVpak = work.resolve("stream-sym.vpak");
        try (VpakV3Writer writer = new VpakV3Writer(escapeVpak, new DeflateFrameCodec(), 4096)) {
            writer.addEntry("sub/evil.txt", "EVIL".getBytes(StandardCharsets.UTF_8));
        }
        assertThrows(IOException.class, () -> installOverLoopback(escapeVpak, installDir));

        assertEquals(before, listing(outside));
        assertEquals(SECRET, Files.readString(outside.resolve("secret.txt"), StandardCharsets.UTF_8));
    }

    @Test
    void assetReachabilityIgnoresSymlinksOutsideRoot() throws IOException {
        Files.writeString(root.resolve("main.vjava"), "label start:\n    scene \"assets/leak.json\"\n",
                StandardCharsets.UTF_8);
        Path assets = Files.createDirectories(root.resolve("assets"));
        Path leak = assets.resolve("leak.json");
        try {
            Files.createSymbolicLink(leak, outside.resolve("secret.txt"));
        } catch (UnsupportedOperationException | IOException e) {
            Assumptions.assumeTrue(false, "Symlinks nicht verfügbar: " + e);
        }
        AssetReachability.Report report = AssetReachability.analyze(root, List.of("main.vjava"));
        assertTrue(!report.reachableAssets().contains("assets/leak.json"),
                "AssetReachability darf keinen Symlink außerhalb des Roots indizieren");
    }

    @Test
    void vpakDeltaPatcherRejectsCopyOffsetOverflow(@TempDir Path work) throws IOException {
        Path oldFile = work.resolve("old.vpak");
        Files.write(oldFile, new byte[]{1, 2, 3, 4});
        byte[] oldSha = VpakDeltaPatcher.sha256(oldFile);
        Path patch = work.resolve("overflow.vpatch");
        try (DataOutputStream out = new DataOutputStream(Files.newOutputStream(patch))) {
            out.write(VpakDeltaPatcher.MAGIC.getBytes(StandardCharsets.US_ASCII));
            out.writeLong(4L);
            out.write(oldSha);
            out.writeLong(10L);
            out.write(new byte[32]);
            out.writeInt(1);
            out.writeByte(1);
            out.writeLong(Long.MAX_VALUE);
            out.writeLong(10L);
        }
        Path target = work.resolve("new.vpak");
        assertThrows(IOException.class, () -> VpakDeltaPatcher.applyPatch(oldFile, patch, target));
        assertTrue(!Files.exists(target));
    }

    private static void installOverLoopback(Path vpak, Path installDir) throws IOException {
        byte[] bytes = Files.readAllBytes(vpak);
        String sha = VpakStreamPackager.sha256(vpak);
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/chunk.vpak", ex -> {
            ex.sendResponseHeaders(200, bytes.length);
            ex.getResponseBody().write(bytes);
            ex.close();
        });
        server.start();
        try {
            String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/chunk.vpak";
            VpakStreamManifest manifest = new VpakStreamManifest(List.of(
                    new VpakStreamManifest.Group("bootstrap", url, bytes.length, sha, 0, List.of("start"))));
            try (VpakStreamInstaller installer = new VpakStreamInstaller(manifest, installDir)) {
                installer.installBootstrap();
            }
        } finally {
            server.stop(0);
        }
    }

    private static void writeCraftedVpak(Path file, String entryPath, byte[] raw) throws IOException {
        Deflater deflater = new Deflater();
        deflater.setInput(raw);
        deflater.finish();
        byte[] buf = new byte[Math.max(64, raw.length + 32)];
        int compLen = deflater.deflate(buf);
        deflater.end();
        CRC32 crc = new CRC32();
        crc.update(raw);
        byte[] pathBytes = entryPath.getBytes(StandardCharsets.UTF_8);
        try (DataOutputStream out = new DataOutputStream(Files.newOutputStream(file))) {
            out.write(VpakArchiver.MAGIC.getBytes(StandardCharsets.US_ASCII));
            out.writeInt(VpakArchiver.FORMAT_VERSION);
            out.writeInt(1);
            out.writeLong(20L + compLen);
            out.write(buf, 0, compLen);
            out.writeInt(pathBytes.length);
            out.write(pathBytes);
            out.writeLong(20L);
            out.writeLong(raw.length);
            out.writeLong(compLen);
            out.writeLong(crc.getValue());
        }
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
