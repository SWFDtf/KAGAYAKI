package de.swfdtf.vfx;

import java.util.Objects;

/**
 * Audio-reaktives VFX-Modul zur Modulation von Partikelgröße und Spawn-Rate nach FFT-Bändern ({@code #4950}).
 *
 * <p>Analysiert kurze Hann-gefensterte PCM-Blöcke (z. B. 512 Samples bei 48 kHz &asymp; 10,7 ms Latenz) über
 * eine exakte reale DFT in die drei Energiebänder Bass (20–250 Hz), Mitten (250–2000 Hz) und Höhen (2000–8000 Hz)
 * und überträgt die Bass-Modulation direkt auf eine laufende CPU-Instanz in {@link VfxWorld}.</p>
 */
public final class AudioReactiveModule {

    /**
     * Berechnete Energieanteile je Frequenzband (normiert auf {@code >= 0}).
     *
     * @param bass Energie im Bass-Band (20–250 Hz)
     * @param mid Energie im Mitten-Band (250–2000 Hz)
     * @param high Energie im Höhen-Band (2000–8000 Hz)
     */
    public record BandEnergies(float bass, float mid, float high) {
    }

    private final float sampleRate;
    private final int windowSize;
    private final float baseSizeScale;
    private final float bassSizeGain;
    private final float baseSpawnRate;
    private final float bassRateGain;
    private BandEnergies lastBands = new BandEnergies(0f, 0f, 0f);

    /**
     * Erzeugt ein Modul mit Standard-Modulation ({@code baseSize = 1.0}, {@code bassGain = 2.0}).
     *
     * @param sampleRate Abtastrate in Hz (&gt; 0)
     * @param windowSize Fensterlänge in Samples (z. B. 512)
     */
    public AudioReactiveModule(float sampleRate, int windowSize) {
        this(sampleRate, windowSize, 1.0f, 2.0f, 20.0f, 40.0f);
    }

    /**
     * Erzeugt ein konfigurierbares audio-reaktives Modul.
     *
     * @param sampleRate Abtastrate in Hz (&gt; 0)
     * @param windowSize Fensterlänge in Samples (&ge; 16)
     * @param baseSizeScale Basis-Größenskalierung
     * @param bassSizeGain zusätzliche Größenskalierung je Bass-Einheit
     * @param baseSpawnRate Basis-Spawn-Rate
     * @param bassRateGain zusätzliche Spawn-Rate je Bass-Einheit
     */
    public AudioReactiveModule(float sampleRate, int windowSize, float baseSizeScale, float bassSizeGain,
                               float baseSpawnRate, float bassRateGain) {
        if (!(sampleRate > 0f) || windowSize < 16) {
            throw new IllegalArgumentException("Ungültige AudioReactiveModule-Parameter");
        }
        this.sampleRate = sampleRate;
        this.windowSize = windowSize;
        this.baseSizeScale = baseSizeScale;
        this.bassSizeGain = bassSizeGain;
        this.baseSpawnRate = baseSpawnRate;
        this.bassRateGain = bassRateGain;
    }

    /**
     * Analysiert ein PCM-Fenster und wendet die Band-Modulation sofort auf die angegebene CPU-Effekt-Instanz an.
     *
     * @param samples Monosignal in {@code [-1, 1]} (mindestens {@code windowSize} oder kürzer)
     * @param world VFX-Welt
     * @param handle Handle einer aktiven CPU-Instanz
     * @return berechnete Bandenergien
     */
    public BandEnergies analyzeAndApply(float[] samples, VfxWorld world, int handle) {
        Objects.requireNonNull(samples, "samples");
        Objects.requireNonNull(world, "world");
        BandEnergies bands = analyze(samples, sampleRate);
        this.lastBands = bands;
        if (world.isAlive(handle)) {
            world.setSizeScale(handle, currentSizeScale());
            world.setSpawnRate(handle, currentSpawnRate());
        }
        return bands;
    }

    /**
     * Berechnet die Bandenergien (Bass, Mitten, Höhen) eines Hann-gefensterten PCM-Signals.
     *
     * @param samples Monosamples
     * @param sampleRate Abtastrate in Hz
     * @return Bandenergien
     */
    public static BandEnergies analyze(float[] samples, float sampleRate) {
        Objects.requireNonNull(samples, "samples");
        int n = samples.length;
        if (n < 2) {
            return new BandEnergies(0f, 0f, 0f);
        }
        float[] windowed = new float[n];
        for (int i = 0; i < n; i++) {
            double hann = 0.5 * (1.0 - Math.cos(2.0 * Math.PI * i / (n - 1)));
            windowed[i] = (float) (samples[i] * hann);
        }
        float bass = bandEnergy(windowed, sampleRate, 20f, 250f);
        float mid = bandEnergy(windowed, sampleRate, 250f, 2000f);
        float high = bandEnergy(windowed, sampleRate, 2000f, 8000f);
        return new BandEnergies(bass, mid, high);
    }

    /**
     * Liefert die zuletzt berechnete Größenskalierung.
     *
     * @return Größenskalierung
     */
    public float currentSizeScale() {
        return Math.max(0.01f, baseSizeScale + lastBands.bass() * bassSizeGain);
    }

    /**
     * Liefert die zuletzt berechnete Spawn-Rate.
     *
     * @return Spawn-Rate
     */
    public float currentSpawnRate() {
        return Math.max(0f, baseSpawnRate + lastBands.bass() * bassRateGain);
    }

    /**
     * Liefert die analytische Fenster-Latenz in Millisekunden.
     *
     * @return Latenz in ms
     */
    public float latencyMillis() {
        return (windowSize / sampleRate) * 1000f;
    }

    /**
     * Liefert die zuletzt gemessenen Bandenergien.
     *
     * @return Bandenergien
     */
    public BandEnergies lastBands() {
        return lastBands;
    }

    private static float bandEnergy(float[] signal, float sampleRate, float fMin, float fMax) {
        int n = signal.length;
        int kMin = Math.max(1, (int) Math.floor(fMin * n / sampleRate));
        int kMax = Math.min(n / 2, (int) Math.floor(fMax * n / sampleRate));
        if (kMax < kMin) {
            return 0f;
        }
        double sum = 0.0;
        int bins = 0;
        for (int k = kMin; k <= kMax; k++) {
            double re = 0.0;
            double im = 0.0;
            double omega = 2.0 * Math.PI * k / n;
            for (int i = 0; i < n; i++) {
                double angle = omega * i;
                re += signal[i] * Math.cos(angle);
                im -= signal[i] * Math.sin(angle);
            }
            double mag = Math.sqrt(re * re + im * im) / (n * 0.25);
            sum = Math.max(sum, mag);
            bins++;
        }
        return bins == 0 ? 0f : (float) sum;
    }
}
