package de.swfdtf.graphics;

import de.swfdtf.math.ColorMatrix4f;

import java.util.Objects;

/**
 * Color-vision deficiency simulation and visual accessibility filter generating
 * premultiplied-alpha {@link ColorMatrix4f} transforms.
 *
 * <p>Blends smoothly between {@link ColorMatrix4f#identity()} (at {@code intensity = 0.0f})
 * and the full mode-specific matrix (at {@code intensity = 1.0f}).</p>
 */
public final class ColorBlindnessFilter {

    private static final ColorMatrix4f PROTANOPIA_MATRIX = ColorMatrix4f.ofRowMajor(new float[]{
        0.567f, 0.433f, 0.000f, 0.0f,
        0.558f, 0.442f, 0.000f, 0.0f,
        0.000f, 0.242f, 0.758f, 0.0f,
        0.000f, 0.000f, 0.000f, 1.0f
    });

    private static final ColorMatrix4f DEUTERANOPIA_MATRIX = ColorMatrix4f.ofRowMajor(new float[]{
        0.625f, 0.375f, 0.000f, 0.0f,
        0.700f, 0.300f, 0.000f, 0.0f,
        0.000f, 0.300f, 0.700f, 0.0f,
        0.000f, 0.000f, 0.000f, 1.0f
    });

    private static final ColorMatrix4f TRITANOPIA_MATRIX = ColorMatrix4f.ofRowMajor(new float[]{
        0.950f, 0.050f, 0.000f, 0.0f,
        0.000f, 0.433f, 0.567f, 0.0f,
        0.000f, 0.475f, 0.525f, 0.0f,
        0.000f, 0.000f, 0.000f, 1.0f
    });

    /** Dichromat-Simulation (Machado 2009, Schweregrad 1) als Grundlage der Korrektur. */
    private static final float[][] SIMULATION = {
        {0.152286f, 1.052583f, -0.204868f, 0.114503f, 0.786281f, 0.099216f, -0.003882f, -0.048116f, 1.051998f},
        {0.367322f, 0.860646f, -0.227968f, 0.280085f, 0.672501f, 0.047413f, -0.011820f, 0.042940f, 0.968881f},
        {1.255528f, -0.076749f, -0.178779f, -0.078411f, 0.930809f, 0.147602f, 0.004733f, 0.691367f, 0.303900f}
    };

    private static final ColorMatrix4f HIGH_CONTRAST_MATRIX = ColorMatrix4f.contrast(1.4f)
            .multiply(ColorMatrix4f.saturation(1.15f));

    private static final ColorMatrix4f GRAYSCALE_MATRIX = ColorMatrix4f.saturation(0.0f);

    /**
     * Supported color-vision and visual accessibility filter modes.
     */
    public enum AccessibilityMode {
        /** No color transformation (identity matrix). */
        NONE,
        /** Red-weak/red-blind simulation (protanopia). */
        PROTANOPIA,
        /** Green-weak/green-blind simulation (deuteranopia). */
        DEUTERANOPIA,
        /** Blue-yellow color blindness simulation (tritanopia). */
        TRITANOPIA,
        /** High-contrast boost for improved figure-ground separation. */
        HIGH_CONTRAST,
        /** Rec. 709 luminance grayscale transform. */
        GRAYSCALE
    }

    private AccessibilityMode mode = AccessibilityMode.NONE;
    private float intensity = 1.0f;
    private boolean correction;

    /**
     * Creates a {@code ColorBlindnessFilter} initialized to {@link AccessibilityMode#NONE}
     * with {@code intensity = 1.0f}.
     */
    public ColorBlindnessFilter() {
    }

    /**
     * Creates a {@code ColorBlindnessFilter} initialized with an explicit mode and intensity.
     *
     * @param mode      accessibility filter mode (must not be {@code null})
     * @param intensity blend intensity in {@code [0.0f, 1.0f]}
     * @throws NullPointerException     if {@code mode} is {@code null}
     * @throws IllegalArgumentException if {@code intensity} is outside {@code [0.0f, 1.0f]} or non-finite
     */
    public ColorBlindnessFilter(AccessibilityMode mode, float intensity) {
        setMode(mode);
        setIntensity(intensity);
    }

    /**
     * Returns the currently selected {@link AccessibilityMode}.
     *
     * @return active accessibility mode
     */
    public AccessibilityMode getMode() {
        return mode;
    }

    /**
     * Updates the active {@link AccessibilityMode}.
     *
     * @param mode accessibility mode (must not be {@code null})
     * @throws NullPointerException if {@code mode} is {@code null}
     */
    public void setMode(AccessibilityMode mode) {
        this.mode = Objects.requireNonNull(mode, "mode must not be null");
    }

