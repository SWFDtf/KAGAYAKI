package de.swfdtf.ai;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.http.HttpClient;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verifyNoInteractions;

/**
 * Akzeptanztests für die Einbindung von {@link CloudRequestGuard} in {@link AiProviderRegistry}
 * ({@code #6042}, {@code #6044}).
 */
class AiProviderGovernanceTest {

    private static final Instant NOW = Instant.parse("2026-11-01T12:00:00Z");
    private static final YearMonth MONTH = YearMonth.of(2026, 11);

    private HttpServer server;
    private final AtomicInteger serverRequests = new AtomicInteger();

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        server.createContext("/v1/generate", exchange -> {
            serverRequests.incrementAndGet();
            exchange.getRequestBody().readAllBytes();
            byte[] body = "ok-reply".getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/plain; charset=utf-8");
            exchange.getResponseHeaders().add(HttpAiProvider.MODEL_VERSION_HEADER, "1.0");
            exchange.sendResponseHeaders(200, body.length);
            try (OutputStream out = exchange.getResponseBody()) {
                out.write(body);
            }
        });
        server.start();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    private HttpAiProvider cloudProvider() {
        return new HttpAiProvider("cloud-a",
                URI.create("http://127.0.0.1:" + server.getAddress().getPort() + "/v1/generate"),
                "demo-llm", EnumSet.of(AiCapability.TEXT_GENERATION), HttpClient.newHttpClient());
    }

    @Test
    void budgetExhaustionBlocksFurtherCloudRequestsWithHintAndTracksByFunction() throws IOException {
        AiUsageLedger ledger = new AiUsageLedger();
        ledger.setBudget("projekt-1", new AiUsageLedger.Budget(10L, 1_000_000L, 100L));
        TransmissionLog log = new TransmissionLog(Clock.fixed(NOW, ZoneOffset.UTC));
        AiProviderRegistry registry = new AiProviderRegistry(
                AiProjectPolicy.allowCloud("cloud-a"), "projekt-1", ledger, log, () -> MONTH);
        registry.setCloudApproval(new CloudRequestGuard.Approval("cloud-a", true));
        registry.register(cloudProvider());
        registry.register(new LocalMockAiProvider("local-a"));

        // 16 Zeichen Eingabe -> 4 Tokens + 8 Bytes Antwort -> 2 Tokens = 6 Tokens gesamt.
        AiRequest first = new AiRequest(AiCapability.TEXT_GENERATION, "0123456789abcdef",
                Map.of("function", "dialog_draft"));
        registry.generate("cloud-a", first);
        assertEquals(1, serverRequests.get());
        assertEquals(6L, ledger.usage("projekt-1", MONTH).tokens());
        assertEquals(6L, ledger.usageByFunction("projekt-1", MONTH).get("dialog_draft").tokens());

        // Zweite Anfrage schätzt 5 Tokens (6 + 5 > 10) -> blockiert mit Hinweis.
        AiRequest second = new AiRequest(AiCapability.TEXT_GENERATION, "01234567890123456789",
                Map.of("function", "summary"));
        AiAccessDeniedException denied = assertThrows(
                AiAccessDeniedException.class, () -> registry.generate("cloud-a", second));
        assertTrue(denied.getMessage().contains("erschöpft"), denied.getMessage());
        assertTrue(denied.getMessage().contains("blockiert"), denied.getMessage());
        assertEquals(1, serverRequests.get(), "Blockierte Anfrage darf den Server nicht erreichen");

        // Auch der direkte Weg über providersFor() darf den Guard nicht umgehen.
        AiProvider directRemote = registry.providersFor(AiCapability.TEXT_GENERATION).stream()
                .filter(AiProvider::remote)
                .findFirst()
                .orElseThrow();
        assertThrows(AiAccessDeniedException.class, () -> directRemote.generate(second));
        assertEquals(1, serverRequests.get());

        // Lokale Anbieter bleiben weiter nutzbar.
        AiResponse localResponse = registry.generate(second);
        assertEquals("local-a", localResponse.providerId());

        List<TransmissionLog.Entry> entries = log.entries();
        assertEquals(3, entries.size());
        assertEquals(TransmissionLog.Outcome.SENT, entries.get(0).outcome());
        assertEquals(TransmissionLog.Outcome.BLOCKED_BUDGET, entries.get(1).outcome());
        assertEquals(TransmissionLog.Outcome.BLOCKED_BUDGET, entries.get(2).outcome());
    }

