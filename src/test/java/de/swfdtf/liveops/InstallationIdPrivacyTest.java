package de.swfdtf.liveops;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die rotierbare Installations-ID ({@code #5828}) und die Datenschutzanfragen ({@code #5829}) gegen einen lokalen
 * Loopback-Ingest-Server.
 */
class InstallationIdPrivacyTest {

    @TempDir
    Path tmp;

    private LocalIngestServer server;
    private ConsentManager consent;
    private ConsentGatedTransport gated;
    private LiveOpsTransport direct;

    @BeforeEach
    void setUp() throws IOException {
        server = new LocalIngestServer();
        consent = new ConsentManager(1);
        consent.grant(ConsentCategory.TELEMETRY, 0L);
        direct = new HttpLiveOpsTransport(server.baseUri(), Duration.ofSeconds(5));
        gated = new ConsentGatedTransport(consent, direct);
    }

    @AfterEach
    void tearDown() {
        server.close();
    }

    @Test
    void resetCreatesNewIdAndOldIdAppearsInNoLaterEvent() throws IOException {
        Path file = tmp.resolve("installation.id");
        InstallationId id = InstallationId.loadOrCreate(file);
        String old = id.value();
        assertEquals(4, UUID.fromString(old).version(), "ID muss eine zufällige UUID v4 sein");
        send(old, "session_start");
        send(old, "level_done");

        int mark = server.receivedCount();
        String fresh = id.reset();

        assertNotEquals(old, fresh, "Zurücksetzen muss eine neue ID erzeugen");
        assertEquals(fresh, InstallationId.loadOrCreate(file).value(), "neue ID muss dauerhaft gespeichert sein");
        assertFalse(Files.readString(file).contains(old),
                "alte ID darf nach dem Zurücksetzen nicht gespeichert bleiben");
        send(fresh, "session_start");
        send(fresh, "level_done");

        List<String> later = server.receivedSince(mark);
        assertEquals(2, later.size());
        for (String body : later) {
            assertFalse(body.contains(old), "alte ID taucht in einem späteren Ereignis auf: " + body);
            assertTrue(body.contains(fresh));
        }
        assertEquals(2, server.eventsFor(fresh));
    }

    @Test
    void exportReturnsOnlyEventsOfThisInstallation() throws IOException {
        InstallationId id = InstallationId.loadOrCreate(tmp.resolve("installation.id"));
        String other = UUID.randomUUID().toString();
        send(id.value(), "mine_a");
        send(other, "theirs");
        send(id.value(), "mine_b");

        byte[] reply = new PrivacyRequests(direct, id).requestExport();

        String json = new String(reply, StandardCharsets.UTF_8);
        assertTrue(json.contains("mine_a") && json.contains("mine_b"), "Export muss alle Ereignisse der ID enthalten");
        assertFalse(json.contains("theirs"), "Export darf keine Ereignisse anderer Installationen enthalten");
    }

    @Test
    void deletionRemovesAllEventsOfIdServerSide() throws IOException {
        InstallationId id = InstallationId.loadOrCreate(tmp.resolve("installation.id"));
        String keep = UUID.randomUUID().toString();
        send(id.value(), "e1");
        send(id.value(), "e2");
        send(id.value(), "e3");
        send(keep, "k1");
        assertEquals(3, server.eventsFor(id.value()));

        byte[] reply = new PrivacyRequests(direct, id).requestDeletion();

        String json = new String(reply, StandardCharsets.UTF_8);
        assertTrue(json.contains("\"deleted\":3"), "Antwort muss die Anzahl entfernter Ereignisse melden: " + json);
        assertEquals(0, server.eventsFor(id.value()), "alle Ereignisse der ID müssen serverseitig entfernt sein");
        assertEquals(1, server.eventsFor(keep), "andere Installationen bleiben unberührt");
    }

    @Test
    void exportAndDeletionWorkAfterConsentWasRevokedAndTouchOnlyTheOwnId() throws IOException {
        InstallationId id = InstallationId.loadOrCreate(tmp.resolve("installation.id"));
        String keep = UUID.randomUUID().toString();
        send(id.value(), "e1");
        send(keep, "k1");
        consent.revoke(ConsentCategory.TELEMETRY);
        PrivacyRequests requests = new PrivacyRequests(direct, id);

        assertTrue(new String(requests.requestExport(), StandardCharsets.UTF_8).contains("e1"));
        requests.requestDeletion();

        assertEquals(0, server.eventsFor(id.value()), "Löschung muss auch ohne Zustimmung ankommen");
        assertEquals(1, server.eventsFor(keep), "andere Installationen bleiben unberührt");
        assertTrue(gated.exchange(new LiveOpsRequest(ConsentCategory.TELEMETRY, "telemetry", new byte[0])).isEmpty(),
                "normale Telemetrie bleibt ohne Zustimmung gesperrt");
    }

    private void send(String id, String name) throws IOException {
        String body = "{\"installationId\":\"" + id + "\",\"event\":\"" + name + "\"}";
        Optional<byte[]> reply = gated.exchange(
                new LiveOpsRequest(ConsentCategory.TELEMETRY, "telemetry", body.getBytes(StandardCharsets.UTF_8)));
        assertTrue(reply.isPresent(), "Ereignis mit erteilter Zustimmung muss gesendet werden");
    }
}
