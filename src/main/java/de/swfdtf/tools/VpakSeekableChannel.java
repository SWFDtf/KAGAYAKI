package de.swfdtf.tools;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.ClosedChannelException;
import java.nio.channels.FileChannel;
import java.nio.channels.NonWritableChannelException;
import java.nio.channels.SeekableByteChannel;

/**
 * Wahlfreier Lesezugriff auf einen frameweise komprimierten {@code .vpak}-v3-Eintrag ({@code #2824}).
 *
 * <p>Beim Öffnen wird nur die Seek-Table (Zstd-Seekable-Format am Eintragsende) gelesen und in Präfixsummen
 * überführt. Die Frame-Suche ist bei gleich großen Frames O(1) ({@code offset / frameSize}), sonst O(log n).
 * {@link #read(long, int)} liest und dekodiert ausschließlich die Frames, die den angefragten Bereich überdecken;
 * der zuletzt dekodierte Frame wird zwischengespeichert. Positionsgebundene Lesezugriffe nutzen
 * {@link FileChannel#read(ByteBuffer, long)} und verändern die Position des gemeinsamen Dateikanals nicht.</p>
 */
public final class VpakSeekableChannel implements SeekableByteChannel {

    private final FileChannel file;
    private final VpakFrameCodec codec;
    private final int frameSize;
    private final long size;
    private final long[] compressedOffsets;
    private final long[] plainOffsets;
    private final boolean uniformFrames;
    private byte[] frameBuffer = new byte[0];
    private byte[] cache = new byte[0];
    private int cachedFrame = -1;
    private int cachedLength;
    private long position;
    private boolean open = true;
    private long framesDecoded;
    private long compressedBytesRead;

    VpakSeekableChannel(FileChannel file, VpakV3Writer.EntryInfo info, VpakFrameCodec codec) throws IOException {
        this.file = file;
        this.codec = codec;
        this.frameSize = info.frameSize();
        this.size = info.uncompressedSize();
        long entryEnd = info.dataOffset() + info.storedSize();
        ByteBuffer footer = VpakV3Archive.readAt(file, entryEnd - VpakV3Writer.SEEK_FOOTER_SIZE,
                VpakV3Writer.SEEK_FOOTER_SIZE).order(ByteOrder.LITTLE_ENDIAN);
        int frames = footer.getInt();
        int descriptor = footer.get() & 0xFF;
        if (footer.getInt() != VpakV3Writer.SEEKABLE_MAGIC || frames < 0 || (descriptor & 0x7C) != 0) {
            throw new IOException("Beschädigte Seek-Table in " + info.path());
        }
        int entrySize = (descriptor & 0x80) != 0 ? 12 : 8;
        int tableSize = frames * entrySize;
        long tableStart = entryEnd - VpakV3Writer.SEEK_FOOTER_SIZE - tableSize;
        ByteBuffer skippableHeader = VpakV3Archive.readAt(file, tableStart - 8, 8).order(ByteOrder.LITTLE_ENDIAN);
        if (skippableHeader.getInt() != VpakV3Writer.SKIPPABLE_MAGIC
                || skippableHeader.getInt() != tableSize + VpakV3Writer.SEEK_FOOTER_SIZE) {
            throw new IOException("Seek-Table ist kein Zstd-Skippable-Frame in " + info.path());
        }
        ByteBuffer table = VpakV3Archive.readAt(file, tableStart, tableSize).order(ByteOrder.LITTLE_ENDIAN);
        compressedOffsets = new long[frames + 1];
        plainOffsets = new long[frames + 1];
        compressedOffsets[0] = info.dataOffset();
        boolean uniform = true;
        int maxCompressed = 0;
        for (int i = 0; i < frames; i++) {
            int compressed = table.getInt();
            int plain = table.getInt();
            if (entrySize == 12) {
                table.getInt();
            }
            if (compressed < 0 || plain < 0) {
                throw new IOException("Ungültiger Seek-Table-Eintrag " + i + " in " + info.path());
            }
            maxCompressed = Math.max(maxCompressed, compressed);
            uniform &= plain == frameSize || i == frames - 1;
            compressedOffsets[i + 1] = compressedOffsets[i] + compressed;
            plainOffsets[i + 1] = plainOffsets[i] + plain;
        }
        if (plainOffsets[frames] != size || compressedOffsets[frames] != tableStart - 8) {
            throw new IOException("Seek-Table passt nicht zur Eintragsgröße in " + info.path());
        }
        uniformFrames = uniform;
        frameBuffer = new byte[maxCompressed];
    }

    /**
     * Liest {@code length} Bytes ab {@code offset} des Klartexts.
     *
     * @param offset Klartext-Position
     * @param length Anzahl Bytes (wird am Eintragsende gekürzt)
     * @return gelesene Bytes
     * @throws IOException bei Lese- oder Dekodierfehlern
     */
    public byte[] read(long offset, int length) throws IOException {
        if (offset < 0 || length < 0) {
            throw new IllegalArgumentException("offset/length negativ");
        }
        int n = (int) Math.max(0, Math.min(length, size - offset));
        byte[] out = new byte[n];
        read(offset, out, 0, n);
        return out;
    }

