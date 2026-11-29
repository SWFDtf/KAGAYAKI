package de.swfdtf.graphics;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Objects;

/**
 * Mit {@link CompressedClipCodec} komprimierter Animations-Clip mit Random-Access-Abtastung ({@code #4824}).
 *
 * <p>Jede Spur ({@code bone · 10 + kanal}) ist entweder konstant (ein Float), animiert (Clip-Bereich
 * {@code min/extent} als Float, je Segment ein 16-Bit-quantisierter Teilbereich, eine Bitbreite {@code 0..16} oder
 * {@code 32} für rohe Floats sowie die bitgepackten Werte) oder – für {@code QW} – aus {@code x y z} rekonstruiert
 * ({@code w = √(1 − x² − y² − z²)}, Hemisphäre {@code w ≥ 0}). Segmente umfassen {@link #segmentFrames()} Frames
 * und beginnen im Bitstrom an Byte-Grenzen; ein Frame wird über {@code frame / segmentFrames} ohne Dekodieren
 * anderer Segmente gelesen. Die Abtastung ist allokationsfrei und thread-sicher.</p>
 */
public final class CompressedClip implements PoseSource {

    static final int KIND_CONSTANT = 0;
    static final int KIND_ANIMATED = 1;
    static final int KIND_DERIVED_W = 2;
    static final int RAW_BITS = 32;

    private static final int MAGIC = 0x4B43434C;
    private static final int FORMAT_VERSION = 1;
    private static final int F = PoseBuffer.FLOATS_PER_BONE;

    private final int boneCount;
    private final int frameCount;
    private final float frameRate;
    private final int segmentFrames;
    private final int segmentCount;
    private final byte[] kinds;
    private final float[] constValues;
    private final float[] clipMin;
    private final float[] clipExt;
    private final char[] segMinQ;
    private final char[] segMaxQ;
    private final byte[] segBits;
    private final byte[] data;

    private final int animatedCount;
    private final int[] trackSlot;
    private final float[] segMin;
    private final float[] segScale;
    private final long[] segBitOffset;
    private final long[] words;

    CompressedClip(int boneCount, int frameCount, float frameRate, int segmentFrames, byte[] kinds,
                   float[] constValues, float[] clipMin, float[] clipExt, char[] segMinQ, char[] segMaxQ,
                   byte[] segBits, byte[] data) {
        this.boneCount = boneCount;
        this.frameCount = frameCount;
        this.frameRate = frameRate;
        this.segmentFrames = segmentFrames;
        this.segmentCount = (frameCount + segmentFrames - 1) / segmentFrames;
        this.kinds = kinds;
        this.constValues = constValues;
        this.clipMin = clipMin;
        this.clipExt = clipExt;
        this.segMinQ = segMinQ;
        this.segMaxQ = segMaxQ;
        this.segBits = segBits;
        this.data = data;
        int tracks = boneCount * F;
        if (kinds.length != tracks) {
            throw new IllegalArgumentException("Spuranzahl passt nicht");
        }
        trackSlot = new int[tracks];
        int c = 0;
        int a = 0;
        for (int t = 0; t < tracks; t++) {
            if (kinds[t] == KIND_CONSTANT) {
                trackSlot[t] = c++;
            } else if (kinds[t] == KIND_ANIMATED) {
                trackSlot[t] = a++;
            } else if (kinds[t] == KIND_DERIVED_W && t % F == PoseBuffer.QW) {
                trackSlot[t] = -1;
            } else {
                throw new IllegalArgumentException("Ungültige Spurart in Spur " + t);
            }
        }
        if (c != constValues.length || a != clipMin.length || a != clipExt.length
                || segMinQ.length != segmentCount * a || segMaxQ.length != segmentCount * a
                || segBits.length != segmentCount * a) {
            throw new IllegalArgumentException("Inkonsistente Spurtabellen");
        }
        animatedCount = a;
        segMin = new float[segmentCount * a];
        segScale = new float[segmentCount * a];
        segBitOffset = new long[segmentCount * a];
        long bit = 0;
        for (int s = 0; s < segmentCount; s++) {
            int framesInSeg = Math.min(segmentFrames, frameCount - s * segmentFrames);
            for (int i = 0; i < a; i++) {
                int idx = s * a + i;
                int bits = segBits[idx];
                if (bits < 0 || bits > 16 && bits != RAW_BITS) {
                    throw new IllegalArgumentException("Ungültige Bitbreite " + bits);
                }
                float lo = dequantizeBound(clipMin[i], clipExt[i], segMinQ[idx]);
                float hi = dequantizeBound(clipMin[i], clipExt[i], segMaxQ[idx]);
                segMin[idx] = bits == 0 ? lo + (hi - lo) * 0.5f : lo;
                segScale[idx] = bits == 0 || bits == RAW_BITS ? 0f : (hi - lo) / ((1 << bits) - 1);
                segBitOffset[idx] = bit;
                bit += (long) bits * framesInSeg;
            }
            bit = (bit + 7) & ~7L;
        }
        if (bit / 8 != data.length) {
            throw new IllegalArgumentException("Datenlänge passt nicht: " + data.length + " statt " + bit / 8);
        }
        words = new long[(data.length + 7) / 8 + 1];
        for (int i = 0; i < data.length; i++) {
            words[i >>> 3] |= (data[i] & 0xFFL) << ((i & 7) * 8);
        }
    }

