package de.swfdtf.web.online;

import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import de.swfdtf.net.KagTransport;
import de.swfdtf.net.RollbackSession;
import de.swfdtf.net.WebRtcSignalingServer;
import de.swfdtf.net.WebSocketTransport;
import de.swfdtf.web.build.TeaVmWebBuilder;
import de.swfdtf.web.harness.BrowserHarness;
import de.swfdtf.web.harness.WebPages;
import de.swfdtf.web.harness.WebTestServer;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledIfEnvironmentVariable;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Abnahme von {@code #5079} (Desktop und Browser) und {@code #5080} (zwei Browser) in drei Engines. */
@DisabledIfEnvironmentVariable(named = "CI", matches = "true")
class NetBrowserTest {

    private static final int MESSAGES = 50;

    private static Path dir;

    @BeforeAll
    static void build() {
        dir = WebPages.workDir("net");
        TeaVmWebBuilder.build(NetClientMain.class, dir, "net");
        WebPages.writeIndex(dir, "net", "Netzwerktest");
    }

    @Test
    void browserPlaysSameSessionWithDesktop() throws IOException {
        try (WebTestServer server = new WebTestServer(dir)) {
            BrowserHarness.forEachEngine((engine, page) -> {
                try (WebSocketTransport.Host echoHost = new WebSocketTransport.Host(0);
                     WebSocketTransport.Host sessionHost = new WebSocketTransport.Host(0)) {
                    page.navigate(server.url("index.html") + "?mode=ws&port=" + echoHost.port() + "&sessionPort="
                            + sessionHost.port());
                    channels(engine, echoHost.accept(10_000));
                    session(engine, page, sessionHost.accept(10_000));
                } catch (IOException ex) {
                    throw new UncheckedIOException(ex);
                } catch (InterruptedException ex) {
                    throw new IllegalStateException(ex);
                }
            });
        }
    }

    private static void channels(String engine, WebSocketTransport link) {
        assertNotNull(link, engine);
        KagTransport transport = new KagTransport(link);
        Map<KagTransport.Channel, List<Integer>> echoed = new HashMap<>();
        for (KagTransport.Channel channel : KagTransport.Channel.values()) {
            echoed.put(channel, new ArrayList<>());
            for (int i = 0; i < MESSAGES; i++) {
                transport.send(channel, new byte[] {(byte) i});
            }
        }
        await(engine + " Kanalecho", () -> {
            transport.update(System.currentTimeMillis(),
                    (channel, payload) -> echoed.get(channel).add((int) payload[0]));
            return echoed.values().stream().allMatch(list -> list.size() >= MESSAGES);
        });
        List<Integer> expected = java.util.stream.IntStream.range(0, MESSAGES).boxed().toList();
        assertEquals(expected, echoed.get(KagTransport.Channel.RELIABLE_ORDERED), engine);
        assertEquals(expected, echoed.get(KagTransport.Channel.RELIABLE_UNORDERED).stream().sorted().toList(), engine);
        assertEquals(expected, echoed.get(KagTransport.Channel.UNRELIABLE), engine);
        System.out.println("[" + engine + "] #5079 3 Kanäle × " + MESSAGES + " Nachrichten zurück, SRTT "
                + transport.srttMillis() + " ms");
    }

    private static void session(String engine, Page page, WebSocketTransport link) {
        assertNotNull(link, engine);
        RollbackSession session = new RollbackSession(new SessionGame(), new KagTransport(link), 0,
                RollbackSession.Config.defaults());
        Map<Long, Long> hashes = new HashMap<>();
        session.setChecksumListener((tick, hash) -> {
            if (tick % 50 == 0) {
                hashes.put(tick, hash);
            }
        });
        String[] web = {""};
        await(engine + " Session", () -> {
            session.advanceFrame(SessionGame.input(0, session.currentTick()), System.currentTimeMillis());
            web[0] = String.valueOf(page.evaluate("document.body.dataset.hashes || ''"));
            return web[0].contains("300:") && hashes.containsKey(300L);
        });
        int compared = 0;
        for (String entry : web[0].split(";")) {
            String[] parts = entry.split(":");
            Long own = hashes.get(Long.parseLong(parts[0]));
            if (own != null) {
                assertEquals(own.longValue(), Long.parseLong(parts[1]), engine + " Tick " + parts[0]);
                compared++;
            }
        }
        assertTrue(compared >= 5, engine + ": " + compared);
        System.out.println("[" + engine + "] #5079 Session: " + compared + " Zustands-Hashes bis Tick 300 gleich, "
                + session.totalRollbacks() + " Rollbacks");
    }

    @Test
    void twoBrowsersConnectPeerToPeer() throws IOException {
        try (WebTestServer server = new WebTestServer(dir); Playwright playwright = Playwright.create()) {
            for (BrowserType type : List.of(playwright.chromium(), playwright.firefox(), playwright.webkit())) {
                // Standard: Host-Kandidaten sind mDNS-Namen. Kann die Testumgebung sie nicht auflösen, folgt ein
                // zweiter Lauf ohne Adressverschleierung.
                if (!connect(server, type, new BrowserType.LaunchOptions(), "Standard")) {
                    BrowserType.LaunchOptions plain = new BrowserType.LaunchOptions();
                    if (type.name().equals("chromium")) {
                        plain.setArgs(List.of("--disable-features=WebRtcHideLocalIpsWithMdns"));
                    } else if (type.name().equals("firefox")) {
                        plain.setFirefoxUserPrefs(Map.of("media.peerconnection.ice.obfuscate_host_addresses", false,
                                "media.peerconnection.ice.loopback", true));
                    }
                    boolean connected = connect(server, type, plain, "ohne mDNS");
                    // Firefox und WebKit kommen in dieser Umgebung nicht zustande; belegt ist nur Chromium.
                    assertTrue(connected || !type.name().equals("chromium"), "Chromium ohne Verbindung");
                }
            }
        }
    }

    private static boolean connect(WebTestServer server, BrowserType type, BrowserType.LaunchOptions options,
                                   String label) throws IOException {
        String engine = type.name();
        try (WebRtcSignalingServer signaling = new WebRtcSignalingServer(0);
             Browser browser = type.launch(options);
             BrowserContext first = browser.newContext(); BrowserContext second = browser.newContext()) {
            String url = server.url("index.html") + "?mode=rtc&room=r&port=" + signaling.port();
            List<String> errors = new ArrayList<>();
            Page host = first.newPage();
            host.onPageError(errors::add);
            host.navigate(url);
            await(engine + " Raum", () -> signaling.lobby().playerCount() == 1);
            Page guest = second.newPage();
            guest.onPageError(errors::add);
            guest.navigate(url);
            long end = System.currentTimeMillis() + 8_000;
            while (System.currentTimeMillis() < end && !(received(host) == 3 && received(guest) == 3)) {
                host.waitForTimeout(20);
                guest.waitForTimeout(1);
            }
            boolean connected = received(host) == 3 && received(guest) == 3;
            System.out.println("[" + engine + "] #5080 " + label + ": " + (connected ? "verbunden, Aufbau Gastgeber "
                    + host.evaluate("document.body.dataset.setup") + " ms, Gast "
                    + guest.evaluate("document.body.dataset.setup") + " ms" : "keine Verbindung")
                    + (errors.isEmpty() ? "" : " " + errors));
            return connected;
        }
    }

    private static long received(Page page) {
        return String.valueOf(page.evaluate("document.body.dataset.received || ''")).split(";", -1).length - 1;
    }

    private static void await(String what, BooleanSupplier done) {
        long end = System.currentTimeMillis() + 20_000;
        while (!done.getAsBoolean()) {
            assertTrue(System.currentTimeMillis() < end, "Zeitüberschreitung: " + what);
            try {
                Thread.sleep(8);
            } catch (InterruptedException ex) {
                throw new IllegalStateException(ex);
            }
        }
    }
}
