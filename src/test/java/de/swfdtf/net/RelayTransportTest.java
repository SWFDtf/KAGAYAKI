package de.swfdtf.net;

import de.swfdtf.net.NatPuncher.State;
import de.swfdtf.net.NatTestbed.Nat;
import de.swfdtf.net.NatTestbed.NatType;
import de.swfdtf.net.RelayTransport.Path;
import org.junit.jupiter.api.Test;

import java.net.InetSocketAddress;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5042}: Bei symmetrischem NAT scheitert das Hole-Punching, der Link bleibt automatisch auf
 * dem Relay, und eine laufende {@link KagTransport}-Sitzung zwischen beiden Clients wird dabei weder unterbrochen
 * noch verliert sie Nachrichten (Spiellogik merkt nichts). Dazu der umgekehrte Fall: ein direkter Pfad fällt durch
 * NAT-Rebinding aus, der Link schaltet automatisch auf den Relay um.
 */
class RelayTransportTest {

    private static final InetSocketAddress STUN = NatTestbed.address("198.51.100.1", 3478);
    private static final InetSocketAddress LOBBY = NatTestbed.address("198.51.100.2", 9000);
    private static final InetSocketAddress RELAY = NatTestbed.address("198.51.100.3", 7000);
    private static final long SESSION = 0x5042L;
    private static final int STEP = 5;

    /** Ein Client mit Puncher, Relay-Link und einer Sitzung darüber. */
    private static final class Client {
        final PacketSocket socket;
        final NatPuncher puncher;
        final RelayTransport link;
        final KagTransport transport;
        final List<String> pathEvents = new ArrayList<>();
        final List<Integer> received = new ArrayList<>();
        long maxLatencyMillis;
        final long[] sentAt = new long[1000];
        int nextSeq;
        Client peer;

        Client(PacketSocket socket, int id, boolean withPuncher) {
            this.socket = socket;
            this.puncher = withPuncher ? new NatPuncher(socket, id, STUN, LOBBY, NatPuncher.Config.defaults()) : null;
            this.link = new RelayTransport(socket, puncher, RELAY, SESSION, id, RelayTransport.Config.defaults(),
                    (from, to) -> pathEvents.add(from + ">" + to));
            this.transport = new KagTransport(link);
        }

        void sendNext(long now) {
            sentAt[nextSeq] = now;
            transport.send(KagTransport.Channel.RELIABLE_ORDERED, ByteBuffer.allocate(4).putInt(nextSeq++).array());
        }

        void tick(long now) {
            link.update(now);
            transport.update(now, (channel, payload) -> {
                int seq = ByteBuffer.wrap(payload).getInt();
                received.add(seq);
                maxLatencyMillis = Math.max(maxLatencyMillis, now - peer.sentAt[seq]);
            });
        }
    }

    /** Welt mit zwei Clients hinter NAT, Servern und je einem laufenden Nachrichtenstrom. */
    private static final class World {
        final NatTestbed net = new NatTestbed();
        final NatPuncher.StunServer stun = new NatPuncher.StunServer(net.publicSocket("198.51.100.1", 3478));
        final NatPuncher.Coordinator lobby = new NatPuncher.Coordinator(net.publicSocket("198.51.100.2", 9000));
        final RelayTransport.Server relay = new RelayTransport.Server(net.publicSocket("198.51.100.3", 7000));
        final Nat natA;
        final Nat natB;
        final Client a;
        final Client b;
        long now;
        /** Zahl bereits erzeugter Nachrichten je Richtung (alle 20 ms eine, insgesamt 300). */
        int messages;

        World(NatType typeA, NatType typeB) {
            natA = net.addNat("203.0.113.1", typeA);
            natB = net.addNat("203.0.113.2", typeB);
            a = new Client(natA.socket("192.168.1.10", 5000), 1, true);
            b = new Client(natB.socket("192.168.2.10", 5000), 2, true);
            a.peer = b;
            b.peer = a;
        }

        void step() {
            stun.pump();
            lobby.pump();
            relay.pump();
            if (now % 20 == 0 && messages < 300 && now >= 100) {
                a.sendNext(now);
                b.sendNext(now);
                messages++;
            }
            a.tick(now);
            b.tick(now);
            now += STEP;
        }

