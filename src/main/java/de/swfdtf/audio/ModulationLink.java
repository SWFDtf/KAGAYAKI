package de.swfdtf.audio;

/**
 * Koppelt ein Steuersignal an einen Parameter eines Audio-Knotens ({@code #2067}): Alle
 * {@value #CONTROL_FRAMES} Frames wird der Ausgang der Quelle von {@code [0, 1]} auf
 * {@code [min, max]} abgebildet und am Ziel gesetzt. Die Quelle erhält dasselbe Eingangssignal
 * (Hüllkurve) oder ignoriert es ({@link Lfo}). Allokationsfrei.
 */
public final class ModulationLink implements DspNode {

    /** Länge eines Steuerblocks in Frames. */
    public static final int CONTROL_FRAMES = 32;

    private final DspNode source;
    private final DspNode target;
    private final int targetParam;
    private final float min;
    private final float max;
    private final float depth;
    private final float[] in = new float[CONTROL_FRAMES];
    private final float[] control = new float[CONTROL_FRAMES];
    private final float[] out = new float[CONTROL_FRAMES];

    /**
     * Erzeugt die Kopplung.
     *
     * @param source      Steuersignal-Quelle
     * @param target      Audio-Knoten
     * @param targetParam Parameter-ID am Ziel
     * @param min         Wert bei Steuersignal 0
     * @param max         Wert bei Steuersignal 1
     * @param depth       Verstärkung des Steuersignals vor der Abbildung
     */
    public ModulationLink(DspNode source, DspNode target, int targetParam, float min, float max, float depth) {
        this.source = source;
        this.target = target;
        this.targetParam = targetParam;
        this.min = min;
        this.max = max;
        this.depth = depth;
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        for (int start = 0; start < frames; start += CONTROL_FRAMES) {
            int n = Math.min(CONTROL_FRAMES, frames - start);
            System.arraycopy(input, start, in, 0, n);
            source.process(in, control, n);
            float c = Math.clamp(control[n - 1] * depth, 0f, 1f);
            target.setParameter(targetParam, min + (max - min) * c);
            target.process(in, out, n);
            System.arraycopy(out, 0, output, start, n);
        }
    }

    @Override
    public void setParameter(int paramId, float value) {
        target.setParameter(paramId, value);
    }

    @Override
    public float getParameter(int paramId) {
        return target.getParameter(paramId);
    }
}
