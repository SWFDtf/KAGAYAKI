package de.swfdtf.tools;

import java.io.IOException;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.nio.ByteOrder;

/**
 * Zstandard-Frame-Codec (RFC 8878) in reinem Java für {@code .vpak}-v3-Einträge ({@code #2824}).
 *
 * <p>Abgegrenzte Teilmenge: Der Encoder schreibt spezifikationskonforme Zstd-Frames (Magic {@code 0xFD2FB528},
 * Single-Segment, Frame-Content-Size, Content-Checksum = XXH64) aus {@code Raw}- und {@code RLE}-Blöcken; diese
 * Frames dekodiert jedes Zstd-Werkzeug. Der Decoder liest Frames aus {@code Raw}-/{@code RLE}-Blöcken beliebiger
 * Herkunft; entropiekodierte {@code Compressed}-Blöcke (FSE/Huffman) sind nicht implementiert und erfordern einen
 * nativen Codec, der sich über {@link VpakFrameCodec} unter {@link #ID} registriert. Für echte Kompression in
 * reinem Java steht {@link DeflateFrameCodec} bereit.</p>
 */
public final class ZstdFrameCodec implements VpakFrameCodec {

    /** Codec-Kennung im Inhaltsverzeichnis. */
    public static final int ID = 1;

    /** Zstd-Frame-Magic (Little Endian). */
    public static final int FRAME_MAGIC = 0xFD2FB528;

    /** Maximale Blockgröße laut Spezifikation. */
    public static final int MAX_BLOCK_SIZE = 128 * 1024;

    private static final VarHandle LONG_LE =
            MethodHandles.byteArrayViewVarHandle(long[].class, ByteOrder.LITTLE_ENDIAN);
    private static final VarHandle INT_LE =
            MethodHandles.byteArrayViewVarHandle(int[].class, ByteOrder.LITTLE_ENDIAN);
    private static final long P1 = 0x9E3779B185EBCA87L;
    private static final long P2 = 0xC2B2AE3D27D4EB4FL;
    private static final long P3 = 0x165667B19E3779F9L;
    private static final long P4 = 0x85EBCA77C2B2AE63L;
    private static final long P5 = 0x27D4EB2F165667C5L;
    private static final int BLOCK_RAW = 0;
    private static final int BLOCK_RLE = 1;
    private static final int BLOCK_COMPRESSED = 2;

    /**
     * Erzeugt den Codec (zustandslos, threadsicher).
     */
    public ZstdFrameCodec() {
    }

    @Override
    public int id() {
        return ID;
    }

    @Override
    public String name() {
        return "zstd";
    }

    @Override
    public byte[] encodeFrame(byte[] src, int off, int len) {
        int fcsBytes;
        int fcsFlag;
        if (len < 256) {
            fcsFlag = 0;
            fcsBytes = 1;
        } else if (len < 65536 + 256) {
            fcsFlag = 1;
            fcsBytes = 2;
        } else {
            fcsFlag = 2;
            fcsBytes = 4;
        }
        int blocks = Math.max(1, (len + MAX_BLOCK_SIZE - 1) / MAX_BLOCK_SIZE);
        byte[] out = new byte[4 + 1 + fcsBytes + blocks * 3 + len + 4];
        int p = 0;
        INT_LE.set(out, p, FRAME_MAGIC);
        p += 4;
        out[p++] = (byte) ((fcsFlag << 6) | 0x20 | 0x04);
        long fcs = fcsFlag == 1 ? len - 256 : len;
        for (int i = 0; i < fcsBytes; i++) {
            out[p++] = (byte) (fcs >>> (8 * i));
        }
        int pos = 0;
        do {
            int size = Math.min(MAX_BLOCK_SIZE, len - pos);
            boolean last = pos + size >= len;
            boolean rle = size > 1 && isRun(src, off + pos, size);
            int header = (last ? 1 : 0) | ((rle ? BLOCK_RLE : BLOCK_RAW) << 1) | (size << 3);
            out[p++] = (byte) header;
            out[p++] = (byte) (header >>> 8);
            out[p++] = (byte) (header >>> 16);
            if (rle) {
                out[p++] = src[off + pos];
            } else {
                System.arraycopy(src, off + pos, out, p, size);
                p += size;
            }
            pos += size;
        } while (pos < len);
        INT_LE.set(out, p, (int) xxh64(src, off, len, 0L));
        p += 4;
        return p == out.length ? out : java.util.Arrays.copyOf(out, p);
    }

