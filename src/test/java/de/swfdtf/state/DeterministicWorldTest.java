package de.swfdtf.state;

import de.swfdtf.math.FixedPoint;
import de.swfdtf.math.SplitMix64;
import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5023}: zwei JVMs mit identischem Input-Tape erzeugen nach 100 000 Ticks identische
 * Zustands-Hashes. Die Szene nutzt Festkomma-Physik, geseedeten Zufall, Spawns/Despawns und mehrere Systeme.
 */
class DeterministicWorldTest {

    static final int TICKS = 100_000;
    static final long SEED = 0x5023L;
    private static final int BOUND = FixedPoint.fromInt(1000);

    /** Baut die Testszene (Spieler, 120 NPCs, vier Systeme). */
    static DeterministicWorld scene(long seed) {
        DeterministicWorld world = new DeterministicWorld(seed, 256);
        world.spawn(0, 0, 0, 0, 0);
        for (int i = 0; i < 120; i++) {
            spawnNpc(world);
        }
        world.addSystem((w, tick, input) -> {
            int step = FixedPoint.ratio(1, 8);
            int ax = ((input & 1) != 0 ? step : 0) - ((input & 2) != 0 ? step : 0);
            int ay = ((input & 4) != 0 ? step : 0) - ((input & 8) != 0 ? step : 0);
            int drag = FixedPoint.ratio(15, 16);
            w.setVelocity(0, FixedPoint.mul(w.vx(0) + ax, drag), FixedPoint.mul(w.vy(0) + ay, drag));
        });
        world.addSystem((w, tick, input) -> {
            if (tick % 16 != 0) {
                return;
            }
            for (int id = w.nextAlive(1); id >= 0; id = w.nextAlive(id + 1)) {
                int dx = FixedPoint.sub(w.x(0), w.x(id));
                int dy = FixedPoint.sub(w.y(0), w.y(id));
                int dist = FixedPoint.sqrt(FixedPoint.add(FixedPoint.mul(dx >> 4, dx >> 4),
                        FixedPoint.mul(dy >> 4, dy >> 4))) << 4;
                int jitter = w.nextInt(FixedPoint.ONE) - FixedPoint.HALF;
                int speed = FixedPoint.ratio(1, 4);
                int vx = jitter;
                int vy = jitter;
                if (dist != 0) {
                    vx = FixedPoint.add(FixedPoint.mul(FixedPoint.div(dx, dist), speed), jitter / 8);
                    vy = FixedPoint.add(FixedPoint.mul(FixedPoint.div(dy, dist), speed), jitter / 8);
                }
                w.setVelocity(id, (w.data(id) & 1) == 0 ? vx : -vx, vy);
            }
        });
        world.addSystem((w, tick, input) -> {
            for (int id = w.nextAlive(0); id >= 0; id = w.nextAlive(id + 1)) {
                int x = FixedPoint.add(w.x(id), w.vx(id));
                int y = FixedPoint.add(w.y(id), w.vy(id));
                int vx = w.vx(id);
                int vy = w.vy(id);
                if (x > BOUND || x < -BOUND) {
                    vx = -vx;
                    x = FixedPoint.clamp(x, -BOUND, BOUND);
                }
                if (y > BOUND || y < -BOUND) {
                    vy = -vy;
                    y = FixedPoint.clamp(y, -BOUND, BOUND);
                }
                w.setPosition(id, x, y);
                w.setVelocity(id, vx, vy);
            }
        });
        world.addSystem((w, tick, input) -> {
            int radius = FixedPoint.fromInt(24);
            for (int id = w.nextAlive(1); id >= 0; id = w.nextAlive(id + 1)) {
                if (Math.abs(w.x(id) - w.x(0)) < radius && Math.abs(w.y(id) - w.y(0)) < radius) {
                    w.setData(0, w.data(0) + 1);
                    w.despawn(id);
                }
            }
            while (w.entityCount() < 100) {
                spawnNpc(w);
            }
        });
        return world;
    }

    private static void spawnNpc(DeterministicWorld w) {
        int x = w.nextInt(2 * BOUND) - BOUND;
        int y = w.nextInt(2 * BOUND) - BOUND;
        w.spawn(x, y, 0, 0, w.nextInt(1 << 20));
    }

    /** Input-Tape: Richtungsbits, die sich zufällig alle paar Ticks ändern. */
    static long[] tape(long seed, int ticks) {
        SplitMix64 random = new SplitMix64(seed);
        long[] tape = new long[ticks];
        long current = 0;
        for (int i = 0; i < ticks; i++) {
            long r = random.nextLong();
            if ((r & 7) == 0) {
                current = (r >>> 8) & 15;
            }
            tape[i] = current;
        }
        return tape;
    }

    static long runScene() {
        DeterministicWorld world = scene(SEED);
        world.run(tape(SEED ^ 0xABCDL, TICKS));
        return world.stateHash();
    }

    /**
     * Einstieg der zweiten JVM: gibt den Zustands-Hash nach 100 000 Ticks aus.
     *
     * @param args ignoriert
     */
    public static void main(String[] args) {
        System.out.println("HASH " + Long.toHexString(runScene()));
    }

