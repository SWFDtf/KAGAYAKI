package de.swfdtf.liveops;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import de.swfdtf.core.VirtualFileSystem;
import de.swfdtf.ui.ModMenuScreen;
import de.swfdtf.ui.TextButton;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

@Timeout(value = 60, unit = TimeUnit.SECONDS)
class ModProviderTest {

    @TempDir
    Path tmp;

    private static byte[] pack(String version) throws IOException {
        return ModTestSupport.zip(Map.of("mod.toml", "id = \"testmod\"\nversion = \"" + version + "\"\n",
                "assets/bg.png", "bg " + version));
    }

    /** Lokales Gegenstück zum Workshop; ersetzt Steam nicht. */
    private static final class LocalWorkshop implements WorkshopUgc {
        private final Map<Long, ModListing> items = new HashMap<>();
        private final Map<Long, byte[]> content = new HashMap<>();
        private final Set<Long> subscriptions = new LinkedHashSet<>();

        @Override
        public long upload(String modId, ModManifest.Version version, byte[] zip) {
            long id = modId.hashCode();
            items.put(id, new ModListing(modId, version, null, Long.toString(id)));
            content.put(id, zip);
            return id;
        }

        @Override
        public void subscribe(long itemId) {
            subscriptions.add(itemId);
        }

        @Override
        public List<ModListing> subscribedItems() {
            return subscriptions.stream().map(items::get).toList();
        }

        @Override
        public byte[] content(long itemId) {
            return content.get(itemId);
        }
    }

    private static List<String> menuLabels(Path mods) throws IOException {
        ModMenuScreen menu = new ModMenuScreen(new ModLibrary(mods),
                new ModOverlay(new VirtualFileSystem(), VirtualFileSystem.RES));
        return menu.getRoot().getChildren().stream().filter(n -> n instanceof TextButton)
                .map(n -> ((TextButton) n).getText()).toList();
    }

    @Test
    void subscribedTestModIsActiveInTheModMenuAfterRestartAndStaysUpToDate() throws IOException {
        LocalWorkshop steam = new LocalWorkshop();
        SteamWorkshopProvider provider = new SteamWorkshopProvider(steam);
        provider.subscribe(provider.publish("testmod", ModManifest.Version.parse("1.0.0"), pack("1.0.0")));
        Path mods = tmp.resolve("mods");
        assertEquals(List.of("testmod"), new ModLibrary(mods).synchronize(provider));
        assertEquals(List.of("testmod 1.0.0 – aktiv"), menuLabels(mods));

        provider.publish("testmod", ModManifest.Version.parse("1.1.0"), pack("1.1.0"));
        assertEquals(List.of("testmod"), new ModLibrary(mods).synchronize(provider));
        assertEquals(List.of("testmod 1.1.0 – aktiv"), menuLabels(mods));
        assertEquals(List.of(), new ModLibrary(mods).synchronize(provider));
    }

    @Test
    void theSameModInstallsThroughBothProviders() throws Exception {
        byte[] zip = pack("1.0.0");
        List<String> authorization = new ArrayList<>();
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        String root = "http://127.0.0.1:" + server.getAddress().getPort() + "/";
        String json = "{\"data\":[{\"name_id\":\"testmod\",\"modfile\":{\"version\":\"1.0.0\",\"filehash\":"
                + "{\"md5\":\"" + md5(zip) + "\"},\"download\":{\"binary_url\":\"" + root + "file.zip\"}}}]}";
        server.createContext("/v1/me/subscribed", exchange -> {
            authorization.add(exchange.getRequestHeaders().getFirst("Authorization"));
            reply(exchange, json.getBytes());
        });
        server.createContext("/file.zip", exchange -> {
            authorization.add(exchange.getRequestHeaders().getFirst("Authorization"));
            reply(exchange, zip);
        });
        server.start();
        try {
            ModProvider modio = new ModIoProvider(URI.create(root + "v1/"), 7, "test-token");
            LocalWorkshop workshop = new LocalWorkshop();
            SteamWorkshopProvider steam = new SteamWorkshopProvider(workshop);
            steam.subscribe(steam.publish("testmod", ModManifest.Version.parse("1.0.0"), zip));
            for (Map.Entry<String, ModProvider> entry : Map.of("modio", modio, "steam", steam).entrySet()) {
                Path mods = tmp.resolve(entry.getKey());
                assertEquals(List.of("testmod"), new ModLibrary(mods).synchronize(entry.getValue()));
                assertEquals("bg 1.0.0", Files.readString(mods.resolve("testmod/assets/bg.png")));
                assertEquals(List.of("testmod 1.0.0 – aktiv"), menuLabels(mods));
            }
            assertEquals(java.util.Arrays.asList("Bearer test-token", null), authorization);
        } finally {
            server.stop(0);
        }
    }

    @Test
    void hostilePackagesAreRejectedWithoutWritingOutsideTheModDirectory() throws IOException {
        Path mods = tmp.resolve("mods");
        String toml = "id = \"testmod\"\nversion = \"1.0.0\"\n";
        ModListing listing = new ModListing("testmod", ModManifest.Version.parse("1.0.0"), null, "x");
        for (String name : List.of("../../escape.txt", "/escape.txt", "a/../../escape.txt", "c:escape.txt",
                "..\\escape.txt", "MOD.TOML")) {
            byte[] zip = ModTestSupport.zip(Map.of("mod.toml", toml, name, "x"));
            assertThrows(IOException.class, () -> ModInstaller.install(zip, listing, mods), name);
        }
        assertFalse(Files.exists(tmp.resolve("escape.txt")));
        assertEquals(0, mods.toFile().list().length);
        byte[] good = ModTestSupport.zip(Map.of("mod.toml", toml));
        ModListing wrongHash = new ModListing("testmod", listing.version(), "00", "x");
        assertThrows(IOException.class, () -> ModInstaller.install(good, wrongHash, mods));
        ModListing wrongId = new ModListing("other", listing.version(), null, "x");
        assertThrows(IOException.class, () -> ModInstaller.install(good, wrongId, mods));
        assertEquals(0, mods.toFile().list().length);
    }

    private static void reply(HttpExchange exchange, byte[] body) throws IOException {
        exchange.sendResponseHeaders(200, body.length);
        exchange.getResponseBody().write(body);
        exchange.close();
    }

    private static String md5(byte[] data) throws NoSuchAlgorithmException {
        return HexFormat.of().formatHex(MessageDigest.getInstance("MD5").digest(data));
    }
}
