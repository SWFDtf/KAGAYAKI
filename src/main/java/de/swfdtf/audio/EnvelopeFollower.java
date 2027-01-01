package de.swfdtf.audio;

/**
 * Hüllkurvenfolger mit getrenntem Attack und Release ({@code #2067}); Ausgabe ist der geglättete
 * Betrag des Eingangs. Allokationsfrei.
 */
public final class EnvelopeFollower implements DspNode {

    private final double attack;
    private final double release;
    private double envelope;

    /**
     * Erzeugt den Folger.
     *
     * @param sampleRate     Abtastrate in Hz
     * @param attackSeconds  Zeitkonstante beim Anstieg
     * @param releaseSeconds Zeitkonstante beim Abfall
     */
    public EnvelopeFollower(float sampleRate, double attackSeconds, double releaseSeconds) {
        this.attack = coefficient(sampleRate, attackSeconds);
        this.release = coefficient(sampleRate, releaseSeconds);
    }

    static double coefficient(float sampleRate, double seconds) {
        return 1.0 - Math.exp(-1.0 / (Math.max(1e-6, seconds) * sampleRate));
    }

    /**
     * Verarbeitet ein Sample.
     *
     * @param x Eingang
     * @return aktuelle Hüllkurve
     */
    public float next(float x) {
        double level = Math.abs(x);
        envelope += (level - envelope) * (level > envelope ? attack : release);
        return (float) envelope;
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        for (int i = 0; i < frames; i++) {
            output[i] = next(input[i]);
        }
    }

    @Override
    public void setParameter(int paramId, float value) {
        // Keine Parameter.
    }

    @Override
    public float getParameter(int paramId) {
        return Float.NaN;
    }
}
