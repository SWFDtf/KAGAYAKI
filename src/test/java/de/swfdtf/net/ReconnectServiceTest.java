package de.swfdtf.net;

import de.swfdtf.math.FixedPoint;
import de.swfdtf.state.DeterministicWorld;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.security.SecureRandom;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5072}: Nach 20 s Trennung verbindet sich der Client mit Sitzungs-Token neu, erhält
 * Vollsnapshot plus fehlende Ereignisse über ein simuliertes verlustbehaftetes Netz und ist in unter 2 s wieder
 * bitidentisch synchron.
 */
class ReconnectServiceTest {

    private static DeterministicWorld createWorld() {
        DeterministicWorld world = new DeterministicWorld(5072L, 256);
        for (int i = 0; i < 64; i++) {
            world.spawn(FixedPoint.fromInt(i * 2), FixedPoint.fromInt(i % 7), FixedPoint.ratio(1, 4), 0, i);
        }
        world.addSystem((w, tick, input) -> {
            int active = (int) (input & 63L);
            w.setPosition(active, FixedPoint.add(w.x(active), w.vx(active)),
                    FixedPoint.add(w.y(active), FixedPoint.ratio(1, 8)));
            w.setData(active, w.data(active) + (int) (input >>> 8) + w.nextInt(9));
        });
        return world;
    }

    private static byte[] encodeInputEvent(long input) {
        byte[] buf = new byte[8];
        ByteBuffer.wrap(buf).order(ByteOrder.BIG_ENDIAN).putLong(input);
        return buf;
    }

    private static long decodeInputEvent(byte[] payload) {
        return ByteBuffer.wrap(payload).order(ByteOrder.BIG_ENDIAN).getLong();
    }

