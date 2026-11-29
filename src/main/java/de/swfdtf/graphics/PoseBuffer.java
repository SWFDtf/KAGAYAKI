package de.swfdtf.graphics;

import de.swfdtf.core.JobSystem;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;
import java.util.Objects;

/**
 * Structure-of-Arrays-Pose-Speicher für 3D-Skelette ({@code #4822}).
 *
 * <p>Ein Puffer enthält {@link #poseCount()} lokale Posen eines {@link SkeletonAsset}s in einem Off-Heap-Segment
 * ({@link ByteBuffer#allocateDirect(int)}, auf {@value #ALIGNMENT} Byte ausgerichtet). Jede Pose ist ein
 * zusammenhängender SoA-Block aus {@value #FLOATS_PER_BONE} Kanal-Arrays ({@code TX TY TZ QX QY QZ QW SX SY SZ},
 * also Translation, Quaternion, Skalierung), jedes mit {@link #boneStride()} Floats (Bone-Anzahl auf ein
 * Vielfaches von 4 aufgerundet). Dadurch beginnt jedes Kanal-Array jeder Pose auf einer 16-Byte-Grenze
 * (SIMD-tauglich), die Spaltenreihenfolge entspricht exakt der Bone-Reihenfolge des Skeletts, und eine ganze Pose
 * lässt sich mit einer einzigen Bulk-Kopie lesen oder schreiben. Index eines Werts:
 * {@code pose · poseStride + channel · boneStride + bone} mit {@code poseStride = 10 · boneStride}.</p>
 *
 * <p>Blend-Operationen arbeiten blockweise auf thread-lokalen Heap-Arbeitsfeldern und sind allokationsfrei.
 * Nicht thread-sicher; disjunkte Posen dürfen aber parallel beschrieben werden.</p>
 */
public final class PoseBuffer {

    /** Byte-Ausrichtung jedes Kanal-Arrays jeder Pose. */
    public static final int ALIGNMENT = 16;
    /** Anzahl Float-Kanäle je Bone. */
    public static final int FLOATS_PER_BONE = 10;
    /** Kanal Translation X. */
    public static final int TX = 0;
    /** Kanal Translation Y. */
    public static final int TY = 1;
    /** Kanal Translation Z. */
    public static final int TZ = 2;
    /** Kanal Quaternion X. */
    public static final int QX = 3;
    /** Kanal Quaternion Y. */
    public static final int QY = 4;
    /** Kanal Quaternion Z. */
    public static final int QZ = 5;
    /** Kanal Quaternion W. */
    public static final int QW = 6;
    /** Kanal Skalierung X. */
    public static final int SX = 7;
    /** Kanal Skalierung Y. */
    public static final int SY = 8;
    /** Kanal Skalierung Z. */
    public static final int SZ = 9;

    /** Floats je Arbeitsfeld beim blockweisen Blend. */
    static final int CHUNK = 8192;
    private static final ThreadLocal<Workspace> THREAD_WORKSPACE = ThreadLocal.withInitial(Workspace::new);

    private final SkeletonAsset skeleton;
    private final int boneCount;
    private final int poseCount;
    private final int boneStride;
    private final int poseStride;
    private final ByteBuffer storage;
    private final FloatBuffer data;

    /**
     * Erstellt einen Puffer und initialisiert alle Posen mit der Bind-Pose.
     *
     * @param skeleton Skelett (legt Bone-Anzahl und -Reihenfolge fest)
     * @param poseCount Anzahl Posen (≥ 1)
     * @throws IllegalArgumentException bei ungültiger Größe
     */
    public PoseBuffer(SkeletonAsset skeleton, int poseCount) {
        this.skeleton = Objects.requireNonNull(skeleton, "skeleton");
        if (poseCount < 1) {
            throw new IllegalArgumentException("poseCount muss >= 1 sein");
        }
        this.boneCount = skeleton.boneCount();
        this.poseCount = poseCount;
        this.boneStride = (boneCount + 3) & ~3;
        this.poseStride = boneStride * FLOATS_PER_BONE;
        long floats = (long) poseStride * poseCount;
        if (floats * Float.BYTES > Integer.MAX_VALUE - ALIGNMENT) {
            throw new IllegalArgumentException("PoseBuffer zu groß");
        }
        ByteBuffer raw = ByteBuffer.allocateDirect((int) (floats * Float.BYTES) + ALIGNMENT);
        this.storage = raw.alignedSlice(ALIGNMENT).order(ByteOrder.nativeOrder());
        this.data = storage.asFloatBuffer();
        float[] bind = new float[poseStride];
        for (int b = 0; b < boneCount; b++) {
            for (int ch = 0; ch < FLOATS_PER_BONE; ch++) {
                bind[ch * boneStride + b] = skeleton.bindValue(b, ch);
            }
        }
        for (int p = 0; p < poseCount; p++) {
            data.put(p * poseStride, bind, 0, poseStride);
        }
    }

