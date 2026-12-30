package de.swfdtf.audio;

import org.joml.Vector3f;
import org.joml.Vector3fc;

import java.util.ArrayList;
import java.util.List;

/**
 * Akustik des Mediums, in dem sich die Kamera befindet ({@code #2059}): Wasser, Nebel und Vakuum als
 * Volumen oder Wasserlinie, mit 30 ms Überblendung zwischen den Profilen.
 */
public final class MediumAcoustics {

    /** Medium mit Grenzfrequenz, Resonanz, Schallgeschwindigkeit und Pegel. */
    public enum Medium {
        /** Luft, unverändert. */
        AIR(20_000f, 0.707f, 343.0, 1f),
        /** Unterwasser mit Resonanz. */
        WATER(280f, 2.0f, 1480.0, 1f),
        /** Nebel dämpft Höhen leicht. */
        FOG(6_000f, 0.707f, 343.0, 0.9f),
        /** Vakuum trägt keinen Schall. */
        VACUUM(20_000f, 0.707f, 343.0, 0f);

        private final float cutoffHz;
        private final float q;
        private final double speed;
        private final float gain;

        Medium(float cutoffHz, float q, double speed, float gain) {
            this.cutoffHz = cutoffHz;
            this.q = q;
            this.speed = speed;
            this.gain = gain;
        }

        /**
         * Grenzfrequenz des Profils.
         *
         * @return Hz
         */
        public float cutoffHz() {
            return cutoffHz;
        }

        /**
         * Schallgeschwindigkeit.
         *
         * @return m/s
         */
        public double speedOfSound() {
            return speed;
        }
    }

    private record Volume(Vector3f min, Vector3f max, Medium medium) {
    }

    private static final double FADE_SECONDS = 0.03;

    private final float sampleRate;
    private final List<Volume> volumes = new ArrayList<>();
    private final double fadeStep;
    private float waterLevel = Float.NEGATIVE_INFINITY;
    private Medium current = Medium.AIR;
    private Medium previous = Medium.AIR;
    private StateVariableFilter currentFilter;
    private StateVariableFilter previousFilter;
    private double fade = 1;

    /**
     * Erzeugt die Akustik in Luft.
     *
     * @param sampleRate Abtastrate in Hz
     */
    public MediumAcoustics(float sampleRate) {
        this.sampleRate = sampleRate;
        this.fadeStep = 1.0 / (FADE_SECONDS * sampleRate);
        this.currentFilter = filter(Medium.AIR);
        this.previousFilter = currentFilter;
    }

    /**
     * Setzt die Wasserlinie.
     *
     * @param y Höhe; darunter ist Wasser
     */
    public void setWaterLevel(float y) {
        waterLevel = y;
    }

    /**
     * Ergänzt ein quaderförmiges Volumen.
     *
     * @param min    kleinste Ecke
     * @param max    größte Ecke
     * @param medium Medium darin
     */
    public void addVolume(Vector3fc min, Vector3fc max, Medium medium) {
        volumes.add(new Volume(new Vector3f(min), new Vector3f(max), medium));
    }

    /**
     * Bestimmt das Medium an der Kameraposition und startet bei Wechsel die Überblendung.
     *
     * @param camera Kameraposition
     * @return aktives Medium
     */
    public Medium update(Vector3fc camera) {
        Medium next = camera.y() < waterLevel ? Medium.WATER : Medium.AIR;
        for (Volume v : volumes) {
            if (camera.x() >= v.min.x && camera.x() <= v.max.x && camera.y() >= v.min.y
                    && camera.y() <= v.max.y && camera.z() >= v.min.z && camera.z() <= v.max.z) {
                next = v.medium;
            }
        }
        if (next != current) {
            previous = current;
            previousFilter = currentFilter;
            current = next;
            currentFilter = filter(next);
            fade = 0;
        }
        return current;
    }

    private StateVariableFilter filter(Medium medium) {
        return new StateVariableFilter(sampleRate, StateVariableFilter.Mode.LOWPASS,
                StateVariableFilter.Slope.DB_12, medium.cutoffHz, medium.q, 0f);
    }

    /**
     * Filtert einen Block.
     *
     * @param data   Monosignal, wird an Ort und Stelle verändert
     * @param frames Anzahl Frames
     */
    public void process(float[] data, int frames) {
        float[] in = new float[1];
        float[] a = new float[1];
        float[] b = new float[1];
        for (int i = 0; i < frames; i++) {
            in[0] = data[i];
            float now = render(current, currentFilter, in, a);
            if (fade < 1) {
                float before = render(previous, previousFilter, in, b);
                now = (float) (before + (now - before) * fade);
                fade = Math.min(1, fade + fadeStep);
            }
            data[i] = now;
        }
    }

    private static float render(Medium medium, StateVariableFilter filter, float[] in, float[] out) {
        if (medium == Medium.AIR) {
            return in[0];
        }
        filter.process(in, out, 1);
        return out[0] * medium.gain;
    }
}
