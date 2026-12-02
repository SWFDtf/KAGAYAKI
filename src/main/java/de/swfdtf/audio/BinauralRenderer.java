package de.swfdtf.audio;

import java.util.Objects;

/**
 * Binaurales Rendering einer bewegten Mono-Quelle durch Faltung mit interpolierten HRIRs ({@code #2050}).
 *
 * <p>Je Block wird die Richtung per {@link SofaHrirProfile#hrir(double, double)} aufgelöst; ändert sie sich, wird
 * linear zwischen der Faltung mit der alten und der neuen Impulsantwort über den Block übergeblendet (kein
 * Knacksen bei kreisenden Quellen). Der Faltungszustand reicht über Blockgrenzen. Nicht thread-sicher.</p>
 */
public final class BinauralRenderer {

    private final SofaHrirProfile profile;
    private final int taps;
    private final float[] history;
    private float[][] current;
    private double lastAz = Double.NaN;
    private double lastEl = Double.NaN;
    private float[] ext = new float[0];

    /**
     * Erzeugt einen Renderer.
     *
     * @param profile HRTF-Profil
     */
    public BinauralRenderer(SofaHrirProfile profile) {
        this.profile = Objects.requireNonNull(profile, "profile must not be null");
        this.taps = profile.length();
        this.history = new float[taps - 1];
    }

    /**
     * Wandelt einen Vektor im Hörerraum (x rechts, y oben, −z vorn; OpenAL-Konvention) in SOFA-Winkel.
     *
     * @param x rechts
     * @param y oben
     * @param z hinten (−z ist vorn)
     * @return {@code {Azimut, Elevation}} in Grad (Azimut in [0, 360))
     */
    public static double[] sphericalFromListenerSpace(double x, double y, double z) {
        double az = Math.toDegrees(Math.atan2(-x, -z));
        double el = Math.toDegrees(Math.atan2(y, Math.hypot(x, z)));
        return new double[] {(az + 360.0) % 360.0, el};
    }

    /**
     * Rendert einen Block.
     *
     * @param mono  Mono-Eingang
     * @param n     Zahl der Samples
     * @param azDeg Azimut der Quelle in Grad
     * @param elDeg Elevation der Quelle in Grad
     * @param left  Ausgabe links (mindestens {@code n})
     * @param right Ausgabe rechts (mindestens {@code n})
     */
    public void render(float[] mono, int n, double azDeg, double elDeg, float[] left, float[] right) {
        boolean changed = current == null || azDeg != lastAz || elDeg != lastEl;
        float[][] previous = current;
        float[][] next = changed ? profile.hrir(azDeg, elDeg) : current;
        if (ext.length < history.length + n) {
            ext = new float[history.length + n];
        }
        System.arraycopy(history, 0, ext, 0, history.length);
        System.arraycopy(mono, 0, ext, history.length, n);
        boolean fade = changed && previous != null;
        for (int i = 0; i < n; i++) {
            int base = history.length + i;
            float newL = convolve(next[0], base);
            float newR = convolve(next[1], base);
            if (fade) {
                float w = (i + 1f) / n;
                left[i] = (1f - w) * convolve(previous[0], base) + w * newL;
                right[i] = (1f - w) * convolve(previous[1], base) + w * newR;
            } else {
                left[i] = newL;
                right[i] = newR;
            }
        }
        System.arraycopy(ext, n, history, 0, history.length);
        current = next;
        lastAz = azDeg;
        lastEl = elDeg;
    }

    private float convolve(float[] h, int base) {
        float acc = 0f;
        for (int k = 0; k < taps; k++) {
            acc += h[k] * ext[base - k];
        }
        return acc;
    }
}
