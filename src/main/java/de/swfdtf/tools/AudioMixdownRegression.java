package de.swfdtf.tools;

import java.util.Objects;

/**
 * Deterministischer Audio-Regressionstest für gerenderte Mixdown-Puffer ({@code #3246}): vergleicht das
 * Hann-gefensterte FFT-Betragsspektrum eines gerenderten Puffers mit einem Referenz-Puffer (z. B. aus einer
 * Referenz-WAV) und prüft den Puffer auf Sample-Clipping.
 *
 * <p>Die Spektraldifferenz ist {@code 10·log10(Σ(|R|−|X|)² / Σ|X|²)} über alle Frames (Fenster 2048, Hop 1024)
 * und alle Kanäle; {@code R} ist das Spektrum des Renderings, {@code X} das der Referenz. Identische Puffer
 * liefern {@link #FLOOR_DB}. Die Pufferlängen müssen übereinstimmen.</p>
 */
public final class AudioMixdownRegression {

    /** Obergrenze der Spektraldifferenz in dB (Akzeptanzkriterium: darunter). */
    public static final double MAX_SPECTRAL_DIFFERENCE_DB = -60.0;
    /** Obergrenze des Spitzenwerts (Akzeptanzkriterium: nicht überschreiten). */
    public static final float MAX_PEAK = 0.99f;
    /** Untergrenze, auf die eine verschwindende Differenz abgebildet wird. */
    public static final double FLOOR_DB = -300.0;
    /** FFT-Fenstergröße (Zweierpotenz). */
    public static final int FFT_SIZE = 2048;

    private static final int HOP = FFT_SIZE / 2;

    /**
     * Ergebnis einer Prüfung.
     *
     * @param spectralDifferenceDb Spektraldifferenz in dB
     * @param peak                 größter Betrag aller Samples des Renderings
     * @param clippedSamples       Anzahl Samples mit Betrag über {@link #MAX_PEAK}
     */
    public record Result(double spectralDifferenceDb, float peak, int clippedSamples) {

        /**
         * Ob beide Akzeptanzkriterien erfüllt sind.
         *
         * @return {@code true} wenn Differenz unter {@code -60 dB} und Peak höchstens {@code 0.99f}
         */
        public boolean passed() {
            return spectralDifferenceDb < MAX_SPECTRAL_DIFFERENCE_DB && peak <= MAX_PEAK && clippedSamples == 0;
        }
    }

    private AudioMixdownRegression() {
    }

    /**
     * Prüft ein Rendering gegen eine Referenz.
     *
     * @param rendered  gerenderte Samples (interleaved)
     * @param reference Referenz-Samples (interleaved, gleiche Länge)
     * @param channels  Kanalzahl beider Puffer
     * @return Prüfergebnis
     * @throws IllegalArgumentException bei ungleicher Länge, ungültiger Kanalzahl oder nicht-endlichen Samples
     */
    public static Result check(float[] rendered, float[] reference, int channels) {
        Objects.requireNonNull(rendered, "rendered");
        Objects.requireNonNull(reference, "reference");
        if (rendered.length != reference.length) {
            throw new IllegalArgumentException("Pufferlängen verschieden: " + rendered.length + " / "
                    + reference.length);
        }
        return new Result(spectralDifferenceDb(rendered, reference, channels), peak(rendered),
                clippedSamples(rendered));
    }

    /**
     * Größter Betrag aller Samples.
     *
     * @param samples Samples
     * @return Spitzenwert, {@code NaN}/{@code Infinity} gelten als {@link Float#POSITIVE_INFINITY}
     */
    public static float peak(float[] samples) {
        float peak = 0.0f;
        for (float s : samples) {
            if (!Float.isFinite(s)) {
                return Float.POSITIVE_INFINITY;
            }
            peak = Math.max(peak, Math.abs(s));
        }
        return peak;
    }

    /**
     * Zählt Samples, deren Betrag {@link #MAX_PEAK} überschreitet (oder nicht endlich ist).
     *
     * @param samples Samples
     * @return Anzahl geclippter Samples
     */
    public static int clippedSamples(float[] samples) {
        int count = 0;
        for (float s : samples) {
            if (!Float.isFinite(s) || Math.abs(s) > MAX_PEAK) {
                count++;
            }
        }
        return count;
    }

