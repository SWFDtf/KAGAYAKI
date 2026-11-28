package de.swfdtf.core;

import java.util.function.LongToIntFunction;

/**
 * Treiberunabhängiger Frame-Rückruf ({@code #5427}): wandelt Frame-Zeitstempel in Frame-Deltas um und gibt sie an
 * eine Logik-Uhr weiter ({@link FrameClock} bzw. {@link DeterministicGameLoop}).
 *
 * <p>Der erste Frame legt die Zeitbasis fest und schreibt nur einen Phasenversatz gut (standardmäßig eine halbe
 * Tick-Dauer). Dadurch liegen die Tick-Grenzen mittig zwischen VSync-Zeitpunkten: Host-Zeitstempel, die exakt auf
 * {@code k/60 s} liegen ({@code requestAnimationFrame}) oder um Nanosekunden gerundet sind, ergeben dieselbe
 * Tick-Anzahl wie eine gejitterte Desktop-Schleife. Rückläufige Zeitstempel werden als Delta 0 behandelt. Nach
 * {@code maxFrames} Frames fordert der Stepper keine weiteren Frames an.</p>
 */
public final class FrameStepper implements FrameDriver.FrameCallback {

    /** Logik- und Render-Rückrufe für {@link #of(FrameClock, Listener, long)}. */
    public interface Listener {

        /**
         * Führt einen festen Logik-Tick aus.
         *
         * @param tickIndex   fortlaufender Tick-Index ab 0
         * @param tickSeconds feste Schrittweite in Sekunden
         */
        void tick(long tickIndex, double tickSeconds);

        /**
         * Rendert den Frame.
         *
         * @param alpha Interpolationsfaktor zwischen letztem und nächstem Tick
         */
        default void render(double alpha) {
        }
    }

    private final LongToIntFunction advance;
    private final long maxFrames;
    private final long phaseNanos;
    private long frames;
    private long ticks;
    private long lastTimestamp;

    /**
     * Erzeugt einen Stepper.
     *
     * @param advance    bekommt das Frame-Delta in Nanosekunden und liefert die ausgeführten Ticks
     * @param phaseNanos im ersten Frame gutgeschriebener Phasenversatz ({@code 0} = keiner)
     * @param maxFrames  maximale Frame-Anzahl ({@code Long.MAX_VALUE} = unbegrenzt)
     */
    public FrameStepper(LongToIntFunction advance, long phaseNanos, long maxFrames) {
        if (maxFrames <= 0 || phaseNanos < 0) {
            throw new IllegalArgumentException("maxFrames muss > 0 und phaseNanos >= 0 sein");
        }
        this.advance = advance;
        this.phaseNanos = phaseNanos;
        this.maxFrames = maxFrames;
    }

    /**
     * Halbe Tick-Dauer als Standard-Phasenversatz.
     *
     * @param ticksPerSecond Logik-Tickrate
     * @return {@code 1e9 / (2 · ticksPerSecond)} Nanosekunden
     */
    public static long halfTickNanos(int ticksPerSecond) {
        return 1_000_000_000L / (2L * ticksPerSecond);
    }

    /**
     * Stepper über eine {@link FrameClock} mit Logik- und Render-Rückruf.
     *
     * @param clock     Logik-Uhr
     * @param listener  Rückrufe
     * @param maxFrames maximale Frame-Anzahl
     * @return Stepper
     */
    public static FrameStepper of(FrameClock clock, Listener listener, long maxFrames) {
        long[] tickIndex = {0L};
        return new FrameStepper(delta -> {
            int due = clock.advance(delta);
            for (int i = 0; i < due; i++) {
                listener.tick(tickIndex[0]++, clock.tickSeconds());
            }
            listener.render(clock.alpha());
            return due;
        }, halfTickNanos(clock.ticksPerSecond()), maxFrames);
    }

    /**
     * Stepper über einen {@link DeterministicGameLoop} (Aufnahme oder Wiedergabe).
     *
     * @param loop      deterministische Schleife
     * @param maxFrames maximale Frame-Anzahl
     * @return Stepper
     */
    public static FrameStepper of(DeterministicGameLoop loop, long maxFrames) {
        return new FrameStepper(loop::runFrame, halfTickNanos(loop.clock().ticksPerSecond()), maxFrames);
    }

    @Override
    public boolean onFrame(long timestampNanos) {
        long delta = frames == 0 ? phaseNanos : Math.max(0L, timestampNanos - lastTimestamp);
        lastTimestamp = timestampNanos;
        ticks += advance.applyAsInt(delta);
        frames++;
        return frames < maxFrames;
    }

    /**
     * Verarbeitete Frames.
     *
     * @return Frame-Anzahl
     */
    public long frames() {
        return frames;
    }

    /**
     * Ausgeführte Logik-Ticks.
     *
     * @return Tick-Anzahl
     */
    public long ticks() {
        return ticks;
    }
}
