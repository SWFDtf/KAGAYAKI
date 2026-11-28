package de.swfdtf.physics;

/**
 * Deterministischer Fixed-Timestep-Accumulator-Loop ({@code #3622}).
 *
 * <p>Variable Frame-Deltas werden in einem ganzzahligen Nanosekunden-Akkumulator gesammelt (keine
 * Gleitkomma-Rundungsdrift) und in feste Schritte {@code fixedDelta} zerlegt. Der Simulation wird stets derselbe
 * {@code double}-Schritt übergeben, sodass der Zustand nach {@code n} Ticks nur von {@code n} abhängt – nicht von der
 * Frame-Zerlegung. Ein Max-Substep-Cap verhindert die „Spiral of Death“: überschüssige Zeit wird verworfen und in
 * {@link #droppedNanos()} protokolliert. {@link #alpha()} liefert den Restanteil für die lineare
 * Render-Interpolation zwischen vorherigem und aktuellem Tick.</p>
 */
public final class FixedStepLoop {

    /** Standard-Schritt 1/60 s. */
    public static final double DEFAULT_FIXED_DELTA = 1.0 / 60.0;

    /** Standard-Obergrenze an Substeps pro Frame. */
    public static final int DEFAULT_MAX_SUBSTEPS = 8;

    private static final double NANOS_PER_SECOND = 1.0e9;

    private final FixedStepSimulation simulation;
    private final double fixedDelta;
    private final long fixedDeltaNanos;
    private final int maxSubSteps;
    private long accumulatorNanos;
    private long tickCount;
    private long droppedNanos;

    /**
     * Erzeugt einen Loop mit {@link #DEFAULT_FIXED_DELTA} und {@link #DEFAULT_MAX_SUBSTEPS}.
     *
     * @param simulation fortzuschreibende Simulation
     */
    public FixedStepLoop(FixedStepSimulation simulation) {
        this(simulation, DEFAULT_FIXED_DELTA, DEFAULT_MAX_SUBSTEPS);
    }

    /**
     * Erzeugt einen Loop.
     *
     * @param simulation  fortzuschreibende Simulation
     * @param fixedDelta  fester Schritt in Sekunden (positiv)
     * @param maxSubSteps maximale Ticks pro {@link #advance(double)}-Aufruf (≥ 1)
     */
    public FixedStepLoop(FixedStepSimulation simulation, double fixedDelta, int maxSubSteps) {
        if (!(fixedDelta > 0.0) || Double.isInfinite(fixedDelta)) {
            throw new IllegalArgumentException("fixedDelta must be positive and finite");
        }
        if (maxSubSteps < 1) {
            throw new IllegalArgumentException("maxSubSteps must be >= 1");
        }
        this.simulation = simulation;
        this.fixedDelta = fixedDelta;
        this.fixedDeltaNanos = Math.max(1L, Math.round(fixedDelta * NANOS_PER_SECOND));
        this.maxSubSteps = maxSubSteps;
    }

    /**
     * Schreibt die Simulation um ein Frame-Delta fort.
     *
     * @param frameDeltaSeconds verstrichene Echtzeit in Sekunden (negative Werte zählen als 0)
     * @return Anzahl ausgeführter Ticks
     */
    public int advance(double frameDeltaSeconds) {
        long nanos = Double.isFinite(frameDeltaSeconds) && frameDeltaSeconds > 0
                ? Math.round(frameDeltaSeconds * NANOS_PER_SECOND) : 0L;
        return advanceNanos(nanos);
    }

    /**
     * Schreibt die Simulation um ein Frame-Delta in Nanosekunden fort.
     *
     * @param frameDeltaNanos verstrichene Echtzeit in Nanosekunden (negative Werte zählen als 0)
     * @return Anzahl ausgeführter Ticks
     */
    public int advanceNanos(long frameDeltaNanos) {
        accumulatorNanos += Math.max(0L, frameDeltaNanos);
        int steps = 0;
        while (accumulatorNanos >= fixedDeltaNanos && steps < maxSubSteps) {
            simulation.step(fixedDelta);
            accumulatorNanos -= fixedDeltaNanos;
            tickCount++;
            steps++;
        }
        if (accumulatorNanos >= fixedDeltaNanos) {
            long keep = accumulatorNanos % fixedDeltaNanos;
            droppedNanos += accumulatorNanos - keep;
            accumulatorNanos = keep;
        }
        return steps;
    }

    /**
     * Render-Alpha: Anteil des Akkumulators an einem festen Schritt.
     *
     * @return Wert in {@code [0, 1)}
     */
    public double alpha() {
        return (double) accumulatorNanos / (double) fixedDeltaNanos;
    }

    /**
     * Fester Schritt in Sekunden.
     *
     * @return {@code fixedDelta}
     */
    public double fixedDelta() {
        return fixedDelta;
    }

    /**
     * Maximale Ticks pro Frame.
     *
     * @return Substep-Cap
     */
    public int maxSubSteps() {
        return maxSubSteps;
    }

    /**
     * Anzahl bisher ausgeführter Ticks.
     *
     * @return Tick-Zähler
     */
    public long tickCount() {
        return tickCount;
    }

    /**
     * Wegen des Substep-Caps verworfene Zeit.
     *
     * @return verworfene Nanosekunden
     */
    public long droppedNanos() {
        return droppedNanos;
    }

    /**
     * Aktueller Akkumulatorstand.
     *
     * @return Rest-Nanosekunden ({@code < fixedDeltaNanos})
     */
    public long accumulatorNanos() {
        return accumulatorNanos;
    }
}
