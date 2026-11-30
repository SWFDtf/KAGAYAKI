package de.swfdtf.net;

import de.swfdtf.math.FixedPoint;
import de.swfdtf.math.SplitMix64;
import de.swfdtf.state.DeterministicWorld;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5025}: Zwei Peers mit 120 ms RTT (60 ms Einweg, leichter Jitter und Verlust) bleiben
 * 10 Minuten (36 000 Ticks à 60 Hz, virtuelle Zeit) synchron – alle endgültigen Zustands-Hashes beider Peers sind
 * gleich – und resimulieren nie mehr als 8 Ticks pro Frame. Die Spiellogik ist eine {@link DeterministicWorld}.
 */
class RollbackSessionTest {

    private static final int FRAMES_10_MIN = 60 * 60 * 10;

    /** Spiel aus zwei input-gesteuerten Spielern und KI-Entitäten mit geseedetem Zufall. */
    static final class WorldGame implements RollbackSession.Game {
        final DeterministicWorld world = new DeterministicWorld(42, 48);
        final List<int[]> appliedInputs = new ArrayList<>();
        boolean recordInputs;
        private int[] currentInputs = new int[2];

        WorldGame() {
            world.spawn(FixedPoint.fromInt(-10), 0, 0, 0, 0);
            world.spawn(FixedPoint.fromInt(10), 0, 0, 0, 0);
            for (int i = 0; i < 30; i++) {
                world.spawn(world.nextInt(FixedPoint.fromInt(200)), world.nextInt(FixedPoint.fromInt(200)),
                        0, 0, i);
            }
            world.addSystem((w, tick, input) -> {
                for (int p = 0; p < 2; p++) {
                    int in = currentInputs[p];
                    int step = FixedPoint.ratio(1, 4);
                    w.setVelocity(p, ((in & 1) - ((in >> 1) & 1)) * step, (((in >> 2) & 1) - ((in >> 3) & 1)) * step);
                }
                for (int id = w.nextAlive(0); id >= 0; id = w.nextAlive(id + 1)) {
                    if (id >= 2 && tick % 8 == id % 8) {
                        w.setVelocity(id, w.nextInt(FixedPoint.ONE) - FixedPoint.HALF,
                                w.nextInt(FixedPoint.ONE) - FixedPoint.HALF);
                    }
                    w.setPosition(id, FixedPoint.add(w.x(id), w.vx(id)), FixedPoint.add(w.y(id), w.vy(id)));
                    if (id >= 2 && Math.abs(w.x(id) - w.x(0)) < FixedPoint.ONE * 3) {
                        w.setData(0, w.data(0) + 1);
                    }
                }
            });
        }

        @Override
        public void advance(long tick, int[] inputs) {
            currentInputs = inputs;
            if (recordInputs) {
                appliedInputs.add(new int[] {(int) tick, inputs[0], inputs[1]});
            }
            world.step(tick);
        }

        @Override
        public void saveState(ByteBuffer out) {
            world.writeTo(out);
        }

        @Override
        public void loadState(ByteBuffer in) {
            world.readFrom(in);
        }
    }

    /** Menschlich wirkender Input: hält Richtungen einige Frames, wechselt zufällig. */
    private static final class InputScript {
        private final SplitMix64 random;
        private int current;

        InputScript(long seed) {
            random = new SplitMix64(seed);
        }

        int next() {
            long r = random.nextLong();
            if ((r & 15) == 0) {
                current = (int) ((r >>> 8) & 15);
            }
            return current;
        }
    }

