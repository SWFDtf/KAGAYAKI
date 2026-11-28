package de.swfdtf.core;

import org.junit.jupiter.api.Test;

import java.nio.ByteBuffer;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link Xxh3}, {@link FrameClock}, {@link InputReplayStream} und {@link DeterministicGameLoop}
 * ({@code #2227}).
 */
class DeterministicFrameClockReplayTest {

    private static final int TICKS = 10_000;
    private static final long PRIME64 = -7046029288634856819L;

    /** Kleine deterministische Spiellogik mit Bewegung, Choices und PRNG-Spawns. */
    private static final class ArenaSimulation implements DeterministicGameLoop.Simulation {
        private double x;
        private double y;
        private double vx;
        private double vy;
        private long score;
        private int route;
        private int spawns;
        private final ByteBuffer buffer = ByteBuffer.allocate(64);

        @Override
        public void step(DeterministicGameLoop.TickContext context) {
            for (InputReplayStream.Event input : context.inputs()) {
                switch (input.action()) {
                    case 0 -> vx = input.inputValue() * 0.75;
                    case 1 -> vy = input.inputValue() * 0.5;
                    default -> score += input.inputValue();
                }
            }
            if (context.choice() >= 0) {
                route = route * 31 + context.choice();
            }
            double dt = context.tickSeconds();
            x += vx * dt;
            y += vy * dt - 9.81 * dt * dt;
            if (context.tick() % 17 == 0) {
                spawns += context.nextInt(5);
                score ^= context.nextLong();
            }
        }

        @Override
        public byte[] snapshot() {
            buffer.clear();
            buffer.putDouble(x).putDouble(y).putDouble(vx).putDouble(vy).putLong(score).putInt(route).putInt(spawns);
            return buffer.array();
        }
    }

    private static DeterministicGameLoop.LiveInput liveInput(long seed) {
        Random random = new Random(seed);
        return (tick, stream) -> {
            if (random.nextInt(4) == 0) {
                stream.recordInput(tick, random.nextInt(3), random.nextInt(21) - 10);
            }
            if (random.nextInt(250) == 0) {
                stream.recordChoice(tick, random.nextInt(4));
            }
        };
    }

    private static long[] replay(InputReplayStream stream, long[] frameNanos) {
        DeterministicGameLoop loop = DeterministicGameLoop.replaying(new ArenaSimulation(), new FrameClock(60, 8),
                stream);
        int frame = 0;
        while (!loop.finished()) {
            loop.runFrame(frameNanos[frame++ % frameNanos.length]);
        }
        return loop.stateHashes();
    }

    /** XXH3-64 gegen die offiziellen {@code xsum_sanity_check}-Vektoren (Seed 0 und PRIME64). */
    @Test
    void xxh3MatchesReferenceSanityVectors() {
        byte[] buffer = new byte[2367];
        long gen = 2654435761L;
        for (int i = 0; i < buffer.length; i++) {
            buffer[i] = (byte) (gen >>> 56);
            gen *= PRIME64;
        }
        long[][] vectors = {
            {0, 0x2D06800538D394C2L, 0xA8A6B918B2F0364AL},
            {1, 0xC44BDFF4074EECDBL, 0x032BE332DD766EF8L},
            {6, 0x27B56A84CD2D7325L, 0x84589C116AB59AB9L},
            {12, 0xA713DAF0DFBB77E7L, 0xE7303E1B2336DE0EL},
            {24, 0xA3FE70BF9D3510EBL, 0x850E80FC35BDD690L},
            {48, 0x397DA259ECBA1F11L, 0xADC2CBAA44ACC616L},
            {80, 0xBCDEFBBB2C47C90AL, 0xC6DD0CB699532E73L},
            {195, 0xCD94217EE362EC3AL, 0xBA68003D370CB3D9L},
            {403, 0xCDEB804D65C6DEA4L, 0x6259F6ECFD6443FDL},
            {512, 0x617E49599013CB6BL, 0x3CE457DE14C27708L},
            {2048, 0xDD59E2C3A5F038E0L, 0x66F81670669ABABCL},
            {2240, 0x6E73A90539CF2948L, 0x757BA8487D1B5247L},
            {2367, 0xCB37AEB9E5D361EDL, 0xD2DB3415B942B42AL},
        };
        for (long[] v : vectors) {
            int len = (int) v[0];
            assertEquals(v[1], Xxh3.hash64(buffer, 0, len, 0L), "len " + len + " seed 0");
            assertEquals(v[2], Xxh3.hash64(buffer, 0, len, PRIME64), "len " + len + " seed PRIME64");
        }
    }

    /**
     * Akzeptanz {@code #2227}: zweimaliges Abspielen eines aufgezeichneten 10.000-Tick-Inputs liefert unter
     * 30 FPS und 240 FPS (plus variabler Framerate) bit-identische XXH3-64-State-Hashes je Tick.
     */
    @Test
    void replayingTenThousandTicksIsBitIdenticalAcross30And240Fps() {
        DeterministicGameLoop recorder = DeterministicGameLoop.recording(new ArenaSimulation(), new FrameClock(60, 8),
                0xC0FFEEL, liveInput(99), TICKS);
        Random jitter = new Random(3);
        while (!recorder.finished()) {
            recorder.runFrame(8_000_000L + jitter.nextInt(30_000_000));
        }
        long[] recorded = recorder.stateHashes();
        assertEquals(TICKS, recorded.length);
        InputReplayStream stream = InputReplayStream.fromBytes(recorder.stream().toBytes());
        assertEquals(TICKS, stream.tickCount());
        assertEquals(recorder.stream().events(), stream.events());

        long[] at30 = replay(stream, new long[] {33_333_333L});
        long[] at240 = replay(stream, new long[] {4_166_667L});
        long[] variable = replay(stream, new long[] {1_000_000L, 50_000_000L, 16_666_667L, 7_000_000L});
        assertArrayEquals(recorded, at30);
        assertArrayEquals(at30, at240);
        assertArrayEquals(at30, variable);
        assertTrue(stream.events().stream().anyMatch(e -> e.kind() == InputReplayStream.Kind.RANDOM));
        assertTrue(stream.events().stream().anyMatch(e -> e.kind() == InputReplayStream.Kind.CHOICE));

        DeterministicGameLoop other = DeterministicGameLoop.recording(new ArenaSimulation(), new FrameClock(60, 8),
                0xC0FFEEL, liveInput(100), TICKS);
        while (!other.finished()) {
            other.runFrame(16_666_667L);
        }
        assertFalse(java.util.Arrays.equals(recorded, other.stateHashes()), "anderer Input -> andere Hashes");
    }

    @Test
    void frameClockDecouplesTicksFromFrameRate() {
        FrameClock at30 = new FrameClock(60, 8);
        FrameClock at240 = new FrameClock(60, 8);
        for (int i = 0; i < 30; i++) {
            at30.advance(1_000_000_000L / 30);
        }
        for (int i = 0; i < 240; i++) {
            at240.advance(1_000_000_000L / 240);
        }
        assertEquals(60, at30.tickCount() + (at30.alpha() > 0.99 ? 1 : 0));
        assertEquals(60, at240.tickCount() + (at240.alpha() > 0.99 ? 1 : 0));
        FrameClock capped = new FrameClock(60, 4);
        assertEquals(4, capped.advance(1_000_000_000L));
        assertEquals(56, capped.droppedTicks());
    }

    @Test
    void replayDetectsDesyncWhenLogicDiverges() {
        InputReplayStream stream = new InputReplayStream(1L);
        stream.recordRandom(0, 12345L);
        stream.completeTick(0);
        DeterministicGameLoop.Simulation consumesRandom = new DeterministicGameLoop.Simulation() {
            @Override
            public void step(DeterministicGameLoop.TickContext context) {
                context.nextLong();
            }

            @Override
            public byte[] snapshot() {
                return new byte[0];
            }
        };
        DeterministicGameLoop loop = DeterministicGameLoop.replaying(consumesRandom, new FrameClock(60, 8), stream);
        assertThrows(IllegalStateException.class, () -> loop.runFrame(20_000_000L));
    }
}