    /**
     * Liefert das Skelett.
     *
     * @return Skelett
     */
    public SkeletonAsset skeleton() {
        return skeleton;
    }

    /**
     * Liefert die Bone-Anzahl.
     *
     * @return Bones je Pose
     */
    public int boneCount() {
        return boneCount;
    }

    /**
     * Liefert die Posen-Anzahl.
     *
     * @return Posen
     */
    public int poseCount() {
        return poseCount;
    }

    /**
     * Liefert die Länge eines Kanal-Arrays in Floats (Vielfaches von 4).
     *
     * @return Bone-Stride
     */
    public int boneStride() {
        return boneStride;
    }

    /**
     * Liefert den Abstand zweier Posen in Floats ({@code 10 · boneStride}).
     *
     * @return Posen-Stride
     */
    public int poseStride() {
        return poseStride;
    }

    /**
     * Liefert den Byte-Offset des Kanal-Arrays einer Pose innerhalb des Segments.
     *
     * @param channel Kanal {@code 0..9}
     * @param pose Pose-Index
     * @return Byte-Offset
     */
    public long rowByteOffset(int channel, int pose) {
        return ((long) pose * poseStride + (long) channel * boneStride) * Float.BYTES;
    }

    /**
     * Liefert die Fehlausrichtung einer Byte-Position bezogen auf die native Speicheradresse.
     *
     * @param byteOffset Byte-Offset im Segment
     * @return {@code 0}, wenn die Adresse auf {@value #ALIGNMENT} Byte ausgerichtet ist
     */
    public int alignmentOffset(long byteOffset) {
        return storage.alignmentOffset(Math.toIntExact(byteOffset), ALIGNMENT);
    }

    /**
     * Prüft, ob das Segment off-heap liegt.
     *
     * @return {@code true} für direkten Speicher
     */
    public boolean isOffHeap() {
        return storage.isDirect();
    }

    /**
     * Liefert die Segmentgröße in Bytes.
     *
     * @return Bytes
     */
    public int byteSize() {
        return storage.capacity();
    }

    /**
     * Liest einen Wert.
     *
     * @param channel Kanal
     * @param pose Pose-Index
     * @param bone Bone-Index
     * @return Wert
     */
    public float get(int channel, int pose, int bone) {
        return data.get(pose * poseStride + channel * boneStride + bone);
    }

    /**
     * Schreibt einen Wert.
     *
     * @param channel Kanal
     * @param pose Pose-Index
     * @param bone Bone-Index
     * @param value Wert
     */
    public void set(int channel, int pose, int bone, float value) {
        data.put(pose * poseStride + channel * boneStride + bone, value);
    }

    /**
     * Schreibt alle Kanäle eines Bones.
     *
     * @param pose Pose-Index
     * @param bone Bone-Index
     * @param tx Translation X
     * @param ty Translation Y
     * @param tz Translation Z
     * @param qx Quaternion X
     * @param qy Quaternion Y
     * @param qz Quaternion Z
     * @param qw Quaternion W
     * @param sx Skalierung X
     * @param sy Skalierung Y
     * @param sz Skalierung Z
     */
    public void setBone(int pose, int bone, float tx, float ty, float tz, float qx, float qy, float qz, float qw,
                        float sx, float sy, float sz) {
        int i = pose * poseStride + bone;
        int c = boneStride;
        data.put(i, tx);
        data.put(i + c, ty);
        data.put(i + 2 * c, tz);
        data.put(i + 3 * c, qx);
        data.put(i + 4 * c, qy);
        data.put(i + 5 * c, qz);
        data.put(i + 6 * c, qw);
        data.put(i + 7 * c, sx);
        data.put(i + 8 * c, sy);
        data.put(i + 9 * c, sz);
    }

    /**
     * Setzt eine Pose auf die Bind-Pose des Skeletts.
     *
     * @param pose Pose-Index
     */
    public void setBindPose(int pose) {
        for (int b = 0; b < boneCount; b++) {
            for (int ch = 0; ch < FLOATS_PER_BONE; ch++) {
                set(ch, pose, b, skeleton.bindValue(b, ch));
            }
        }
    }

