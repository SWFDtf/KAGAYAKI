package de.swfdtf.audio;

import java.util.SplittableRandom;

/**
 * Spracherkennung über die Energie im Sprachband und darunter bzw. darüber, mit nachgeführtem
 * Grundrauschen, Nachlaufzeit und Komfortrauschen ({@code #2085}). Arbeitet in 5-ms-Rahmen.
 */
public final class VoiceActivityDetector {

    private static final double OPEN_RATIO = 4.0;
    private static final double MIN_ENERGY = 1e-5;

    private final AudioDsp.BiquadFilter high;
    private final AudioDsp.BiquadFilter low;
    private final SplittableRandom random;
    private final int frameLength;
    private final long hangoverSamples;
    private double band;
    private double total;
    private int filled;
    private double noise = MIN_ENERGY;
    private long silent = Long.MAX_VALUE / 2;
    private boolean open;

    /**
     * Erzeugt den Detektor.
     *
     * @param sampleRate Abtastrate in Hz
     * @param hangoverMs Nachlauf nach dem letzten Sprachrahmen
     * @param seed       Startwert des Komfortrauschens
     */
    public VoiceActivityDetector(float sampleRate, double hangoverMs, long seed) {
        this.high = AudioDsp.BiquadFilter.createHighpass(sampleRate, 200f, 0.707f);
        this.low = AudioDsp.BiquadFilter.createLowpass(sampleRate, 3400f, 0.707f);
        this.frameLength = Math.round(sampleRate * 0.005f);
        this.hangoverSamples = Math.round(sampleRate * hangoverMs / 1000);
        this.random = new SplittableRandom(seed);
    }

    /**
     * Verarbeitet ein Sample.
     *
     * @param x Eingang
     * @return {@code true}, solange Sprache erkannt wird oder der Nachlauf läuft
     */
    public boolean process(float x) {
        double speech = low.processSample(high.processSample(x));
        band += speech * speech;
        total += (double) x * x;
        silent++;
        if (++filled == frameLength) {
            double energy = band / frameLength;
            boolean voiced = energy > Math.max(MIN_ENERGY, noise * OPEN_RATIO) && band > 0.3 * total;
            if (voiced) {
                silent = 0;
            } else {
                noise += (Math.max(energy, 1e-9) - noise) * (energy < noise ? 0.5 : 0.02);
            }
            band = 0;
            total = 0;
            filled = 0;
        }
        open = silent < hangoverSamples;
        return open;
    }

    /**
     * Schaltet ein Signal stumm, solange keine Sprache erkannt wird, und legt leises Rauschen darunter.
     *
     * @param data    Monosignal, wird an Ort und Stelle verändert
     * @param frames  Anzahl Frames
     * @param comfort Amplitude des Komfortrauschens
     */
    public void gate(float[] data, int frames, float comfort) {
        for (int i = 0; i < frames; i++) {
            if (!process(data[i])) {
                data[i] = (float) ((random.nextDouble() * 2 - 1) * comfort);
            }
        }
    }

    /**
     * Zustand nach dem letzten Sample.
     *
     * @return {@code true}, wenn offen
     */
    public boolean isOpen() {
        return open;
    }
}
