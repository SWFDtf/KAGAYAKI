package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Gemurmel aus zufälligen Silben-Körnern ({@code #2172}): formantartig gefiltert, gestimmt und im Panorama verteilt.
 * Die Dichte steuert Stimmenzahl und Breite und wird geglättet.
 */
public final class CrowdMurmur {

    private static final int MAX_VOICES = 64;

    private static final class Grain {
        private double phase;
        private double step;
        private double formant;
        private double formantStep;
        private int age;
        private int length;
        private float left;
        private float right;
    }

    private final float sampleRate;
    private final SplittableRandom random;
    private final List<Grain> grains = new ArrayList<>();
    private float target;
    private float density;

    /**
     * Erzeugt den Synthesizer.
     *
     * @param sampleRate Abtastrate in Hz
     * @param seed       Startwert
     */
    public CrowdMurmur(float sampleRate, long seed) {
        this.sampleRate = sampleRate;
        this.random = new SplittableRandom(seed);
    }

    /**
     * Setzt die Menge ({@code crowd_density}).
     *
     * @param value {@code 0..1}
     */
    public void setDensity(float value) {
        target = Math.clamp(value, 0, 1);
    }

    /**
     * Klingende Körner.
     *
     * @return Anzahl
     */
    public int activeVoices() {
        return grains.size();
    }

    /**
     * Rendert einen Block, überschreibt die Puffer.
     *
     * @param left   linker Ausgang
     * @param right  rechter Ausgang
     * @param frames Anzahl Frames
     */
    public void render(float[] left, float[] right, int frames) {
        for (int i = 0; i < frames; i++) {
            density += (target - density) * (1.0f / sampleRate);
            int wanted = Math.round(density * MAX_VOICES);
            if (grains.size() < wanted && random.nextDouble() < wanted / (0.2 * sampleRate)) {
                grains.add(spawn());
            }
            float l = 0;
            float r = 0;
            for (int g = grains.size() - 1; g >= 0; g--) {
                Grain grain = grains.get(g);
                double window = Math.sin(Math.PI * grain.age / grain.length);
                double sample = window * window * Math.sin(grain.phase) * (0.6 + 0.4 * Math.sin(grain.formant));
                l += (float) sample * grain.left;
                r += (float) sample * grain.right;
                grain.phase += grain.step;
                grain.formant += grain.formantStep;
                if (++grain.age >= grain.length) {
                    grains.remove(g);
                }
            }
            left[i] = l * 0.08f;
            right[i] = r * 0.08f;
        }
    }

    private Grain spawn() {
        Grain grain = new Grain();
        grain.step = 2 * Math.PI * (90 + 190 * random.nextDouble()) / sampleRate;
        grain.formantStep = 2 * Math.PI * (300 + 700 * random.nextDouble()) / sampleRate;
        grain.length = (int) (sampleRate * (0.08 + 0.22 * random.nextDouble()));
        double pan = (random.nextDouble() * 2 - 1) * (0.2 + 0.8 * density);
        grain.left = (float) Math.cos((pan + 1) * Math.PI / 4);
        grain.right = (float) Math.sin((pan + 1) * Math.PI / 4);
        return grain;
    }
}
