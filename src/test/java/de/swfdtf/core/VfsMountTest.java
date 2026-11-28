package de.swfdtf.core;

import com.sun.net.httpserver.HttpServer;
import de.swfdtf.tools.VpakArchiver;
import de.swfdtf.tools.VpakVfsSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5424}: dieselbe Datei wird über {@code res://} aus Verzeichnis, {@code .vpak} und
 * Mock-HTTP-Quelle byte-identisch gelesen.
 */
class VfsMountTest {

    private static final String ASSET = "assets/images/hero sprite.bin";

    @TempDir
    Path tmp;

    @Test
    void sameFileIsByteIdenticalFromDirectoryVpakAndMockHttp() throws Exception {
        Path project = tmp.resolve("project");
        byte[] payload = new byte[96 * 1024];
        new Random(5424).nextBytes(payload);
        Files.createDirectories(project.resolve("assets/images"));
        Files.write(project.resolve(ASSET), payload);
        Files.writeString(project.resolve("assets/readme.txt"), "res", StandardCharsets.UTF_8);

        Path vpak = tmp.resolve("game.vpak");
        VpakArchiver.pack(project, vpak);

        VirtualFileSystem fromDirectory = new VirtualFileSystem()
                .mount(VirtualFileSystem.RES, new DirectoryVfsSource(project, false));
        AtomicInteger mockRequests = new AtomicInteger();
        URI base = URI.create("https://cdn.example.invalid/game/");
        HttpVfsSource.Fetcher mock = uri -> {
            mockRequests.incrementAndGet();
            String rel = base.relativize(uri).getPath();
            Path file = project.resolve(rel);
            return Files.isRegularFile(file) ? Optional.of(Files.readAllBytes(file)) : Optional.empty();
        };
        VirtualFileSystem fromHttp = new VirtualFileSystem()
                .mount(VirtualFileSystem.RES, new HttpVfsSource(base, mock));

        try (VpakVfsSource vpakSource = new VpakVfsSource(vpak)) {
            VirtualFileSystem fromVpak = new VirtualFileSystem().mount(VirtualFileSystem.RES, vpakSource);
            String uri = "res://" + ASSET;
            byte[] dir = fromDirectory.read(uri);
            byte[] pak = fromVpak.read(uri);
            byte[] http = fromHttp.read(uri);
            assertArrayEquals(payload, dir);
            assertArrayEquals(dir, pak);
            assertArrayEquals(dir, http);
            assertTrue(fromVpak.list("res://assets").contains(ASSET));
            assertEquals(fromDirectory.list("res://assets"), fromVpak.list("res://assets"));
        }
        fromHttp.read("res://" + ASSET);
        assertEquals(1, mockRequests.get(), "zweiter Zugriff kommt aus dem Fetch-Cache");
        assertFalse(fromHttp.exists("res://assets/missing.bin"));
        assertThrows(NoSuchFileException.class, () -> fromHttp.read("res://assets/missing.bin"));
    }

    @Test
    void realHttpTransportServesTheSameBytes() throws Exception {
        Path root = tmp.resolve("www");
        byte[] payload = new byte[20_000];
        new Random(7).nextBytes(payload);
        Files.createDirectories(root.resolve("assets/images"));
        Files.write(root.resolve(ASSET), payload);

        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/game/", exchange -> {
            Path file = root.resolve(exchange.getRequestURI().getPath().substring("/game/".length()));
            if (!Files.isRegularFile(file)) {
                exchange.sendResponseHeaders(404, -1);
                exchange.close();
                return;
            }
            byte[] body = Files.readAllBytes(file);
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
        try {
            URI base = URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/game");
            VirtualFileSystem vfs = new VirtualFileSystem().mount(VirtualFileSystem.RES,
                    new HttpVfsSource(base, HttpVfsSource.urlConnectionFetcher(Duration.ofSeconds(5))));
            assertArrayEquals(payload, vfs.read("res://" + ASSET));
            assertFalse(vfs.exists("res://nope.txt"));
        } finally {
            server.stop(0);
        }
    }

    @Test
    void overlaysUserAndCacheSchemesResolvePerPlatform() throws IOException {
        Path base = tmp.resolve("base");
        Path mod = tmp.resolve("mod");
        Files.createDirectories(base.resolve("data"));
        Files.createDirectories(mod.resolve("data"));
        Files.writeString(base.resolve("data/a.txt"), "base");
        Files.writeString(base.resolve("data/b.txt"), "base-b");
        Files.writeString(mod.resolve("data/a.txt"), "mod");

        VfsPlatformPaths paths = new VfsPlatformPaths(tmp.resolve("user"), tmp.resolve("cache"));
        VirtualFileSystem vfs = VirtualFileSystem.standard(new DirectoryVfsSource(base, false), paths)
                .mount(VirtualFileSystem.RES, new DirectoryVfsSource(mod, false));
        assertEquals("mod", new String(vfs.read("res://data/a.txt"), StandardCharsets.UTF_8));
        assertEquals("base-b", new String(vfs.read("res://data/b.txt"), StandardCharsets.UTF_8));
        assertEquals(List.of("data/a.txt", "data/b.txt"), vfs.list("res://data"));
        assertThrows(IOException.class, () -> vfs.write("res://data/c.txt", new byte[1]));

        vfs.write("user://saves/slot1.ksav", new byte[] {1, 2, 3});
        vfs.write("cache://shaders/x.bin", new byte[] {9});
        assertArrayEquals(new byte[] {1, 2, 3}, Files.readAllBytes(tmp.resolve("user/saves/slot1.ksav")));
        assertTrue(Files.exists(tmp.resolve("cache/shaders/x.bin")));
        assertTrue(vfs.delete("cache://shaders/x.bin"));
        assertFalse(vfs.exists("cache://shaders/x.bin"));

        assertThrows(IllegalArgumentException.class, () -> vfs.read("res://../secret.txt"));
        assertThrows(IllegalArgumentException.class, () -> vfs.read("/etc/passwd"));
        assertEquals("a/b/c.txt", VirtualFileSystem.normalizePath("a\\.\\b//c.txt"));
    }

    @Test
    void desktopPathsFollowOsConventions() {
        Map<String, String> env = Map.of("APPDATA", "C:/Users/k/AppData/Roaming",
                "LOCALAPPDATA", "C:/Users/k/AppData/Local", "XDG_CACHE_HOME", "/xdg/cache");
        VfsPlatformPaths mac = VfsPlatformPaths.desktop("Mac OS X", "/Users/k", env, "kagayaki");
        assertEquals(Path.of("/Users/k/Library/Application Support/kagayaki"), mac.userDir());
        assertEquals(Path.of("/Users/k/Library/Caches/kagayaki"), mac.cacheDir());
        VfsPlatformPaths win = VfsPlatformPaths.desktop("Windows 11", "C:/Users/k", env, "kagayaki");
        assertEquals(Path.of("C:/Users/k/AppData/Roaming/kagayaki"), win.userDir());
        assertEquals(Path.of("C:/Users/k/AppData/Local/kagayaki/Cache"), win.cacheDir());
        VfsPlatformPaths linux = VfsPlatformPaths.desktop("Linux", "/home/k", env, "kagayaki");
        assertEquals(Path.of("/home/k/.local/share/kagayaki"), linux.userDir());
        assertEquals(Path.of("/xdg/cache/kagayaki"), linux.cacheDir());
    }
}
