package de.swfdtf.graphics;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.Arrays;
import java.util.Objects;

/**
 * Unkomprimierter, gleichmäßig abgetasteter Animations-Clip ({@code #4824}, {@code #4827}).
 *
 * <p>Speichert je Frame und Bone die lokale Transformation ({@code tx ty tz qx qy qz qw sx sy sz}) in der
 * Bone-Reihenfolge des zugehörigen {@link SkeletonAsset}s ({@code samples[(frame · boneCount + bone) · 10 + ch]}).
 * Abtastung zwischen Frames: Translation/Skalierung linear, Rotation per kürzestem nlerp; das Ergebnis wird als
 * SoA-Block mit einer Bulk-Kopie in den {@link PoseBuffer} geschrieben. Serialisierung über
 * {@link #toBytes()}/{@link #fromBytes(byte[])} (Magic {@code KCLP}).</p>
 */
public final class ClipAsset implements PoseSource {

    private static final int MAGIC = 0x4B434C50;
    private static final int FORMAT_VERSION = 1;
    private static final int F = PoseBuffer.FLOATS_PER_BONE;

    private final String name;
    private final int boneCount;
    private final int frameCount;
    private final float frameRate;
    private final float[] samples;

    /**
     * Erstellt einen Clip.
     *
     * @param name Name
     * @param boneCount Bones je Frame
     * @param frameCount Frames (≥ 1)
     * @param frameRate Abtastrate in Hz (&gt; 0)
     * @param samples {@code frameCount · boneCount · 10} Floats (wird kopiert)
     * @throws IllegalArgumentException bei inkonsistenten Größen
     */
    public ClipAsset(String name, int boneCount, int frameCount, float frameRate, float[] samples) {
        this.name = Objects.requireNonNull(name, "name");
        if (boneCount < 1 || frameCount < 1 || !(frameRate > 0f)
                || samples.length != (long) frameCount * boneCount * F) {
            throw new IllegalArgumentException("Inkonsistente Clip-Daten");
        }
        this.boneCount = boneCount;
        this.frameCount = frameCount;
        this.frameRate = frameRate;
        this.samples = samples.clone();
    }

    /**
     * Liefert den Namen.
     *
     * @return Name
     */
    public String name() {
        return name;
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
     * Liefert einen Abtastwert.
     *
     * @param frame Frame
     * @param bone Bone
     * @param channel Kanal {@code 0..9}
     * @return Wert
     */
    public float value(int frame, int bone, int channel) {
        return samples[(frame * boneCount + bone) * F + channel];
    }

    /**
     * Liefert die Größe der Rohdaten (32-Bit-Floats) in Bytes.
     *
     * @return {@code frameCount · boneCount · 10 · 4}
     */
    public long rawByteSize() {
        return (long) samples.length * Float.BYTES;
    }

    /**
     * Kopiert einen Frame als AoS-Pose ({@code 10} Floats je Bone).
     *
     * @param frame Frame
     * @param out Ziel
     * @param offset Startindex
     */
    public void readFrame(int frame, float[] out, int offset) {
        System.arraycopy(samples, frame * boneCount * F, out, offset, boneCount * F);
    }

    @Override
    public void sample(float time, PoseBuffer out, int pose) {
        float f = Math.max(0f, Math.min(time * frameRate, frameCount - 1));
        int f0 = (int) f;
        int f1 = Math.min(f0 + 1, frameCount - 1);
        float t = f - f0;
        int o0 = f0 * boneCount * F;
        int o1 = f1 * boneCount * F;
        int bs = out.boneStride();
        float[] block = PoseBuffer.workspace(out.poseStride()).out;
        float it = 1f - t;
        for (int b = 0; b < boneCount; b++) {
            int a = o0 + b * F;
            int c = o1 + b * F;
            block[b] = samples[a] * it + samples[c] * t;
            block[bs + b] = samples[a + 1] * it + samples[c + 1] * t;
            block[2 * bs + b] = samples[a + 2] * it + samples[c + 2] * t;
            float dot = samples[a + 3] * samples[c + 3] + samples[a + 4] * samples[c + 4]
                    + samples[a + 5] * samples[c + 5] + samples[a + 6] * samples[c + 6];
            float tb = dot < 0f ? -t : t;
            float qx = samples[a + 3] * it + samples[c + 3] * tb;
            float qy = samples[a + 4] * it + samples[c + 4] * tb;
            float qz = samples[a + 5] * it + samples[c + 5] * tb;
            float qw = samples[a + 6] * it + samples[c + 6] * tb;
            float inv = PoseMath.invLength(qx * qx + qy * qy + qz * qz + qw * qw);
            block[3 * bs + b] = qx * inv;
            block[4 * bs + b] = qy * inv;
            block[5 * bs + b] = qz * inv;
            block[6 * bs + b] = qw * inv;
            block[7 * bs + b] = samples[a + 7] * it + samples[c + 7] * t;
            block[8 * bs + b] = samples[a + 8] * it + samples[c + 8] * t;
            block[9 * bs + b] = samples[a + 9] * it + samples[c + 9] * t;
        }
        out.writeBlock(pose, block, 0);
    }

    static void interpolate(float[] s0, int a, float[] s1, int c, float t, float[] out, int o) {
        float it = 1f - t;
        float dot = s0[a + 3] * s1[c + 3] + s0[a + 4] * s1[c + 4] + s0[a + 5] * s1[c + 5] + s0[a + 6] * s1[c + 6];
        float tb = dot < 0f ? -t : t;
        for (int k = 0; k < F; k++) {
            out[o + k] = s0[a + k] * it + s1[c + k] * (k >= 3 && k <= 6 ? tb : t);
        }
        PoseMath.normalize(out, o + 3);
    }

    /**
     * Serialisiert den Clip (Big Endian, Magic {@code KCLP}).
     *
     * @return Bytes
     */
    public byte[] toBytes() {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(bytes)) {
            out.writeInt(MAGIC);
            out.writeInt(FORMAT_VERSION);
            out.writeUTF(name);
            out.writeInt(boneCount);
            out.writeInt(frameCount);
            out.writeFloat(frameRate);
            for (float v : samples) {
                out.writeFloat(v);
            }
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        return bytes.toByteArray();
    }

    /**
     * Liest einen mit {@link #toBytes()} serialisierten Clip.
     *
     * @param data Bytes
     * @return Clip
     * @throws IllegalArgumentException bei ungültigen Daten
     */
    public static ClipAsset fromBytes(byte[] data) {
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            if (in.readInt() != MAGIC || in.readInt() != FORMAT_VERSION) {
                throw new IllegalArgumentException("Kein KCLP-Clip");
            }
            String name = in.readUTF();
            int bones = in.readInt();
            int frames = in.readInt();
            float rate = in.readFloat();
            float[] s = new float[Math.multiplyExact(Math.multiplyExact(bones, frames), F)];
            for (int i = 0; i < s.length; i++) {
                s[i] = in.readFloat();
            }
            return new ClipAsset(name, bones, frames, rate, s);
        } catch (IOException | ArithmeticException e) {
            throw new IllegalArgumentException("Defekte Clip-Daten", e);
        }
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof ClipAsset c && name.equals(c.name) && boneCount == c.boneCount
                && frameCount == c.frameCount && Float.compare(frameRate, c.frameRate) == 0
                && Arrays.equals(samples, c.samples);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name, boneCount, frameCount, frameRate, Arrays.hashCode(samples));
    }

    @Override
    public String toString() {
        return "ClipAsset[" + name + ", " + boneCount + " Bones, " + frameCount + " Frames @ " + frameRate + " Hz]";
    }
}