    /**
     * Spektraldifferenz zweier gleich langer, interleaved Puffer in dB.
     *
     * @param rendered  Rendering
     * @param reference Referenz
     * @param channels  Kanalzahl
     * @return {@code 10·log10(Fehlerenergie / Referenzenergie)}, mindestens {@link #FLOOR_DB}
     * @throws IllegalArgumentException bei ungültiger Kanalzahl, Länge oder wenn die Referenz still ist
     */
    public static double spectralDifferenceDb(float[] rendered, float[] reference, int channels) {
        if (channels < 1 || rendered.length != reference.length || rendered.length % channels != 0) {
            throw new IllegalArgumentException("Ungültige Puffer: " + rendered.length + " Samples, " + channels
                    + " Kanäle");
        }
        int frames = rendered.length / channels;
        double[] window = hann();
        double errorEnergy = 0.0;
        double referenceEnergy = 0.0;
        double[] reA = new double[FFT_SIZE];
        double[] imA = new double[FFT_SIZE];
        double[] reB = new double[FFT_SIZE];
        double[] imB = new double[FFT_SIZE];
        for (int ch = 0; ch < channels; ch++) {
            // Letzter Frame wird mit Nullen aufgefüllt, damit auch kurze Puffer vollständig analysiert werden.
            for (int start = 0; start == 0 || start < frames; start += HOP) {
                for (int i = 0; i < FFT_SIZE; i++) {
                    int f = start + i;
                    boolean in = f < frames;
                    reA[i] = in ? finite(rendered[f * channels + ch]) * window[i] : 0.0;
                    reB[i] = in ? finite(reference[f * channels + ch]) * window[i] : 0.0;
                    imA[i] = 0.0;
                    imB[i] = 0.0;
                }
                fft(reA, imA);
                fft(reB, imB);
                for (int k = 0; k <= FFT_SIZE / 2; k++) {
                    double magA = Math.hypot(reA[k], imA[k]);
                    double magB = Math.hypot(reB[k], imB[k]);
                    errorEnergy += (magA - magB) * (magA - magB);
                    referenceEnergy += magB * magB;
                }
                if (start + FFT_SIZE >= frames) {
                    break;
                }
            }
        }
        if (referenceEnergy <= 0.0) {
            throw new IllegalArgumentException("Referenz ist still");
        }
        if (errorEnergy <= 0.0) {
            return FLOOR_DB;
        }
        return Math.max(FLOOR_DB, 10.0 * Math.log10(errorEnergy / referenceEnergy));
    }

    private static double finite(float value) {
        return Float.isFinite(value) ? value : 0.0;
    }

    private static double[] hann() {
        double[] w = new double[FFT_SIZE];
        for (int i = 0; i < FFT_SIZE; i++) {
            w[i] = 0.5 - 0.5 * Math.cos(2.0 * Math.PI * i / FFT_SIZE);
        }
        return w;
    }

    /** Radix-2-FFT (in place, Vorwärtsrichtung). */
    private static void fft(double[] re, double[] im) {
        int n = re.length;
        for (int i = 1, j = 0; i < n; i++) {
            int bit = n >> 1;
            for (; (j & bit) != 0; bit >>= 1) {
                j ^= bit;
            }
            j ^= bit;
            if (i < j) {
                double t = re[i];
                re[i] = re[j];
                re[j] = t;
                t = im[i];
                im[i] = im[j];
                im[j] = t;
            }
        }
        for (int len = 2; len <= n; len <<= 1) {
            double angle = -2.0 * Math.PI / len;
            double wr = Math.cos(angle);
            double wi = Math.sin(angle);
            for (int i = 0; i < n; i += len) {
                double cr = 1.0;
                double ci = 0.0;
                for (int k = 0; k < len / 2; k++) {
                    int a = i + k;
                    int b = a + len / 2;
                    double xr = re[b] * cr - im[b] * ci;
                    double xi = re[b] * ci + im[b] * cr;
                    re[b] = re[a] - xr;
                    im[b] = im[a] - xi;
                    re[a] += xr;
                    im[a] += xi;
                    double next = cr * wr - ci * wi;
                    ci = cr * wi + ci * wr;
                    cr = next;
                }
            }
        }
    }
}