    @Test
    void twoJvmsWithIdenticalInputTapeProduceIdenticalStateHashAfter100kTicks() throws Exception {
        long local = runScene();
        assertEquals(local, runScene(), "Gleiche JVM, zweiter Lauf");
        String java = ProcessHandle.current().info().command().orElse("java");
        List<List<String>> variants = List.of(
                List.of("-XX:+UseSerialGC", "-XX:TieredStopAtLevel=1", "-XX:ActiveProcessorCount=1"),
                List.of("-XX:+UseParallelGC", "-Xmx96m", "-Duser.language=tr", "-Duser.timezone=Asia/Kathmandu"));
        for (List<String> flags : variants) {
            List<String> command = new ArrayList<>();
            command.add(java);
            command.addAll(flags);
            command.add("-cp");
            command.add(System.getProperty("java.class.path"));
            command.add(DeterministicWorldTest.class.getName());
            Process process = new ProcessBuilder(command).redirectErrorStream(true).start();
            assertTrue(process.waitFor(120, TimeUnit.SECONDS), "Zweite JVM hängt");
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8).trim();
            assertEquals(0, process.exitValue(), output);
            String last = output.lines().reduce((a, b) -> b).orElse("");
            assertEquals("HASH " + Long.toHexString(local), last, "JVM " + flags + ": " + output);
        }
    }

    @Test
    void differentInputTapeChangesHashAndSnapshotRestoresExactState() {
        DeterministicWorld a = scene(SEED);
        DeterministicWorld b = scene(SEED);
        long[] tapeA = tape(1, 2000);
        long[] tapeB = tapeA.clone();
        tapeB[1500] ^= 1;
        a.run(tapeA);
        b.run(tapeB);
        assertNotEquals(a.stateHash(), b.stateHash());

        DeterministicWorld c = scene(SEED);
        c.run(tape(1, 1000));
        ByteBuffer snap = ByteBuffer.allocate(c.serializedSize());
        c.writeTo(snap);
        snap.flip();
        long[] rest = new long[1000];
        System.arraycopy(tapeA, 1000, rest, 0, 1000);
        c.run(rest);
        assertEquals(a.stateHash(), c.stateHash());

        DeterministicWorld d = scene(SEED);
        d.readFrom(snap);
        assertEquals(1000, d.tick());
        d.run(rest);
        assertEquals(a.stateHash(), d.stateHash());
        assertTrue(a.data(0) >= 0);
    }

    @Test
    void stableIterationAndLowestFreeSlotReuse() {
        DeterministicWorld w = new DeterministicWorld(7, 4);
        assertEquals(0, w.spawn(0, 0, 0, 0, 10));
        assertEquals(1, w.spawn(0, 0, 0, 0, 11));
        assertEquals(2, w.spawn(0, 0, 0, 0, 12));
        assertTrue(w.despawn(1));
        assertEquals(1, w.spawn(0, 0, 0, 0, 13));
        assertEquals(3, w.spawn(0, 0, 0, 0, 14));
        assertEquals(-1, w.spawn(0, 0, 0, 0, 15));
        List<Integer> order = new ArrayList<>();
        for (int id = w.nextAlive(0); id >= 0; id = w.nextAlive(id + 1)) {
            order.add(w.data(id));
        }
        assertEquals(List.of(10, 13, 12, 14), order);
        assertThrows(IllegalArgumentException.class, () -> new DeterministicWorld(1, 0));
        ByteBuffer wrong = ByteBuffer.allocate(64).putInt(0x1234);
        wrong.flip();
        assertThrows(IllegalArgumentException.class, () -> w.readFrom(wrong));
    }

    @Test
    void fixedPointArithmeticIsExact() {
        assertEquals(FixedPoint.fromInt(6), FixedPoint.mul(FixedPoint.fromInt(2), FixedPoint.fromInt(3)));
        assertEquals(FixedPoint.HALF, FixedPoint.div(FixedPoint.ONE, FixedPoint.fromInt(2)));
        assertEquals(FixedPoint.fromInt(3), FixedPoint.sqrt(FixedPoint.fromInt(9)));
        assertEquals(92681, FixedPoint.sqrt(FixedPoint.fromInt(2)));
        assertEquals(0, FixedPoint.sqrt(-5));
        assertEquals(Integer.MAX_VALUE, FixedPoint.mul(Integer.MAX_VALUE, Integer.MAX_VALUE));
        assertEquals(Integer.MIN_VALUE, FixedPoint.add(Integer.MIN_VALUE, -1));
        assertEquals(-1, FixedPoint.toIntFloor(-FixedPoint.HALF));
        assertEquals(0.25, FixedPoint.toDouble(FixedPoint.ratio(1, 4)));
        assertThrows(ArithmeticException.class, () -> FixedPoint.div(1, 0));
        for (int v = 0; v < 1 << 20; v += 977) {
            int r = FixedPoint.sqrt(v);
            long sq = (long) r * r;
            long n = (long) v << 16;
            assertTrue(sq <= n && (long) (r + 1) * (r + 1) > n, "sqrt " + v);
        }
    }
}
