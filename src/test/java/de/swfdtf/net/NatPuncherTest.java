package de.swfdtf.net;

import de.swfdtf.net.NatPuncher.State;
import de.swfdtf.net.NatTestbed.Nat;
import de.swfdtf.net.NatTestbed.NatType;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5041}: Die Verbindung zwischen zwei Clients hinter Full-Cone- und Restricted-NAT gelingt
 * in der Testumgebung ({@link NatTestbed}) per STUN und koordiniertem Hole-Punching; bei symmetrischem NAT scheitert
 * das Punching erwartungsgemäß (Fallback {@link RelayTransport}, siehe {@code RelayTransportTest}).
 */
class NatPuncherTest {

    private static final InetSocketAddress STUN = NatTestbed.address("198.51.100.1", 3478);
    private static final InetSocketAddress LOBBY = NatTestbed.address("198.51.100.2", 9000);

    /** Testwelt: STUN-Server, Koordinator und zwei Clients hinter je einem NAT. */
    private static final class World {
        final NatTestbed net = new NatTestbed();
        final NatPuncher.StunServer stun = new NatPuncher.StunServer(net.publicSocket("198.51.100.1", 3478));
        final NatPuncher.Coordinator lobby = new NatPuncher.Coordinator(net.publicSocket("198.51.100.2", 9000));
        final Nat natA;
        final Nat natB;
        final PacketSocket sockA;
        final PacketSocket sockB;
        final NatPuncher a;
        final NatPuncher b;
        long now;

        World(NatType typeA, NatType typeB) {
            natA = net.addNat("203.0.113.1", typeA);
            natB = net.addNat("203.0.113.2", typeB);
            sockA = natA.socket("192.168.1.10", 5000);
            sockB = natB.socket("192.168.2.10", 5000);
            a = new NatPuncher(sockA, 1, STUN, LOBBY, NatPuncher.Config.defaults());
            b = new NatPuncher(sockB, 2, STUN, LOBBY, NatPuncher.Config.defaults());
        }

        void run(long untilMillis) {
            for (; now <= untilMillis; now += 10) {
                stun.pump();
                lobby.pump();
                a.update(now);
                b.update(now);
            }
        }

        /** Beide registrieren sich, A fordert die Verbindung zu B an. */
        void connectAToB(long durationMillis) {
            a.start(now);
            b.start(now);
            run(now + 1_000);
            assertEquals(State.READY, a.state());
            assertEquals(State.READY, b.state());
            a.connectTo(2, now);
            run(now + durationMillis);
        }
    }

    private static void assertDirectBothWays(World w) {
        byte[] hello = "hallo".getBytes(StandardCharsets.UTF_8);
        w.sockA.sendTo(w.b.publicEndpoint(), hello, hello.length);
        PacketSocket.Datagram atB = drainLast(w.sockB);
        assertNotNull(atB, "B empfängt von A");
        assertEquals("hallo", new String(atB.data(), StandardCharsets.UTF_8));
        assertEquals(w.a.publicEndpoint(), atB.source());
        w.sockB.sendTo(w.a.publicEndpoint(), hello, hello.length);
        PacketSocket.Datagram atA = drainLast(w.sockA);
        assertNotNull(atA, "A empfängt von B");
        assertEquals(w.b.publicEndpoint(), atA.source());
    }

    private static PacketSocket.Datagram drainLast(PacketSocket s) {
        PacketSocket.Datagram last = null;
        PacketSocket.Datagram d;
        while ((d = s.receive()) != null) {
            last = d;
        }
        return last;
    }

    @Test
    void stunDiscoversPublicEndpointAndRegistrationReachesReady() {
        World w = new World(NatType.FULL_CONE, NatType.PORT_RESTRICTED);
        w.a.start(0);
        w.run(500);
        assertEquals(State.READY, w.a.state());
        InetSocketAddress mapped = w.a.publicEndpoint();
        assertEquals(w.natA.publicAddress(), mapped.getAddress(), "öffentliche IP des NAT");
        assertEquals(40_000, mapped.getPort(), "erster externer Port des NAT");
        assertTrue(w.stun.answered() >= 1);
        assertEquals(State.IDLE, w.b.state());
    }

