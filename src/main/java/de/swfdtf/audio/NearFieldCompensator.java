package de.swfdtf.audio;

/**
 * Nahfeld-Ausgleich für Quellen näher als 1 m ({@code #2053}): Pegeldifferenz aus den Abständen zu
 * beiden Ohren, zusätzliche Kopfabschattung in der Nähe und Tiefenanhebung am nahen Ohr. Die
 * Pegelwerte sind eine vereinfachte Näherung, keine gemessene HRTF.
 */
public final class NearFieldCompensator {

    private static final double EAR = 0.0875;
    private static final double FAR_SHADOW_DB = 6.0;
    private static final double NEAR_SHADOW_DB = 14.0;

    private final StateVariableFilter shelfLeft;
    private final StateVariableFilter shelfRight;
    private final float[] one = new float[1];
    private final float[] out = new float[1];
    private double gainLeft = 1;
    private double gainRight = 1;

    /**
     * Erzeugt den Ausgleich.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public NearFieldCompensator(float sampleRate) {
        shelfLeft = shelf(sampleRate);
        shelfRight = shelf(sampleRate);
    }

    private static StateVariableFilter shelf(float sampleRate) {
        return new StateVariableFilter(sampleRate, StateVariableFilter.Mode.LOW_SHELF,
                StateVariableFilter.Slope.DB_12, 200f, 0.707f, 0f);
    }

    /**
     * Setzt die Quellposition relativ zur Kopfmitte.
     *
     * @param right meter nach rechts
     * @param ahead meter nach vorne
     */
    public void setSource(double right, double ahead) {
        double distance = Math.max(0.05, Math.hypot(right, ahead));
        double lateral = right / distance;
        double near = Math.clamp((1.0 - (distance - EAR)) / 0.8, 0, 1);
        double earLeft = Math.max(0.05, Math.hypot(right + EAR, ahead));
        double earRight = Math.max(0.05, Math.hypot(right - EAR, ahead));
        double closest = Math.min(earLeft, earRight);
        double shadow = Math.abs(lateral) * (FAR_SHADOW_DB + NEAR_SHADOW_DB * near);
        double base = Math.min(2.0, 1.0 / distance);
        gainLeft = base * closest / earLeft * (lateral > 0 ? Math.pow(10, -shadow / 20) : 1);
        gainRight = base * closest / earRight * (lateral < 0 ? Math.pow(10, -shadow / 20) : 1);
        float boost = (float) (6.0 * near);
        shelfLeft.setGainDb(lateral <= 0 ? boost : 0f);
        shelfRight.setGainDb(lateral >= 0 ? boost : 0f);
    }

    /**
     * Verteilt ein Monosignal auf beide Ohren.
     *
     * @param mono   Eingang
     * @param left   linker Ausgang
     * @param right  rechter Ausgang
     * @param frames Anzahl Frames
     */
    public void process(float[] mono, float[] left, float[] right, int frames) {
        for (int i = 0; i < frames; i++) {
            one[0] = mono[i];
            shelfLeft.process(one, out, 1);
            left[i] = (float) (out[0] * gainLeft);
            shelfRight.process(one, out, 1);
            right[i] = (float) (out[0] * gainRight);
        }
    }
}
