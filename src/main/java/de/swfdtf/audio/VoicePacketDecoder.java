package de.swfdtf.audio;

/**
 * SPI eines paketweisen Sprach-Decoders für verlustbehaftete Voice-Chat-Streams ({@code #2047}).
 *
 * <p>Die Semantik entspricht {@code opus_decode}: ein regulärer Aufruf dekodiert ein Paket, ein Aufruf ohne Paket
 * ({@link #conceal(float[])}) erzeugt Paketverlust-Verschleierung (PLC) und {@link #decodeFec(byte[], int, float[])}
 * rekonstruiert den <em>vorherigen</em>, verlorenen Rahmen aus den Redundanzdaten (In-Band-FEC) des Folgepakets.
 * Der Opus-Bitstrom-Decoder {@link OpusVoicePacketDecoder} (Concentus) implementiert diese Schnittstelle; der
 * {@link VoiceJitterBuffer} kennt nur dieses Interface.</p>
 */
public interface VoicePacketDecoder {

    /**
     * Abtastrate der Ausgabe.
     *
     * @return Abtastrate in Hz
     */
    int sampleRate();

    /**
     * Rahmengröße (Samples je Paket, mono).
     *
     * @return Samples je Rahmen
     */
    int frameSamples();

    /**
     * Gibt an, ob {@link #decodeFec(byte[], int, float[])} unterstützt wird.
     *
     * @return {@code true} bei vorhandener In-Band-FEC
     */
    boolean supportsFec();

    /**
     * Dekodiert ein reguläres Paket.
     *
     * @param packet Paketdaten
     * @param length Länge in Bytes
     * @param out    Ausgaberahmen der Länge {@link #frameSamples()}
     */
    void decode(byte[] packet, int length, float[] out);

    /**
     * Rekonstruiert den dem Paket vorausgehenden, verlorenen Rahmen aus dessen FEC-Daten.
     *
     * @param nextPacket das auf den verlorenen Rahmen folgende Paket
     * @param length     Länge in Bytes
     * @param out        Ausgaberahmen der Länge {@link #frameSamples()}
     */
    void decodeFec(byte[] nextPacket, int length, float[] out);

    /**
     * Erzeugt einen verschleierten Ersatzrahmen (PLC) ohne Paket.
     *
     * @param out Ausgaberahmen der Länge {@link #frameSamples()}
     */
    void conceal(float[] out);
}
