package de.swfdtf.audio;

/**
 * Formt aus einem einzigen Aufprallklang je nach Stoßimpuls leichte und schwere Varianten
 * ({@code #2099}): Ein schwerer Stoß ist lauter, tiefer, basslastiger und heller.
 */
public final class ImpactSoundMapper {

    /**
     * Wiedergabewerte.
     *
     * @param gain     lineare Lautstärke
     * @param pitch    Wiedergabegeschwindigkeit
     * @param cutoffHz Helligkeit (Tiefpass)
     * @param bassDb   Anhebung unter 200 Hz
     * @param attackDb Anhebung der Attacke
     */
    public record Impact(float gain, float pitch, float cutoffHz, float bassDb, float attackDb) {
    }

    private static final double LIGHT_NS = 1.0;
    private static final double HEAVY_NS = 500.0;

    private ImpactSoundMapper() {
    }

    /**
     * Bildet den Impuls logarithmisch auf die Wiedergabewerte ab.
     *
     * @param impulseNs Stoßimpuls in Ns
     * @return Werte
     */
    public static Impact map(double impulseNs) {
        double e = Math.clamp(Math.log(Math.max(LIGHT_NS, impulseNs) / LIGHT_NS)
                / Math.log(HEAVY_NS / LIGHT_NS), 0, 1);
        return new Impact((float) (0.25 + 0.75 * e), (float) (1.15 - 0.3 * e),
                (float) (2500 * Math.pow(7.2, e)), (float) (-6 + 15 * e), (float) (9 * e));
    }

    /**
     * Rendert eine Variante.
     *
     * @param cue        Mono-Klang
     * @param sampleRate Abtastrate in Hz
     * @param impulseNs  Stoßimpuls in Ns
     * @return neues Signal
     */
    public static float[] render(float[] cue, float sampleRate, double impulseNs) {
        Impact impact = map(impulseNs);
        float[] pitched = new float[(int) (cue.length / impact.pitch())];
        LagrangeResampler.resampleBlock(cue, 0, impact.pitch(), pitched, pitched.length, false);
        float[] shaped = new float[pitched.length];
        float[] shelved = new float[pitched.length];
        float[] out = new float[pitched.length];
        new TransientShaper(sampleRate, impact.attackDb(), 0f).process(pitched, shaped, pitched.length);
        new StateVariableFilter(sampleRate, StateVariableFilter.Mode.LOW_SHELF, StateVariableFilter.Slope.DB_12,
                200f, 0.707f, impact.bassDb()).process(shaped, shelved, pitched.length);
        new StateVariableFilter(sampleRate, StateVariableFilter.Mode.LOWPASS, StateVariableFilter.Slope.DB_12,
                impact.cutoffHz(), 0.707f, 0f).process(shelved, out, pitched.length);
        for (int i = 0; i < out.length; i++) {
            out[i] *= impact.gain();
        }
        return out;
    }
}