    @Test
    void twoPeersWith120msRttStaySyncedForTenMinutesAndNeverResimulateMoreThanEightTicks() {
        LoopbackDatagramLink[] wires = LoopbackDatagramLink.pair();
        SimulatedNetworkLink linkA = new SimulatedNetworkLink(wires[0], 11, 0.02, 57, 6);
        SimulatedNetworkLink linkB = new SimulatedNetworkLink(wires[1], 12, 0.02, 57, 6);
        WorldGame gameA = new WorldGame();
        WorldGame gameB = new WorldGame();
        RollbackSession.Config config = RollbackSession.Config.defaults();
        RollbackSession a = new RollbackSession(gameA, new KagTransport(linkA), 0, config);
        RollbackSession b = new RollbackSession(gameB, new KagTransport(linkB), 1, config);
        List<Long> hashesA = new ArrayList<>();
        List<Long> hashesB = new ArrayList<>();
        a.setChecksumListener((tick, hash) -> {
            assertEquals(hashesA.size(), tick);
            hashesA.add(hash);
        });
        b.setChecksumListener((tick, hash) -> {
            assertEquals(hashesB.size(), tick);
            hashesB.add(hash);
        });
        InputScript inputA = new InputScript(1);
        InputScript inputB = new InputScript(2);
        int maxPerFrame = 0;
        for (int frame = 0; frame < FRAMES_10_MIN; frame++) {
            long now = frame * 1000L / 60;
            a.advanceFrame(inputA.next(), now);
            maxPerFrame = Math.max(maxPerFrame, a.lastFrameResimulatedTicks());
            b.advanceFrame(inputB.next(), now);
            maxPerFrame = Math.max(maxPerFrame, b.lastFrameResimulatedTicks());
        }
        System.out.printf("RollbackSession 10 min: Ticks A=%d B=%d, Rollbacks A=%d B=%d, resimuliert A=%d B=%d, "
                        + "max/Frame %d, Stalls A=%d B=%d, Hash-Vergleiche %d, endgültig A=%d B=%d%n",
                a.currentTick(), b.currentTick(), a.totalRollbacks(), b.totalRollbacks(), a.totalResimulatedTicks(),
                b.totalResimulatedTicks(), maxPerFrame, a.stalledFrames(), b.stalledFrames(),
                a.checksumsCompared() + b.checksumsCompared(), hashesA.size(), hashesB.size());

        assertTrue(maxPerFrame <= 8, "max. Resimulation pro Frame " + maxPerFrame);
        assertTrue(a.maxResimulatedTicks() <= 8 && b.maxResimulatedTicks() <= 8);
        assertTrue(a.totalRollbacks() > 100 && b.totalRollbacks() > 100, "Rollbacks fanden tatsächlich statt");
        assertTrue(a.currentTick() > FRAMES_10_MIN - 120 && b.currentTick() > FRAMES_10_MIN - 120,
                "Peers laufen flüssig weiter");
        int common = Math.min(hashesA.size(), hashesB.size());
        assertTrue(common > FRAMES_10_MIN - 120, "endgültige Zustände " + common);
        assertEquals(hashesA.subList(0, common), hashesB.subList(0, common), "Peers synchron");
        assertFalse(a.desyncDetected() || b.desyncDetected());
        assertTrue(a.checksumsCompared() > FRAMES_10_MIN / 2, "Hashes wurden über das Netz verglichen");
    }

    @Test
    void configurableInputDelayShiftsLocalInputAndZeroDelayStillBoundsResimulation() {
        for (int delay : new int[] {0, 3}) {
            LoopbackDatagramLink[] wires = LoopbackDatagramLink.pair();
            WorldGame gameA = new WorldGame();
            gameA.recordInputs = true;
            WorldGame gameB = new WorldGame();
            RollbackSession.Config config = new RollbackSession.Config(delay, 8, 8192);
            RollbackSession a = new RollbackSession(gameA,
                    new KagTransport(new SimulatedNetworkLink(wires[0], 5, 0, 60, 0)), 0, config);
            RollbackSession b = new RollbackSession(gameB,
                    new KagTransport(new SimulatedNetworkLink(wires[1], 6, 0, 60, 0)), 1, config);
            for (int frame = 0; frame < 600; frame++) {
                long now = frame * 1000L / 60;
                a.advanceFrame(1000 + frame, now);
                b.advanceFrame(frame % 5, now);
            }
            assertTrue(a.maxResimulatedTicks() <= 8 && b.maxResimulatedTicks() <= 8);
            int[] last = null;
            for (int[] applied : gameA.appliedInputs) {
                if (applied[0] == 100) {
                    last = applied;
                }
            }
            assertEquals(100 - delay + 1000, last[1], "lokaler Input des Frames t wirkt in Tick t + delay");
            assertEquals((100 - delay) % 5, last[2], "Remote-Input nach Rollback korrigiert");
            assertFalse(a.desyncDetected() || b.desyncDetected());
        }
    }

    @Test
    void peerStallsWhenPredictionWindowIsExhausted() {
        LoopbackDatagramLink[] wires = LoopbackDatagramLink.pair();
        RollbackSession a = new RollbackSession(new WorldGame(), new KagTransport(wires[0]), 0,
                RollbackSession.Config.defaults());
        int advanced = 0;
        for (int frame = 0; frame < 20; frame++) {
            if (a.advanceFrame(0, frame * 16L)) {
                advanced++;
            }
        }
        assertEquals(10, advanced, "Input-Delay 2 + 8 Vorhersage-Ticks");
        assertEquals(10, a.stalledFrames());
        assertThrows(IllegalArgumentException.class, () -> new RollbackSession.Config(2, 0, 10));
        assertThrows(IllegalArgumentException.class,
                () -> new RollbackSession(new WorldGame(), new KagTransport(wires[1]), 2,
                        RollbackSession.Config.defaults()));
    }
}