    @Test
    void connectionSucceedsBehindFullConeNats() {
        World w = new World(NatType.FULL_CONE, NatType.FULL_CONE);
        w.connectAToB(2_000);
        assertEquals(State.CONNECTED, w.a.state());
        assertEquals(State.CONNECTED, w.b.state());
        assertEquals(w.b.publicEndpoint(), w.a.confirmedPeer());
        assertEquals(w.a.publicEndpoint(), w.b.confirmedPeer());
        assertDirectBothWays(w);
        assertEquals(1, w.lobby.pairsStarted());
    }

    @Test
    void connectionSucceedsBehindRestrictedNats() {
        for (NatType restricted : new NatType[] {NatType.RESTRICTED_CONE, NatType.PORT_RESTRICTED}) {
            World w = new World(restricted, restricted);
            // Gegenprobe: ohne Punching ist der Weg zu einem Restricted-NAT zu
            byte[] probe = {1, 2, 3};
            w.a.start(0);
            w.b.start(0);
            w.run(1_000);
            PacketSocket stranger = w.net.publicSocket("198.51.100.50", 1234);
            stranger.sendTo(w.a.publicEndpoint(), probe, 3);
            assertNull(w.sockA.receive(), restricted + ": unaufgeforderte Pakete werden verworfen");
            assertEquals(1, w.natA.droppedInbound());

            w.a.connectTo(2, w.now);
            w.run(w.now + 2_000);
            assertEquals(State.CONNECTED, w.a.state(), restricted + " A");
            assertEquals(State.CONNECTED, w.b.state(), restricted + " B");
            assertDirectBothWays(w);
        }
    }

    @Test
    void connectionSucceedsForMixedFullConeAndRestricted() {
        for (NatType restricted : new NatType[] {NatType.RESTRICTED_CONE, NatType.PORT_RESTRICTED}) {
            World w = new World(NatType.FULL_CONE, restricted);
            w.connectAToB(2_000);
            assertEquals(State.CONNECTED, w.a.state());
            assertEquals(State.CONNECTED, w.b.state());
            assertDirectBothWays(w);
            World reverse = new World(restricted, NatType.FULL_CONE);
            reverse.connectAToB(2_000);
            assertEquals(State.CONNECTED, reverse.a.state());
            assertEquals(State.CONNECTED, reverse.b.state());
        }
    }

    @Test
    void symmetricNatDefeatsPunchingAfterTimeout() {
        for (NatType other : new NatType[] {NatType.SYMMETRIC, NatType.PORT_RESTRICTED}) {
            World w = new World(NatType.SYMMETRIC, other);
            w.connectAToB(5_000);
            assertEquals(State.FAILED, w.a.state(), "A hinter symmetrischem NAT, Gegenseite " + other);
            assertEquals("Hole-Punching ohne Antwort", w.a.failure());
            assertTrue(w.a.punchesSent() > 30, "es wurde ernsthaft versucht");
            // Der per STUN gemeldete Port ist nicht der, den das NAT zur Gegenstelle benutzt
            assertNotNull(w.a.publicEndpoint());
        }
    }

    @Test
    void discoveryFailsWithoutStunAnswer() {
        World w = new World(NatType.FULL_CONE, NatType.FULL_CONE);
        NatPuncher lonely = new NatPuncher(w.sockA, 7, NatTestbed.address("198.51.100.99", 3478), LOBBY,
                NatPuncher.Config.defaults());
        lonely.start(0);
        for (long t = 0; t <= 3_500; t += 10) {
            lonely.update(t);
        }
        assertEquals(State.FAILED, lonely.state());
        assertEquals("STUN ohne Antwort", lonely.failure());
        assertNull(lonely.publicEndpoint());
    }

    @Test
    void coordinatorIgnoresUnknownPeersAndGarbage() {
        World w = new World(NatType.FULL_CONE, NatType.FULL_CONE);
        w.a.start(0);
        w.run(1_000);
        w.a.connectTo(99, w.now);
        w.run(w.now + 3_500);
        assertEquals(State.FAILED, w.a.state(), "unbekannter Peer: kein Punch-Start");
        assertEquals(0, w.lobby.pairsStarted());
        // Müll an Server und Client schadet nicht
        w.sockB.sendTo(LOBBY, new byte[] {(byte) 0xE5, 1}, 2);
        w.sockB.sendTo(STUN, new byte[] {0, 1, 2}, 3);
        w.sockB.sendTo(w.a.publicEndpoint(), new byte[] {(byte) 0xE1, 0, 0, 0, 9}, 5);
        w.lobby.pump();
        w.stun.pump();
        assertEquals(1, w.stun.answered(), "Müll wird nicht beantwortet");
    }
}
