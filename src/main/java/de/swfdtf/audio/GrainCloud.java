package de.swfdtf.audio;

import java.util.Random;

/**
 * Granularsynthese mit Einfrieren ({@code #2114}): spielt überlappende Hann-Körner aus den letzten Sekunden des
 * Eingangs; eingefroren entsteht eine stehende Fläche. Parameter: {@value #FREEZE} (0/1), {@value #GRAIN_MS}
 * (5–200 ms), {@value #SCATTER} (0–1), {@value #PITCH_JITTER} (Halbtöne).
 */
public final class GrainCloud implements DspNode {

    /** Parameter: Aufnahme anhalten. */
    public static final int FREEZE = 0;
    /** Parameter: Kornlänge in Millisekunden. */
    public static final int GRAIN_MS = 1;
    /** Parameter: Streuung der Startposition. */
    public static final int SCATTER = 2;
    /** Parameter: zufällige Verstimmung in Halbtönen. */
    public static final int PITCH_JITTER = 3;

    private static final int OVERLAP = 4;
    private static final int GRAINS = 2 * OVERLAP;

    private final float sampleRate;
    private final float[] ring;
    private final double[] start = new double[GRAINS];
    private final double[] rate = new double[GRAINS];
    private final int[] age = new int[GRAINS];
    private final int[] length = new int[GRAINS];
    private final float[] params = {0, 80, 0.5f, 0};
    private final Random random = new Random(1);
    private int write;
    private int recorded;
    private int untilNext;

    /**
     * Erzeugt den Knoten mit einer Sekunde Vorrat.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public GrainCloud(float sampleRate) {
        this.sampleRate = sampleRate;
        this.ring = new float[(int) sampleRate];
    }

    @Override
    public void process(float[] input, float[] output, int frames) {
        for (int i = 0; i < frames; i++) {
            if (params[FREEZE] < 0.5f) {
                ring[write] = input[i];
                write = (write + 1) % ring.length;
                recorded = Math.min(ring.length, recorded + 1);
            }
            if (--untilNext <= 0) {
                spawn();
            }
            float sum = 0;
            for (int g = 0; g < GRAINS; g++) {
                if (age[g] >= length[g]) {
                    continue;
                }
                double window = 0.5 - 0.5 * Math.cos(2.0 * Math.PI * age[g] / length[g]);
                double at = start[g] + age[g] * rate[g];
                int index = (int) at;
                float fraction = (float) (at - index);
                float a = ring[Math.floorMod(index, ring.length)];
                float b = ring[Math.floorMod(index + 1, ring.length)];
                sum += (float) window * (a + fraction * (b - a));
                age[g]++;
            }
            // Vier überlappende Hann-Fenster summieren sich zu 2.
            output[i] = sum * 2.0f / OVERLAP;
        }
    }

    private void spawn() {
        int size = Math.max(OVERLAP, (int) (params[GRAIN_MS] * sampleRate / 1000));
        untilNext = size / OVERLAP;
        for (int g = 0; g < GRAINS; g++) {
            if (age[g] < length[g]) {
                continue;
            }
            double speed = Math.pow(2.0, params[PITCH_JITTER] * (random.nextDouble() * 2 - 1) / 12.0);
            int needed = (int) Math.ceil(size * speed) + 2;
            if (recorded < needed) {
                return;
            }
            // Ein Korn darf die Schreibnaht nicht überqueren.
            int back = needed + (int) (random.nextDouble() * params[SCATTER] * (recorded - needed));
            start[g] = write - back;
            rate[g] = speed;
            length[g] = size;
            age[g] = 0;
            return;
        }
    }

    @Override
    public void setParameter(int paramId, float value) {
        if (paramId >= 0 && paramId < params.length) {
            params[paramId] = paramId == GRAIN_MS ? Math.clamp(value, 5, 200) : Math.max(0, value);
        }
    }

    @Override
    public float getParameter(int paramId) {
        return paramId >= 0 && paramId < params.length ? params[paramId] : Float.NaN;
    }
}
