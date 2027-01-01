package de.swfdtf.audio;

/**
 * Hebt oder dämpft Attacken und Ausklang getrennt ({@code #2069}): Ein schneller und ein träger
 * Hüllkurvenfolger werden verglichen; liegt der schnelle deutlich darüber, gilt das Sample als Attacke,
 * deutlich darunter als Ausklang. Dazwischen bleibt das Signal unverändert. Allokationsfrei.
 */
public final class TransientShaper implements DspNode {

    /** Parameter-ID für die Attack-Anhebung in dB. */
    public static final int PARAM_ATTACK_DB = 0;
    /** Parameter-ID für die Sustain-Anhebung in dB. */
    public static final int PARAM_SUSTAIN_DB = 1;

    private static final double DEADZONE_DB = 6.0;
    private static final double FULL_DB = 12.0;

    private final EnvelopeFollower fast;
    private final EnvelopeFollower slow;
    private final double gainSmoothing;
    private float attackDb;
    private float sustainDb;
    private double gainDb;

    /**
     * Erzeugt den Knoten.
     *
     * @param sampleRate Abtastrate in Hz
     * @param attackDb   Anhebung der Attacken in dB
     * @param sustainDb  Anhebung des Ausklangs in dB
     */
    public TransientShaper(float sampleRate, float attackDb, float sustainDb) {
        this.fast = new EnvelopeFollower(sampleRate, 0.0005, 0.08);
        this.slow = new EnvelopeFollower(sampleRate, 0.03, 0.08);
        this.gainSmoothing = EnvelopeFollower.coefficient(sampleRate, 0.0003);
        this.attackDb = attackDb;
        this.sustainDb = sustainDb;
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        for (int i = 0; i < frames; i++) {
            double f = fast.next(input[i]) + 1e-6;
            double s = slow.next(input[i]) + 1e-6;
            double diff = 20 * Math.log10(f / s);
            double amount = Math.clamp((Math.abs(diff) - DEADZONE_DB) / (FULL_DB - DEADZONE_DB), 0, 1);
            double wanted = amount * (diff > 0 ? attackDb : sustainDb);
            gainDb += (wanted - gainDb) * gainSmoothing;
            output[i] = (float) (input[i] * Math.pow(10, gainDb / 20));
        }
    }

    @Override
    public void setParameter(int paramId, float value) {
        if (paramId == PARAM_ATTACK_DB) {
            attackDb = value;
        } else if (paramId == PARAM_SUSTAIN_DB) {
            sustainDb = value;
        }
    }

    @Override
    public float getParameter(int paramId) {
        if (paramId == PARAM_ATTACK_DB) {
            return attackDb;
        }
        return paramId == PARAM_SUSTAIN_DB ? sustainDb : Float.NaN;
    }
}