    /**
     * Liest eine Pose als AoS ({@code 10} Floats je Bone).
     *
     * @param pose Pose-Index
     * @param out Ziel
     * @param offset Startindex
     */
    public void readPose(int pose, float[] out, int offset) {
        for (int b = 0; b < boneCount; b++) {
            for (int ch = 0; ch < FLOATS_PER_BONE; ch++) {
                out[offset + b * FLOATS_PER_BONE + ch] = get(ch, pose, b);
            }
        }
    }

    /**
     * Schreibt eine Pose aus AoS ({@code 10} Floats je Bone).
     *
     * @param pose Pose-Index
     * @param in Quelle
     * @param offset Startindex
     */
    public void writePose(int pose, float[] in, int offset) {
        for (int b = 0; b < boneCount; b++) {
            for (int ch = 0; ch < FLOATS_PER_BONE; ch++) {
                set(ch, pose, b, in[offset + b * FLOATS_PER_BONE + ch]);
            }
        }
    }

    /**
     * Liest den SoA-Block einer Pose ({@link #poseStride()} Floats) per Bulk-Kopie.
     *
     * @param pose Pose-Index
     * @param dst Ziel
     * @param offset Startindex im Ziel
     */
    public void readBlock(int pose, float[] dst, int offset) {
        data.get(pose * poseStride, dst, offset, poseStride);
    }

    /**
     * Schreibt den SoA-Block einer Pose ({@link #poseStride()} Floats) per Bulk-Kopie.
     *
     * @param pose Pose-Index
     * @param src Quelle
     * @param offset Startindex in der Quelle
     */
    public void writeBlock(int pose, float[] src, int offset) {
        data.put(pose * poseStride, src, offset, poseStride);
    }

    /**
     * Kopiert eine Pose.
     *
     * @param src Quellpuffer (gleiche Bone-Anzahl)
     * @param srcPose Quellpose
     * @param dstPose Zielpose in diesem Puffer
     */
    public void copyPose(PoseBuffer src, int srcPose, int dstPose) {
        checkCompatible(src);
        float[] block = workspace(poseStride).a;
        src.readBlock(srcPose, block, 0);
        writeBlock(dstPose, block, 0);
    }

    /**
     * Mischt zwei Posen: Translation/Skalierung linear, Rotation per kürzestem nlerp.
     *
     * @param a Puffer der Pose A
     * @param poseA Index der Pose A
     * @param b Puffer der Pose B
     * @param poseB Index der Pose B
     * @param weight Gewicht von B ({@code 0} = A, {@code 1} = B)
     * @param dstPose Zielpose in diesem Puffer (darf A oder B sein)
     */
    public void blend(PoseBuffer a, int poseA, PoseBuffer b, int poseB, float weight, int dstPose) {
        checkCompatible(a);
        checkCompatible(b);
        Workspace ws = workspace(poseStride);
        a.data.get(poseA * poseStride, ws.a, 0, poseStride);
        b.data.get(poseB * poseStride, ws.b, 0, poseStride);
        blendBlocks(ws.a, ws.b, ws.out, 1, boneStride, weight);
        data.put(dstPose * poseStride, ws.out, 0, poseStride);
    }

    /**
     * Mischt alle Posen zweier gleich großer Puffer auf dem aufrufenden Thread (blockweise Bulk-Kopien,
     * allokationsfrei).
     *
     * @param a Puffer A
     * @param b Puffer B
     * @param weight Gewicht von B
     * @param dst Zielpuffer (darf A oder B sein)
     * @throws IllegalArgumentException bei unterschiedlichen Größen
     */
    public static void blendAll(PoseBuffer a, PoseBuffer b, float weight, PoseBuffer dst) {
        checkSameShape(a, b, dst);
        blendPoses(a, b, weight, dst, 0, dst.poseCount);
    }

    /**
     * Mischt alle Posen zweier gleich großer Puffer parallel: die Posen werden in zusammenhängende Bereiche
     * geteilt, die als Jobs auf dem {@link JobSystem} laufen.
     *
     * @param a Puffer A
     * @param b Puffer B
     * @param weight Gewicht von B
     * @param dst Zielpuffer (darf A oder B sein)
     * @param jobs Job-System
     * @throws IllegalArgumentException bei unterschiedlichen Größen
     */
    public static void blendAll(PoseBuffer a, PoseBuffer b, float weight, PoseBuffer dst, JobSystem jobs) {
        checkSameShape(a, b, dst);
        int parts = Math.min(dst.poseCount, Math.max(1, jobs.workerCount() * 2));
        JobSystem.JobHandle root = jobs.submit(() -> {
            for (int i = 0; i < parts; i++) {
                final int part = i;
                jobs.spawnChild(() -> blendPoses(a, b, weight, dst,
                        (int) ((long) dst.poseCount * part / parts),
                        (int) ((long) dst.poseCount * (part + 1) / parts)));
            }
        });
        jobs.waitFor(root);
    }

