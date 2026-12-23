package de.swfdtf.web.stream;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import de.swfdtf.core.StreamControlBackchannel;
import de.swfdtf.web.build.TeaVmWebBuilder;
import de.swfdtf.web.harness.WebPages;
import de.swfdtf.web.harness.WebTestServer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@code #6094}: Der Client spielt einen WebRTC-Stream, überträgt Eingaben und zeigt die Qualität. Host ist eine
 * zweite Seite mit Canvas-Stream; die Eingaben dekodiert der {@code HostReceiver} der Engine in der JVM. Engines,
 * in denen sich zwei Seiten nicht verbinden, werden gemeldet; den libwebrtc-Host prüft {@code nativeIntegration}.
 */
class StreamClientBrowserTest {

    private static final String HOST = """
            async () => {
              const canvas = document.createElement('canvas');
              canvas.width = 640; canvas.height = 360;
              document.body.appendChild(canvas);
              const g = canvas.getContext('2d');
              let n = 0;
              setInterval(() => { g.fillStyle = 'hsl(' + (n++ * 7 % 360) + ',80%,50%)'; g.fillRect(0, 0, 640,
                      360); }, 16);
              const pc = new RTCPeerConnection();
              window.pc = pc;
              window.inbox = [];
              window.channel = pc.createDataChannel('kag.ctl', { ordered: false, maxRetransmits: 0 });
              window.channel.binaryType = 'arraybuffer';
              window.channel.onmessage = m => window.inbox.push(btoa(String.fromCharCode(...new Uint8Array(m.data))));
              const stream = canvas.captureStream(60);
              stream.getTracks().forEach(t => pc.addTrack(t, stream));
              await pc.setLocalDescription(await pc.createOffer());
              if (pc.iceGatheringState !== 'complete') {
                await new Promise(done => {
                  setTimeout(done, 3000);
                  pc.addEventListener('icegatheringstatechange', () => pc.iceGatheringState === 'complete' && done());
                });
              }
              return pc.localDescription.sdp;
            }
            """;

    // Ohne mDNS-Verschleierung verbinden sich Host und Client auch ohne Namensauflösung auf demselben Rechner.
    private static void forEachEngine(BiConsumer<String, Page> check) {
        try (Playwright playwright = Playwright.create()) {
            run("chromium", playwright.chromium(), new BrowserType.LaunchOptions()
                    .setArgs(List.of("--disable-features=WebRtcHideLocalIpsWithMdns")), check);
            run("firefox", playwright.firefox(), new BrowserType.LaunchOptions().setFirefoxUserPrefs(
                    Map.of("media.peerconnection.ice.obfuscate_host_addresses", false,
                    "media.peerconnection.ice.loopback", true)), check);
            run("webkit", playwright.webkit(), new BrowserType.LaunchOptions(), check);
        }
    }

    private static void run(String engine, BrowserType type, BrowserType.LaunchOptions options,
                            BiConsumer<String, Page> check) {
        try (Browser browser = type.launch(options)) {
            // Ein gemeinsamer Kontext: WebKit löst mDNS-Kandidaten sonst nicht auf.
            Page page = browser.newContext().newPage();
            List<String> errors = new ArrayList<>();
            page.onPageError(errors::add);
            check.accept(engine, page);
            assertEquals(List.of(), errors, engine);
        }
    }

    // Schafft die Engine zwischen zwei Seiten ohne Trickle-ICE eine Verbindung? Headless-Firefox scheitert hier ganz,
    // WebKit an den verschleierten .local-Kandidaten; gegen den libwebrtc-Host misst StreamClientInteropTest.
    private static boolean pagesCanConnect(Page client, Page host) {
        String offer = (String) client.evaluate("""
                async () => {
                  const pc = window.probe = new RTCPeerConnection();
                  pc.createDataChannel('probe');
                  await pc.setLocalDescription(await pc.createOffer());
                  await new Promise(done => setTimeout(done, 3000));
                  return pc.localDescription.sdp;
                }""");
        String answer = (String) host.evaluate("""
                async sdp => {
                  const pc = window.probe = new RTCPeerConnection();
                  await pc.setRemoteDescription({ type: 'offer', sdp });
                  await pc.setLocalDescription(await pc.createAnswer());
                  await new Promise(done => setTimeout(done, 3000));
                  return pc.localDescription.sdp;
                }""", offer);
        return (Boolean) client.evaluate("""
                async sdp => {
                  await window.probe.setRemoteDescription({ type: 'answer', sdp });
                  for (let i = 0; i < 80 && window.probe.connectionState !== 'connected'; i++) {
                    await new Promise(done => setTimeout(done, 100));
                  }
                  return window.probe.connectionState === 'connected';
                }""", answer);
    }

