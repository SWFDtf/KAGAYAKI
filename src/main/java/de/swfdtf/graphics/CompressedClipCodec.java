package de.swfdtf.graphics;

import java.io.ByteArrayOutputStream;
import java.util.Objects;

/**
 * Komprimiert Animations-Clips mit fehlergesteuerter Varianz-Quantisierung ({@code #4824}).
 *
 * <p>Ablauf: Quaternionen werden in die Hemisphäre {@code w ≥ 0} gebracht ({@code QW} wird beim Dekodieren
 * rekonstruiert). Für jeden Bone bestimmt der Codec den Hebelarm zum entferntesten Endeffektor seines Teilbaums
 * (mindestens {@link Settings#minLeverArm()}); daraus folgt je Kanal eine Toleranz im Objektraum
 * (Translation: {@code tol/√3}, Rotation: {@code tol/(4·Hebel)}, Skalierung: {@code tol/(√3·Hebel)}). Spuren,
 * deren Wertebereich innerhalb der Toleranz liegt, werden als Konstante gespeichert (entfernt). Animierte Spuren
 * werden in Segmente zu {@link Settings#segmentFrames()} Frames geteilt; je Segment wird der Teilbereich
 * konservativ auf 16 Bit relativ zum Clip-Bereich quantisiert und die kleinste Bitbreite {@code 0..16} gewählt,
 * deren halber Quantisierungsschritt die Toleranz einhält (sonst rohe 32-Bit-Floats). Anschließend misst der Codec
 * den tatsächlichen maximalen Positionsfehler aller Endeffektoren über alle Frames und verschärft die Toleranzen
 * schrittweise, bis {@link Settings#maxEndEffectorError()} eingehalten ist.</p>
 */
public final class CompressedClipCodec {

    private static final int F = PoseBuffer.FLOATS_PER_BONE;
    private static final float INV_SQRT3 = (float) (1.0 / Math.sqrt(3.0));
    private static final int MAX_REFINEMENTS = 24;

    /**
     * Codec-Einstellungen.
     *
     * @param maxEndEffectorError maximaler Positionsfehler an Endeffektoren im Objektraum (Clip-Einheiten, z. B. m)
     * @param segmentFrames Frames je Segment (1..65535)
     * @param minLeverArm minimaler Hebelarm je Bone (schützt Blatt-Bones vor beliebig grober Rotation)
     */
    public record Settings(float maxEndEffectorError, int segmentFrames, float minLeverArm) {

        /**
         * Prüft die Einstellungen.
         *
         * @param maxEndEffectorError maximaler Fehler
         * @param segmentFrames Frames je Segment
         * @param minLeverArm minimaler Hebelarm
         */
        public Settings {
            if (!(maxEndEffectorError > 0f) || segmentFrames < 1 || segmentFrames > 65535 || !(minLeverArm > 0f)) {
                throw new IllegalArgumentException("Ungültige Codec-Einstellungen");
            }
        }

        /**
         * Standard für Meter-Einheiten: 0,45 mm, 32 Frames je Segment, Hebel mindestens 10 cm.
         *
         * @return Einstellungen
         */
        public static Settings defaults() {
            return new Settings(0.00045f, 32, 0.1f);
        }
    }

    private CompressedClipCodec() {
    }

    /**
     * Komprimiert einen Clip.
     *
     * @param clip Rohclip
     * @param skeleton Skelett des Clips
     * @param settings Einstellungen
     * @return komprimierter Clip, dessen Endeffektor-Fehler die Schwelle einhält
     * @throws IllegalArgumentException wenn Clip und Skelett nicht zusammenpassen
     */
    public static CompressedClip compress(ClipAsset clip, SkeletonAsset skeleton, Settings settings) {
        Objects.requireNonNull(settings, "settings");
        if (clip.boneCount() != skeleton.boneCount()) {
            throw new IllegalArgumentException("Clip und Skelett haben unterschiedliche Bone-Anzahl");
        }
        int bones = clip.boneCount();
        int frames = clip.frameCount();
        float[] values = new float[frames * bones * F];
        for (int f = 0; f < frames; f++) {
            clip.readFrame(f, values, f * bones * F);
            for (int b = 0; b < bones; b++) {
                int o = (f * bones + b) * F;
                if (values[o + PoseBuffer.QW] < 0f) {
                    for (int c = PoseBuffer.QX; c <= PoseBuffer.QW; c++) {
                        values[o + c] = -values[o + c];
                    }
                }
            }
        }
        float[] lever = leverArms(clip, skeleton, settings.minLeverArm());
        float factor = 1f;
        CompressedClip best = null;
        for (int iteration = 0; iteration < MAX_REFINEMENTS; iteration++) {
            CompressedClip candidate = encode(values, bones, frames, clip.frameRate(), settings, lever, factor);
            best = candidate;
            if (maxEndEffectorError(skeleton, clip, candidate) <= settings.maxEndEffectorError()) {
                return candidate;
            }
            factor *= 0.7f;
        }
        return best;
    }

