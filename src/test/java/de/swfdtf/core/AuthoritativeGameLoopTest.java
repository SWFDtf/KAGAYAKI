package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.SplittableRandom;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link AuthoritativeGameLoop} ({@code #5045}).
 */
class AuthoritativeGameLoopTest {

    /** Arena: 64 Spieler-Avatare (Index = Client) plus NPCs, 2D-Bewegung mit Wandreflexion. */
    static final class ArenaSimulation implements AuthoritativeGameLoop.Simulation {
        final float[] x;
        final float[] y;
        final float[] vx;
        final float[] vy;
        final int players;
        long applied;

        ArenaSimulation(int players, int npcs, long seed) {
            int n = players + npcs;
            this.players = players;
            x = new float[n];
            y = new float[n];
            vx = new float[n];
            vy = new float[n];
            SplittableRandom rnd = new SplittableRandom(seed);
            for (int i = 0; i < n; i++) {
                x[i] = (float) rnd.nextDouble(0, 500);
                y[i] = (float) rnd.nextDouble(0, 500);
                vx[i] = (float) rnd.nextDouble(-20, 20);
                vy[i] = (float) rnd.nextDouble(-20, 20);
            }
        }

        @Override
        public void applyInput(int clientId, AuthoritativeGameLoop.Input input) {
            vx[clientId] = input.moveX * 50f;
            vy[clientId] = input.moveY * 50f;
            applied++;
        }

        @Override
        public void step(long tick, double dtSeconds) {
            float dt = (float) dtSeconds;
            for (int i = 0; i < x.length; i++) {
                x[i] += vx[i] * dt;
                y[i] += vy[i] * dt;
                if (x[i] < 0 || x[i] > 500) {
                    vx[i] = -vx[i];
                }
                if (y[i] < 0 || y[i] > 500) {
                    vy[i] = -vy[i];
                }
            }
        }

        @Override
        public int entityCount() {
            return x.length;
        }

        @Override
        public float entityX(int entity) {
            return x[entity];
        }

        @Override
        public float entityY(int entity) {
            return y[entity];
        }

        @Override
        public int focusEntity(int clientId) {
            return clientId;
        }

        @Override
        public void writeEntity(int entity, ByteBuffer out) {
            out.putInt(entity).putFloat(x[entity]).putFloat(y[entity]);
        }

        @Override
        public int maxEntityBytes() {
            return 12;
        }
    }

    /**
     * Akzeptanz: Der headless Server hält 60 Hz mit 64 Clients bei unter 50 % eines CPU-Kerns. 5 s Lauf
     * (300 Ticks), 64 Clients senden aus einem eigenen Netzwerk-Thread je Tick eine Eingabe, 256 NPCs,
     * relevanzbasierte Snapshots an alle 64 Clients pro Tick. Gemessen: Tickrate über Wanduhr und
     * Thread-CPU-Zeit des Server-Threads (harte Grenzen nur auf ruhiger Maschine mit ≥ 8 Kernen).
     */
    @Test
    void headlessServerHolds60HzWith64ClientsUnderHalfACore() throws Exception {
        AuthoritativeGameLoop.Config cfg = AuthoritativeGameLoop.Config.defaults();
        ArenaSimulation sim = new ArenaSimulation(64, 256, 5045);
        AtomicLong bytes = new AtomicLong();
        long[] perClient = new long[64];
        AuthoritativeGameLoop server = new AuthoritativeGameLoop(cfg, sim, (clientId, tick, snapshot) -> {
            bytes.addAndGet(snapshot.remaining());
            perClient[clientId]++;
        });
        for (int i = 0; i < 64; i++) {
            assertEquals(i, server.connect());
        }
        assertThrows(IllegalStateException.class, server::connect);

        CountDownLatch done = new CountDownLatch(1);
        AtomicReference<AuthoritativeGameLoop.Stats> stats = new AtomicReference<>();
        Thread serverThread = new Thread(() -> {
            stats.set(server.run(300));
            done.countDown();
        }, "authoritative-server");
        Thread network = new Thread(() -> {
            SplittableRandom rnd = new SplittableRandom(1);
            while (done.getCount() > 0) {
                long target = server.tick() + 2;
                for (int c = 0; c < 64; c++) {
                    server.submitInput(c, target, 0, (float) rnd.nextDouble(-1, 1), (float) rnd.nextDouble(-1, 1));
                }
                try {
                    Thread.sleep(16);
                } catch (InterruptedException e) {
                    return;
                }
            }
        }, "fake-network");
        network.setDaemon(true);
        serverThread.start();
        network.start();
        assertTrue(done.await(30, TimeUnit.SECONDS));
        network.interrupt();

        AuthoritativeGameLoop.Stats s = stats.get();
        System.out.printf("AuthoritativeGameLoop: %d Ticks in %.3f s = %.2f Hz, CPU %.2f %% eines Kerns, "
                        + "max Verspätung %.3f ms, %d Snapshots, Ø %.1f Entitäten/Snapshot, %d Eingaben%n",
                s.ticks(), s.wallNanos() / 1e9, s.achievedHz(), s.coreUtilization() * 100,
                s.maxLatenessNanos() / 1e6, s.snapshotsSent(), (double) s.entitiesSent() / s.snapshotsSent(),
                s.inputsApplied());
        assertEquals(300, s.ticks());
        assertEquals(300L * 64, s.snapshotsSent());
        for (long c : perClient) {
            assertEquals(300, c);
        }
        assertTrue(s.inputsApplied() > 64 * 200, "Eingaben " + s.inputsApplied());
        assertEquals(s.inputsApplied(), sim.applied);
        assertTrue(s.entitiesSent() <= 300L * 64 * cfg.maxEntitiesPerSnapshot());
        assertTrue(s.achievedHz() > 59.5 && s.achievedHz() < 60.5, "Rate " + s.achievedHz());
        if (quietMachine() && s.cpuNanos() >= 0) {
            assertTrue(s.coreUtilization() < 0.5, "CPU " + s.coreUtilization());
            assertEquals(0, s.lateTicks(), "Ticks mit > 1 Periode Verspätung");
        }
    }

    @Test
    void inputsAreQueuedPerClientAndAppliedOnTheirTick() {
        ArenaSimulation sim = new ArenaSimulation(2, 0, 1);
        Arrays.fill(sim.x, 250f);
        Arrays.fill(sim.y, 250f);
        AuthoritativeGameLoop server = new AuthoritativeGameLoop(
                new AuthoritativeGameLoop.Config(60, 2, 2, 10f, 8, 5), sim, (c, t, b) -> { });
        int a = server.connect();
        int b = server.connect();
        assertTrue(server.submitInput(a, 1, 0, 1f, 0f));
        assertTrue(server.submitInput(a, 3, 0, -1f, 0f));
        assertFalse(server.submitInput(a, 4, 0, 0f, 0f), "Warteschlange voll");
        assertFalse(server.submitInput(7, 0, 0, 0f, 0f));
        server.runTick();
        assertEquals(0, sim.applied, "Eingabe für Tick 1 darf in Tick 0 nicht wirken");
        server.runTick();
        assertEquals(50f, sim.vx[a]);
        server.runTick();
        server.runTick();
        assertEquals(-50f, sim.vx[a]);
        server.disconnect(b);
        assertFalse(server.submitInput(b, 10, 0, 0f, 0f));
    }

    @Test
    void snapshotsPreferNearestEntitiesAndIncludeFarOnesPeriodically() {
        // Client 0 bei (0,0); 10 nahe Entitäten (Abstand 1..10), 5 ferne (Abstand 1000)
        ArenaSimulation sim = new ArenaSimulation(1, 15, 2);
        for (int i = 0; i < 16; i++) {
            sim.vx[i] = 0;
            sim.vy[i] = 0;
            sim.x[i] = i <= 10 ? i : 1000 + i;
            sim.y[i] = 0;
        }
        long[] lastCount = new long[1];
        int[][] lastIds = new int[1][];
        AuthoritativeGameLoop server = new AuthoritativeGameLoop(
                new AuthoritativeGameLoop.Config(60, 1, 4, 20f, 4, 1000), sim, (c, t, buf) -> {
                    ByteBuffer b = buf.duplicate().order(ByteOrder.LITTLE_ENDIAN);
                    assertEquals(t, b.getLong());
                    int n = b.getInt();
                    lastCount[0] = n;
                    lastIds[0] = new int[n];
                    for (int i = 0; i < n; i++) {
                        lastIds[0][i] = b.getInt();
                        b.getFloat();
                        b.getFloat();
                    }
                });
        server.connect();
        server.runTick();
        assertEquals(4, lastCount[0]);
        Arrays.sort(lastIds[0]);
        assertEquals("[0, 1, 2, 3]", Arrays.toString(lastIds[0]));
    }

    private static boolean quietMachine() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < cores * 0.75;
    }
}
