package de.swfdtf.web.opfs;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import de.swfdtf.web.build.TeaVmWebBuilder;
import de.swfdtf.web.harness.WebPages;
import de.swfdtf.web.stream.AssetTestServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Random;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Akzeptanz {@code #5521}: Zweitstart eines 500-MB-Web-Spiels lädt Assets ohne Netzwerkzugriff aus OPFS. Jeder Start
 * ist ein eigener Browserprozess auf demselben Profil.
 */
class OpfsCacheBrowserTest {

    private static final int FILES = 50;
    private static final int FILE_BYTES = 10 * 1024 * 1024;

    @Test
    void secondStartLoadsFiveHundredMegabytesFromOpfs() throws IOException {
        Path dir = WebPages.workDir("opfs-cache");
        TeaVmWebBuilder.build(OpfsCachePage.class, dir, "app");
        WebPages.writeIndex(dir, "app", "OPFS-Cache");
        try (InputStream script = getClass().getResourceAsStream("opfs.worker.js")) {
            Files.write(dir.resolve("opfs.worker.js"), script.readAllBytes());
        }
        StringBuilder manifest = new StringBuilder("[");
        for (int i = 0; i < FILES; i++) {
            ByteBuffer words = ByteBuffer.wrap(asset(i)).order(ByteOrder.LITTLE_ENDIAN);
            int sum = 0;
            while (words.hasRemaining()) {
                sum += words.getInt();
            }
            manifest.append(i == 0 ? "" : ",").append("{\"name\":\"").append(i).append(".bin\",\"size\":")
                    .append(FILE_BYTES).append(",\"sum\":").append(Integer.toUnsignedString(sum)).append('}');
        }
        byte[] json = manifest.append(']').toString().getBytes(StandardCharsets.UTF_8);
        try (AssetTestServer server = new AssetTestServer(dir, path -> path.equals("manifest.json") ? json
                : path.startsWith("assets/") ? asset(Integer.parseInt(path.replaceAll("\\D", ""))) : null, 0);
                Playwright playwright = Playwright.create()) {
            run("chromium", playwright.chromium(), server, dir);
            run("firefox", playwright.firefox(), server, dir);
            run("webkit", playwright.webkit(), server, dir);
        }
    }

    private static byte[] asset(int index) {
        byte[] data = new byte[FILE_BYTES];
        new Random(index).nextBytes(data);
        return data;
    }

    private static void run(String engine, BrowserType type, AssetTestServer server, Path dir) {
        Path profile = dir.resolveSibling("opfs-profile-" + engine);
        delete(profile);
        try {
            JsonObject first = start(type, profile, server, false);
            assertEquals(FILES, first.get("network").getAsInt(), engine + ": " + first);
            server.requests().clear();
            JsonObject second = start(type, profile, server, false);
            List<String> online = server.requests().stream().filter(p -> p.startsWith("assets/")).toList();
            server.requests().clear();
            JsonObject offline = start(type, profile, server, true);
            List<String> cut = new ArrayList<>(server.requests());
            cut.removeIf(p -> !p.startsWith("assets/") && !p.equals("manifest.json"));
            System.out.println("WEB #5521 " + engine + ": Erststart " + first + ", Zweitstart " + second
                    + " (Asset-Anfragen " + online.size() + "), offline " + offline + " (Anfragen " + cut.size()
                    + ")");
            for (JsonObject result : List.of(second, offline)) {
                assertEquals(FILES, result.get("cache").getAsInt(), engine + ": " + result);
                assertEquals(0, result.get("network").getAsInt(), engine + ": " + result);
                assertEquals((long) FILES * FILE_BYTES, result.get("bytes").getAsLong(), engine);
            }
            assertEquals(List.of(), online, engine);
            assertEquals(List.of(), cut, engine);
        } finally {
            delete(profile);
        }
    }

    private static JsonObject start(BrowserType type, Path profile, AssetTestServer server, boolean offline) {
        try (BrowserContext context = type.launchPersistentContext(profile)) {
            Page page = context.newPage();
            page.onConsoleMessage(message -> System.out.println("[" + type.name() + "] " + message.text()));
            page.navigate(server.url("index.html"));
            page.waitForFunction("() => document.body.dataset.ready");
            context.setOffline(offline);
            page.click("body");
            page.waitForFunction("() => document.body.dataset.result", null,
                    new Page.WaitForFunctionOptions().setTimeout(600_000));
            String result = page.getAttribute("body", "data-result");
            assertEquals("true", page.getAttribute("body", "data-ok"), type.name() + ": " + result);
            return JsonParser.parseString(result).getAsJsonObject();
        }
    }

    private static void delete(Path root) {
        if (!Files.exists(root)) {
            return;
        }
        try (Stream<Path> files = Files.walk(root)) {
            files.sorted(Comparator.reverseOrder()).forEach(path -> path.toFile().delete());
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }
}