    /**
     * Misst den maximalen Modellraum-Positionsfehler aller Endeffektoren (Blatt-Bones) über alle Frames.
     *
     * @param skeleton Skelett
     * @param reference Rohclip
     * @param candidate zu prüfende Quelle (abgetastet an den Frame-Zeitpunkten)
     * @return maximaler euklidischer Fehler
     */
    public static double maxEndEffectorError(SkeletonAsset skeleton, ClipAsset reference, PoseSource candidate) {
        return maxPositionError(skeleton, reference, candidate, true);
    }

    /**
     * Misst den maximalen Modellraum-Positionsfehler über alle Bones und Frames.
     *
     * @param skeleton Skelett
     * @param reference Rohclip
     * @param candidate zu prüfende Quelle
     * @param leavesOnly nur Endeffektoren berücksichtigen
     * @return maximaler euklidischer Fehler
     */
    public static double maxPositionError(SkeletonAsset skeleton, ClipAsset reference, PoseSource candidate,
                                          boolean leavesOnly) {
        int bones = skeleton.boneCount();
        boolean[] measured = new boolean[bones];
        for (int b = 0; b < bones; b++) {
            measured[b] = !leavesOnly || skeleton.isLeaf(b);
        }
        float[] local = new float[bones * F];
        float[] refModel = new float[bones * 16];
        float[] candModel = new float[bones * 16];
        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        double max = 0.0;
        for (int f = 0; f < reference.frameCount(); f++) {
            reference.readFrame(f, local, 0);
            skeleton.computeModelMatrices(local, 0, refModel);
            candidate.sample(f / reference.frameRate(), pose, 0);
            skeleton.computeModelMatrices(pose, 0, candModel);
            for (int b = 0; b < bones; b++) {
                if (!measured[b]) {
                    continue;
                }
                double dx = refModel[b * 16 + 12] - candModel[b * 16 + 12];
                double dy = refModel[b * 16 + 13] - candModel[b * 16 + 13];
                double dz = refModel[b * 16 + 14] - candModel[b * 16 + 14];
                max = Math.max(max, Math.sqrt(dx * dx + dy * dy + dz * dz));
            }
        }
        return max;
    }

    private static float[] leverArms(ClipAsset clip, SkeletonAsset skeleton, float minLever) {
        int bones = skeleton.boneCount();
        float[] lever = new float[bones];
        float[] local = new float[bones * F];
        float[] model = new float[bones * 16];
        int[] probes = {0, clip.frameCount() / 2, clip.frameCount() - 1};
        for (int f : probes) {
            clip.readFrame(f, local, 0);
            skeleton.computeModelMatrices(local, 0, model);
            for (int leaf = 0; leaf < bones; leaf++) {
                if (!skeleton.isLeaf(leaf)) {
                    continue;
                }
                for (int a = leaf; a >= 0; a = skeleton.parent(a)) {
                    float dx = model[leaf * 16 + 12] - model[a * 16 + 12];
                    float dy = model[leaf * 16 + 13] - model[a * 16 + 13];
                    float dz = model[leaf * 16 + 14] - model[a * 16 + 14];
                    lever[a] = Math.max(lever[a], (float) Math.sqrt(dx * dx + dy * dy + dz * dz));
                }
            }
        }
        for (int b = 0; b < bones; b++) {
            lever[b] = Math.max(lever[b] * 1.1f, minLever);
        }
        return lever;
    }

