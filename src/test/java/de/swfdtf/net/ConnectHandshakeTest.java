package de.swfdtf.net;

import org.junit.jupiter.api.Test;

import java.security.SecureRandom;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link ConnectHandshake} ({@code #5028}).
 */
class ConnectHandshakeTest {

    private static final int V = ConnectHandshake.PROTOCOL_VERSION;
    private static final long WINDOW = 10_000L;

    private static ConnectHandshake.Server server(int max) {
        return new ConnectHandshake.Server(V, max, WINDOW, new SecureRandom());
    }

    /** Führt den vollständigen Handshake aus und liefert die letzte Serverantwort (ACCEPT). */
    private static boolean connect(ConnectHandshake.Client c, ConnectHandshake.Server s, String addr, long now) {
        byte[] req = c.connectRequest();
        byte[] challenge = s.onDatagram(addr, req, req.length, now);
        assertNotNull(challenge);
        byte[] resp = c.onDatagram(challenge, challenge.length);
        assertNotNull(resp);
        byte[] accept = s.onDatagram(addr, resp, resp.length, now + 5);
        assertNotNull(accept);
        c.onDatagram(accept, accept.length);
        return c.isConnected();
    }

    @Test
    void threeWayHandshakeEstablishesMatchingEncryptedChannel() {
        ConnectHandshake.Server s = server(8);
        ConnectHandshake.Client c = new ConnectHandshake.Client(V, new SecureRandom());
        assertTrue(connect(c, s, "10.0.0.5:4000", 1_000));
        ConnectHandshake.Session session = s.session("10.0.0.5:4000");
        assertNotNull(session);
        byte[] msg = {1, 2, 3, 4};
        byte[] wire = c.crypto().seal(msg, 4);
        assertArrayEquals(msg, session.crypto().open(wire, wire.length));
        byte[] back = session.crypto().seal(msg, 4);
        assertArrayEquals(msg, c.crypto().open(back, back.length));
    }

    @Test
    void spoofedSourceAddressNeverReceivesAnythingLargerThanTheRequest() {
        ConnectHandshake.Server s = server(8);
        ConnectHandshake.Client attacker = new ConnectHandshake.Client(V, new SecureRandom());
        byte[] req = attacker.connectRequest();
        byte[] reply = s.onDatagram("victim:9", req, req.length, 1_000);
        assertNotNull(reply);
        assertTrue(reply.length < req.length, "Antwort " + reply.length + " >= Anfrage " + req.length);

        // Gefälschtes RESPONSE ohne gültiges Token (Angreifer kennt die Challenge des Opfers nicht).
        byte[] forged = req.clone();
        forged[0] = 3;
        assertNull(s.onDatagram("victim:9", forged, forged.length, 1_000));

        // Ein für Adresse A ausgestelltes Token ist von Adresse B aus wertlos.
        ConnectHandshake.Client c = new ConnectHandshake.Client(V, new SecureRandom());
        byte[] r = c.connectRequest();
        byte[] ch = s.onDatagram("A:1", r, r.length, 1_000);
        byte[] resp = c.onDatagram(ch, ch.length);
        assertNull(s.onDatagram("B:2", resp, resp.length, 1_001));
        assertNotNull(s.onDatagram("A:1", resp, resp.length, 1_001));

        // Zu kurze Anfragen (Amplification-Sonden) bleiben unbeantwortet.
        assertNull(s.onDatagram("victim:9", req, 100, 1_000));
        assertNull(s.onDatagram("victim:9", req, 1199, 1_000));
    }

    @Test
    void fuzzedDatagramsNeverProduceAReplyLargerThanTheTriggeringPacket() {
        ConnectHandshake.Server s = server(8);
        Random rnd = new Random(11);
        ConnectHandshake.Client c = new ConnectHandshake.Client(V, new SecureRandom());
        byte[] valid = c.connectRequest();
        for (int i = 0; i < 20_000; i++) {
            int len = rnd.nextInt(1_600);
            byte[] data = new byte[Math.max(len, 1)];
            if (i % 3 == 0) {
                System.arraycopy(valid, 0, data, 0, Math.min(valid.length, data.length));
            } else {
                rnd.nextBytes(data);
                data[0] = (byte) (1 + rnd.nextInt(5));
            }
            byte[] reply = s.onDatagram("spoof" + (i % 7), data, len, 1_000 + i);
            if (reply != null) {
                assertTrue(reply.length <= len, "Antwort " + reply.length + " > Anfrage " + len);
            }
        }
        assertTrue(s.bytesSent() < s.bytesReceived());
        assertEquals(0, s.acceptedConnections());
    }

    @Test
    void tokenExpiresAfterTheValidityWindow() {
        ConnectHandshake.Server s = server(8);
        ConnectHandshake.Client c = new ConnectHandshake.Client(V, new SecureRandom());
        byte[] req = c.connectRequest();
        byte[] ch = s.onDatagram("A:1", req, req.length, 5_000);
        byte[] resp = c.onDatagram(ch, ch.length);
        assertNull(s.onDatagram("A:1", resp, resp.length, 5_000 + 3 * WINDOW));
        assertNotNull(s.onDatagram("A:1", resp, resp.length, 5_000 + WINDOW));
    }

    @Test
    void protocolVersionMismatchIsDeniedWithSmallReply() {
        ConnectHandshake.Server s = server(8);
        ConnectHandshake.Client c = new ConnectHandshake.Client(V + 1, new SecureRandom());
        byte[] req = c.connectRequest();
        byte[] reply = s.onDatagram("A:1", req, req.length, 1_000);
        assertNotNull(reply);
        assertTrue(reply.length <= 3);
        c.onDatagram(reply, reply.length);
        assertTrue(c.isDenied());
        assertEquals(V, c.serverVersion());
        assertEquals(1, s.deniedVersion());
        assertEquals(0, s.acceptedConnections());
    }

    @Test
    void repeatedResponseIsIdempotentAndConnectionLimitIsEnforced() {
        ConnectHandshake.Server s = server(1);
        ConnectHandshake.Client c = new ConnectHandshake.Client(V, new SecureRandom());
        byte[] req = c.connectRequest();
        byte[] ch = s.onDatagram("A:1", req, req.length, 1_000);
        byte[] resp = c.onDatagram(ch, ch.length);
        byte[] a1 = s.onDatagram("A:1", resp, resp.length, 1_001);
        byte[] a2 = s.onDatagram("A:1", resp, resp.length, 1_002);
        assertArrayEquals(a1, a2);
        assertEquals(1, s.acceptedConnections());

        ConnectHandshake.Client other = new ConnectHandshake.Client(V, new SecureRandom());
        byte[] r2 = other.connectRequest();
        byte[] c2 = s.onDatagram("B:2", r2, r2.length, 1_000);
        byte[] resp2 = other.onDatagram(c2, c2.length);
        assertNull(s.onDatagram("B:2", resp2, resp2.length, 1_001));
        s.remove("A:1");
        assertNotNull(s.onDatagram("B:2", resp2, resp2.length, 1_002));
    }
}
