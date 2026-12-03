package de.swfdtf.net;

import org.junit.jupiter.api.Test;

import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.util.concurrent.atomic.AtomicLong;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5842}: Das Vorstellen der Systemuhr schaltet zukünftige Ereignisse nicht frei.
 */
class ServerTimeSyncTest {

    private static final long DAY = 86_400_000L;
    private static final long SERVER_NOW = 1_800_000_000_000L;

    private final AtomicLong nanos = new AtomicLong(5_000_000_000L);
    private final AtomicLong wall = new AtomicLong(SERVER_NOW);

    private static KeyPair keys() throws Exception {
        return KeyPairGenerator.getInstance("Ed25519").generateKeyPair();
    }

    private ServerTimeSync client(KeyPair pair) {
        return new ServerTimeSync(pair.getPublic(), 5_000, nanos::get, wall::get);
    }

    private static boolean handshake(ServerTimeSync client, KeyPair pair, long serverMillis) throws Exception {
        long nonce = client.newChallenge();
        return client.accept(ServerTimeSync.sign(pair.getPrivate(), nonce, serverMillis));
    }

    private void advanceBoth(long millis) {
        nanos.addAndGet(millis * 1_000_000L);
        wall.addAndGet(millis);
    }

    @Test
    void settingSystemClockForwardDoesNotUnlockFutureEvents() throws Exception {
        KeyPair pair = keys();
        ServerTimeSync client = client(pair);
        assertTrue(handshake(client, pair, SERVER_NOW));
        long unlockAt = SERVER_NOW + 7 * DAY;
        assertFalse(client.isUnlocked(unlockAt));
        assertFalse(client.isSystemClockTampered());

        wall.addAndGet(30 * DAY); // Nutzer stellt die Systemuhr einen Monat vor
        assertFalse(client.isUnlocked(unlockAt), "Event bleibt trotz vorgestellter Systemuhr gesperrt");
        assertTrue(client.isSystemClockTampered());

        nanos.addAndGet(7 * DAY * 1_000_000L); // tatsächlich vergangene Zeit
        assertTrue(client.isUnlocked(unlockAt), "nach echtem Zeitablauf wird freigeschaltet");
    }

    @Test
    void settingSystemClockBackIsDetected() throws Exception {
        KeyPair pair = keys();
        ServerTimeSync client = client(pair);
        assertTrue(handshake(client, pair, SERVER_NOW));
        wall.addAndGet(-2 * DAY);
        assertTrue(client.isSystemClockTampered());
    }

    @Test
    void everythingIsLockedBeforeFirstSync() throws Exception {
        ServerTimeSync client = client(keys());
        assertFalse(client.isUnlocked(0));
        assertFalse(client.isSynced());
        assertThrows(IllegalStateException.class, client::trustedNowMillis);
    }

    @Test
    void forgedOrForeignSignaturesAreRejected() throws Exception {
        KeyPair pair = keys();
        ServerTimeSync client = client(pair);
        assertFalse(handshake(client, keys(), SERVER_NOW + 100 * DAY), "fremder Schlüssel");
        long nonce = client.newChallenge();
        byte[] response = ServerTimeSync.sign(pair.getPrivate(), nonce, SERVER_NOW);
        response[15] ^= 0x40; // Zeitstempel manipuliert
        assertFalse(client.accept(response));
        assertFalse(client.isSynced());
    }

    @Test
    void replayedAndStaleResponsesAreRejected() throws Exception {
        KeyPair pair = keys();
        ServerTimeSync client = client(pair);
        long nonce = client.newChallenge();
        byte[] first = ServerTimeSync.sign(pair.getPrivate(), nonce, SERVER_NOW);
        assertTrue(client.accept(first));
        assertFalse(client.accept(first), "dieselbe Antwort nicht zweimal");
        advanceBoth(10_000);
        client.newChallenge();
        assertFalse(client.accept(first), "alte Nonce");
        assertFalse(handshake(client, pair, SERVER_NOW - 60_000), "rückwärts laufende Serverzeit");
    }
}