    static float dequantizeBound(float min, float ext, int q) {
        return min + ext * (q / 65535f);
    }

    @Override
    public int boneCount() {
        return boneCount;
    }

    /**
     * Liefert die Frame-Anzahl.
     *
     * @return Frames
     */
    public int frameCount() {
        return frameCount;
    }

    /**
     * Liefert die Abtastrate.
     *
     * @return Hz
     */
    public float frameRate() {
        return frameRate;
    }

    /**
     * Liefert die Segmentlänge.
     *
     * @return Frames je Segment
     */
    public int segmentFrames() {
        return segmentFrames;
    }

    /**
     * Liefert die Segmentanzahl.
     *
     * @return Segmente
     */
    public int segmentCount() {
        return segmentCount;
    }

    /**
     * Liefert die Anzahl entfernter (konstanter) Spuren.
     *
     * @return konstante Spuren
     */
    public int constantTrackCount() {
        return constValues.length;
    }

    /**
     * Liefert die Anzahl quantisierter Spuren.
     *
     * @return animierte Spuren
     */
    public int animatedTrackCount() {
        return animatedCount;
    }

    /**
     * Liefert die mittlere Bitbreite der animierten Spuren über alle Segmente.
     *
     * @return Bits je Wert
     */
    public double averageBitsPerValue() {
        if (segBits.length == 0) {
            return 0.0;
        }
        long sum = 0;
        for (byte b : segBits) {
            sum += b;
        }
        return (double) sum / segBits.length;
    }

    @Override
    public float duration() {
        return (frameCount - 1) / frameRate;
    }

    /**
     * Liefert die serialisierte Größe in Bytes.
     *
     * @return Länge von {@link #toBytes()}
     */
    public int byteSize() {
        return toBytes().length;
    }

    /**
     * Dekodiert einen einzelnen Wert per Random Access.
     *
     * @param frame Frame
     * @param bone Bone
     * @param channel Kanal {@code 0..9}
     * @return Wert (für {@code QW} rekonstruiert)
     */
    public float value(int frame, int bone, int channel) {
        int t = bone * F + channel;
        if (kinds[t] == KIND_DERIVED_W) {
            float x = decode(t - 3, frame);
            float y = decode(t - 2, frame);
            float z = decode(t - 1, frame);
            return (float) Math.sqrt(Math.max(0f, 1f - x * x - y * y - z * z));
        }
        return decode(t, frame);
    }

