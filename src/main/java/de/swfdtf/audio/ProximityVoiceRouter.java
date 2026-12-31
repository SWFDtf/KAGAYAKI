package de.swfdtf.audio;

import java.util.SplittableRandom;

/**
 * Ein entfernter Sprecher ({@code #2086}): in Hörweite räumlich mit Abstandspegel, darüber hinaus auf
 * einem Funk-Bus mit Bandpass und Squelch-Klick. Der Wechsel wird 20 ms überblendet.
 */
public final class ProximityVoiceRouter {

    private static final float CLICK_AMPLITUDE = 0.2f;

    private final float range;
    private final double fadeStep;
    private final int clickLength;
    private final AudioDsp.BiquadFilter high;
    private final AudioDsp.BiquadFilter low;
    private final SplittableRandom random = new SplittableRandom(1);
    private boolean radio;
    private double mix;
    private float near = 1f;
    private int click;

    /**
     * Erzeugt den Router.
     *
     * @param sampleRate Abtastrate in Hz
     * @param range      Hörweite in m
     */
    public ProximityVoiceRouter(float sampleRate, float range) {
        this.range = range;
        this.fadeStep = 1.0 / (0.02 * sampleRate);
        this.clickLength = Math.round(sampleRate * 0.012f);
        this.high = AudioDsp.BiquadFilter.createHighpass(sampleRate, 400f, 0.9f);
        this.low = AudioDsp.BiquadFilter.createLowpass(sampleRate, 3000f, 0.9f);
    }

    /**
     * Übernimmt den Abstand; 5 % Hysterese verhindern Flattern an der Grenze.
     *
     * @param distance Abstand in m
     */
    public void setDistance(float distance) {
        boolean next = radio ? distance > range * 0.95f : distance > range;
        if (next != radio) {
            radio = next;
            click = clickLength;
        }
        near = 1f / Math.max(1f, distance / 2f);
    }

    /**
     * Ist der Funk aktiv?
     *
     * @return {@code true} außerhalb der Hörweite
     */
    public boolean isRadio() {
        return radio;
    }

    /**
     * Verteilt die Stimme auf beide Busse.
     *
     * @param voice     Eingang
     * @param proximity Ausgang für die 3D-Raumakustik
     * @param radioBus  Ausgang für den Funk-Bus
     * @param frames    Anzahl Frames
     */
    public void process(float[] voice, float[] proximity, float[] radioBus, int frames) {
        for (int i = 0; i < frames; i++) {
            mix = radio ? Math.min(1, mix + fadeStep) : Math.max(0, mix - fadeStep);
            float filtered = low.processSample(high.processSample(voice[i]));
            float noise = 0f;
            if (click > 0) {
                noise = (float) (random.nextDouble() * 2 - 1) * CLICK_AMPLITUDE * click / clickLength;
                click--;
            }
            proximity[i] = (float) (voice[i] * near * (1 - mix));
            radioBus[i] = (float) (filtered * mix) + noise;
        }
    }
}
