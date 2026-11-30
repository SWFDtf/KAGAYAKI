package de.swfdtf.tools;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.ReadableByteChannel;

/**
 * Content-Defined-Chunking nach FastCDC (Xia et al., USENIX ATC 2016) mit rollendem Gear-Hash ({@code #2827}).
 *
 * <p>Je Byte gilt {@code fp = (fp << 1) + GEAR[b]}; ein Schnitt erfolgt, wenn die oberen Bits von {@code fp} unter
 * der aktuellen Maske null sind. „Normalized Chunking“ (Stufe 2) nutzt bis zur Durchschnittsgröße eine strengere
 * Maske ({@code log2(avg) + 2} Bits) und danach eine lockerere ({@code log2(avg) - 2} Bits); die ersten
 * {@code min} Bytes eines Chunks werden übersprungen (Cut-Point-Skipping), bei {@code max} wird hart geschnitten.
 * Weil die Grenzen nur vom Inhalt der letzten 64 Bytes abhängen, verschieben Einfügungen/Löschungen nur die
 * Chunks in ihrer Nähe. Die Gear-Tabelle wird deterministisch aus SplitMix64 erzeugt.</p>
 */
public final class FastCdcChunker {

    /** Empfänger für gefundene Chunks. */
    @FunctionalInterface
    public interface ChunkSink {

        /**
         * Meldet einen Chunk.
         *
         * @param streamOffset Position des Chunks im Strom
         * @param data         Puffer mit dem Chunk
         * @param off          Startindex im Puffer
         * @param len          Chunk-Länge
         * @throws IOException wenn der Empfänger scheitert
         */
        void accept(long streamOffset, byte[] data, int off, int len) throws IOException;
    }

    private static final long[] GEAR = new long[256];

    static {
        long state = 0x2827_FA57_CDC0_0001L;
        for (int i = 0; i < 256; i++) {
            state += 0x9E3779B97F4A7C15L;
            long z = state;
            z = (z ^ (z >>> 30)) * 0xBF58476D1CE4E5B9L;
            z = (z ^ (z >>> 27)) * 0x94D049BB133111EBL;
            GEAR[i] = z ^ (z >>> 31);
        }
    }

    private final int minSize;
    private final int avgSize;
    private final int maxSize;
    private final long maskSmall;
    private final long maskLarge;

    /**
     * Erzeugt einen Chunker.
     *
     * @param minSize Mindestgröße (≥ 64)
     * @param avgSize Zielgröße, Zweierpotenz zwischen {@code minSize} und {@code maxSize}
     * @param maxSize Höchstgröße
     */
    public FastCdcChunker(int minSize, int avgSize, int maxSize) {
        if (minSize < 64 || Integer.bitCount(avgSize) != 1 || avgSize <= minSize || maxSize <= avgSize) {
            throw new IllegalArgumentException("Erwartet 64 <= min < avg (Zweierpotenz) < max");
        }
        this.minSize = minSize;
        this.avgSize = avgSize;
        this.maxSize = maxSize;
        int bits = Integer.numberOfTrailingZeros(avgSize);
        this.maskSmall = -1L << (64 - (bits + 2));
        this.maskLarge = -1L << (64 - Math.max(1, bits - 2));
    }

    /**
     * Standardparameter für {@code .vpak}-Deltas: 16 KiB / 64 KiB / 256 KiB.
     *
     * @return Chunker
     */
    public static FastCdcChunker forArchives() {
        return new FastCdcChunker(16 * 1024, 64 * 1024, 256 * 1024);
    }

    /**
     * Liefert die maximale Chunk-Größe.
     *
     * @return Höchstgröße in Bytes
     */
    public int maxSize() {
        return maxSize;
    }

    /**
     * Bestimmt die Länge des nächsten Chunks ab {@code off}.
     *
     * @param data Puffer
     * @param off  Startindex
     * @param len  verfügbare Bytes (am Stromende ggf. weniger als {@code maxSize})
     * @return Chunk-Länge ({@code 1 .. min(len, maxSize)})
     */
    public int cut(byte[] data, int off, int len) {
        if (len <= minSize) {
            return len;
        }
        int end = Math.min(len, maxSize);
        int normal = Math.min(end, avgSize);
        long fp = 0;
        int i = minSize;
        for (; i < normal; i++) {
            fp = (fp << 1) + GEAR[data[off + i] & 0xFF];
            if ((fp & maskSmall) == 0) {
                return i + 1;
            }
        }
        for (; i < end; i++) {
            fp = (fp << 1) + GEAR[data[off + i] & 0xFF];
            if ((fp & maskLarge) == 0) {
                return i + 1;
            }
        }
        return end;
    }

    /**
     * Zerlegt einen Strom vollständig in Chunks.
     *
     * @param source Quelle (wird bis zum Ende gelesen, nicht geschlossen)
     * @param sink   Empfänger
     * @return Anzahl Bytes
     * @throws IOException bei Lesefehlern oder Fehlern des Empfängers
     */
    public long chunk(ReadableByteChannel source, ChunkSink sink) throws IOException {
        byte[] buffer = new byte[Math.max(8 << 20, maxSize * 4)];
        int start = 0;
        int filled = 0;
        long streamOffset = 0;
        boolean eof = false;
        while (true) {
            if (!eof && filled - start < maxSize) {
                System.arraycopy(buffer, start, buffer, 0, filled - start);
                filled -= start;
                start = 0;
                ByteBuffer target = ByteBuffer.wrap(buffer, filled, buffer.length - filled);
                while (target.hasRemaining()) {
                    int n = source.read(target);
                    if (n < 0) {
                        eof = true;
                        break;
                    }
                }
                filled = target.position();
            }
            int available = filled - start;
            if (available == 0) {
                return streamOffset;
            }
            int len = cut(buffer, start, available);
            sink.accept(streamOffset, buffer, start, len);
            start += len;
            streamOffset += len;
        }
    }
}