    private static void checkSameShape(PoseBuffer a, PoseBuffer b, PoseBuffer dst) {
        if (a.poseCount != b.poseCount || a.poseCount != dst.poseCount
                || a.boneCount != b.boneCount || a.boneCount != dst.boneCount) {
            throw new IllegalArgumentException("PoseBuffer-Größen unterscheiden sich");
        }
    }

    private static void blendPoses(PoseBuffer a, PoseBuffer b, float weight, PoseBuffer dst, int from, int to) {
        int stride = dst.poseStride;
        int perChunk = Math.max(1, CHUNK / stride);
        Workspace ws = workspace(stride * perChunk);
        for (int p = from; p < to; p += perChunk) {
            int poses = Math.min(perChunk, to - p);
            int n = poses * stride;
            a.data.get(p * stride, ws.a, 0, n);
            b.data.get(p * stride, ws.b, 0, n);
            blendBlocks(ws.a, ws.b, ws.out, poses, dst.boneStride, weight);
            dst.data.put(p * stride, ws.out, 0, n);
        }
    }

    /** Mischt {@code poses} aufeinanderfolgende SoA-Blöcke auf Heap-Arrays. */
    private static void blendBlocks(float[] a, float[] b, float[] out, int poses, int bs, float w) {
        int stride = bs * FLOATS_PER_BONE;
        for (int p = 0; p < poses; p++) {
            blendBlock(a, p * stride, b, p * stride, out, p * stride, bs, w);
        }
    }

    /**
     * Mischt einen SoA-Block (Translation/Skalierung linear, Rotation kürzester nlerp) zwischen Heap-Arrays.
     */
    private static void blendBlock(float[] a, int ao, float[] b, int bo, float[] out, int oo, int bs, float w) {
        float iw = 1f - w;
        int n3 = 3 * bs;
        for (int i = 0; i < n3; i++) {
            out[oo + i] = a[ao + i] * iw + b[bo + i] * w;
        }
        int s = SX * bs;
        for (int i = 0; i < n3; i++) {
            out[oo + s + i] = a[ao + s + i] * iw + b[bo + s + i] * w;
        }
        int qa = ao + QX * bs;
        int qb = bo + QX * bs;
        int qo = oo + QX * bs;
        int x = qo;
        int y = x + bs;
        int z = y + bs;
        int q = z + bs;
        for (int i = 0; i < bs; i++) {
            float ax = a[qa + i];
            float ay = a[qa + bs + i];
            float az = a[qa + 2 * bs + i];
            float aw = a[qa + 3 * bs + i];
            float bx = b[qb + i];
            float by = b[qb + bs + i];
            float bz = b[qb + 2 * bs + i];
            float bw = b[qb + 3 * bs + i];
            float dot = ax * bx + ay * by + az * bz + aw * bw;
            float wb = dot < 0f ? -w : w;
            float rx = ax * iw + bx * wb;
            float ry = ay * iw + by * wb;
            float rz = az * iw + bz * wb;
            float rw = aw * iw + bw * wb;
            float inv = 1f / (float) Math.sqrt(rx * rx + ry * ry + rz * rz + rw * rw + 1e-30f);
            out[x + i] = rx * inv;
            out[y + i] = ry * inv;
            out[z + i] = rz * inv;
            out[q + i] = rw * inv;
        }
    }

    /**
     * Liefert das Arbeitsfeld des aktuellen Threads mit mindestens {@code floats} Floats je Feld; wird auch von den
     * Clip-Samplern genutzt.
     */
    static Workspace workspace(int floats) {
        Workspace ws = THREAD_WORKSPACE.get();
        ws.ensure(floats);
        return ws;
    }

    private void checkCompatible(PoseBuffer other) {
        if (other.boneCount != boneCount) {
            throw new IllegalArgumentException("Bone-Anzahl unterscheidet sich");
        }
    }

    /** Thread-lokale Heap-Arbeitsfelder für blockweise Pose-Operationen. */
    static final class Workspace {
        float[] a = new float[CHUNK];
        float[] b = new float[CHUNK];
        float[] out = new float[CHUNK];
        final float[] tmp = new float[2 * FLOATS_PER_BONE];

        void ensure(int floats) {
            if (a.length < floats) {
                a = new float[floats];
                b = new float[floats];
                out = new float[floats];
            }
        }
    }
}