    @Test
    void clientResyncsInUnderTwoSecondsAfterTwentySecondDisconnect() {
        ReconnectService service = new ReconnectService(ReconnectService.Config.defaults(), new SecureRandom());
        int clientId = 7;
        ReconnectService.SessionToken token = service.registerClient(clientId, 0L);

        DeterministicWorld serverWorld = createWorld();
        DeterministicWorld clientWorld = createWorld();

        // 300 Ticks (~5 s) gemeinsamer synchroner Verlauf
        long lastSeq = 0L;
        for (int tick = 0; tick < 300; tick++) {
            long input = ((long) (tick * 13) << 8) | (tick & 63L);
            serverWorld.step(input);
            clientWorld.step(input);
            lastSeq = service.recordEvent(tick, encodeInputEvent(input));
        }
        assertEquals(serverWorld.stateHash(), clientWorld.stateHash());

        // Client trennt bei t = 5 000 ms
        long disconnectAt = 5_000L;
        service.markDisconnected(clientId, lastSeq, disconnectAt);

        // Server läuft 20 Sekunden (1 200 Ticks bei 60 Hz) weiter
        for (int tick = 300; tick < 1_500; tick++) {
            long input = ((long) (tick * 17) << 8) | (tick & 63L);
            serverWorld.step(input);
            lastSeq = service.recordEvent(tick, encodeInputEvent(input));
            if (tick == 1_449) {
                byte[] snap = new byte[serverWorld.serializedSize()];
                serverWorld.writeTo(ByteBuffer.wrap(snap));
                service.recordFullSnapshot(serverWorld.tick(), snap, lastSeq);
            }
        }
        long serverHash = serverWorld.stateHash();

        // Client verbindet sich nach exakt 20 s Trennung (t = 25 000 ms) mit Sitzungs-Token neu
        long reconnectAt = disconnectAt + 20_000L;
        long wallStartNanos = System.nanoTime();
        ReconnectService.ReconnectResult res = service.reconnect(clientId, token.token(), reconnectAt);
        assertEquals(ReconnectService.ReconnectStatus.ACCEPTED, res.status());
        assertNotNull(res.bundle());
        assertEquals(1_450L, res.bundle().snapshotTick());
        assertEquals(50, res.bundle().missedEvents().size());

        // Vollsnapshot + 50 fehlende Ereignisse über simuliertes Netz (50 ms RTT, 2 % Verlust) übertragen
        LoopbackDatagramLink[] wires = LoopbackDatagramLink.pair();
        SimulatedNetworkLink serverLink = new SimulatedNetworkLink(wires[0], 72L, 0.02, 25L, 5L);
        SimulatedNetworkLink clientLink = new SimulatedNetworkLink(wires[1], 73L, 0.02, 25L, 5L);

        byte[][] receivedPayload = new byte[1][];
        long now = reconnectAt;
        MessageFragmenter.Config fragCfg = MessageFragmenter.Config.defaults();
        try (MessageFragmenter serverFrag = new MessageFragmenter(serverLink, fragCfg);
                MessageFragmenter clientFrag = new MessageFragmenter(clientLink, fragCfg)) {
            byte[] encodedBundle = res.bundle().encode();
            int msgId = serverFrag.send(encodedBundle, now);
            long deadline = reconnectAt + 2_000L;
            while (receivedPayload[0] == null && now <= deadline) {
                serverLink.pump(now);
                clientLink.pump(now);
                serverFrag.update(now);
                clientFrag.update(now, msg -> receivedPayload[0] = msg);
                if (receivedPayload[0] == null) {
                    now += 5L;
                }
            }
            assertNotNull(receivedPayload[0], "SyncBundle muss innerhalb von 2 s übertragen werden");
            long ackTime = now;
            while (serverFrag.state(msgId) != MessageFragmenter.SendState.DELIVERED && ackTime <= deadline) {
                ackTime += 10L;
                serverLink.pump(ackTime);
                clientLink.pump(ackTime);
                serverFrag.update(ackTime);
                clientFrag.update(ackTime, ignored -> { });
            }
            assertEquals(MessageFragmenter.SendState.DELIVERED, serverFrag.state(msgId));
        }

        // Client stellt Vollsnapshot wieder her und spielt die 50 fehlenden Ereignisse nach
        ReconnectService.SyncBundle receivedBundle = ReconnectService.SyncBundle.decode(receivedPayload[0]);
        clientWorld.readFrom(ByteBuffer.wrap(receivedBundle.fullSnapshot()));
        for (ReconnectService.GameEvent ev : receivedBundle.missedEvents()) {
            clientWorld.step(decodeInputEvent(ev.payload()));
        }

        long virtualSyncMillis = now - reconnectAt;
        long wallSyncMillis = (System.nanoTime() - wallStartNanos) / 1_000_000L;

        assertEquals(serverWorld.tick(), clientWorld.tick());
        assertEquals(serverHash, clientWorld.stateHash(), "Client muss nach Nachholung exakt synchron sein");
        assertTrue(virtualSyncMillis < 2_000L,
                "Virtuelle Resync-Zeit muss < 2 s sein, war: " + virtualSyncMillis + " ms");
        assertTrue(wallSyncMillis < 2_000L,
                "Echtzeit-Resync muss < 2 s sein, war: " + wallSyncMillis + " ms");
    }

    @Test
    void rejectsInvalidTokenExpiredSessionAndCorruptBundle() {
        ReconnectService service = new ReconnectService(
                new ReconnectService.Config(10_000L, 100), new SecureRandom());
        ReconnectService.SessionToken tok = service.registerClient(1, 0L);
        service.recordFullSnapshot(1L, new byte[] {1, 2, 3}, 0L);

        ReconnectService.ReconnectResult badTok = service.reconnect(1, "0000", 1_000L);
        assertEquals(ReconnectService.ReconnectStatus.INVALID_TOKEN, badTok.status());
        assertNull(badTok.bundle());

        service.markDisconnected(1, 0L, 2_000L);
        ReconnectService.ReconnectResult expired = service.reconnect(1, tok.token(), 12_001L);
        assertEquals(ReconnectService.ReconnectStatus.SESSION_EXPIRED, expired.status());
        assertNull(expired.bundle());

        assertThrows(IllegalArgumentException.class, () -> ReconnectService.SyncBundle.decode(new byte[10]));
    }
}
