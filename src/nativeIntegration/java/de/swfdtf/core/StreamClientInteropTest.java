package de.swfdtf.core;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CopyOnWriteArrayList;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * {@code #6094} gegen den echten Host: der Web-Client aus {@code build/web/stream-client} (erst {@code webTest}
 * ausführen) empfängt den {@link CloudStreamHost} und überträgt Eingaben, in Chromium, Firefox und WebKit.
 */
class StreamClientInteropTest {

    @Test
    void builtClientPlaysTheEngineStreamAndSendsInput() throws IOException {
        Path dir = Path.of("build", "web", "stream-client");
        assumeTrue(Files.exists(dir.resolve("app.wasm")), "Web-Client nicht gebaut (./gradlew webTest)");
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        server.createContext("/", exchange -> {
            try (exchange) {
                String name = exchange.getRequestURI().getPath().substring(1);
                if (!List.of("index.html", "app.wasm", "app.wasm-runtime.js").contains(name)) {
                    exchange.sendResponseHeaders(404, -1);
                    return;
                }
                byte[] body = Files.readAllBytes(dir.resolve(name));
                exchange.getResponseHeaders().add("Content-Type", name.endsWith(".html") ? "text/html; charset=utf-8"
                        : name.endsWith(".wasm") ? "application/wasm" : "text/javascript");
                exchange.sendResponseHeaders(200, body.length);
                exchange.getResponseBody().write(body);
            }
        });
        server.start();
        String url = "http://127.0.0.1:" + server.getAddress().getPort() + "/index.html";
        try (Playwright playwright = Playwright.create()) {
            run("chromium", playwright.chromium(), new BrowserType.LaunchOptions()
                    .setArgs(List.of("--disable-features=WebRtcHideLocalIpsWithMdns")), url);
            run("firefox", playwright.firefox(), new BrowserType.LaunchOptions().setFirefoxUserPrefs(
                    Map.of("media.peerconnection.ice.obfuscate_host_addresses", false,
                    "media.peerconnection.ice.loopback", true)), url);
            run("webkit", playwright.webkit(), new BrowserType.LaunchOptions(), url);
        } finally {
            server.stop(0);
        }
    }

    // Kann die Engine hier überhaupt WebRTC? Headless-Firefox scheitert auf manchen Rechnern schon in einer Seite.
    private static final String LOOPBACK = """
            async () => {
              const a = new RTCPeerConnection(), b = new RTCPeerConnection();
              a.onicecandidate = e => e.candidate && b.addIceCandidate(e.candidate);
              b.onicecandidate = e => e.candidate && a.addIceCandidate(e.candidate);
              const channel = a.createDataChannel('probe');
              const open = new Promise(done => { channel.onopen = () => done(true); setTimeout(() => done(false),
                      8000); });
              await a.setLocalDescription(await a.createOffer());
              await b.setRemoteDescription(a.localDescription);
              await b.setLocalDescription(await b.createAnswer());
              await a.setRemoteDescription(b.localDescription);
              const result = await open;
              a.close(); b.close();
              return result;
            }
            """;

    private static void run(String engine, BrowserType type, BrowserType.LaunchOptions options, String url) {
        CloudStreamHost.Settings settings = new CloudStreamHost.Settings(640, 360, 30, 2_000_000);
        List<StreamControlBackchannel.ControlEvent> events = new CopyOnWriteArrayList<>();
        try (Browser browser = type.launch(options);
             CloudStreamHost host = new CloudStreamHost(settings, (index, y, sy, u, su, v, sv) -> {
                 for (int i = 0; i < y.capacity(); i++) {
                     y.put(i, (byte) (i + index * 4));
                 }
             }, (chunk, pcm) -> {
             })) {
            host.onControl(events::add);
            Page page = browser.newPage();
            page.navigate(url);
            if (!(Boolean) page.evaluate(LOOPBACK)) {
                System.out.println("[#6094 libwebrtc " + engine
                        + "] WebRTC in dieser Engine unmöglich: nicht gemessen");
                return;
            }
            page.fill("#offer", host.createOffer());
            page.click("#connect");
            page.waitForFunction("() => document.getElementById('answer').value");
            host.acceptAnswer(page.inputValue("#answer"));
            host.start();
            page.waitForFunction("() => +document.getElementById('quality').dataset.fps > 0", null,
                    new Page.WaitForFunctionOptions().setTimeout(30_000));
            page.click("video", new Page.ClickOptions().setPosition(100, 50));
            page.keyboard().press("a");
            for (int i = 0; i < 100 && events.stream().noneMatch(
                    e -> e.kind() == StreamControlBackchannel.EventKind.KEY_UP); i++) {
                page.waitForTimeout(50);
            }
            assertEquals(List.of("POINTER_DOWN", "POINTER_UP", "KEY_DOWN", "KEY_UP"), events.stream()
                    .map(e -> e.kind().name()).filter(k -> !k.equals("POINTER_MOVE")).toList(), engine);
            System.out.println("[#6094 libwebrtc " + engine + "] " + page.textContent("#quality"));
        }
    }
}
