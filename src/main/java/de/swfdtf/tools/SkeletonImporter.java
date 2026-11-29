package de.swfdtf.tools;

import de.swfdtf.assets.AssetImporter;
import de.swfdtf.assets.ImportContext;
import de.swfdtf.assets.ImportSettings;
import de.swfdtf.graphics.ClipAsset;
import de.swfdtf.graphics.PoseBuffer;
import de.swfdtf.graphics.SkeletonAsset;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Importiert Gelenkhierarchien, Bind-Posen, Skin-Gewichte und Animationen aus glTF 2.0 und FBX (binär) und
 * erzeugt {@link SkeletonAsset} plus {@link ClipAsset}s ({@code #4827}).
 *
 * <p>Ablauf: Format erkennen ({@code .glb}, {@code .gltf}-JSON, FBX-Binär) → formatneutrales {@link ImportedRig}
 * (Bones topologisch sortiert: Skin-Gelenke plus alle Vorfahren) → Normalisierung auf die Engine-Konvention
 * (rechtshändig, Y oben, Meter): Hochachse und Einheit der Quelle (glTF: Y/Meter; FBX: {@code GlobalSettings}
 * {@code UpAxis}/{@code UnitScaleFactor}) werden als Konversion {@code C = s·R} in die Wurzel-Bones, alle
 * Translationen und die inversen Bind-Matrizen ({@code IBM' = S(s) · IBM · C⁻¹}) eingerechnet; Mesh-Vertices sind
 * mit {@link Result#axisConversion()} zu transformieren → Animationen werden mit fester Rate abgetastet
 * ({@code ClipAsset}, Rotation glTF-konform per Slerp bzw. Hermite für {@code CUBICSPLINE}).</p>
 *
 * <p>Als {@link AssetImporter} schreibt er die Artefakte {@value #SKELETON_ARTIFACT}, {@value #SKIN_ARTIFACT} und
 * je Animation {@code clips/NNN-name.kclp}. Einstellungen: {@code sampleRate} (Hz, Standard 30), {@code unitScale}
 * (Meter je Quelleinheit, {@code 0} = automatisch), {@code skin} (Skin-Index, Standard 0).</p>
 */
public final class SkeletonImporter implements AssetImporter {

    /** Importer-ID. */
    public static final String ID = "kagayaki.skeleton.gltf-fbx";
    /** Artefakt des Skeletts. */
    public static final String SKELETON_ARTIFACT = "skeleton.kskl";
    /** Artefakt der Skin-Gewichte. */
    public static final String SKIN_ARTIFACT = "skin.kskw";

    /** Erkanntes Quellformat. */
    public enum SourceFormat {
        /** glTF 2.0 JSON mit eingebetteten Puffern. */
        GLTF,
        /** glTF 2.0 Binärcontainer. */
        GLB,
        /** FBX-Binärformat (7.x). */
        FBX_BINARY
    }

    /**
     * Skin-Gewichte: je Vertex vier Einflüsse (Bone-Index im Skelett, Gewicht, Summe 1).
     *
     * @param vertexCount Vertices
     * @param bones {@code 4 · vertexCount} Bone-Indizes
     * @param weights {@code 4 · vertexCount} Gewichte
     */
    public record SkinWeights(int vertexCount, int[] bones, float[] weights) {

        /**
         * Prüft und kopiert die Daten.
         *
         * @param vertexCount Vertices
         * @param bones Bone-Indizes
         * @param weights Gewichte
         */
        public SkinWeights {
            if (bones.length != vertexCount * 4 || weights.length != vertexCount * 4) {
                throw new IllegalArgumentException("Skin-Daten inkonsistent");
            }
            bones = bones.clone();
            weights = weights.clone();
        }

        /**
         * Liefert eine Kopie der Bone-Indizes.
         *
         * @return Bone-Indizes
         */
        @Override
        public int[] bones() {
            return bones.clone();
        }

        /**
         * Liefert eine Kopie der Gewichte.
         *
         * @return Gewichte
         */
        @Override
        public float[] weights() {
            return weights.clone();
        }

        /**
         * Serialisiert die Gewichte (Magic {@code KSKW}, Big Endian, Bone-Index als {@code u16}).
         *
         * @return Bytes
         */
        public byte[] toBytes() {
            ByteArrayOutputStream bytes = new ByteArrayOutputStream();
            try (DataOutputStream out = new DataOutputStream(bytes)) {
                out.writeInt(0x4B534B57);
                out.writeInt(vertexCount);
                for (int i = 0; i < bones.length; i++) {
                    out.writeShort(bones[i]);
                    out.writeFloat(weights[i]);
                }
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
            return bytes.toByteArray();
        }

        /**
         * Liest serialisierte Gewichte.
         *
         * @param data Bytes
         * @return Gewichte
         */
        public static SkinWeights fromBytes(byte[] data) {
            try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
                if (in.readInt() != 0x4B534B57) {
                    throw new IllegalArgumentException("Keine KSKW-Daten");
                }
                int n = in.readInt();
                int[] b = new int[n * 4];
                float[] w = new float[n * 4];
                for (int i = 0; i < b.length; i++) {
                    b[i] = in.readUnsignedShort();
                    w[i] = in.readFloat();
                }
                return new SkinWeights(n, b, w);
            } catch (IOException e) {
                throw new IllegalArgumentException("Defekte KSKW-Daten", e);
            }
        }
    }

    /**
     * Importoptionen.
     *
     * @param sampleRate Abtastrate der Clips in Hz
     * @param unitScale Meter je Quelleinheit oder {@code 0} für automatisch (glTF: 1, FBX: aus
     *                  {@code UnitScaleFactor} in cm)
     * @param skin Index des zu importierenden Skins (glTF)
     */
    public record Options(float sampleRate, double unitScale, int skin) {

        /**
         * Prüft die Optionen.
         *
         * @param sampleRate Abtastrate
         * @param unitScale Einheitenfaktor
         * @param skin Skin-Index
         */
        public Options {
            if (!(sampleRate > 0f) || unitScale < 0 || skin < 0) {
                throw new IllegalArgumentException("Ungültige Importoptionen");
            }
        }

        /**
         * Standard: 30 Hz, automatische Einheit, Skin 0.
         *
         * @return Optionen
         */
        public static Options defaults() {
            return new Options(30f, 0, 0);
        }
    }

    /**
     * Importergebnis.
     *
     * @param format Quellformat
     * @param skeleton Skelett (Engine-Konvention)
     * @param clips Animationen
     * @param skin Skin-Gewichte
     * @param axisConversion 4×4-Konversion Quelle → Engine (spaltenweise) für Mesh-Vertices
     */
    public record Result(SourceFormat format, SkeletonAsset skeleton, List<ClipAsset> clips, SkinWeights skin,
                         float[] axisConversion) {

        /**
         * Kopiert die Listen.
         *
         * @param format Format
         * @param skeleton Skelett
         * @param clips Clips
         * @param skin Gewichte
         * @param axisConversion Konversion
         */
        public Result {
            clips = List.copyOf(clips);
            axisConversion = axisConversion.clone();
        }

        /**
         * Liefert eine Kopie der Achsenkonversion.
         *
         * @return 4×4-Matrix, spaltenweise
         */
        @Override
        public float[] axisConversion() {
            return axisConversion.clone();
        }
    }

    /** Erstellt den Importer. */
    public SkeletonImporter() {
    }

    @Override
    public String id() {
        return ID;
    }

    @Override
    public int version() {
        return 1;
    }

    @Override
    public void importAsset(byte[] source, ImportSettings settings, ImportContext context) {
        Options options = new Options(Float.parseFloat(settings.get("sampleRate", "30")),
                Double.parseDouble(settings.get("unitScale", "0")), settings.getInt("skin", 0));
        Result result = importRig(source, options);
        context.writeArtifact(SKELETON_ARTIFACT, result.skeleton().toBytes());
        context.writeArtifact(SKIN_ARTIFACT, result.skin().toBytes());
        for (int i = 0; i < result.clips().size(); i++) {
            ClipAsset clip = result.clips().get(i);
            context.writeArtifact(String.format(Locale.ROOT, "clips/%03d-%s.kclp", i, sanitize(clip.name())),
                    clip.toBytes());
        }
    }

    private static String sanitize(String name) {
        StringBuilder out = new StringBuilder();
        for (char c : name.toLowerCase(Locale.ROOT).toCharArray()) {
            out.append(c >= 'a' && c <= 'z' || c >= '0' && c <= '9' || c == '_' || c == '-' ? c : '-');
            if (out.length() == 64) {
                break;
            }
        }
        return out.isEmpty() ? "clip" : out.toString();
    }

    /**
     * Erkennt das Quellformat.
     *
     * @param source Quellbytes
     * @return Format
     * @throws IllegalArgumentException bei unbekanntem Format (z. B. FBX-ASCII)
     */
    public static SourceFormat detect(byte[] source) {
        if (GltfSkeletonReader.isGlb(source)) {
            return SourceFormat.GLB;
        }
        if (FbxSkeletonReader.isBinaryFbx(source)) {
            return SourceFormat.FBX_BINARY;
        }
        for (byte b : source) {
            if (b == '{') {
                return SourceFormat.GLTF;
            }
            if (b != ' ' && b != '\n' && b != '\r' && b != '\t' && b != (byte) 0xEF && b != (byte) 0xBB
                    && b != (byte) 0xBF) {
                break;
            }
        }
        throw new IllegalArgumentException("Unbekanntes Skelett-Format (unterstützt: glTF, GLB, FBX binär)");
    }

    /**
     * Importiert ein Rig.
     *
     * @param source Quellbytes
     * @param options Optionen
     * @return Skelett, Clips, Skin-Gewichte und Achsenkonversion
     * @throws IllegalArgumentException bei ungültigen oder nicht unterstützten Daten
     */
    public static Result importRig(byte[] source, Options options) {
        Objects.requireNonNull(options, "options");
        SourceFormat format = detect(source);
        ImportedRig rig = format == SourceFormat.FBX_BINARY ? FbxSkeletonReader.read(source)
                : GltfSkeletonReader.read(source, options.skin());
        if (rig.boneCount() == 0) {
            throw new IllegalArgumentException("Keine Gelenke gefunden");
        }
        double scale = options.unitScale() > 0 ? options.unitScale() : rig.unitScale;
        double[] rotation = upAxisRotation(rig.upAxis, rig.upSign);
        return build(format, rig, scale, rotation, options.sampleRate());
    }

    /** Quaternion, das die Hochachse der Quelle auf +Y dreht. */
    private static double[] upAxisRotation(int upAxis, int upSign) {
        double h = Math.sqrt(0.5);
        double[] axis = switch (upAxis) {
            case 0 -> new double[] {0, 0, h, h};
            case 2 -> new double[] {-h, 0, 0, h};
            default -> new double[] {0, 0, 0, 1};
        };
        if (upSign >= 0) {
            return axis;
        }
        double[] flip = upAxis == 0 ? new double[] {0, 0, 1, 0} : new double[] {1, 0, 0, 0};
        return quatMul(axis, flip);
    }

    private static Result build(SourceFormat format, ImportedRig rig, double s, double[] r, float rate) {
        int n = rig.boneCount();
        String[] names = rig.names.toArray(new String[0]);
        int[] parents = new int[n];
        float[] bind = new float[n * PoseBuffer.FLOATS_PER_BONE];
        for (int b = 0; b < n; b++) {
            parents[b] = rig.parents.get(b);
            float[] converted = convertLocal(rig.local.get(b), parents[b] < 0, s, r);
            System.arraycopy(converted, 0, bind, b * PoseBuffer.FLOATS_PER_BONE, PoseBuffer.FLOATS_PER_BONE);
        }
        double[] conv = trsMatrix(new double[] {0, 0, 0}, r, s);
        double[] convInv = invertAffine(conv);
        double[] scaleM = trsMatrix(new double[] {0, 0, 0}, new double[] {0, 0, 0, 1}, s);
        double[][] model = new double[n][];
        float[] ibm = new float[n * 16];
        for (int b = 0; b < n; b++) {
            int o = b * PoseBuffer.FLOATS_PER_BONE;
            double[] local = trsMatrix(new double[] {bind[o], bind[o + 1], bind[o + 2]},
                    new double[] {bind[o + 3], bind[o + 4], bind[o + 5], bind[o + 6]}, bind[o + 7], bind[o + 8],
                    bind[o + 9]);
            model[b] = parents[b] < 0 ? local : mul(model[parents[b]], local);
            float[] source = rig.inverseBind.get(b);
            double[] m;
            if (source == null) {
                m = invertAffine(model[b]);
            } else {
                double[] src = new double[16];
                for (int i = 0; i < 16; i++) {
                    src[i] = source[i];
                }
                m = mul(mul(scaleM, src), convInv);
            }
            for (int i = 0; i < 16; i++) {
                ibm[b * 16 + i] = (float) m[i];
            }
        }
        SkeletonAsset skeleton = new SkeletonAsset("skeleton", names, parents, bind, ibm);
        List<ClipAsset> clips = new ArrayList<>();
        float[] sample = new float[PoseBuffer.FLOATS_PER_BONE];
        for (ImportedRig.Animation anim : rig.animations) {
            int frames = Math.max(1, (int) Math.round(anim.duration() * rate) + 1);
            float effectiveRate = anim.duration() > 0 ? (float) ((frames - 1) / anim.duration()) : rate;
            float[] data = new float[frames * n * PoseBuffer.FLOATS_PER_BONE];
            for (int f = 0; f < frames; f++) {
                double t = frames == 1 ? 0 : anim.duration() * f / (frames - 1);
                for (int b = 0; b < n; b++) {
                    anim.sampler().sample(b, t, rig.local.get(b), sample);
                    float[] converted = convertLocal(sample, parents[b] < 0, s, r);
                    System.arraycopy(converted, 0, data, (f * n + b) * PoseBuffer.FLOATS_PER_BONE,
                            PoseBuffer.FLOATS_PER_BONE);
                }
            }
            clips.add(new ClipAsset(anim.name(), n, frames, effectiveRate, data));
        }
        int[] bones = rig.skinBones.clone();
        float[] weights = rig.skinWeights.clone();
        for (int v = 0; v < rig.vertexCount; v++) {
            float sum = 0f;
            for (int k = 0; k < 4; k++) {
                sum += weights[v * 4 + k];
            }
            for (int k = 0; k < 4; k++) {
                weights[v * 4 + k] = sum > 0f ? weights[v * 4 + k] / sum : (k == 0 ? 1f : 0f);
            }
        }
        float[] axis = new float[16];
        for (int i = 0; i < 16; i++) {
            axis[i] = (float) conv[i];
        }
        return new Result(format, skeleton, clips, new SkinWeights(rig.vertexCount, bones, weights), axis);
    }

    private static float[] convertLocal(float[] trs, boolean root, double s, double[] r) {
        float[] out = trs.clone();
        double tx = trs[0] * s;
        double ty = trs[1] * s;
        double tz = trs[2] * s;
        if (root) {
            double[] t = rotate(r, tx, ty, tz);
            double[] q = quatMul(r, new double[] {trs[3], trs[4], trs[5], trs[6]});
            out[0] = (float) t[0];
            out[1] = (float) t[1];
            out[2] = (float) t[2];
            out[3] = (float) q[0];
            out[4] = (float) q[1];
            out[5] = (float) q[2];
            out[6] = (float) q[3];
        } else {
            out[0] = (float) tx;
            out[1] = (float) ty;
            out[2] = (float) tz;
        }
        return out;
    }

    // ---- Mathematik (double, spaltenweise 4×4, Quaternion x y z w) ----

    static double[] quatMul(double[] a, double[] b) {
        return new double[] {
            a[3] * b[0] + a[0] * b[3] + a[1] * b[2] - a[2] * b[1],
            a[3] * b[1] - a[0] * b[2] + a[1] * b[3] + a[2] * b[0],
            a[3] * b[2] + a[0] * b[1] - a[1] * b[0] + a[2] * b[3],
            a[3] * b[3] - a[0] * b[0] - a[1] * b[1] - a[2] * b[2]
        };
    }

    static double[] rotate(double[] q, double x, double y, double z) {
        double[] m = trsMatrix(new double[] {0, 0, 0}, q, 1);
        return new double[] {m[0] * x + m[4] * y + m[8] * z, m[1] * x + m[5] * y + m[9] * z,
            m[2] * x + m[6] * y + m[10] * z};
    }

    static double[] trsMatrix(double[] t, double[] q, double s) {
        return trsMatrix(t, q, s, s, s);
    }

    static double[] trsMatrix(double[] t, double[] q, double sx, double sy, double sz) {
        double x = q[0];
        double y = q[1];
        double z = q[2];
        double w = q[3];
        return new double[] {
            (1 - 2 * (y * y + z * z)) * sx, 2 * (x * y + w * z) * sx, 2 * (x * z - w * y) * sx, 0,
            2 * (x * y - w * z) * sy, (1 - 2 * (x * x + z * z)) * sy, 2 * (y * z + w * x) * sy, 0,
            2 * (x * z + w * y) * sz, 2 * (y * z - w * x) * sz, (1 - 2 * (x * x + y * y)) * sz, 0,
            t[0], t[1], t[2], 1
        };
    }

    static double[] mul(double[] a, double[] b) {
        double[] out = new double[16];
        for (int c = 0; c < 4; c++) {
            for (int r = 0; r < 4; r++) {
                double v = 0;
                for (int k = 0; k < 4; k++) {
                    v += a[k * 4 + r] * b[c * 4 + k];
                }
                out[c * 4 + r] = v;
            }
        }
        return out;
    }

    static double[] invertAffine(double[] m) {
        double a00 = m[0];
        double a10 = m[1];
        double a20 = m[2];
        double a01 = m[4];
        double a11 = m[5];
        double a21 = m[6];
        double a02 = m[8];
        double a12 = m[9];
        double a22 = m[10];
        double c00 = a11 * a22 - a12 * a21;
        double c01 = a02 * a21 - a01 * a22;
        double c02 = a01 * a12 - a02 * a11;
        double det = a00 * c00 + a10 * c01 + a20 * c02;
        double[] i = {
            c00 / det, (a12 * a20 - a10 * a22) / det, (a10 * a21 - a11 * a20) / det, 0,
            c01 / det, (a00 * a22 - a02 * a20) / det, (a01 * a20 - a00 * a21) / det, 0,
            c02 / det, (a02 * a10 - a00 * a12) / det, (a00 * a11 - a01 * a10) / det, 0,
            0, 0, 0, 1
        };
        i[12] = -(i[0] * m[12] + i[4] * m[13] + i[8] * m[14]);
        i[13] = -(i[1] * m[12] + i[5] * m[13] + i[9] * m[14]);
        i[14] = -(i[2] * m[12] + i[6] * m[13] + i[10] * m[14]);
        return i;
    }

    /** Zerlegt eine affine Matrix (ohne Scherung) in {@code tx ty tz qx qy qz qw sx sy sz}. */
    static void decompose(double[] m, float[] out) {
        double sx = Math.sqrt(m[0] * m[0] + m[1] * m[1] + m[2] * m[2]);
        double sy = Math.sqrt(m[4] * m[4] + m[5] * m[5] + m[6] * m[6]);
        double sz = Math.sqrt(m[8] * m[8] + m[9] * m[9] + m[10] * m[10]);
        double det = m[0] * (m[5] * m[10] - m[9] * m[6]) - m[4] * (m[1] * m[10] - m[9] * m[2])
                + m[8] * (m[1] * m[6] - m[5] * m[2]);
        if (det < 0) {
            sx = -sx;
        }
        double r00 = m[0] / sx;
        double r10 = m[1] / sx;
        double r20 = m[2] / sx;
        double r01 = m[4] / sy;
        double r11 = m[5] / sy;
        double r21 = m[6] / sy;
        double r02 = m[8] / sz;
        double r12 = m[9] / sz;
        double r22 = m[10] / sz;
        double[] q = quatFromRotation(r00, r01, r02, r10, r11, r12, r20, r21, r22);
        out[0] = (float) m[12];
        out[1] = (float) m[13];
        out[2] = (float) m[14];
        out[3] = (float) q[0];
        out[4] = (float) q[1];
        out[5] = (float) q[2];
        out[6] = (float) q[3];
        out[7] = (float) sx;
        out[8] = (float) sy;
        out[9] = (float) sz;
    }

    static double[] quatFromRotation(double r00, double r01, double r02, double r10, double r11, double r12,
                                     double r20, double r21, double r22) {
        double trace = r00 + r11 + r22;
        double x;
        double y;
        double z;
        double w;
        if (trace > 0) {
            double s = Math.sqrt(trace + 1.0) * 2;
            w = 0.25 * s;
            x = (r21 - r12) / s;
            y = (r02 - r20) / s;
            z = (r10 - r01) / s;
        } else if (r00 > r11 && r00 > r22) {
            double s = Math.sqrt(1.0 + r00 - r11 - r22) * 2;
            w = (r21 - r12) / s;
            x = 0.25 * s;
            y = (r01 + r10) / s;
            z = (r02 + r20) / s;
        } else if (r11 > r22) {
            double s = Math.sqrt(1.0 + r11 - r00 - r22) * 2;
            w = (r02 - r20) / s;
            x = (r01 + r10) / s;
            y = 0.25 * s;
            z = (r12 + r21) / s;
        } else {
            double s = Math.sqrt(1.0 + r22 - r00 - r11) * 2;
            w = (r10 - r01) / s;
            x = (r02 + r20) / s;
            y = (r12 + r21) / s;
            z = 0.25 * s;
        }
        double l = Math.sqrt(x * x + y * y + z * z + w * w);
        return new double[] {x / l, y / l, z / l, w / l};
    }

    /** Sphärische Interpolation zweier Quaternionen (kürzester Weg) nach {@code out[o..o+3]}. */
    static void slerp(float[] a, int ao, float[] b, int bo, double t, float[] out, int o) {
        double ax = a[ao];
        double ay = a[ao + 1];
        double az = a[ao + 2];
        double aw = a[ao + 3];
        double bx = b[bo];
        double by = b[bo + 1];
        double bz = b[bo + 2];
        double bw = b[bo + 3];
        double dot = ax * bx + ay * by + az * bz + aw * bw;
        if (dot < 0) {
            dot = -dot;
            bx = -bx;
            by = -by;
            bz = -bz;
            bw = -bw;
        }
        double wa;
        double wb;
        if (dot > 0.9995) {
            wa = 1 - t;
            wb = t;
        } else {
            double theta = Math.acos(Math.min(1.0, dot));
            double sin = Math.sin(theta);
            wa = Math.sin((1 - t) * theta) / sin;
            wb = Math.sin(t * theta) / sin;
        }
        double x = ax * wa + bx * wb;
        double y = ay * wa + by * wb;
        double z = az * wa + bz * wb;
        double w = aw * wa + bw * wb;
        double l = Math.sqrt(x * x + y * y + z * z + w * w);
        out[o] = (float) (x / l);
        out[o + 1] = (float) (y / l);
        out[o + 2] = (float) (z / l);
        out[o + 3] = (float) (w / l);
    }
}
