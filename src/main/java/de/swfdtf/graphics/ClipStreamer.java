package de.swfdtf.graphics;

import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Segmentbasiertes Disk-Streaming langer Cutscene-Clips mit fest begrenztem LRU-Vorlade-Puffer ({@code #4928}).
 *
 * <p>Liest unkomprimierte Animationssegmente im Format {@code KCTS} direkt per {@link FileChannel} on-demand und
 * verdrängt älteste Segmente automatisch, sodass die konfigurierte Speichergrenze (Standard 8 MiB) niemals
 * überschritten wird.</p>
 */
public final class ClipStreamer implements PoseSource, AutoCloseable {

    /** Standard-Speicherbudget: 8 MiB. */
    public static final long DEFAULT_MAX_CACHE_BYTES = 8L * 1024L * 1024L;

    private static final int MAGIC = 0x4B435453; // "KCTS"
    private static final int VERSION = 1;
    private static final int HEADER_BYTES = 24;
    private static final int F = PoseBuffer.FLOATS_PER_BONE;

    private final FileChannel channel;
    private final int boneCount;
    private final int frameCount;
    private final float frameRate;
    private final int segmentFrames;
    private final int segmentCount;
    private final long maxCacheBytes;
    private final int frameFloats;
    private final int frameBytes;

    private final LinkedHashMap<Integer, float[]> cache = new LinkedHashMap<>(16, 0.75f, true);
    private long cachedBytes;
    private long diskReads;

    /**
     * Öffnet eine gestreamte Cutscene-Datei mit dem Standard-Budget von 8 MiB.
     *
     * @param file Pfad zur {@code .kcts}-Datei
     * @throws IOException bei Lese- oder Formatfehlern
     */
    public ClipStreamer(Path file) throws IOException {
        this(file, DEFAULT_MAX_CACHE_BYTES);
    }

    /**
     * Öffnet eine gestreamte Cutscene-Datei mit konfigurierbarer Speicher-Obergrenze.
     *
     * @param file Pfad zur {@code .kcts}-Datei
     * @param maxCacheBytes maximaler Cache-Speicher in Bytes (&gt; 0)
     * @throws IOException bei Lese- oder Formatfehlern
     */
    public ClipStreamer(Path file, long maxCacheBytes) throws IOException {
        Objects.requireNonNull(file, "file");
        if (maxCacheBytes < 1L) {
            throw new IllegalArgumentException("maxCacheBytes muss > 0 sein");
        }
        this.maxCacheBytes = maxCacheBytes;
        this.channel = FileChannel.open(file, StandardOpenOption.READ);
        ByteBuffer header = ByteBuffer.allocate(HEADER_BYTES);
        readFully(channel, header, 0L);
        header.flip();
        int magic = header.getInt();
        int version = header.getInt();
        if (magic != MAGIC || version != VERSION) {
            channel.close();
            throw new IOException("Kein gültiges KCTS-Format");
        }
        this.boneCount = header.getInt();
        this.frameCount = header.getInt();
        this.frameRate = header.getFloat();
        this.segmentFrames = header.getInt();
        if (boneCount < 1 || frameCount < 1 || !(frameRate > 0f) || segmentFrames < 1) {
            channel.close();
            throw new IOException("Ungültige KCTS-Kopfdaten");
        }
        this.segmentCount = (frameCount + segmentFrames - 1) / segmentFrames;
        this.frameFloats = boneCount * F;
        this.frameBytes = frameFloats * Float.BYTES;
        if ((long) segmentFrames * frameBytes > maxCacheBytes) {
            channel.close();
            throw new IllegalArgumentException("Ein einzelnes Segment überschreitet maxCacheBytes");
        }
    }

    @Override
    public int boneCount() {
        return boneCount;
    }

    /**
     * Liefert die Gesamtanzahl der Frames.
     *
     * @return Frames
     */
    public int frameCount() {
        return frameCount;
    }

    /**
     * Liefert die Anzahl der Segmente in der Datei.
     *
     * @return Segmente
     */
    public int segmentCount() {
        return segmentCount;
    }

    /**
     * Liefert die Abtastrate in Hz.
     *
     * @return Frames pro Sekunde
     */
    public float frameRate() {
        return frameRate;
    }

    @Override
    public float duration() {
        return (frameCount - 1) / frameRate;
    }

    /**
     * Liefert die aktuell im LRU-Cache belegte Byte-Zahl.
     *
     * @return belegte Bytes (&le; {@link #maxCacheBytes()})
     */
    public long usedCacheBytes() {
        return cachedBytes;
    }

    /**
     * Liefert das konfigurierte Speicherbudget in Bytes.
     *
     * @return Budget in Bytes
     */
    public long maxCacheBytes() {
        return maxCacheBytes;
    }

    /**
     * Liefert die Anzahl der bisher durchgeführten Segment-Ladevorgänge von Disk.
     *
     * @return Disk-Reads
     */
    public long diskReads() {
        return diskReads;
    }

    /**
     * Lädt das Segment für die angegebene Zeit vorab in den Cache.
     *
     * @param timeSeconds Zielzeitpunkt in Sekunden
     */
    public void prefetch(float timeSeconds) {
        int frame = clampFrame((int) (Math.max(0f, timeSeconds) * frameRate));
        loadSegment(frame / segmentFrames);
    }

    @Override
    public void sample(float time, PoseBuffer out, int pose) {
        float f = Math.max(0f, Math.min(time * frameRate, frameCount - 1));
        int f0 = (int) f;
        int f1 = Math.min(f0 + 1, frameCount - 1);
        float t = f - f0;

        int seg0 = f0 / segmentFrames;
        int off0 = (f0 - seg0 * segmentFrames) * frameFloats;
        float[] s0 = loadSegment(seg0);

        int seg1 = f1 / segmentFrames;
        int off1 = (f1 - seg1 * segmentFrames) * frameFloats;
        float[] s1 = seg1 == seg0 ? s0 : loadSegment(seg1);

        int bs = out.boneStride();
        float[] block = PoseBuffer.workspace(out.poseStride()).out;
        float it = 1f - t;
        for (int b = 0; b < boneCount; b++) {
            int a = off0 + b * F;
            int c = off1 + b * F;
            block[b] = s0[a] * it + s1[c] * t;
            block[bs + b] = s0[a + 1] * it + s1[c + 1] * t;
            block[2 * bs + b] = s0[a + 2] * it + s1[c + 2] * t;
            float dot = s0[a + 3] * s1[c + 3] + s0[a + 4] * s1[c + 4]
                    + s0[a + 5] * s1[c + 5] + s0[a + 6] * s1[c + 6];
            float tb = dot < 0f ? -t : t;
            float qx = s0[a + 3] * it + s1[c + 3] * tb;
            float qy = s0[a + 4] * it + s1[c + 4] * tb;
            float qz = s0[a + 5] * it + s1[c + 5] * tb;
            float qw = s0[a + 6] * it + s1[c + 6] * tb;
            float inv = PoseMath.invLength(qx * qx + qy * qy + qz * qz + qw * qw);
            block[3 * bs + b] = qx * inv;
            block[4 * bs + b] = qy * inv;
            block[5 * bs + b] = qz * inv;
            block[6 * bs + b] = qw * inv;
            block[7 * bs + b] = s0[a + 7] * it + s1[c + 7] * t;
            block[8 * bs + b] = s0[a + 8] * it + s1[c + 8] * t;
            block[9 * bs + b] = s0[a + 9] * it + s1[c + 9] * t;
        }
        out.writeBlock(pose, block, 0);
    }

    @Override
    public void close() throws IOException {
        cache.clear();
        cachedBytes = 0L;
        channel.close();
    }

    /**
     * Schreibt einen {@link ClipAsset} als segmentierte {@code .kcts}-Datei.
     *
     * @param clip Quell-Clip
     * @param target Zieldatei
     * @param segmentFrames Frames pro Segment (&ge; 1)
     * @throws IOException bei Schreibfehlern
     */
    public static void writeClip(ClipAsset clip, Path target, int segmentFrames) throws IOException {
        Objects.requireNonNull(clip, "clip");
        Objects.requireNonNull(target, "target");
        if (segmentFrames < 1) {
            throw new IllegalArgumentException("segmentFrames muss >= 1 sein");
        }
        int bones = clip.boneCount();
        int frames = clip.frameCount();
        float[] frame = new float[bones * F];
        try (DataOutputStream out = new DataOutputStream(Files.newOutputStream(target))) {
            out.writeInt(MAGIC);
            out.writeInt(VERSION);
            out.writeInt(bones);
            out.writeInt(frames);
            out.writeFloat(clip.frameRate());
            out.writeInt(segmentFrames);
            for (int f = 0; f < frames; f++) {
                clip.readFrame(f, frame, 0);
                for (float v : frame) {
                    out.writeFloat(v);
                }
            }
        }
    }

    private float[] loadSegment(int segIndex) {
        float[] existing = cache.get(segIndex);
        if (existing != null) {
            return existing;
        }
        int startFrame = segIndex * segmentFrames;
        int count = Math.min(segmentFrames, frameCount - startFrame);
        int byteLen = count * frameBytes;
        evictFor(byteLen);

        ByteBuffer buf = ByteBuffer.allocate(byteLen);
        long fileOffset = HEADER_BYTES + (long) startFrame * frameBytes;
        try {
            readFully(channel, buf, fileOffset);
        } catch (IOException e) {
            throw new RuntimeException("Fehler beim Lesen von Segment " + segIndex, e);
        }
        buf.flip();
        float[] data = new float[count * frameFloats];
        buf.asFloatBuffer().get(data);
        cache.put(segIndex, data);
        cachedBytes += byteLen;
        diskReads++;
        return data;
    }

    private void evictFor(long incomingBytes) {
        Iterator<Map.Entry<Integer, float[]>> it = cache.entrySet().iterator();
        while (cachedBytes + incomingBytes > maxCacheBytes && it.hasNext()) {
            Map.Entry<Integer, float[]> entry = it.next();
            cachedBytes -= (long) entry.getValue().length * Float.BYTES;
            it.remove();
        }
    }

    private int clampFrame(int frame) {
        return Math.max(0, Math.min(frame, frameCount - 1));
    }

    private static void readFully(FileChannel ch, ByteBuffer dst, long position) throws IOException {
        long pos = position;
        while (dst.hasRemaining()) {
            int read = ch.read(dst, pos);
            if (read < 0) {
                throw new IOException("Unerwartetes Dateiende bei Offset " + pos);
            }
            pos += read;
        }
    }
}