    private float decode(int track, int frame) {
        int slot = trackSlot[track];
        if (kinds[track] == KIND_CONSTANT) {
            return constValues[slot];
        }
        int s = frame / segmentFrames;
        int i = frame - s * segmentFrames;
        int idx = s * animatedCount + slot;
        int bits = segBits[idx];
        if (bits == 0) {
            return segMin[idx];
        }
        long q = readBits(segBitOffset[idx] + (long) i * bits, bits);
        if (bits == RAW_BITS) {
            return Float.intBitsToFloat((int) q);
        }
        return segMin[idx] + q * segScale[idx];
    }

    private long readBits(long bitPos, int n) {
        int w = (int) (bitPos >>> 6);
        int sh = (int) (bitPos & 63);
        long v = words[w] >>> sh;
        if (sh + n > 64) {
            v |= words[w + 1] << (64 - sh);
        }
        return v & ((1L << n) - 1);
    }

    @Override
    public void sample(float time, PoseBuffer out, int pose) {
        float f = Math.max(0f, Math.min(time * frameRate, frameCount - 1));
        int f0 = (int) f;
        int f1 = Math.min(f0 + 1, frameCount - 1);
        float t = f - f0;
        int tracks = boneCount * F;
        PoseBuffer.Workspace ws = PoseBuffer.workspace(Math.max(out.poseStride(), tracks));
        float[] v0 = ws.a;
        float[] v1 = ws.b;
        float[] block = ws.out;
        decodeFrame(f0, v0);
        boolean lerp = t > 0f && f1 != f0;
        if (lerp) {
            decodeFrame(f1, v1);
        }
        int bs = out.boneStride();
        float it = 1f - t;
        for (int b = 0; b < boneCount; b++) {
            int o = b * F;
            float qx = v0[o + 3];
            float qy = v0[o + 4];
            float qz = v0[o + 5];
            float qw = v0[o + 6];
            if (lerp) {
                for (int ch = 0; ch < 3; ch++) {
                    block[ch * bs + b] = v0[o + ch] * it + v1[o + ch] * t;
                }
                for (int ch = PoseBuffer.SX; ch < F; ch++) {
                    block[ch * bs + b] = v0[o + ch] * it + v1[o + ch] * t;
                }
                float tb = qx * v1[o + 3] + qy * v1[o + 4] + qz * v1[o + 5] + qw * v1[o + 6] < 0f ? -t : t;
                qx = qx * it + v1[o + 3] * tb;
                qy = qy * it + v1[o + 4] * tb;
                qz = qz * it + v1[o + 5] * tb;
                qw = qw * it + v1[o + 6] * tb;
            } else {
                for (int ch = 0; ch < 3; ch++) {
                    block[ch * bs + b] = v0[o + ch];
                }
                for (int ch = PoseBuffer.SX; ch < F; ch++) {
                    block[ch * bs + b] = v0[o + ch];
                }
            }
            float inv = PoseMath.invLength(qx * qx + qy * qy + qz * qz + qw * qw);
            block[3 * bs + b] = qx * inv;
            block[4 * bs + b] = qy * inv;
            block[5 * bs + b] = qz * inv;
            block[6 * bs + b] = qw * inv;
        }
        out.writeBlock(pose, block, 0);
    }

    /** Dekodiert alle Spuren eines Frames sequenziell (AoS, 10 Floats je Bone). */
    private void decodeFrame(int frame, float[] out) {
        int s = frame / segmentFrames;
        int i = frame - s * segmentFrames;
        int base = s * animatedCount;
        int c = 0;
        int a = 0;
        int tracks = kinds.length;
        for (int t = 0; t < tracks; t++) {
            int kind = kinds[t];
            if (kind == KIND_CONSTANT) {
                out[t] = constValues[c++];
            } else if (kind == KIND_ANIMATED) {
                int idx = base + a++;
                int bits = segBits[idx];
                if (bits == 0) {
                    out[t] = segMin[idx];
                } else {
                    long q = readBits(segBitOffset[idx] + (long) i * bits, bits);
                    out[t] = bits == RAW_BITS ? Float.intBitsToFloat((int) q) : segMin[idx] + q * segScale[idx];
                }
            } else {
                float x = out[t - 3];
                float y = out[t - 2];
                float z = out[t - 1];
                out[t] = (float) Math.sqrt(Math.max(0f, 1f - x * x - y * y - z * z));
            }
        }
    }

