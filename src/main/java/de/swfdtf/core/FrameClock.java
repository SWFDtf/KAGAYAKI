package de.swfdtf.core;

/**
 * Deterministische Logik-Uhr, die die Simulationsschrittweite von der Render-Framerate entkoppelt
 * ({@code #2227}).
 *
 * <p>Der Akkumulator rechnet exakt ganzzahlig in Einheiten von {@code Nanosekunden × Tickrate}; dadurch gibt es
 * keine Rundungsdrift, und die Anzahl ausgeführter Ticks hängt nur von der aufsummierten Echtzeit ab. Pro Frame
 * werden höchstens {@code maxTicksPerFrame} Ticks ausgeführt (Spiral-of-Death-Schutz); überzählige Ticks werden
 * verworfen und in {@link #droppedTicks()} gezählt.</p>
 */
public final class FrameClock {

    private static final long NANOS_PER_SECOND = 1_000_000_000L;

    private final int ticksPerSecond;
    private final int maxTicksPerFrame;
    private long accumulator;
    private long tickCount;
    private long droppedTicks;

    /**
     * Erzeugt eine Uhr.
     *
     * @param ticksPerSecond   Logik-Tickrate (z. B. 60)
     * @param maxTicksPerFrame maximale Ticks pro Frame (mindestens 1)
     */
    public FrameClock(int ticksPerSecond, int maxTicksPerFrame) {
        if (ticksPerSecond <= 0 || maxTicksPerFrame <= 0) {
            throw new IllegalArgumentException("Tickrate und Max-Ticks müssen > 0 sein");
        }
        this.ticksPerSecond = ticksPerSecond;
        this.maxTicksPerFrame = maxTicksPerFrame;
    }

    /**
     * Schreibt die Echtzeit eines Render-Frames gut und liefert die Anzahl auszuführender Logik-Ticks.
     *
     * @param frameNanos Frame-Dauer in Nanosekunden (negativ wird als 0 behandelt)
     * @return Anzahl fälliger Ticks ({@code 0..maxTicksPerFrame})
     */
    public int advance(long frameNanos) {
        accumulator += Math.max(0L, frameNanos) * ticksPerSecond;
        long due = accumulator / NANOS_PER_SECOND;
        accumulator -= due * NANOS_PER_SECOND;
        long run = Math.min(due, maxTicksPerFrame);
        droppedTicks += due - run;
        tickCount += run;
        return (int) run;
    }

    /**
     * Interpolationsfaktor zwischen letztem und nächstem Tick für das Rendering.
     *
     * @return Wert in {@code [0, 1)}
     */
    public double alpha() {
        return accumulator / (double) NANOS_PER_SECOND;
    }

    /**
     * Feste Logik-Schrittweite in Sekunden.
     *
     * @return {@code 1 / ticksPerSecond}
     */
    public double tickSeconds() {
        return 1.0 / ticksPerSecond;
    }

    /**
     * Logik-Tickrate.
     *
     * @return Ticks pro Sekunde
     */
    public int ticksPerSecond() {
        return ticksPerSecond;
    }

    /**
     * Anzahl bisher freigegebener Ticks.
     *
     * @return Tick-Zähler
     */
    public long tickCount() {
        return tickCount;
    }

    /**
     * Anzahl wegen {@code maxTicksPerFrame} verworfener Ticks.
     *
     * @return verworfene Ticks
     */
    public long droppedTicks() {
        return droppedTicks;
    }

    /** Setzt Akkumulator und Zähler zurück. */
    public void reset() {
        accumulator = 0L;
        tickCount = 0L;
        droppedTicks = 0L;
    }
}
