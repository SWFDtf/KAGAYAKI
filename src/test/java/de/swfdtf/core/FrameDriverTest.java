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
 * Akzeptanztest für {@code #5427}: Dieselbe Szene läuft unter dem blockierenden Desktop-Loop und unter
 * simulierten Host-Treibern ({@code requestAnimationFrame}, {@code CADisplayLink}, {@code Choreographer}) mit
 * identischer Logik-Tick-Anzahl (und identischen Zustands-Hashes) nach 600 Frames.
 */
class FrameDriverTest {

    private static final int FRAMES = 600;
    private static final long VSYNC_NANOS = 16_666_667L;

    /** Kleine deterministische Szene: Partikel mit PRNG-Impulsen. */
    private static final class Scene implements DeterministicGameLoop.Simulation {
        private final double[] x = new double[16];
        private final double[] v = new double[16];

        @Override
        public void step(DeterministicGameLoop.TickContext context) {
            for (int i = 0; i < x.length; i++) {
                v[i] += (context.nextInt(201) - 100) * 0.001;
                x[i] += v[i] * context.tickSeconds();
            }
        }

        @Override
        public byte[] snapshot() {
            ByteBuffer buffer = ByteBuffer.allocate(x.length * 16);
            for (int i = 0; i < x.length; i++) {
                buffer.putDouble(x[i]).putDouble(v[i]);
            }
            return buffer.array();
        }
    }

    private static DeterministicGameLoop newLoop() {
        return DeterministicGameLoop.recording(new Scene(), new FrameClock(60, 8), 5427L, (tick, s) -> { },
                Long.MAX_VALUE);
    }

    @Test
    void desktopLoopAndSimulatedRafProduceIdenticalTickCountsAfter600Frames() {
        DeterministicGameLoop desktopLoop = newLoop();
        FrameStepper desktop = runDesktop(desktopLoop);

        DeterministicGameLoop rafLoop = newLoop();
        FrameStepper raf = FrameStepper.of(rafLoop, FRAMES);
        HostCallbackFrameDriver rafDriver = new HostCallbackFrameDriver();
        rafDriver.start(raf);
        double startMillis = 12_345.678;
        int vsync = 0;
        while (rafDriver.onAnimationFrame(startMillis + vsync * (1000.0 / 60.0))) {
            vsync++;
        }

        assertEquals(FRAMES, desktop.frames());
        assertEquals(FRAMES, raf.frames());
        assertEquals(FRAMES, rafDriver.frameCount());
        assertFalse(rafDriver.isRunning());
        assertEquals(FRAMES - 1, desktop.ticks(), "599 Frame-Intervalle à 1/60 s");
        assertEquals(desktop.ticks(), raf.ticks());
        assertEquals(desktopLoop.tick(), rafLoop.tick());
        assertArrayEquals(desktopLoop.stateHashes(), rafLoop.stateHashes());
    }

    @Test
    void displayLinkAndChoreographerMatchTheDesktopLoop() {
        long desktopTicks = runDesktop(newLoop()).ticks();

        FrameStepper displayLink = FrameStepper.of(newLoop(), FRAMES);
        HostCallbackFrameDriver ios = new HostCallbackFrameDriver();
        ios.start(displayLink);
        for (int k = 0; ios.onDisplayLink(400.25 + k / 60.0); k++) {
            assertTrue(k < FRAMES);
        }

        FrameStepper choreographer = FrameStepper.of(newLoop(), FRAMES);
        HostCallbackFrameDriver android = new HostCallbackFrameDriver();
        android.start(choreographer);
        Random jitter = new Random(1);
        for (int k = 0; android.onChoreographerFrame(9_000_000_000L + k * VSYNC_NANOS + jitter.nextInt(200_000));
             k++) {
            assertTrue(k < FRAMES);
        }

        assertEquals(desktopTicks, displayLink.ticks());
        assertEquals(desktopTicks, choreographer.ticks());
    }

    @Test
    void hostDriverReturnsImmediatelyAndStopsOnRequest() {
        HostCallbackFrameDriver driver = new HostCallbackFrameDriver();
        int[] calls = {0};
        driver.start(ts -> ++calls[0] < 1000);
        assertTrue(driver.isRunning());
        assertThrows(IllegalStateException.class, () -> driver.start(ts -> true));
        assertTrue(driver.onChoreographerFrame(1L));
        driver.stop();
        assertFalse(driver.onChoreographerFrame(2L), "nach stop() keine weiteren Frames");
        assertEquals(1, calls[0]);
    }

    @Test
    void blockingLoopPacesWithAbsoluteDeadlinesAndCanBeStopped() {
        long[] now = {0L};
        BlockingLoopFrameDriver driver = new BlockingLoopFrameDriver(() -> now[0], n -> now[0] += n, VSYNC_NANOS);
        long[] stamps = new long[10];
        driver.start(ts -> {
            stamps[(int) driver.frameCount()] = ts;
            now[0] += 3_000_000L;
            if (driver.frameCount() == 9) {
                driver.stop();
            }
            return true;
        });
        assertEquals(10, driver.frameCount());
        assertFalse(driver.isRunning());
        assertEquals(9 * VSYNC_NANOS, stamps[9] - stamps[0], "keine Drift durch Frame-Arbeit");
    }

    @Test
    void frameStepperDrivesFrameClockTicksAndRender() {
        long[] ticks = {0};
        int[] renders = {0};
        FrameStepper stepper = FrameStepper.of(new FrameClock(60, 4), new FrameStepper.Listener() {
            @Override
            public void tick(long tickIndex, double tickSeconds) {
                assertEquals(ticks[0]++, tickIndex);
            }

            @Override
            public void render(double alpha) {
                renders[0]++;
            }
        }, 3);
        assertTrue(stepper.onFrame(100L));
        assertTrue(stepper.onFrame(100L + 2 * VSYNC_NANOS));
        assertFalse(stepper.onFrame(50L), "rückläufiger Zeitstempel zählt als Delta 0; maxFrames erreicht");
        assertEquals(2, stepper.ticks());
        assertEquals(3, renders[0]);
    }

    /** Desktop: blockierende Schleife mit simulierter Uhr, 4 ms Frame-Arbeit und 0–1,5 ms Schlaf-Jitter. */
    private static FrameStepper runDesktop(DeterministicGameLoop loop) {
        long[] now = {77_000_000L};
        Random jitter = new Random(42);
        BlockingLoopFrameDriver driver = new BlockingLoopFrameDriver(() -> now[0],
                sleep -> now[0] += sleep + jitter.nextInt(1_500_000), VSYNC_NANOS);
        FrameStepper stepper = FrameStepper.of(loop, FRAMES);
        driver.start(ts -> {
            boolean more = stepper.onFrame(ts);
            now[0] += 4_000_000L;
            return more;
        });
        assertEquals(FRAMES, driver.frameCount());
        return stepper;
    }
}
