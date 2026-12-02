package de.swfdtf.audio;

/**
 * SPI einer Mikrofon-Aufnahmequelle ({@code #2048}); Referenzimplementierung ist {@link OpenAlCaptureSource}.
 */
public interface CaptureSource extends AutoCloseable {

    /**
     * Aufnahmerate des Geräts.
     *
     * @return Rate in Hz
     */
    int sampleRate();

    /**
     * Startet die Aufnahme.
     */
    void start();

    /**
     * Liest verfügbare Samples (nicht blockierend).
     *
     * @param dst Ziel (mono, normiert auf [-1, 1])
     * @return Zahl gelesener Samples (0 = nichts verfügbar)
     */
    int read(float[] dst);

    /**
     * Beendet die Aufnahme und gibt das Gerät frei.
     */
    @Override
    void close();
}
