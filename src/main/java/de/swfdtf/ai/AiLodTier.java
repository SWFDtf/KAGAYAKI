package de.swfdtf.ai;

/**
 * Simulationsstufe eines Agenten ({@code #4450}) bei einer Bildrate von 60 Hz.
 */
public enum AiLodTier {
    /** 60 Hz: jedes Frame. */
    FULL(1),
    /** 15 Hz: jedes vierte Frame. */
    REDUCED(4),
    /** 2 Hz: jedes dreißigste Frame. */
    SPARSE(30),
    /** Eingefroren: kein Tick. */
    FROZEN(0);

    private final int interval;

    AiLodTier(int interval) {
        this.interval = interval;
    }

    /**
     * Abstand zweier Ticks in Frames.
     *
     * @return Intervall; {@code 0} für {@link #FROZEN}
     */
    public int interval() {
        return interval;
    }
}
