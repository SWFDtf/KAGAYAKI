package de.swfdtf.core;

import java.util.concurrent.locks.LockSupport;
import java.util.function.LongConsumer;
import java.util.function.LongSupplier;

/**
 * Desktop-{@link FrameDriver}: klassische blockierende Schleife mit optionalem Frame-Pacing ({@code #5427}).
 *
 * <p>Das Pacing arbeitet mit absoluten Deadlines ({@code start + n · frameNanos}), sodass Schlaf-Ungenauigkeiten
 * nicht akkumulieren. Uhr und Schlaffunktion sind injizierbar, damit die Schleife headless und deterministisch
 * testbar ist.</p>
 */
public final class BlockingLoopFrameDriver implements FrameDriver {

    private final LongSupplier clock;
    private final LongConsumer sleeper;
    private final long targetFrameNanos;
    private volatile boolean running;
    private volatile boolean stopRequested;
    private long frames;

    /**
     * Erzeugt einen Treiber auf {@link System#nanoTime()} und {@link LockSupport#parkNanos(long)}.
     *
     * @param targetFrameNanos Ziel-Frame-Dauer ({@code 0} = ungebremst, z. B. bei VSync durch Buffer-Swap)
     */
    public BlockingLoopFrameDriver(long targetFrameNanos) {
        this(System::nanoTime, LockSupport::parkNanos, targetFrameNanos);
    }

    /**
     * Erzeugt einen Treiber mit injizierter Uhr und Schlaffunktion.
     *
     * @param clock            monotone Uhr in Nanosekunden
     * @param sleeper          schläft ungefähr die übergebene Anzahl Nanosekunden
     * @param targetFrameNanos Ziel-Frame-Dauer ({@code 0} = ungebremst)
     */
    public BlockingLoopFrameDriver(LongSupplier clock, LongConsumer sleeper, long targetFrameNanos) {
        if (targetFrameNanos < 0) {
            throw new IllegalArgumentException("targetFrameNanos muss >= 0 sein");
        }
        this.clock = clock;
        this.sleeper = sleeper;
        this.targetFrameNanos = targetFrameNanos;
    }

    @Override
    public void start(FrameCallback callback) {
        if (running) {
            throw new IllegalStateException("Treiber läuft bereits");
        }
        running = true;
        stopRequested = false;
        try {
            long deadline = clock.getAsLong();
            while (!stopRequested) {
                boolean more = callback.onFrame(clock.getAsLong());
                frames++;
                if (!more) {
                    break;
                }
                if (targetFrameNanos > 0) {
                    deadline += targetFrameNanos;
                    long remaining = deadline - clock.getAsLong();
                    if (remaining > 0) {
                        sleeper.accept(remaining);
                    } else if (-remaining > targetFrameNanos) {
                        deadline = clock.getAsLong();
                    }
                }
            }
        } finally {
            running = false;
        }
    }

    @Override
    public void stop() {
        stopRequested = true;
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public long frameCount() {
        return frames;
    }
}