        void run(long untilMillis) {
            while (now <= untilMillis) {
                step();
            }
        }

        void startPunching(long atMillis) {
            run(atMillis);
            a.puncher.start(now);
            b.puncher.start(now);
            run(now + 500);
            assertEquals(State.READY, a.puncher.state());
            a.puncher.connectTo(2, now);
        }
    }

    private static void assertCompleteAndOrdered(Client c, int expected) {
        assertEquals(expected, c.received.size(), "alle Nachrichten angekommen");
        for (int i = 0; i < expected; i++) {
            assertEquals(i, c.received.get(i), "in Reihenfolge");
        }
    }

    @Test
    void symmetricNatSwitchesToRelayWithoutSessionInterruption() {
        World w = new World(NatType.SYMMETRIC, NatType.SYMMETRIC);
        assertEquals(Path.PUNCHING, w.a.link.path());
        w.startPunching(0);
        // Nachrichten fließen ab t = 100 ms, also lange vor dem Ende des Punching-Versuchs
        w.run(3_000);
        assertEquals(State.PUNCHING, w.a.puncher.state(), "Punching läuft noch, Sitzung steht bereits");
        int beforeSwitch = w.b.received.size();
        assertTrue(beforeSwitch > 0, "Nachrichten kommen schon während des Punching an");
        w.run(8_000);
        assertEquals(State.FAILED, w.a.puncher.state());
        assertEquals(State.FAILED, w.b.puncher.state());
        assertEquals(Path.RELAYED, w.a.link.path());
        assertEquals(Path.RELAYED, w.b.link.path());
        assertEquals(List.of("PUNCHING>RELAYED"), w.a.pathEvents);
        assertEquals(List.of("PUNCHING>RELAYED"), w.b.pathEvents);
        // Sitzung ununterbrochen: alle 300 Nachrichten beider Richtungen vollständig, in Reihenfolge, ohne Retransmit
        assertCompleteAndOrdered(w.a, 300);
        assertCompleteAndOrdered(w.b, 300);
        assertEquals(0, w.a.transport.retransmissions(), "kein einziges Paket ging verloren");
        assertEquals(0, w.b.transport.retransmissions());
        assertEquals(0, w.a.link.directSent());
        assertTrue(w.a.link.relaySent() >= 300 && w.relay.forwarded() >= 600);
        assertEquals(0, w.a.link.fallbacks(), "kein Pfadausfall, nur Punching gescheitert");
        assertTrue(w.a.maxLatencyMillis <= 20 && w.b.maxLatencyMillis <= 20,
                "keine Lieferlücke beim Wechsel: " + w.a.maxLatencyMillis + "/" + w.b.maxLatencyMillis + " ms");
        System.out.printf("Symmetrisches NAT: %d Nachrichten/Richtung ohne Verlust und Retransmit über den Relay "
                + "(%d Pakete weitergeleitet)%n", w.a.received.size(), w.relay.forwarded());
    }

    @Test
    void coneNatsUpgradeToDirectPathAndStopUsingTheRelay() {
        World w = new World(NatType.FULL_CONE, NatType.RESTRICTED_CONE);
        w.startPunching(0);
        w.run(1_000);
        assertEquals(Path.DIRECT, w.a.link.path());
        assertEquals(Path.DIRECT, w.b.link.path());
        assertEquals(List.of("PUNCHING>DIRECT"), w.a.pathEvents);
        long forwardedAtSwitch = w.relay.forwarded();
        w.run(8_000);
        assertCompleteAndOrdered(w.a, 300);
        assertCompleteAndOrdered(w.b, 300);
        assertTrue(w.a.link.directSent() > 100 && w.b.link.directReceived() > 100, "Nutzdaten laufen direkt");
        assertTrue(w.relay.forwarded() - forwardedAtSwitch < 20, "Relay wird nach dem Wechsel nicht mehr benutzt");
        assertEquals(Path.DIRECT, w.a.link.path(), "direkter Pfad bleibt stabil");
        assertEquals(0, w.a.link.fallbacks());
    }

