package de.swfdtf.liveops;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

/**
 * Akzeptanz {@code #5822}: vor Zustimmung erfolgen null Requests, ein Widerruf wirkt sofort.
 */
class ConsentGateTest {

    private HttpServer server;
    private final AtomicInteger requests = new AtomicInteger();
    private final CopyOnWriteArrayList<String> categories = new CopyOnWriteArrayList<>();

    @BeforeEach
    void startServer() throws Exception {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/", exchange -> {
            requests.incrementAndGet();
            categories.add(exchange.getRequestHeaders().getFirst("X-Kagayaki-Category"));
            exchange.getRequestBody().readAllBytes();
            byte[] ok = "ok".getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, ok.length);
            exchange.getResponseBody().write(ok);
            exchange.close();
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private HttpLiveOpsTransport http() {
        return new HttpLiveOpsTransport(URI.create("http://" + server.getAddress().getHostString() + ":"
                + server.getAddress().getPort() + "/"), Duration.ofSeconds(5));
    }

    private static LiveOpsRequest req(ConsentCategory c) {
        return new LiveOpsRequest(c, c.name().toLowerCase(java.util.Locale.ROOT), new byte[] {1, 2, 3});
    }

    @Test
    void zeroRequestsBeforeConsentAgainstRealLoopbackServer() throws Exception {
        ConsentManager consent = new ConsentManager(1);
        ConsentGatedTransport gate = new ConsentGatedTransport(consent, http());
        for (int i = 0; i < 50; i++) {
            for (ConsentCategory c : ConsentCategory.values()) {
                assertTrue(gate.exchange(req(c)).isEmpty());
            }
        }
        assertEquals(0, requests.get(), "vor Zustimmung darf kein Request den Prozess verlassen");
        assertEquals(150, gate.blockedRequests());

        consent.grant(ConsentCategory.TELEMETRY, 1000L);
        assertEquals("ok", new String(gate.exchange(req(ConsentCategory.TELEMETRY)).orElseThrow(),
                StandardCharsets.UTF_8));
        assertTrue(gate.exchange(req(ConsentCategory.CRASH_REPORTS)).isEmpty(), "Kategorien sind getrennt");
        assertTrue(gate.exchange(req(ConsentCategory.ANNOUNCEMENTS)).isEmpty());
        assertEquals(1, requests.get());
        assertEquals("TELEMETRY", categories.get(0));

        consent.revoke(ConsentCategory.TELEMETRY);
        assertTrue(gate.exchange(req(ConsentCategory.TELEMETRY)).isEmpty(), "Widerruf wirkt sofort");
        assertEquals(1, requests.get());
    }

    @Test
    void networkMockSeesNoInteractionBeforeConsentAndNoneAfterRevocation() throws Exception {
        LiveOpsTransport network = mock(LiveOpsTransport.class);
        when(network.exchange(any())).thenReturn(new byte[0]);
        ConsentManager consent = new ConsentManager(3);
        ConsentGatedTransport gate = new ConsentGatedTransport(consent, network);
        gate.exchange(req(ConsentCategory.TELEMETRY));
        gate.exchange(req(ConsentCategory.CRASH_REPORTS));
        gate.exchange(req(ConsentCategory.ANNOUNCEMENTS));
        verifyNoInteractions(network);

        consent.grant(ConsentCategory.CRASH_REPORTS, 5L);
        gate.exchange(req(ConsentCategory.CRASH_REPORTS));
        verify(network, times(1)).exchange(any());
        consent.revokeAll();
        gate.exchange(req(ConsentCategory.CRASH_REPORTS));
        verify(network, times(1)).exchange(any());
    }

    @Test
    void revocationTakesEffectImmediatelyForConcurrentSender() throws Exception {
        ConsentManager consent = new ConsentManager(1);
        consent.grant(ConsentCategory.TELEMETRY, 1L);
        AtomicBoolean revoked = new AtomicBoolean();
        AtomicInteger afterRevoke = new AtomicInteger();
        CountDownLatch firstSent = new CountDownLatch(1);
        CountDownLatch stop = new CountDownLatch(1);
        ConsentGatedTransport gate = new ConsentGatedTransport(consent, r -> {
            if (revoked.get()) {
                afterRevoke.incrementAndGet();
            }
            firstSent.countDown();
            return new byte[0];
        });
        Thread sender = new Thread(() -> {
            try {
                while (stop.getCount() > 0) {
                    gate.exchange(req(ConsentCategory.TELEMETRY));
                }
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        });
        sender.start();
        assertTrue(firstSent.await(10, TimeUnit.SECONDS));
        consent.revoke(ConsentCategory.TELEMETRY);
        long forwardedAtRevoke = gate.forwardedRequests();
        revoked.set(true);
        Thread.sleep(50);
        stop.countDown();
        sender.join(10_000);
        // Höchstens die eine Anfrage, die die Prüfung bereits vor dem Widerruf passiert hatte, darf noch durchlaufen.
        assertTrue(afterRevoke.get() <= 1, "nach Widerruf weitergeleitet: " + afterRevoke.get());
        assertTrue(gate.forwardedRequests() - forwardedAtRevoke <= 1);
        assertTrue(gate.blockedRequests() > 0);
    }

    @Test
    void consentPersistsAndResetsOnPolicyChange(@TempDir Path tmp) throws Exception {
        Path file = tmp.resolve("consent.properties");
        ConsentManager consent = new ConsentManager(2);
        AtomicInteger events = new AtomicInteger();
        consent.addListener((c, granted) -> events.incrementAndGet());
        consent.grant(ConsentCategory.ANNOUNCEMENTS, 77L);
        consent.save(file);
        assertEquals(1, events.get());

        ConsentManager same = ConsentManager.load(file, 2);
        assertTrue(same.isGranted(ConsentCategory.ANNOUNCEMENTS));
        assertEquals(77L, same.grantedAtMillis(ConsentCategory.ANNOUNCEMENTS));
        assertFalse(same.isGranted(ConsentCategory.TELEMETRY));

        ConsentManager newPolicy = ConsentManager.load(file, 3);
        for (ConsentCategory c : ConsentCategory.values()) {
            assertFalse(newPolicy.isGranted(c), "neue Richtlinie erfordert neue Zustimmung");
        }
        assertFalse(ConsentManager.load(tmp.resolve("missing"), 2).isGranted(ConsentCategory.TELEMETRY));
    }
}