    private static CompressedClip encode(float[] values, int bones, int frames, float rate, Settings settings,
                                         float[] lever, float factor) {
        int tracks = bones * F;
        float tol = settings.maxEndEffectorError() * factor;
        float[] trackTol = new float[tracks];
        byte[] kinds = new byte[tracks];
        float[] lo = new float[tracks];
        float[] hi = new float[tracks];
        for (int t = 0; t < tracks; t++) {
            int b = t / F;
            int ch = t % F;
            if (ch <= PoseBuffer.TZ) {
                trackTol[t] = tol * INV_SQRT3;
            } else if (ch <= PoseBuffer.QW) {
                trackTol[t] = tol / (4f * lever[b]);
            } else {
                trackTol[t] = tol * INV_SQRT3 / lever[b];
            }
            float min = Float.POSITIVE_INFINITY;
            float max = Float.NEGATIVE_INFINITY;
            for (int f = 0; f < frames; f++) {
                float v = values[f * tracks + t];
                min = Math.min(min, v);
                max = Math.max(max, v);
            }
            lo[t] = min;
            hi[t] = max;
            kinds[t] = (byte) ((max - min) * 0.5f <= trackTol[t] ? CompressedClip.KIND_CONSTANT
                    : CompressedClip.KIND_ANIMATED);
        }
        for (int b = 0; b < bones; b++) {
            int w = b * F + PoseBuffer.QW;
            boolean xyzConstant = kinds[w - 3] == CompressedClip.KIND_CONSTANT
                    && kinds[w - 2] == CompressedClip.KIND_CONSTANT && kinds[w - 1] == CompressedClip.KIND_CONSTANT;
            kinds[w] = (byte) (xyzConstant ? CompressedClip.KIND_CONSTANT : CompressedClip.KIND_DERIVED_W);
        }
        int constCount = 0;
        int animCount = 0;
        for (byte k : kinds) {
            if (k == CompressedClip.KIND_CONSTANT) {
                constCount++;
            } else if (k == CompressedClip.KIND_ANIMATED) {
                animCount++;
            }
        }
        float[] constValues = new float[constCount];
        int[] animTracks = new int[animCount];
        float[] clipMin = new float[animCount];
        float[] clipExt = new float[animCount];
        int c = 0;
        int a = 0;
        for (int t = 0; t < tracks; t++) {
            if (kinds[t] == CompressedClip.KIND_CONSTANT) {
                constValues[c++] = (t % F == PoseBuffer.QW) ? constantW(values, t) : (lo[t] + hi[t]) * 0.5f;
            } else if (kinds[t] == CompressedClip.KIND_ANIMATED) {
                animTracks[a] = t;
                clipMin[a] = lo[t];
                clipExt[a] = hi[t] - lo[t];
                a++;
            }
        }
        int segFrames = settings.segmentFrames();
        int segments = (frames + segFrames - 1) / segFrames;
        char[] segMinQ = new char[segments * animCount];
        char[] segMaxQ = new char[segments * animCount];
        byte[] segBits = new byte[segments * animCount];
        BitWriter writer = new BitWriter();
        for (int s = 0; s < segments; s++) {
            int f0 = s * segFrames;
            int f1 = Math.min(frames, f0 + segFrames);
            for (int i = 0; i < animCount; i++) {
                int t = animTracks[i];
                float min = Float.POSITIVE_INFINITY;
                float max = Float.NEGATIVE_INFINITY;
                for (int f = f0; f < f1; f++) {
                    float v = values[f * tracks + t];
                    min = Math.min(min, v);
                    max = Math.max(max, v);
                }
                int qLo = quantizeBound(min, clipMin[i], clipExt[i], false);
                int qHi = quantizeBound(max, clipMin[i], clipExt[i], true);
                float dLo = CompressedClip.dequantizeBound(clipMin[i], clipExt[i], qLo);
                float dHi = CompressedClip.dequantizeBound(clipMin[i], clipExt[i], qHi);
                float ext = dHi - dLo;
                int idx = s * animCount + i;
                segMinQ[idx] = (char) qLo;
                segMaxQ[idx] = (char) qHi;
                int bits = chooseBits(ext, trackTol[t]);
                segBits[idx] = (byte) bits;
                if (bits == 0) {
                    continue;
                }
                for (int f = f0; f < f1; f++) {
                    float v = values[f * tracks + t];
                    if (bits == CompressedClip.RAW_BITS) {
                        writer.write(Float.floatToRawIntBits(v) & 0xFFFFFFFFL, bits);
                    } else {
                        int levels = (1 << bits) - 1;
                        float scale = ext / levels;
                        long q = Math.round((v - dLo) / scale);
                        writer.write(Math.max(0, Math.min(levels, q)), bits);
                    }
                }
            }
            writer.alignToByte();
        }
        return new CompressedClip(bones, frames, rate, segFrames, kinds, constValues, clipMin, clipExt, segMinQ,
                segMaxQ, segBits, writer.toByteArray());
    }

    private static float constantW(float[] values, int track) {
        return values[track];
    }

    private static int quantizeBound(float v, float min, float ext, boolean up) {
        if (ext <= 0f) {
            return 0;
        }
        double n = (double) (v - min) / ext * 65535.0;
        int q = (int) (up ? Math.ceil(n) : Math.floor(n));
        q = Math.max(0, Math.min(65535, q));
        float d = CompressedClip.dequantizeBound(min, ext, q);
        if (up) {
            while (q < 65535 && d < v) {
                q++;
                d = CompressedClip.dequantizeBound(min, ext, q);
            }
        } else {
            while (q > 0 && d > v) {
                q--;
                d = CompressedClip.dequantizeBound(min, ext, q);
            }
        }
        return q;
    }

    private static int chooseBits(float ext, float tol) {
        if (ext * 0.5f <= tol) {
            return 0;
        }
        for (int bits = 1; bits <= 16; bits++) {
            float step = ext / ((1 << bits) - 1);
            if (step * 0.5f <= tol) {
                return bits;
            }
        }
        return CompressedClip.RAW_BITS;
    }

    /** Bitstrom, LSB zuerst. */
    private static final class BitWriter {
        private final ByteArrayOutputStream out = new ByteArrayOutputStream();
        private long acc;
        private int count;

        void write(long value, int bits) {
            for (int i = 0; i < bits; i++) {
                acc |= ((value >>> i) & 1L) << count;
                count++;
                if (count == 8) {
                    out.write((int) acc);
                    acc = 0;
                    count = 0;
                }
            }
        }

        void alignToByte() {
            if (count > 0) {
                out.write((int) acc);
                acc = 0;
                count = 0;
            }
        }

        byte[] toByteArray() {
            return out.toByteArray();
        }
    }
}