    @Test
    void cloudRequestsRequireTrainingOptOutAndLogEveryAttemptWithProviderAndScope() {
        HttpClient client = mock(HttpClient.class);
        HttpAiProvider cloud = new HttpAiProvider("cloud-x",
                URI.create("https://ai.example.invalid/v1/generate"),
                "llm-x", EnumSet.of(AiCapability.TEXT_GENERATION), client);

        AiUsageLedger ledger = new AiUsageLedger();
        ledger.setBudget("projekt-2", new AiUsageLedger.Budget(1000L, 1_000_000L, 10L));
        TransmissionLog log = new TransmissionLog(Clock.fixed(NOW, ZoneOffset.UTC));
        AiProviderRegistry registry = new AiProviderRegistry(
                AiProjectPolicy.allowCloud("cloud-x"), "projekt-2", ledger, log, () -> MONTH);
        registry.register(cloud);

        AiRequest request = new AiRequest(AiCapability.TEXT_GENERATION, "Geheimer Dialogtext",
                Map.of("function", "proofread", "locale", "de"));

        // Ohne hinterlegte Trainingsnutzungs-Freigabe wird blockiert und protokolliert.
        assertThrows(AiAccessDeniedException.class, () -> registry.generate(request));
        // Mit trainingOptOut = false wird ebenfalls blockiert und protokolliert.
        registry.setCloudApproval(new CloudRequestGuard.Approval("cloud-x", false));
        assertThrows(AiAccessDeniedException.class, () -> registry.generate("cloud-x", request));
        // Auch ohne Projektfreigabe wird jeder Versuch im Protokoll erfasst.
        registry.setPolicy(AiProjectPolicy.LOCAL_ONLY);
        assertThrows(AiAccessDeniedException.class, () -> registry.generate("cloud-x", request));
        assertThrows(AiAccessDeniedException.class, () -> registry.generate(request));

        verifyNoInteractions(client);

        List<TransmissionLog.Entry> entries = log.entries();
        assertEquals(4, entries.size());
        for (TransmissionLog.Entry entry : entries) {
            assertEquals("projekt-2", entry.projectId());
            assertEquals("cloud-x", entry.providerId());
            assertEquals(AiCapability.TEXT_GENERATION.name(), entry.capability());
            assertEquals(TransmissionLog.Outcome.BLOCKED_NOT_APPROVED, entry.outcome());
            assertTrue(entry.dataScope().contains("19 Zeichen"), entry.dataScope());
            assertTrue(entry.dataScope().contains("function"), entry.dataScope());
            assertTrue(entry.dataScope().contains("locale"), entry.dataScope());
        }
    }

    @Test
    void registeredCloudGuardIsNotDoubleWrappedOrDoubleCounted() throws IOException {
        AiUsageLedger ledger = new AiUsageLedger();
        ledger.setBudget("projekt-3", new AiUsageLedger.Budget(100L, 1_000_000L, 10L));
        TransmissionLog log = new TransmissionLog(Clock.fixed(NOW, ZoneOffset.UTC));
        CloudRequestGuard preWrapped = new CloudRequestGuard(
                cloudProvider(),
                new CloudRequestGuard.Approval("cloud-a", true),
                "projekt-3",
                ledger,
                log,
                () -> MONTH);

        AiProviderRegistry registry = new AiProviderRegistry(
                AiProjectPolicy.allowCloud("cloud-a"), "projekt-3", ledger, log, () -> MONTH);
        registry.register(preWrapped);

        registry.generate("cloud-a", AiRequest.of(AiCapability.TEXT_GENERATION, "abcd"));
        assertEquals(1, serverRequests.get());
        assertEquals(1, log.entries().size());
        assertEquals(3L, ledger.usage("projekt-3", MONTH).tokens());
    }
}