    /**
     * Serialisiert den Clip (Big Endian, Magic {@code KCCL}).
     *
     * @return Bytes
     */
    public byte[] toBytes() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(MAGIC);
            out.writeByte(FORMAT_VERSION);
            out.writeShort(boneCount);
            out.writeInt(frameCount);
            out.writeFloat(frameRate);
            out.writeShort(segmentFrames);
            for (int t = 0; t < kinds.length; t += 4) {
                int packed = 0;
                for (int k = 0; k < 4 && t + k < kinds.length; k++) {
                    packed |= kinds[t + k] << (k * 2);
                }
                out.writeByte(packed);
            }
            for (float v : constValues) {
                out.writeFloat(v);
            }
            for (int i = 0; i < animatedCount; i++) {
                out.writeFloat(clipMin[i]);
                out.writeFloat(clipExt[i]);
            }
            for (int i = 0; i < segBits.length; i++) {
                out.writeShort(segMinQ[i]);
                out.writeShort(segMaxQ[i]);
                out.writeByte(segBits[i]);
            }
            out.write(data);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    /**
     * Liest einen mit {@link #toBytes()} serialisierten Clip.
     *
     * @param bytes Bytes
     * @return Clip
     * @throws IllegalArgumentException bei ungültigen Daten
     */
    public static CompressedClip fromBytes(byte[] bytes) {
        Objects.requireNonNull(bytes, "bytes");
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(bytes))) {
            if (in.readInt() != MAGIC || in.readUnsignedByte() != FORMAT_VERSION) {
                throw new IllegalArgumentException("Kein KCCL-Clip");
            }
            int bones = in.readUnsignedShort();
            int frames = in.readInt();
            float rate = in.readFloat();
            int segFrames = in.readUnsignedShort();
            if (bones < 1 || frames < 1 || segFrames < 1) {
                throw new IllegalArgumentException("Ungültiger Kopf");
            }
            byte[] kinds = new byte[bones * F];
            for (int t = 0; t < kinds.length; t += 4) {
                int packed = in.readUnsignedByte();
                for (int k = 0; k < 4 && t + k < kinds.length; k++) {
                    kinds[t + k] = (byte) ((packed >>> (k * 2)) & 3);
                }
            }
            int c = 0;
            int a = 0;
            for (byte k : kinds) {
                if (k == KIND_CONSTANT) {
                    c++;
                } else if (k == KIND_ANIMATED) {
                    a++;
                }
            }
            float[] constValues = new float[c];
            for (int i = 0; i < c; i++) {
                constValues[i] = in.readFloat();
            }
            float[] min = new float[a];
            float[] ext = new float[a];
            for (int i = 0; i < a; i++) {
                min[i] = in.readFloat();
                ext[i] = in.readFloat();
            }
            int segments = (frames + segFrames - 1) / segFrames;
            char[] lo = new char[segments * a];
            char[] hi = new char[segments * a];
            byte[] bits = new byte[segments * a];
            for (int i = 0; i < bits.length; i++) {
                lo[i] = (char) in.readUnsignedShort();
                hi[i] = (char) in.readUnsignedShort();
                bits[i] = in.readByte();
            }
            byte[] data = in.readAllBytes();
            return new CompressedClip(bones, frames, rate, segFrames, kinds, constValues, min, ext, lo, hi, bits,
                    data);
        } catch (IOException e) {
            throw new IllegalArgumentException("Defekte KCCL-Daten", e);
        }
    }
}
