package de.swfdtf.net;

import de.swfdtf.math.FixedPoint;
import de.swfdtf.state.DeterministicWorld;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5063}: 100 Zuschauer erzeugen auf dem Host höchstens 5 % zusätzliche CPU-Last und simulieren
 * mit verzögerten bestätigten Eingaben lokal ohne Rollback identisch zum Host.
 */
class SpectatorBroadcasterTest {

    private static DeterministicWorld createWorld() {
        DeterministicWorld world = new DeterministicWorld(5063L, 16);
        world.spawn(0, 0, 0, 0, 1);
        world.spawn(FixedPoint.fromInt(10), 0, 0, 0, 2);
        world.addSystem((w, tick, input) -> {
            int in0 = (int) (input & 0xFFFFL);
            int in1 = (int) ((input >>> 16) & 0xFFFFL);
            int step = FixedPoint.ratio(1, 8);
            w.setPosition(0, FixedPoint.add(w.x(0), ((in0 & 1) - ((in0 >> 1) & 1)) * step),
                    FixedPoint.add(w.y(0), (((in0 >> 2) & 1) - ((in0 >> 3) & 1)) * step));
            w.setPosition(1, FixedPoint.add(w.x(1), ((in1 & 1) - ((in1 >> 1) & 1)) * step),
                    FixedPoint.add(w.y(1), (((in1 >> 2) & 1) - ((in1 >> 3) & 1)) * step));
            w.setData(0, w.data(0) + (w.nextInt(7) - 3));
        });
        return world;
    }

    @Test
    void hundredSpectatorsStayUnder5PercentHostCpuAndSimulateWithoutRollback() {
        int delayTicks = 60;
        SpectatorBroadcaster broadcaster = new SpectatorBroadcaster(2, delayTicks);
        SpectatorBroadcaster.SpectatorReceiver firstReceiver = new SpectatorBroadcaster.SpectatorReceiver(2);
        SpectatorBroadcaster.SpectatorReceiver lastReceiver = new SpectatorBroadcaster.SpectatorReceiver(2);

        // 100 Zuschauer anmelden: erster und letzter mit vollem Receiver, 98 mit realer Byte-Kopie
        byte[][] scratchCopies = new byte[100][SpectatorBroadcaster.packetBytes(2)];
        broadcaster.addSpectator(0, firstReceiver::receivePacket);
        for (int s = 1; s < 99; s++) {
            final int idx = s;
            broadcaster.addSpectator(s, (data, len) -> System.arraycopy(data, 0, scratchCopies[idx], 0, len));
        }
        broadcaster.addSpectator(99, lastReceiver::receivePacket);
        assertEquals(100, broadcaster.spectatorCount());

        // 1) Funktionale Prüfung: Verzögerung, 0 Rollbacks und identischer Endzustand
        DeterministicWorld hostWorld = createWorld();
        DeterministicWorld specWorld0 = createWorld();
        DeterministicWorld specWorld99 = createWorld();
        int matchTicks = 300;
        int[] inputs = new int[2];

        for (int t = 0; t < matchTicks; t++) {
            inputs[0] = (t / 7) & 15;
            inputs[1] = (t / 11) & 15;
            long packed = (inputs[0] & 0xFFFFL) | ((inputs[1] & 0xFFFFL) << 16);
            hostWorld.step(packed);

            boolean released = broadcaster.publishConfirmedTick(t, inputs);
            if (t < delayTicks) {
                assertFalse(released, "Vor Ablauf von delayTicks darf kein Paket gesendet werden");
                assertNull(firstReceiver.pollNextTick());
            } else {
                assertTrue(released);
                drainToWorld(firstReceiver, specWorld0);
                drainToWorld(lastReceiver, specWorld99);
            }
        }
        assertEquals(delayTicks, broadcaster.flushRemaining());
        drainToWorld(firstReceiver, specWorld0);
        drainToWorld(lastReceiver, specWorld99);

        assertEquals(0L, firstReceiver.rollbackCount());
        assertEquals(0L, lastReceiver.rollbackCount());
        assertEquals(matchTicks, firstReceiver.ticksDelivered());
        assertEquals(hostWorld.stateHash(), specWorld0.stateHash());
        assertEquals(hostWorld.stateHash(), specWorld99.stateHash());

        // 2) CPU-Budget-Prüfung für 100 Zuschauer bei 60 Hz (600 Ticks = 10 s Spielzeit -> 5 % Budget = 500 ms)
        SpectatorBroadcaster perfBroadcaster = new SpectatorBroadcaster(2, 30);
        for (int s = 0; s < 100; s++) {
            final int idx = s;
            perfBroadcaster.addSpectator(s, (data, len) -> System.arraycopy(data, 0, scratchCopies[idx], 0, len));
        }
        // JIT-Warmup
        for (int t = 0; t < 200; t++) {
            perfBroadcaster.publishConfirmedTick(t, inputs);
        }
        int measuredTicks = 600;
        long startNanos = System.nanoTime();
        for (int t = 200; t < 200 + measuredTicks; t++) {
            perfBroadcaster.publishConfirmedTick(t, inputs);
        }
        long elapsedNanos = System.nanoTime() - startNanos;
        double simulatedNanos = measuredTicks * (1_000_000_000.0 / 60.0);
        double cpuFraction = elapsedNanos / simulatedNanos;
        assertTrue(cpuFraction <= 0.05,
                "CPU-Last für 100 Zuschauer überschreitet 5 %: " + (cpuFraction * 100.0) + " %");
    }

    @Test
    void handlesDuplicatesRemovalAndInvalidPackets() {
        SpectatorBroadcaster broadcaster = new SpectatorBroadcaster(2, 0);
        SpectatorBroadcaster.SpectatorReceiver receiver = new SpectatorBroadcaster.SpectatorReceiver(2);
        broadcaster.addSpectator(1, (data, len) -> {
            // Simuliert doppeltes Paket
            receiver.receivePacket(data, len);
            receiver.receivePacket(data, len);
        });
        broadcaster.publishConfirmedTick(0L, new int[] {3, 4});
        SpectatorBroadcaster.TickFrame f0 = receiver.pollNextTick();
        assertEquals(0L, f0.tick());
        assertEquals(1L, receiver.duplicatesIgnored());
        assertTrue(broadcaster.removeSpectator(1));
        assertFalse(broadcaster.removeSpectator(1));
        assertThrows(IllegalArgumentException.class, () -> receiver.receivePacket(new byte[4], 4));
    }

    private static void drainToWorld(SpectatorBroadcaster.SpectatorReceiver receiver, DeterministicWorld world) {
        SpectatorBroadcaster.TickFrame frame;
        while ((frame = receiver.pollNextTick()) != null) {
            int[] in = frame.inputs();
            long packed = (in[0] & 0xFFFFL) | ((in[1] & 0xFFFFL) << 16);
            world.step(packed);
        }
    }
}