    /**
     * Liest in ein vorhandenes Array.
     *
     * @param offset Klartext-Position
     * @param dst    Ziel
     * @param dstOff Startindex im Ziel
     * @param length gewünschte Länge
     * @return tatsächlich gelesene Bytes ({@code -1} am Ende)
     * @throws IOException bei Lese- oder Dekodierfehlern
     */
    public synchronized int read(long offset, byte[] dst, int dstOff, int length) throws IOException {
        ensureOpen();
        if (offset >= size) {
            return length == 0 ? 0 : -1;
        }
        int total = (int) Math.min(length, size - offset);
        int done = 0;
        while (done < total) {
            long pos = offset + done;
            int frame = frameIndex(pos);
            loadFrame(frame);
            int inFrame = (int) (pos - plainOffsets[frame]);
            int n = Math.min(total - done, cachedLength - inFrame);
            System.arraycopy(cache, inFrame, dst, dstOff + done, n);
            done += n;
        }
        return total;
    }

    /**
     * Liefert den Index des Frames, der die Klartext-Position enthält.
     *
     * @param plainPosition Klartext-Position (0 .. size-1)
     * @return Frame-Index
     */
    public int frameIndex(long plainPosition) {
        if (uniformFrames) {
            return (int) (plainPosition / frameSize);
        }
        int lo = 0;
        int hi = plainOffsets.length - 2;
        while (lo < hi) {
            int mid = (lo + hi + 1) >>> 1;
            if (plainOffsets[mid] <= plainPosition) {
                lo = mid;
            } else {
                hi = mid - 1;
            }
        }
        return lo;
    }

    /**
     * Liefert die Anzahl Frames.
     *
     * @return Frame-Anzahl
     */
    public int frameCount() {
        return plainOffsets.length - 1;
    }

    /**
     * Liefert, wie viele Frames bisher dekodiert wurden.
     *
     * @return Anzahl Dekodierungen
     */
    public synchronized long framesDecoded() {
        return framesDecoded;
    }

    /**
     * Liefert, wie viele komprimierte Bytes bisher von der Platte gelesen wurden.
     *
     * @return gelesene Bytes
     */
    public synchronized long compressedBytesRead() {
        return compressedBytesRead;
    }

    @Override
    public synchronized int read(ByteBuffer dst) throws IOException {
        ensureOpen();
        if (position >= size) {
            return -1;
        }
        int want = (int) Math.min(dst.remaining(), size - position);
        byte[] tmp = read(position, want);
        dst.put(tmp);
        position += tmp.length;
        return tmp.length;
    }

    @Override
    public int write(ByteBuffer src) {
        throw new NonWritableChannelException();
    }

    @Override
    public synchronized long position() throws IOException {
        ensureOpen();
        return position;
    }

    @Override
    public synchronized SeekableByteChannel position(long newPosition) throws IOException {
        ensureOpen();
        if (newPosition < 0) {
            throw new IllegalArgumentException("Position negativ");
        }
        position = newPosition;
        return this;
    }

    @Override
    public long size() {
        return size;
    }

    @Override
    public SeekableByteChannel truncate(long newSize) {
        throw new NonWritableChannelException();
    }

    @Override
    public synchronized boolean isOpen() {
        return open;
    }

    /**
     * Schließt nur diesen Kanal; der Dateikanal des Archivs bleibt offen.
     */
    @Override
    public synchronized void close() {
        open = false;
        cache = new byte[0];
        frameBuffer = new byte[0];
    }

    private void loadFrame(int frame) throws IOException {
        if (frame == cachedFrame) {
            return;
        }
        int compressed = (int) (compressedOffsets[frame + 1] - compressedOffsets[frame]);
        int plain = (int) (plainOffsets[frame + 1] - plainOffsets[frame]);
        ByteBuffer target = ByteBuffer.wrap(frameBuffer, 0, compressed);
        long pos = compressedOffsets[frame];
        while (target.hasRemaining()) {
            int n = file.read(target, pos);
            if (n < 0) {
                throw new java.io.EOFException("Frame " + frame + " abgeschnitten");
            }
            pos += n;
        }
        if (cache.length < plain) {
            cache = new byte[Math.max(plain, frameSize)];
        }
        cachedFrame = -1;
        int decoded = codec.decodeFrame(frameBuffer, 0, compressed, cache, 0, plain);
        if (decoded != plain) {
            throw new IOException("Frame " + frame + " liefert " + decoded + " statt " + plain + " Bytes");
        }
        cachedFrame = frame;
        cachedLength = plain;
        framesDecoded++;
        compressedBytesRead += compressed;
    }

    private void ensureOpen() throws ClosedChannelException {
        if (!open) {
            throw new ClosedChannelException();
        }
    }
}