    /**
     * Returns the current blend intensity in {@code [0.0f, 1.0f]}.
     *
     * @return filter blend intensity
     */
    public float getIntensity() {
        return intensity;
    }

    /**
     * Sets the filter blend intensity in {@code [0.0f, 1.0f]}.
     *
     * @param intensity blend factor ({@code 0.0f} = identity, {@code 1.0f} = full filter)
     * @throws IllegalArgumentException if {@code intensity} is outside {@code [0.0f, 1.0f]} or non-finite
     */
    public void setIntensity(float intensity) {
        validateIntensity(intensity);
        this.intensity = intensity;
    }

    /**
     * Builds the {@link ColorMatrix4f} corresponding to the current {@link #getMode()} and
     * {@link #getIntensity()}.
     *
     * @return blended 4x4 color transformation matrix
     */
    public ColorMatrix4f buildMatrix() {
        return correction ? daltonizationMatrix(mode, intensity) : forMode(mode, intensity);
    }

    /**
     * Schaltet bei den Dichromasien von Simulation auf Korrektur (Daltonisierung, {@code #1834}).
     *
     * @param correction {@code true}, damit {@link #buildMatrix()} die Korrekturmatrix liefert
     */
    public void setCorrection(boolean correction) {
        this.correction = correction;
    }

    /**
     * Daltonisierungs-Matrix {@code I + E·(I − S)}: Der für den Dichromaten unsichtbare Farbanteil wird auf die
     * sichtbaren Kanäle verschoben. Andere Modi liefern {@link #forMode}.
     *
     * @param mode      Modus
     * @param intensity Mischfaktor in {@code [0, 1]}
     * @return Matrix für den Farb-Uniform des Ausgabe-Shaders
     */
    public static ColorMatrix4f daltonizationMatrix(AccessibilityMode mode, float intensity) {
        Objects.requireNonNull(mode, "mode must not be null");
        validateIntensity(intensity);
        int type = switch (mode) {
            case PROTANOPIA -> 0;
            case DEUTERANOPIA -> 1;
            case TRITANOPIA -> 2;
            case NONE, HIGH_CONTRAST, GRAYSCALE -> -1;
        };
        if (type < 0) {
            return forMode(mode, intensity);
        }
        float[] shift = type == 2
                ? new float[]{1, 0, 0.7f, 0, 1, 0.7f, 0, 0, 0}
                : new float[]{0, 0, 0, 0.7f, 1, 0, 0.7f, 0, 1};
        float[] m = new float[16];
        m[15] = 1.0f;
        for (int row = 0; row < 3; row++) {
            for (int col = 0; col < 3; col++) {
                float sum = row == col ? 1.0f : 0.0f;
                for (int k = 0; k < 3; k++) {
                    sum += shift[row * 3 + k] * intensity * ((k == col ? 1.0f : 0.0f) - SIMULATION[type][k * 3 + col]);
                }
                m[row * 4 + col] = sum;
            }
        }
        return ColorMatrix4f.ofRowMajor(m);
    }

    /**
     * Computes a {@link ColorMatrix4f} blended between {@link ColorMatrix4f#identity()} and the
     * full matrix for {@code mode} using {@code intensity} in {@code [0.0f, 1.0f]}.
     *
     * @param mode      accessibility filter mode (must not be {@code null})
     * @param intensity blend factor in {@code [0.0f, 1.0f]}
     * @return blended 4x4 color transformation matrix
     * @throws NullPointerException     if {@code mode} is {@code null}
     * @throws IllegalArgumentException if {@code intensity} is outside {@code [0.0f, 1.0f]} or non-finite
     */
    public static ColorMatrix4f forMode(AccessibilityMode mode, float intensity) {
        Objects.requireNonNull(mode, "mode must not be null");
        validateIntensity(intensity);

        if (mode == AccessibilityMode.NONE || intensity == 0.0f) {
            return ColorMatrix4f.identity();
        }

        ColorMatrix4f target = switch (mode) {
            case NONE -> ColorMatrix4f.identity();
            case PROTANOPIA -> PROTANOPIA_MATRIX;
            case DEUTERANOPIA -> DEUTERANOPIA_MATRIX;
            case TRITANOPIA -> TRITANOPIA_MATRIX;
            case HIGH_CONTRAST -> HIGH_CONTRAST_MATRIX;
            case GRAYSCALE -> GRAYSCALE_MATRIX;
        };

        if (intensity == 1.0f) {
            return target;
        }
        return ColorMatrix4f.identity().lerp(target, intensity);
    }

    private static void validateIntensity(float intensity) {
        if (!Float.isFinite(intensity) || intensity < 0.0f || intensity > 1.0f) {
            throw new IllegalArgumentException(
                    "intensity must be finite and in [0.0, 1.0], was: " + intensity
            );
        }
    }
}
