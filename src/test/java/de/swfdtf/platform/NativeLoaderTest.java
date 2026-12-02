package de.swfdtf.platform;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.URL;
import java.net.URLClassLoader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.security.MessageDigest;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Prüft {@link NativeLoader} ({@code #5428}): Manipulation wird abgewiesen, Zweitstart entpackt nichts erneut.
 */
class NativeLoaderTest {

    /** Quelle aus dem Speicher; zählt Öffnungen. */
    private static final class MapSource implements NativeLoader.Source {
        final Map<String, byte[]> files = new LinkedHashMap<>();
        final Map<String, String> hashes = new LinkedHashMap<>();
        int opened;

        MapSource add(String path, byte[] content) throws Exception {
            files.put(path, content);
            hashes.put(path, HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content)));
            return this;
        }

        @Override
        public String platformId() {
            return "macos-arm64";
        }

        @Override
        public List<NativeLoader.Entry> entries() {
            List<NativeLoader.Entry> list = new ArrayList<>();
            hashes.forEach((p, h) -> list.add(new NativeLoader.Entry(p, h)));
            return list;
        }

        @Override
        public InputStream open(NativeLoader.Entry entry) {
            opened++;
            return new ByteArrayInputStream(files.get(entry.path()));
        }
    }

    @TempDir
    Path cache;

    private NativeLoader loader(MapSource source, List<String> loaded) {
        return new NativeLoader(cache, "1.0.0", source, loaded::add, line -> { });
    }

    @Test
    void tamperedDylibIsRejectedWithNativeIntegrityException() throws Exception {
        MapSource source = new MapSource().add("org/lwjgl/liblwjgl.dylib", "echt-1".getBytes());
        List<String> loaded = new ArrayList<>();
        NativeLoader first = loader(source, loaded);
        NativeLoader.Result result = first.prepare();
        Path dylib = result.directory().resolve("org/lwjgl/liblwjgl.dylib");
        first.load("org/lwjgl/liblwjgl.dylib");
        assertEquals(1, loaded.size());

        Files.writeString(dylib, "böse");
        NativeIntegrityException atLoad = assertThrows(NativeIntegrityException.class,
                () -> first.load("org/lwjgl/liblwjgl.dylib"));
        assertEquals("org/lwjgl/liblwjgl.dylib", atLoad.libraryPath());
        assertEquals(1, loaded.size(), "manipulierte Datei wurde nicht geladen");

        assertThrows(NativeIntegrityException.class, () -> loader(source, loaded).prepare());
    }

    @Test
    void secondStartReusesFilesWithoutExtractingAgain() throws Exception {
        MapSource source = new MapSource().add("a/liba.dylib", new byte[]{1, 2, 3}).add("b.dylib", new byte[]{4});
        NativeLoader.Result first = loader(source, new ArrayList<>()).prepare();
        assertEquals(2, first.extracted());
        assertEquals(0, first.reused());
        Path file = first.directory().resolve("a/liba.dylib");
        FileTime stamp = FileTime.fromMillis(1_000_000_000_000L);
        Files.setLastModifiedTime(file, stamp);
        int opened = source.opened;

        NativeLoader.Result second = loader(source, new ArrayList<>()).prepare();
        assertEquals(0, second.extracted());
        assertEquals(2, second.reused());
        assertEquals(opened, source.opened, "Quelle wird beim Zweitstart nicht gelesen");
        assertEquals(stamp, Files.getLastModifiedTime(file), "Datei unverändert");
    }

    @Test
    void corruptSourceIsRejectedAndNothingIsLeftBehind() throws Exception {
        MapSource source = new MapSource().add("x.dylib", new byte[]{9, 9});
        source.hashes.put("x.dylib", "0".repeat(64));
        NativeLoader loader = loader(source, new ArrayList<>());
        assertThrows(NativeIntegrityException.class, loader::prepare);
        Path dir = cache.resolve("1.0.0").resolve("macos-arm64");
        try (var stream = Files.list(dir)) {
            assertEquals(0, stream.count(), "weder Ziel- noch Temp-Datei");
        }
    }

    @Test
    void pathTraversalInManifestIsRejected() throws Exception {
        MapSource source = new MapSource().add("../evil.dylib", new byte[]{1});
        assertThrows(NativeIntegrityException.class, () -> loader(source, new ArrayList<>()).prepare());
    }

    @Test
    void versionsAndPlatformsGetSeparateDirectories() throws Exception {
        MapSource source = new MapSource().add("x", new byte[]{1});
        Path v1 = new NativeLoader(cache, "1.0.0", source, p -> { }, l -> { }).prepare().directory();
        Path v2 = new NativeLoader(cache, "2.0.0", source, p -> { }, l -> { }).prepare().directory();
        assertTrue(!v1.equals(v2));
        assertTrue(v1.endsWith(Path.of("1.0.0", "macos-arm64")));
    }

    @Test
    void platformIdAndCacheRootFollowOsConventions() {
        assertEquals("macos-arm64", NativeLoader.platformId("Mac OS X", "aarch64"));
        assertEquals("windows-x64", NativeLoader.platformId("Windows 11", "amd64"));
        assertEquals("linux-arm64", NativeLoader.platformId("Linux", "aarch64"));
        Path home = Path.of("/home/u");
        assertEquals(home.resolve("Library/Caches/KAGAYAKI/natives"),
                NativeLoader.defaultCacheRoot("Mac OS X", home, k -> null));
        assertEquals(Path.of("/x/cache").resolve("kagayaki/natives"),
                NativeLoader.defaultCacheRoot("Linux", home, k -> k.equals("XDG_CACHE_HOME") ? "/x/cache" : null));
        assertEquals(home.resolve(".cache/kagayaki/natives"),
                NativeLoader.defaultCacheRoot("Linux", home, k -> null));
    }

    @Test
    void classpathSourceExtractsRealLwjglNativeWhenPresent() throws Exception {
        String resource = "macos/arm64/org/lwjgl/liblwjgl.dylib";
        try (InputStream in = getClass().getClassLoader().getResourceAsStream(resource)) {
            assumeTrue(in != null, "LWJGL-Natives macOS/arm64 nicht im Klassenpfad");
            byte[] bytes = in.readAllBytes();
            String hash = HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(bytes));
            Path root = Files.createDirectories(cache.resolve("res/natives/macos-arm64"));
            Files.writeString(root.resolve(NativeLoader.MANIFEST_NAME), hash + "  org/lwjgl/liblwjgl.dylib\n");
            Files.createDirectories(root.resolve("org/lwjgl"));
            Files.write(root.resolve("org/lwjgl/liblwjgl.dylib"), bytes);
            ClassLoader cl = new URLClassLoader(new URL[]{cache.resolve("res").toUri().toURL()}, null);
            NativeLoader.ClasspathSource src = new NativeLoader.ClasspathSource(cl, "natives", "macos-arm64");
            NativeLoader.Result result = new NativeLoader(cache.resolve("cache"), "3.3.6", src, p -> { }, l -> { })
                    .prepare();
            assertEquals(1, result.extracted());
            assertEquals(hash, NativeLoader.sha256(result.directory().resolve("org/lwjgl/liblwjgl.dylib")));
        }
    }

    @Test
    void manifestParserRejectsMalformedLines() throws IOException {
        assertEquals(1, NativeLoader.parseManifest("# c\n" + "a".repeat(64) + "  x/y.so\n").size());
        assertThrows(IllegalArgumentException.class, () -> NativeLoader.parseManifest("kurz x"));
    }
}