    @Test
    void directPathFailureSwitchesToRelayAutomaticallyAndSessionSurvives() {
        World w = new World(NatType.FULL_CONE, NatType.FULL_CONE);
        w.startPunching(0);
        w.run(1_000);
        assertEquals(Path.DIRECT, w.a.link.path());
        w.natA.dropMappings(); // NAT-Rebinding: der bisherige externe Endpunkt von A ist ungültig
        long failedAt = w.now;
        w.run(failedAt + 1_500 + 200);
        assertEquals(Path.RELAYED, w.a.link.path(), "A schaltet nach Ablauf des Direkt-Timeouts um");
        assertEquals(Path.RELAYED, w.b.link.path(), "B ebenfalls, da von A nichts mehr direkt ankommt");
        assertEquals(List.of("PUNCHING>DIRECT", "DIRECT>RELAYED"), w.a.pathEvents);
        assertEquals(1, w.a.link.fallbacks());
        w.run(12_000);
        assertCompleteAndOrdered(w.a, 300);
        assertCompleteAndOrdered(w.b, 300);
        assertTrue(w.a.transport.retransmissions() + w.b.transport.retransmissions() > 0,
                "der Ausfall kostete Pakete, die zuverlässig nachgeliefert wurden");
        assertTrue(w.relay.forwarded() > 0);
    }

    @Test
    void halfSuccessfulPunchingHealsByDirectPathMonitoring() {
        // A hinter symmetrischem NAT erreicht den Address-Restricted-Cone von B zufällig, B aber nicht A
        World w = new World(NatType.SYMMETRIC, NatType.RESTRICTED_CONE);
        w.startPunching(0);
        w.run(12_000);
        assertCompleteAndOrdered(w.a, 300);
        assertCompleteAndOrdered(w.b, 300);
        assertEquals(Path.RELAYED, w.b.link.path());
        assertEquals(Path.RELAYED, w.a.link.path(), "einseitig direkter Pfad wird erkannt und verlassen");
    }

    @Test
    void relayOnlyModeAndRelayServerIsolation() {
        NatTestbed net = new NatTestbed();
        RelayTransport.Server relay = new RelayTransport.Server(net.publicSocket("198.51.100.3", 7000));
        Client a = new Client(net.addNat("203.0.113.1", NatType.SYMMETRIC).socket("192.168.1.10", 5000), 1, false);
        Client b = new Client(net.addNat("203.0.113.2", NatType.SYMMETRIC).socket("192.168.2.10", 5000), 2, false);
        a.peer = b;
        b.peer = a;
        assertEquals(Path.RELAYED, a.link.path());
        // Fremder Client in anderer Sitzung und ein dritter Client derselben Sitzung
        PacketSocket other = net.publicSocket("198.51.100.77", 1111);
        PacketSocket third = net.publicSocket("198.51.100.78", 2222);
        byte[] reg = ByteBuffer.allocate(13).put((byte) 0xE8).putLong(SESSION + 1).putInt(9).array();
        other.sendTo(RELAY, reg, reg.length);
        byte[] reg3 = ByteBuffer.allocate(13).put((byte) 0xE8).putLong(SESSION).putInt(3).array();
        for (long t = 0; t < 500; t += STEP) {
            a.tick(t);
            b.tick(t);
            relay.pump();
            if (t == 100) {
                a.sendNext(t);
                b.sendNext(t);
                third.sendTo(RELAY, reg3, reg3.length);
            }
            if (t == 200) {
                byte[] steal = ByteBuffer.allocate(14).put((byte) 0xE7).putLong(SESSION).putInt(3).put((byte) 1)
                        .array();
                third.sendTo(RELAY, steal, steal.length);
            }
        }
        assertCompleteAndOrdered(a, 1);
        assertCompleteAndOrdered(b, 1);
        assertEquals(2, relay.sessions());
        assertTrue(relay.dropped() >= 2, "dritter Client und unbekannter Absender werden verworfen");
        assertEquals(0, third.receive() == null ? 0 : 1, "der dritte Client bekommt nichts");
    }

    @Test
    void configIsValidated() {
        org.junit.jupiter.api.Assertions.assertThrows(IllegalArgumentException.class,
                () -> new RelayTransport.Config(500, 250, 250));
    }
}
