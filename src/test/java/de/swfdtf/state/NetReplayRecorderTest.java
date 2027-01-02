package de.swfdtf.state;

import de.swfdtf.math.FixedPoint;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5064}: Replay einer 20-minütigen Partie (72 000 Ticks bei 60 Hz) aus einer
 * {@code .kagreplay}-Datei endet mit bitidentischem Zustands-Hash.
 */
class NetReplayRecorderTest {

    private static final int TWENTY_MINUTES_60HZ = 20 * 60 * 60;

    private static DeterministicWorld createMatchWorld(long seed) {
        DeterministicWorld world = new DeterministicWorld(seed, 16);
        world.spawn(FixedPoint.fromInt(-5), 0, 0, 0, 100);
        world.spawn(FixedPoint.fromInt(5), 0, 0, 0, 100);
        for (int i = 0; i < 6; i++) {
            world.spawn(FixedPoint.fromInt(i * 3 - 8), FixedPoint.fromInt(i - 2), 0, 0, i);
        }
        world.addSystem((w, tick, packedInput) -> {
            int p0 = (int) (packedInput & 0xFFFFL);
            int p1 = (int) ((packedInput >>> 16) & 0xFFFFL);
            int step = FixedPoint.ratio(1, 4);
            w.setPosition(0, FixedPoint.add(w.x(0), ((p0 & 1) - ((p0 >> 1) & 1)) * step),
                    FixedPoint.add(w.y(0), (((p0 >> 2) & 1) - ((p0 >> 3) & 1)) * step));
            w.setPosition(1, FixedPoint.add(w.x(1), ((p1 & 1) - ((p1 >> 1) & 1)) * step),
                    FixedPoint.add(w.y(1), (((p1 >> 2) & 1) - ((p1 >> 3) & 1)) * step));
            if ((tick & 31L) == 0L) {
                int target = 2 + (int) ((tick >>> 5) % 6);
                w.setData(target, w.data(target) + w.nextInt(11) - 5);
            }
        });
        return world;
    }

    @Test
    void twentyMinuteMatchReplayEndsWithIdenticalStateHash(@TempDir Path tempDir) throws IOException {
        long seed = 0x5064CAFEBABEL;
        DeterministicWorld liveWorld = createMatchWorld(seed);
        NetReplayRecorder recorder = new NetReplayRecorder(seed, 2, 60);
        int[] inputs = new int[2];

        for (int tick = 0; tick < TWENTY_MINUTES_60HZ; tick++) {
            // Menschlich wirkende Eingaben: Richtung ändert sich etwa alle 12–18 Ticks
            inputs[0] = ((tick / 12) * 7 + (tick / 97)) & 15;
            inputs[1] = ((tick / 15) * 11 + (tick / 131)) & 15;
            recorder.recordConfirmedTick(tick, inputs);
            long packed = (inputs[0] & 0xFFFFL) | ((inputs[1] & 0xFFFFL) << 16);
            liveWorld.step(packed);
        }
        long liveHash = liveWorld.stateHash();
        recorder.setExpectedFinalHash(liveHash);

        Path replayFile = tempDir.resolve("match_20min" + NetReplayRecorder.FILE_EXTENSION);
        recorder.writeTo(replayFile);

        NetReplayRecorder.ReplayData loaded = NetReplayRecorder.readFrom(replayFile);
        assertEquals(seed, loaded.header().seed());
        assertEquals(2, loaded.header().playerCount());
        assertEquals(60, loaded.header().tickRateHz());
        assertEquals(TWENTY_MINUTES_60HZ, loaded.header().totalTicks());
        assertEquals(liveHash, loaded.header().expectedFinalHash());
        assertTrue(loaded.runCount() < TWENTY_MINUTES_60HZ / 4, "RLE muss 20-Minuten-Replay kompakt halten");

        DeterministicWorld replayWorld = createMatchWorld(loaded.header().seed());
        long replayHash = loaded.replayAndHash((tick, in) -> {
            long packed = (in[0] & 0xFFFFL) | ((in[1] & 0xFFFFL) << 16);
            replayWorld.step(packed);
        }, replayWorld::stateHash);

        assertEquals(TWENTY_MINUTES_60HZ, replayWorld.tick());
        assertEquals(liveHash, replayHash, "20-Minuten-Replay muss exakt denselben Zustands-Hash erzeugen");
    }

    @Test
    void detectsCorruptionAndNonSequentialTicks() {
        NetReplayRecorder recorder = new NetReplayRecorder(1L, 2, 60);
        recorder.recordConfirmedTick(0L, new int[] {1, 2});
        assertThrows(IllegalArgumentException.class, () -> recorder.recordConfirmedTick(2L, new int[] {1, 2}));
        assertThrows(IllegalArgumentException.class, () -> recorder.recordConfirmedTick(1L, new int[] {1}));

        byte[] bytes = recorder.toBytes();
        bytes[10] ^= 0x55; // Bitflip im Body/Header
        assertThrows(IllegalArgumentException.class, () -> NetReplayRecorder.fromBytes(bytes));
    }
}