    @Test
    void clientPlaysTheStreamSendsInputAndShowsQuality() throws IOException {
        Path dir = WebPages.workDir("stream-client");
        TeaVmWebBuilder.build(StreamClientPage.class, dir, "app");
        WebPages.writeIndex(dir, "app", "KAGAYAKI Stream");
        try (WebTestServer server = new WebTestServer(dir)) {
            forEachEngine((engine, page) -> {
                Page host = page.context().newPage();
                host.navigate(server.url("index.html"));
                host.evaluate("() => document.body.innerHTML = ''");
                page.navigate(server.url("index.html"));
                if (!pagesCanConnect(page, host)) {
                    System.out.println("[#6094 " + engine + "] zwei Seiten verbinden sich nicht: hier nicht gemessen");
                    host.close();
                    return;
                }
                page.fill("#offer", (String) host.evaluate(HOST));
                page.click("#connect");
                page.waitForFunction("() => document.getElementById('answer').value");
                host.evaluate("sdp => window.pc.setRemoteDescription({ type: 'answer', sdp })",
                        page.inputValue("#answer"));
                try {
                    page.waitForFunction("() => document.querySelector('video').videoWidth === 640", null,
                            new Page.WaitForFunctionOptions().setTimeout(30_000));
                } catch (com.microsoft.playwright.TimeoutError ex) {
                    throw new AssertionError(engine + ": kein Bild; Host " + host.evaluate("window.pc.connectionState")
                            + ", " + page.evaluate("document.querySelector('video').videoWidth + ' px, ' "
                            + "+ document.getElementById('quality').textContent"), ex);
                }
                page.waitForFunction("() => +document.getElementById('quality').dataset.fps > 0", null,
                        new Page.WaitForFunctionOptions().setTimeout(30_000));
                page.click("video", new Page.ClickOptions().setPosition(100, 50));
                page.keyboard().press("a");

                List<StreamControlBackchannel.ControlEvent> events = new ArrayList<>();
                List<byte[]> acks = new ArrayList<>();
                var receiver = new StreamControlBackchannel.HostReceiver(acks::add, events::add);
                for (int i = 0; i < 100 && events.stream().noneMatch(
                        e -> e.kind() == StreamControlBackchannel.EventKind.KEY_UP); i++) {
                    host.waitForTimeout(50);
                    @SuppressWarnings("unchecked")
                    List<String> inbox = (List<String>) host.evaluate("() => window.inbox.splice(0)");
                    inbox.forEach(m -> receiver.onDatagram(Base64.getDecoder().decode(m)));
                    for (byte[] ack : acks) {
                        host.evaluate("m => window.channel.send(Uint8Array.from(atob(m), c => c.charCodeAt(0)))",
                                Base64.getEncoder().encodeToString(ack));
                    }
                    acks.clear();
                }
                List<String> kinds = events.stream().map(e -> e.kind().name())
                        .filter(k -> !k.equals("POINTER_MOVE")).toList();
                assertEquals(List.of("POINTER_DOWN", "POINTER_UP", "KEY_DOWN", "KEY_UP"), kinds, engine);
                String quality = page.textContent("#quality");
                System.out.println("[#6094 " + engine + "] " + quality + "; Ereignisse " + events.size());
                assertTrue(quality.startsWith("Gut") || quality.startsWith("Mittel") || quality.startsWith("Schlecht"),
                        quality);
                host.close();
            });
        }
    }
}
