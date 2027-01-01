package de.swfdtf.audio;

/**
 * Stufenlose Tür- bzw. Fensteröffnung ({@code #2055}): Der Öffnungsfaktor blendet den Tiefpass
 * logarithmisch von {@value #CLOSED_HZ} auf {@value #OPEN_HZ} Hz und den Pegel von der
 * Wandtransmission auf 1.
 */
public final class PortalFilter implements DspNode {

    /** Parameter-ID für das Öffnungsziel (0–1). */
    public static final int PARAM_OPEN = 0;
    /** Grenzfrequenz bei geschlossener Tür in Hz. */
    public static final float CLOSED_HZ = 450f;
    /** Grenzfrequenz bei offener Tür in Hz. */
    public static final float OPEN_HZ = 20_000f;

    private final float sampleRate;
    private final float closedGain;
    private final StateVariableFilter filter;
    private final float[] one = new float[1];
    private final float[] out = new float[1];
    private double open;
    private double goal;
    private double step;

    /**
     * Erzeugt den Filter mit geschlossenem Portal.
     *
     * @param sampleRate Abtastrate in Hz
     * @param closedGain lineare Transmission der geschlossenen Tür
     */
    public PortalFilter(float sampleRate, float closedGain) {
        this.sampleRate = sampleRate;
        this.closedGain = closedGain;
        this.filter = new StateVariableFilter(sampleRate, StateVariableFilter.Mode.LOWPASS,
                StateVariableFilter.Slope.DB_12, CLOSED_HZ, 0.707f, 0f);
    }

    /**
     * Fährt den Öffnungsfaktor gleichmäßig auf ein Ziel.
     *
     * @param openFactor 0 (zu) bis 1 (offen)
     * @param seconds    Dauer
     */
    public void moveTo(double openFactor, double seconds) {
        goal = Math.clamp(openFactor, 0, 1);
        step = Math.abs(goal - open) / Math.max(1, seconds * sampleRate);
    }

    /**
     * Aktuelle Grenzfrequenz.
     *
     * @return Hz
     */
    public double cutoffHz() {
        return CLOSED_HZ * Math.pow(OPEN_HZ / CLOSED_HZ, open);
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        for (int i = 0; i < frames; i++) {
            if (open != goal) {
                open = open < goal ? Math.min(goal, open + step) : Math.max(goal, open - step);
                filter.setFrequency((float) cutoffHz());
            }
            one[0] = input[i];
            filter.process(one, out, 1);
            output[i] = (float) (out[0] * (closedGain + (1 - closedGain) * open));
        }
    }

    @Override
    public void setParameter(int paramId, float value) {
        if (paramId == PARAM_OPEN) {
            moveTo(value, 0.05);
        }
    }

    @Override
    public float getParameter(int paramId) {
        return paramId == PARAM_OPEN ? (float) open : Float.NaN;
    }
}
