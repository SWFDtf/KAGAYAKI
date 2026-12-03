package de.swfdtf.net;

import de.swfdtf.net.ConnectionLifecycle.Reason;
import de.swfdtf.net.ConnectionLifecycle.State;
import de.swfdtf.net.NetConditionSimulator.Conditions;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5047}: Kabelziehen wird nach dem konfigurierten Timeout erkannt und mit dem Grund
 * {@link Reason#TIMEOUT} gemeldet; dazu Aufbau, Keepalives, sauberes Trennen mit Grund-Codes (auch bei Verlust) und
 * Reconnect-Fenster.
 */
class ConnectionLifecycleTest {

    private static final int SESSION = 0xCAFE;
    private static final long TIMEOUT = 3_000;
    private static final long KEEPALIVE = 500;
    private static final ConnectionLifecycle.Config CONFIG =
            new ConnectionLifecycle.Config(100, 2_000, KEEPALIVE, TIMEOUT, 100, 1_000, 10_000);

    /** Link-Dekorator, dessen „Kabel“ gezogen werden kann: im gezogenen Zustand geht nichts mehr durch. */
    private static final class CableLink implements DatagramLink {
        private final DatagramLink inner;
        private boolean pulled;

        CableLink(DatagramLink inner) {
            this.inner = inner;
        }

        @Override
        public void send(byte[] data, int length, long nowMillis) {
            if (!pulled) {
                inner.send(data, length, nowMillis);
            }
        }

        @Override
        public int receive(byte[] dst, long nowMillis) {
            int n = inner.receive(dst, nowMillis);
            return pulled ? -1 : n;
        }

        @Override
        public void close() {
            inner.close();
        }
    }

    /** Zwei verbundene Maschinen über einen simulierten Pfad. */
    private static final class Pair {
        final NetConditionSimulator sim = new NetConditionSimulator(5047);
        final CableLink cableA = new CableLink(sim.endpointA());
        final CableLink cableB = new CableLink(sim.endpointB());
        final List<String> eventsA = new ArrayList<>();
        final List<String> eventsB = new ArrayList<>();
        final ConnectionLifecycle a = new ConnectionLifecycle(cableA, SESSION, CONFIG,
                (f, t, r) -> eventsA.add(f + ">" + t + ":" + r));
        final ConnectionLifecycle b = new ConnectionLifecycle(cableB, SESSION, CONFIG,
                (f, t, r) -> eventsB.add(f + ">" + t + ":" + r));
        long now;

        Pair(Conditions conditions) {
            sim.setBoth(conditions);
        }

        void pullCable() {
            cableA.pulled = true;
            cableB.pulled = true;
        }

        void plugCable() {
            cableA.pulled = false;
            cableB.pulled = false;
        }

        void run(long untilMillis) {
            for (; now <= untilMillis; now++) {
                a.update(now);
                b.update(now);
            }
        }

        void connect() {
            a.connect(now);
            b.listen(now);
            run(now + 500);
            assertEquals(State.CONNECTED, a.state());
            assertEquals(State.CONNECTED, b.state());
        }
    }

    @Test
    void connectingBecomesConnectedAndKeepalivesHoldIdleConnection() {
        Pair p = new Pair(Conditions.NONE.withDelay(20, 5));
        assertEquals(State.DISCONNECTED, p.a.state());
        p.connect();
        p.run(p.now + 120_000); // zwei Minuten völlig ohne Nutzdaten
        assertEquals(State.CONNECTED, p.a.state());
        assertEquals(State.CONNECTED, p.b.state());
        assertTrue(p.a.keepalivesSent() > 200 && p.b.keepalivesReceived() > 200, "Keepalives fließen");
        assertEquals(List.of("DISCONNECTED>CONNECTING:NONE", "CONNECTING>CONNECTED:NONE"), p.eventsA);
        assertEquals(List.of("DISCONNECTED>CONNECTING:NONE", "CONNECTING>CONNECTED:NONE"), p.eventsB);
    }

    @Test
    void pulledCableIsDetectedAfterConfiguredTimeoutWithReasonTimeout() {
        Pair p = new Pair(Conditions.NONE.withDelay(20, 5));
        p.connect();
        p.run(10_000);
        long pulledAt = p.now;
        p.pullCable();
        long detectedA = -1;
        long detectedB = -1;
        for (; p.now < pulledAt + 2 * TIMEOUT; p.now++) {
            p.a.update(p.now);
            p.b.update(p.now);
            if (detectedA < 0 && p.a.state() == State.DISCONNECTED) {
                detectedA = p.now - pulledAt;
            }
            if (detectedB < 0 && p.b.state() == State.DISCONNECTED) {
                detectedB = p.now - pulledAt;
            }
        }
        assertEquals(Reason.TIMEOUT, p.a.reason());
        assertEquals(Reason.TIMEOUT, p.b.reason());
        assertFalse(p.a.initiatedRemotely());
        // Das letzte Lebenszeichen lag höchstens Keepalive-Intervall + Laufzeit vor dem Ziehen
        long earliest = TIMEOUT - KEEPALIVE - 30;
        assertTrue(detectedA >= earliest && detectedA <= TIMEOUT + 1, "A erkannt nach " + detectedA + " ms");
        assertTrue(detectedB >= earliest && detectedB <= TIMEOUT + 1, "B erkannt nach " + detectedB + " ms");
        assertEquals("CONNECTED>DISCONNECTED:TIMEOUT", p.eventsA.get(p.eventsA.size() - 1));
        System.out.printf("Kabelziehen: A erkannt nach %d ms, B nach %d ms (Timeout %d ms)%n", detectedA, detectedB,
                TIMEOUT);
    }

    @Test
    void connectionSurvivesHeavyPacketLoss() {
        Pair p = new Pair(Conditions.NONE.withDelay(20, 5).withLoss(0.3));
        p.a.connect(0);
        p.b.listen(0);
        p.run(60_000);
        assertEquals(State.CONNECTED, p.a.state());
        assertEquals(State.CONNECTED, p.b.state());
    }

    @Test
    void cleanDisconnectTransmitsReasonCodeEvenWithLoss() {
        Pair p = new Pair(Conditions.NONE.withDelay(20, 5).withLoss(0.4));
        p.a.connect(0);
        p.b.listen(0);
        p.run(5_000);
        assertEquals(State.CONNECTED, p.a.state());
        p.a.disconnect(Reason.KICKED, p.now);
        assertEquals(State.DISCONNECTING, p.a.state());
        p.run(p.now + 1_500);
        assertEquals(State.DISCONNECTED, p.a.state());
        assertEquals(State.DISCONNECTED, p.b.state());
        assertEquals(Reason.KICKED, p.a.reason());
        assertEquals(Reason.KICKED, p.b.reason(), p.eventsB.toString());
        assertTrue(p.b.initiatedRemotely());
        assertFalse(p.a.initiatedRemotely());
        assertTrue(p.eventsA.contains("CONNECTED>DISCONNECTING:NONE"));
    }

    @Test
    void disconnectWithoutAnswerEndsAfterDisconnectTimeout() {
        Pair p = new Pair(Conditions.NONE.withDelay(20, 0));
        p.connect();
        p.pullCable();
        long start = p.now;
        p.a.disconnect(Reason.NORMAL, start);
        p.run(start + 1_500);
        assertEquals(State.DISCONNECTED, p.a.state());
        assertEquals(Reason.NORMAL, p.a.reason());
        assertEquals(1_000, p.a.stateSinceMillis() - start, 1);
        assertThrows(IllegalArgumentException.class, () -> p.a.disconnect(Reason.TIMEOUT, 0));
    }

    @Test
    void connectWithoutPeerFailsWithConnectTimeout() {
        Pair p = new Pair(Conditions.NONE.withDelay(10, 0));
        p.a.connect(0);
        p.run(2_100);
        assertEquals(State.DISCONNECTED, p.a.state());
        assertEquals(Reason.CONNECT_TIMEOUT, p.a.reason());
        assertFalse(p.a.canReconnect(p.now), "nur nach TIMEOUT wiederaufnehmbar");
    }

    @Test
    void reconnectWindowAllowsResumeAfterTimeoutAndExpires() {
        Pair p = new Pair(Conditions.NONE.withDelay(20, 5));
        p.connect();
        p.pullCable();
        p.run(p.now + TIMEOUT + 100);
        assertEquals(Reason.TIMEOUT, p.a.reason());
        assertEquals(Reason.TIMEOUT, p.b.reason());
        // Kabel wieder an, innerhalb des Fensters (10 s) wieder aufnehmen
        p.run(p.now + 2_000);
        p.plugCable();
        assertTrue(p.a.canReconnect(p.now));
        assertTrue(p.a.reconnect(p.now));
        assertEquals(State.CONNECTING, p.a.state());
        p.run(p.now + 500);
        assertEquals(State.CONNECTED, p.a.state());
        assertEquals(State.CONNECTED, p.b.state(), "Gegenstelle nimmt dieselbe Sitzung im Fenster wieder an");
        assertEquals(1, p.b.reconnects());

        // Zweiter Ausfall; diesmal bleibt das Kabel länger als das Fenster gezogen
        p.pullCable();
        p.run(p.now + TIMEOUT + 100);
        assertEquals(Reason.TIMEOUT, p.a.reason());
        p.run(p.now + 11_000);
        p.plugCable();
        assertFalse(p.a.canReconnect(p.now));
        assertFalse(p.a.reconnect(p.now));
        assertEquals(State.DISCONNECTED, p.a.state());
    }

    @Test
    void foreignSessionPacketsAreIgnoredAndConfigIsValidated() {
        LoopbackDatagramLink[] pair = LoopbackDatagramLink.pair();
        ConnectionLifecycle a = new ConnectionLifecycle(pair[0], SESSION, CONFIG, null);
        ConnectionLifecycle intruder = new ConnectionLifecycle(pair[1], SESSION + 1, CONFIG, null);
        a.listen(0);
        intruder.connect(0);
        for (long t = 0; t < 1_000; t += 10) {
            intruder.update(t);
            a.update(t);
        }
        assertEquals(State.CONNECTING, a.state());
        assertThrows(IllegalArgumentException.class,
                () -> new ConnectionLifecycle.Config(100, 1000, 3000, 3000, 100, 1000, 0));
        assertThrows(IllegalStateException.class, () -> a.connect(0));
    }
}
