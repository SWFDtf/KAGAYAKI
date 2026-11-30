package de.swfdtf.tools;

import java.io.IOException;
import java.util.Arrays;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * Frame-Codec mit rohem Deflate (RFC 1951) je Frame ({@code #2824}); echte Kompression in reinem Java für
 * {@code .vpak}-v3-Einträge.
 */
public final class DeflateFrameCodec implements VpakFrameCodec {

    /** Codec-Kennung im Inhaltsverzeichnis. */
    public static final int ID = 2;

    private final int level;

    /**
     * Erzeugt den Codec mit Kompressionsstufe 6.
     */
    public DeflateFrameCodec() {
        this(6);
    }

    /**
     * Erzeugt den Codec.
     *
     * @param level Deflate-Stufe 0..9
     */
    public DeflateFrameCodec(int level) {
        if (level < 0 || level > 9) {
            throw new IllegalArgumentException("Deflate-Stufe 0..9 erwartet: " + level);
        }
        this.level = level;
    }

    @Override
    public int id() {
        return ID;
    }

    @Override
    public String name() {
        return "deflate";
    }

    @Override
    public byte[] encodeFrame(byte[] src, int off, int len) {
        Deflater deflater = new Deflater(level, true);
        try {
            deflater.setInput(src, off, len);
            deflater.finish();
            byte[] out = new byte[len + len / 64 + 64];
            int written = 0;
            while (!deflater.finished()) {
                if (written == out.length) {
                    out = Arrays.copyOf(out, out.length * 2);
                }
                written += deflater.deflate(out, written, out.length - written);
            }
            return Arrays.copyOf(out, written);
        } finally {
            deflater.end();
        }
    }

    @Override
    public int decodeFrame(byte[] frame, int off, int len, byte[] dst, int dstOff, int expected)
            throws IOException {
        Inflater inflater = new Inflater(true);
        try {
            inflater.setInput(frame, off, len);
            int total = 0;
            while (total < expected && !inflater.finished()) {
                int n = inflater.inflate(dst, dstOff + total, expected - total);
                if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                    break;
                }
                total += n;
            }
            if (total != expected) {
                throw new IOException("Deflate-Frame unvollständig: " + total + " statt " + expected + " Bytes");
            }
            return total;
        } catch (DataFormatException ex) {
            throw new IOException("Beschädigter Deflate-Frame", ex);
        } finally {
            inflater.end();
        }
    }
}
