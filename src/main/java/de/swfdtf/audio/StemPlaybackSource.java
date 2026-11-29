package de.swfdtf.audio;

/**
 * SPI einer abspielenden Musik-Stem-Quelle für die {@link StemClock} ({@code #2023}).
 *
 * <p>Ein OpenAL-Backend liest die Position über {@code AL_SAMPLE_OFFSET_LATENCY_SOFT}
 * (32.32-Festkomma, siehe {@link StemClock#fixed32ToSamples(long)}) bzw. {@code AL_SAMPLE_OFFSET}
 * und setzt die Ratenkorrektur über {@code AL_PITCH} oder den eigenen
 * {@link LagrangeResampler}. {@link SimulatedStemSource} ist die headless Referenz.</p>
 */
public interface StemPlaybackSource {

    /**
     * Aktuelle Wiedergabeposition in nativen Stem-Samples (mit Sub-Sample-Anteil).
     *
     * @return Position in Samples
     */
    double playbackPositionSamples();

    /**
     * Setzt das Ratenverhältnis für die Micro-Adjustments (1.0 = nominal).
     *
     * @param ratio Wiedergaberaten-Faktor
     */
    void setRateCorrection(double ratio);

    /**
     * Native Abtastrate des Stems.
     *
     * @return Abtastrate in Hz
     */
    int nativeSampleRate();
}
