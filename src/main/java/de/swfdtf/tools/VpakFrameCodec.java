package de.swfdtf.tools;

import java.io.IOException;

/**
 * SPI für den Frame-Codec eines {@code .vpak}-v3-Eintrags ({@code #2824}).
 *
 * <p>Jeder Frame wird unabhängig kodiert, damit {@link VpakSeekableChannel} einzelne Frames ohne Vorgänger
 * dekomprimieren kann. Referenz-Implementierungen sind {@link ZstdFrameCodec} (Zstd-Frames, Raw/RLE-Blöcke) und
 * {@link DeflateFrameCodec}; ein nativer Zstd-Codec kann sich unter derselben {@link #id()} registrieren.</p>
 */
public interface VpakFrameCodec {

    /**
     * Liefert die im Inhaltsverzeichnis gespeicherte Codec-Kennung.
     *
     * @return Kennung (1..255)
     */
    int id();

    /**
     * Liefert einen lesbaren Namen.
     *
     * @return Codec-Name
     */
    String name();

    /**
     * Kodiert einen Frame.
     *
     * @param src Quelldaten
     * @param off Startindex
     * @param len Länge
     * @return kodierter, eigenständiger Frame
     */
    byte[] encodeFrame(byte[] src, int off, int len);

    /**
     * Dekodiert einen Frame.
     *
     * @param frame    kodierter Frame
     * @param off      Startindex im Frame-Puffer
     * @param len      Länge des kodierten Frames
     * @param dst      Zielpuffer
     * @param dstOff   Startindex im Ziel
     * @param expected erwartete dekodierte Länge laut Seek-Table
     * @return Anzahl dekodierter Bytes
     * @throws IOException wenn der Frame beschädigt oder nicht unterstützt ist
     */
    int decodeFrame(byte[] frame, int off, int len, byte[] dst, int dstOff, int expected) throws IOException;
}
