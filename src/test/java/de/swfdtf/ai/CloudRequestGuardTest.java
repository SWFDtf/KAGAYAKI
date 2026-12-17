package de.swfdtf.ai;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.time.Clock;
import java.time.Instant;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt die Akzeptanzkriterien von {@code #6042} (Budget blockiert Cloud-Anfragen mit Hinweis, Verbrauch je
 * Funktion) und {@code #6044} (nur freigegebene Anbieter ohne Trainingsnutzung, Protokoll je Anfrage).
 */
class CloudRequestGuardTest {

    private static final YearMonth DEZEMBER = YearMonth.of(2026, 12);
    private static final Clock CLOCK = Clock.fixed(Instant.parse("2026-12-17T09:00:00Z"), ZoneOffset.UTC);
    private static final String PROJECT = "schneewittchen";
    private static final String INPUT_200 = "x".repeat(200);

    /** Cloud-Anbieter-Attrappe: zählt Aufrufe und liefert 40 Byte Antwort. */
    private static final class CountingCloud implements AiProvider {
        final AtomicInteger calls = new AtomicInteger();
        private final boolean fail;

        CountingCloud(boolean fail) {
            this.fail = fail;
        }

        @Override
        public String id() {
            return "cloud-a";
        }

        @Override
        public boolean remote() {
            return true;
        }

        @Override
        public Set<AiCapability> capabilities() {
            return Set.of(AiCapability.TEXT_GENERATION);
        }

        @Override
        public AiResponse generate(AiRequest request) throws IOException {
            calls.incrementAndGet();
            if (fail) {
                throw new IOException("Netzwerk nicht erreichbar");
            }
            return new AiResponse("cloud-a", "modell-x", "2.0", request.capability(), "text/plain",
                    "a".repeat(40).getBytes());
        }
    }

    private static CloudRequestGuard.Approval approved() {
        return new CloudRequestGuard.Approval("cloud-a", true);
    }

    private static AiUsageLedger ledgerWith(long maxTokens) {
        AiUsageLedger ledger = new AiUsageLedger();
        ledger.setBudget(PROJECT, new AiUsageLedger.Budget(maxTokens, 1_000_000L, 1_000L));
        return ledger;
    }

    private static CloudRequestGuard guard(AiProvider provider, CloudRequestGuard.Approval approval,
                                           AiUsageLedger ledger, TransmissionLog log) {
        return new CloudRequestGuard(provider, approval, PROJECT, ledger, log, () -> DEZEMBER);
    }

    @Test
    void providerNotApprovedOrWithoutTrainingOptOutNeverReceivesProjectData() throws IOException {
        CountingCloud cloud = new CountingCloud(false);
        TransmissionLog log = new TransmissionLog(CLOCK);
        AiUsageLedger ledger = ledgerWith(10_000);
        AiRequest request = AiRequest.of(AiCapability.TEXT_GENERATION, INPUT_200);

        CloudRequestGuard notListed = guard(cloud, new CloudRequestGuard.Approval("anderer", true), ledger, log);
        assertThrows(AiAccessDeniedException.class, () -> notListed.generate(request));
        CloudRequestGuard trains = guard(cloud, new CloudRequestGuard.Approval("cloud-a", false), ledger, log);
        assertThrows(AiAccessDeniedException.class, () -> trains.generate(request));

        assertEquals(0, cloud.calls.get());
        TransmissionLog.Outcome blocked = TransmissionLog.Outcome.BLOCKED_NOT_APPROVED;
        assertEquals(List.of(blocked, blocked), log.entries().stream().map(TransmissionLog.Entry::outcome).toList());
    }

    @Test
    void transmissionLogListsEveryRequestWithProviderAndDataScope() throws IOException {
        CountingCloud cloud = new CountingCloud(false);
        TransmissionLog log = new TransmissionLog(CLOCK);
        CloudRequestGuard guard = guard(cloud, approved(), ledgerWith(10_000), log);

        guard.generate(new AiRequest(AiCapability.TEXT_GENERATION, INPUT_200, Map.of("szene", "12")));

        List<TransmissionLog.Entry> entries = log.entries();
        assertEquals(1, entries.size());
        TransmissionLog.Entry entry = entries.get(0);
        assertEquals(1L, entry.sequence());
        assertEquals(Instant.parse("2026-12-17T09:00:00Z"), entry.at());
        assertEquals(PROJECT, entry.projectId());
        assertEquals("cloud-a", entry.providerId());
        assertEquals("TEXT_GENERATION", entry.capability());
        assertEquals("Eingabe 200 Zeichen, Parameter: szene", entry.dataScope());
        assertEquals(TransmissionLog.Outcome.SENT, entry.outcome());
    }

    @Test
    void exceededMonthlyBudgetBlocksCloudRequestsWithHintAndLocalProviderStillWorks() throws IOException {
        CountingCloud cloud = new CountingCloud(false);
        TransmissionLog log = new TransmissionLog(CLOCK);
        AiUsageLedger ledger = ledgerWith(100);
        CloudRequestGuard guard = guard(cloud, approved(), ledger, log);
        AiRequest request = new AiRequest(AiCapability.TEXT_GENERATION, INPUT_200, Map.of("function", "dialog"));

        guard.generate(request);
        AiUsageLedger.Usage afterFirst = ledger.usage(PROJECT, DEZEMBER);
        assertEquals(60L, afterFirst.tokens());
        assertEquals(1, cloud.calls.get());

        AiAccessDeniedException blocked = assertThrows(AiAccessDeniedException.class, () -> guard.generate(request));
        assertTrue(blocked.getMessage().contains("Monatsbudget"), blocked.getMessage());
        assertTrue(blocked.getMessage().contains("Lokale Anbieter"), blocked.getMessage());
        assertEquals(1, cloud.calls.get());
        assertEquals(TransmissionLog.Outcome.BLOCKED_BUDGET, log.entries().get(1).outcome());

        LocalMockAiProvider local = new LocalMockAiProvider("local-mock");
        CloudRequestGuard localGuard = guard(local, approved(), ledger, log);
        AiResponse localResponse = localGuard.generate(AiRequest.of(AiCapability.TEXT_GENERATION, INPUT_200));
        assertEquals("local-mock", localResponse.providerId());
        assertEquals(2, log.entries().size());
        assertEquals(afterFirst, ledger.usage(PROJECT, DEZEMBER));
    }

    @Test
    void usageIsShownPerFunctionAndMonth() throws IOException {
        AiUsageLedger ledger = ledgerWith(10_000);
        CloudRequestGuard guard = guard(new CountingCloud(false), approved(), ledger, new TransmissionLog(CLOCK));

        guard.generate(new AiRequest(AiCapability.TEXT_GENERATION, INPUT_200, Map.of("function", "dialog")));
        guard.generate(new AiRequest(AiCapability.TEXT_GENERATION, INPUT_200, Map.of("function", "uebersetzung")));

        Map<String, AiUsageLedger.Usage> byFunction = ledger.usageByFunction(PROJECT, DEZEMBER);
        assertEquals(new AiUsageLedger.Usage(60, 60), byFunction.get("dialog"));
        assertEquals(new AiUsageLedger.Usage(60, 60), byFunction.get("uebersetzung"));
        assertEquals(new AiUsageLedger.Usage(120, 120), ledger.usage(PROJECT, DEZEMBER));
        assertEquals(AiUsageLedger.Usage.ZERO, ledger.usage(PROJECT, YearMonth.of(2027, 1)));
    }

    @Test
    void projectWithoutBudgetSendsNoCloudRequest() {
        CountingCloud cloud = new CountingCloud(false);
        CloudRequestGuard guard = guard(cloud, approved(), new AiUsageLedger(), new TransmissionLog(CLOCK));

        assertThrows(AiAccessDeniedException.class,
                () -> guard.generate(AiRequest.of(AiCapability.TEXT_GENERATION, "hallo")));
        assertEquals(0, cloud.calls.get());
    }

    @Test
    void failedTransmissionIsLoggedWithFailedOutcome() {
        TransmissionLog log = new TransmissionLog(CLOCK);
        CloudRequestGuard guard = guard(new CountingCloud(true), approved(), ledgerWith(10_000), log);

        assertThrows(IOException.class, () -> guard.generate(AiRequest.of(AiCapability.TEXT_GENERATION, "hallo")));

        assertEquals(1, log.entries().size());
        assertEquals(TransmissionLog.Outcome.FAILED, log.entries().get(0).outcome());
    }
}
