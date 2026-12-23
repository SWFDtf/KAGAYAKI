package de.swfdtf.graphics;

import de.swfdtf.math.ScreenShake;

import java.util.Objects;

/**
 * Kuratiertes Register erzählerischer Kamera-Erschütterungen ({@code #1775}). Jedes Preset ist eine parametrisierte
 * Frequenz- und Hüllkurve; alle Amplituden werden mit einem globalen Accessibility-Intensitätsmultiplikator
 * {@code 0.0..1.0} skaliert.
 */
public final class CameraShakePresets {

    /** Erzählerische Erschütterungsprofile. */
    public enum Preset {
        /** Starkes, kurzes Beben mit hoher Frequenz. */
        EARTHQUAKE(12.0f, 8.0f, 3.0f, 30.0f, 1.2f),
        /** Dauerhaftes, tiefes Rumpeln mit moderater Frequenz. */
        TRAIN_RUMBLE(3.0f, 4.0f, 0.8f, 14.0f, 2.5f),
        /** Pulsierendes Schlagen in regelmäßigem Takt. */
        HEARTBEAT(1.0f, 6.0f, 6.0f, 6.0f, 0.8f);

        private final float ampX;
        private final float ampY;
        private final float decay;
        private final float omega;
        private final float durationSeconds;

        Preset(float ampX, float ampY, float decay, float omega, float durationSeconds) {
            this.ampX = ampX;
            this.ampY = ampY;
            this.decay = decay;
            this.omega = omega;
            this.durationSeconds = durationSeconds;
        }

        /**
         * Liefert die horizontale Basisamplitude in Pixeln.
         *
         * @return Amplitude X
         */
        public float baseAmplitudeX() {
            return ampX;
        }

        /**
         * Liefert die vertikale Basisamplitude in Pixeln.
         *
         * @return Amplitude Y
         */
        public float baseAmplitudeY() {
            return ampY;
        }
    }

    private double intensity;

    /**
     * Erzeugt das Register mit einem Intensitätsmultiplikator.
     *
     * @param intensity Multiplikator, geklemmt auf {@code [0, 1]}
     * @throws IllegalArgumentException wenn {@code intensity} nicht endlich ist
     */
    public CameraShakePresets(double intensity) {
        setIntensity(intensity);
    }

    /**
     * Setzt den globalen Accessibility-Intensitätsmultiplikator.
     *
     * @param intensity Multiplikator, geklemmt auf {@code [0, 1]}
     * @throws IllegalArgumentException wenn {@code intensity} nicht endlich ist
     */
    public void setIntensity(double intensity) {
        if (!Double.isFinite(intensity)) {
            throw new IllegalArgumentException("intensity must be finite, was: " + intensity);
        }
        this.intensity = Math.clamp(intensity, 0.0, 1.0);
    }

    /**
     * Liefert den aktuellen Intensitätsmultiplikator.
     *
     * @return Multiplikator in {@code [0, 1]}
     */
    public double intensity() {
        return intensity;
    }

    /**
     * Erzeugt eine Erschütterung für ein Preset, skaliert mit dem globalen Intensitätsmultiplikator.
     *
     * @param preset gewünschtes Preset
     * @return neue {@link ScreenShake}-Instanz
     * @throws NullPointerException wenn {@code preset} {@code null} ist
     */
    public ScreenShake create(Preset preset) {
        Objects.requireNonNull(preset, "preset");
        float k = (float) intensity;
        return ScreenShake.custom(preset.ampX * k, preset.ampY * k, preset.decay, preset.omega,
                preset.durationSeconds);
    }
}