    @Override
    public int decodeFrame(byte[] frame, int off, int len, byte[] dst, int dstOff, int expected)
            throws IOException {
        int end = off + len;
        int p = off;
        require(len >= 6, "Zstd-Frame zu kurz");
        require((int) INT_LE.get(frame, p) == FRAME_MAGIC, "Zstd-Frame-Magic fehlt");
        p += 4;
        int descriptor = frame[p++] & 0xFF;
        int fcsFlag = descriptor >>> 6;
        boolean singleSegment = (descriptor & 0x20) != 0;
        require((descriptor & 0x08) == 0, "Reserviertes Bit im Zstd-Frame-Header gesetzt");
        boolean checksum = (descriptor & 0x04) != 0;
        int dictFlag = descriptor & 0x03;
        if (!singleSegment) {
            p++;
        }
        int dictBytes = dictFlag == 0 ? 0 : 1 << (dictFlag - 1);
        long dictId = 0;
        for (int i = 0; i < dictBytes; i++) {
            dictId |= (long) (frame[p++] & 0xFF) << (8 * i);
        }
        require(dictId == 0, "Zstd-Wörterbücher werden nicht unterstützt");
        int fcsBytes = fcsFlag == 0 ? (singleSegment ? 1 : 0) : 1 << fcsFlag;
        long fcs = -1;
        if (fcsBytes > 0) {
            fcs = 0;
            for (int i = 0; i < fcsBytes; i++) {
                fcs |= (long) (frame[p++] & 0xFF) << (8 * i);
            }
            if (fcsBytes == 2) {
                fcs += 256;
            }
        }
        int out = 0;
        boolean last = false;
        while (!last) {
            require(p + 3 <= end, "Zstd-Blockkopf abgeschnitten");
            int header = (frame[p] & 0xFF) | (frame[p + 1] & 0xFF) << 8 | (frame[p + 2] & 0xFF) << 16;
            p += 3;
            last = (header & 1) != 0;
            int type = (header >>> 1) & 3;
            int size = header >>> 3;
            require(size <= MAX_BLOCK_SIZE, "Zstd-Block zu groß");
            require(out + size <= expected, "Zstd-Frame länger als erwartet");
            if (type == BLOCK_RAW) {
                require(p + size <= end, "Zstd-Raw-Block abgeschnitten");
                System.arraycopy(frame, p, dst, dstOff + out, size);
                p += size;
            } else if (type == BLOCK_RLE) {
                require(p < end, "Zstd-RLE-Block abgeschnitten");
                java.util.Arrays.fill(dst, dstOff + out, dstOff + out + size, frame[p++]);
            } else if (type == BLOCK_COMPRESSED) {
                throw new IOException("Entropiekodierte Zstd-Blöcke erfordern einen nativen Codec (SPI, ID "
                        + ID + ")");
            } else {
                throw new IOException("Reservierter Zstd-Blocktyp");
            }
            out += size;
        }
        require(fcs < 0 || fcs == out, "Zstd-Frame-Content-Size passt nicht");
        require(out == expected, "Zstd-Frame kürzer als erwartet");
        if (checksum) {
            require(p + 4 <= end, "Zstd-Checksumme fehlt");
            int stored = (int) INT_LE.get(frame, p);
            require(stored == (int) xxh64(dst, dstOff, out, 0L), "Zstd-Content-Checksum (XXH64) falsch");
        }
        return out;
    }

    /**
     * Berechnet XXH64 (wie von Zstd für Content-Checksum und Seek-Table verwendet).
     *
     * @param data Daten
     * @param off  Startindex
     * @param len  Länge
     * @param seed Seed
     * @return 64-Bit-Hash
     */
    public static long xxh64(byte[] data, int off, int len, long seed) {
        int p = off;
        int end = off + len;
        long h;
        if (len >= 32) {
            long v1 = seed + P1 + P2;
            long v2 = seed + P2;
            long v3 = seed;
            long v4 = seed - P1;
            int limit = end - 32;
            while (p <= limit) {
                v1 = round(v1, (long) LONG_LE.get(data, p));
                v2 = round(v2, (long) LONG_LE.get(data, p + 8));
                v3 = round(v3, (long) LONG_LE.get(data, p + 16));
                v4 = round(v4, (long) LONG_LE.get(data, p + 24));
                p += 32;
            }
            h = Long.rotateLeft(v1, 1) + Long.rotateLeft(v2, 7) + Long.rotateLeft(v3, 12) + Long.rotateLeft(v4, 18);
            h = merge(h, v1);
            h = merge(h, v2);
            h = merge(h, v3);
            h = merge(h, v4);
        } else {
            h = seed + P5;
        }
        h += len;
        while (p + 8 <= end) {
            h ^= round(0, (long) LONG_LE.get(data, p));
            h = Long.rotateLeft(h, 27) * P1 + P4;
            p += 8;
        }
        if (p + 4 <= end) {
            h ^= ((int) INT_LE.get(data, p) & 0xFFFFFFFFL) * P1;
            h = Long.rotateLeft(h, 23) * P2 + P3;
            p += 4;
        }
        while (p < end) {
            h ^= (data[p++] & 0xFFL) * P5;
            h = Long.rotateLeft(h, 11) * P1;
        }
        h ^= h >>> 33;
        h *= P2;
        h ^= h >>> 29;
        h *= P3;
        h ^= h >>> 32;
        return h;
    }

    private static long round(long acc, long input) {
        return Long.rotateLeft(acc + input * P2, 31) * P1;
    }

    private static long merge(long acc, long value) {
        return (acc ^ round(0, value)) * P1 + P4;
    }

    private static boolean isRun(byte[] src, int off, int len) {
        byte first = src[off];
        for (int i = off + 1; i < off + len; i++) {
            if (src[i] != first) {
                return false;
            }
        }
        return true;
    }

    private static void require(boolean condition, String message) throws IOException {
        if (!condition) {
            throw new IOException(message);
        }
    }
}
