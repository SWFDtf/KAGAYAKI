package de.swfdtf.tools;

import de.swfdtf.assets.AssetGuid;
import de.swfdtf.assets.AssetImporter;
import de.swfdtf.assets.ImportResult;
import de.swfdtf.assets.ImportSettings;
import de.swfdtf.graphics.ClipAsset;
import de.swfdtf.graphics.PoseBuffer;
import de.swfdtf.graphics.SkeletonAsset;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.Deflater;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4827}: Skelett-/Rig-Import aus glTF und FBX. Die Struktur der Khronos-Modelle
 * {@code RiggedFigure} und {@code CesiumMan} wird prozedural nachgebaut ({@link RigTestModels}); „Referenzviewer“
 * ist eine unabhängige glTF-Auswertung nach Spezifikation (Slerp/Hermite, {@code jointMatrix = global · IBM}).
 */
class SkeletonImporterTest {

    private static final float RATE = 60f;

    /** Skinnt alle Vertices über den importierten Pfad (Clip → PoseBuffer → Skinning-Matrizen). */
    private static double[] importedSkinning(SkeletonImporter.Result r, float[] positions, float time) {
        SkeletonAsset skeleton = r.skeleton();
        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        r.clips().get(0).sample(time, pose, 0);
        float[] skin = new float[skeleton.boneCount() * 16];
        skeleton.computeSkinningMatrices(pose, 0, skin);
        float[] c = r.axisConversion();
        int[] bones = r.skin().bones();
        float[] weights = r.skin().weights();
        int vertices = positions.length / 3;
        double[] out = new double[vertices * 3];
        for (int v = 0; v < vertices; v++) {
            double sx = positions[v * 3];
            double sy = positions[v * 3 + 1];
            double sz = positions[v * 3 + 2];
            double x = c[0] * sx + c[4] * sy + c[8] * sz + c[12];
            double y = c[1] * sx + c[5] * sy + c[9] * sz + c[13];
            double z = c[2] * sx + c[6] * sy + c[10] * sz + c[14];
            for (int k = 0; k < 4; k++) {
                double w = weights[v * 4 + k];
                int o = bones[v * 4 + k] * 16;
                out[v * 3] += w * (skin[o] * x + skin[o + 4] * y + skin[o + 8] * z + skin[o + 12]);
                out[v * 3 + 1] += w * (skin[o + 1] * x + skin[o + 5] * y + skin[o + 9] * z + skin[o + 13]);
                out[v * 3 + 2] += w * (skin[o + 2] * x + skin[o + 6] * y + skin[o + 10] * z + skin[o + 14]);
            }
        }
        return out;
    }

    private static double maxDistance(double[] a, double[] b) {
        double max = 0;
        for (int i = 0; i < a.length; i += 3) {
            double dx = a[i] - b[i];
            double dy = a[i + 1] - b[i + 1];
            double dz = a[i + 2] - b[i + 2];
            max = Math.max(max, Math.sqrt(dx * dx + dy * dy + dz * dz));
        }
        return max;
    }

    private static void assertPlaysWithoutDistortion(RigTestModels.Model model, boolean glb) {
        byte[] file = RigTestModels.toGltf(model, glb);
        SkeletonImporter.Result r = SkeletonImporter.importRig(file,
                new SkeletonImporter.Options(RATE, 0, 0));
        assertEquals(glb ? SkeletonImporter.SourceFormat.GLB : SkeletonImporter.SourceFormat.GLTF, r.format());
        assertEquals(20, r.skeleton().boneCount(), "19 Gelenke + Armature-Wurzel");
        assertEquals("Armature", r.skeleton().boneName(0));
        assertEquals(1, r.clips().size());
        ClipAsset clip = r.clips().get(0);
        assertEquals(2f, clip.duration(), 1e-5);
        assertEquals(RigTestModels.JOINTS.length * 6, r.skin().vertexCount());

        double bindError = maxDistance(importedSkinningBind(r, model.positions), toDouble(model.positions));
        assertTrue(bindError < 1e-5, model.name + ": Bind-Pose verzerrt um " + bindError);
        double gridError = 0;
        for (int f = 0; f < clip.frameCount(); f++) {
            float t = f / RATE;
            gridError = Math.max(gridError, maxDistance(importedSkinning(r, model.positions, t),
                    RigTestModels.referenceSkinning(model, t)));
        }
        double betweenError = 0;
        for (float t = 0.0037f; t < 2f; t += 0.0731f) {
            betweenError = Math.max(betweenError, maxDistance(importedSkinning(r, model.positions, t),
                    RigTestModels.referenceSkinning(model, t)));
        }
        System.out.printf("%s (%s): max. Vertex-Abweichung zum Referenzviewer %.4f mm auf dem %d-Hz-Raster, "
                + "%.3f mm zwischen Frames%n", model.name, glb ? "GLB" : "glTF", gridError * 1000, (int) RATE,
                betweenError * 1000);
        assertTrue(gridError < 1e-4, model.name + ": Abweichung " + gridError * 1000 + " mm");
        assertTrue(betweenError < 2e-3, model.name + ": Abweichung zwischen Frames " + betweenError * 1000 + " mm");
    }

    private static double[] importedSkinningBind(SkeletonImporter.Result r, float[] positions) {
        SkeletonAsset skeleton = r.skeleton();
        PoseBuffer pose = new PoseBuffer(skeleton, 1);
        float[] skin = new float[skeleton.boneCount() * 16];
        skeleton.computeSkinningMatrices(pose, 0, skin);
        int[] bones = r.skin().bones();
        float[] weights = r.skin().weights();
        double[] out = new double[positions.length];
        for (int v = 0; v < positions.length / 3; v++) {
            for (int k = 0; k < 4; k++) {
                int o = bones[v * 4 + k] * 16;
                double w = weights[v * 4 + k];
                for (int row = 0; row < 3; row++) {
                    out[v * 3 + row] += w * (skin[o + row] * positions[v * 3] + skin[o + 4 + row] * positions[v * 3 + 1]
                            + skin[o + 8 + row] * positions[v * 3 + 2] + skin[o + 12 + row]);
                }
            }
        }
        return out;
    }

    private static double[] toDouble(float[] values) {
        double[] out = new double[values.length];
        for (int i = 0; i < values.length; i++) {
            out[i] = values[i];
        }
        return out;
    }

    @Test
    void riggedFigurePlaysWithoutDistortionAgainstReferenceViewer() {
        assertPlaysWithoutDistortion(RigTestModels.riggedFigure(), false);
        assertPlaysWithoutDistortion(RigTestModels.riggedFigure(), true);
    }

    @Test
    void cesiumManPlaysWithoutDistortionAgainstReferenceViewer() {
        assertPlaysWithoutDistortion(RigTestModels.cesiumMan(), true);
        assertPlaysWithoutDistortion(RigTestModels.cesiumMan(), false);
    }

    @Test
    void assetImporterContractProducesDeterministicArtifacts() {
        byte[] file = RigTestModels.toGltf(RigTestModels.cesiumMan(), true);
        AssetGuid guid = AssetGuid.parse("00000000-0000-4000-8000-000000004827");
        ImportSettings settings = ImportSettings.EMPTY.with("sampleRate", "24");
        ImportResult first = AssetImporter.execute(new SkeletonImporter(), guid, file, settings);
        ImportResult second = AssetImporter.execute(new SkeletonImporter(), guid, file, settings);
        assertEquals(first.fingerprint(), second.fingerprint());
        assertEquals(List.of("clips/000-cesiumman-walk.kclp", SkeletonImporter.SKELETON_ARTIFACT,
                SkeletonImporter.SKIN_ARTIFACT), new ArrayList<>(first.artifacts().keySet()));
        SkeletonAsset skeleton = SkeletonAsset.fromBytes(first.artifact(SkeletonImporter.SKELETON_ARTIFACT));
        ClipAsset clip = ClipAsset.fromBytes(first.artifact("clips/000-cesiumman-walk.kclp"));
        assertEquals(skeleton.boneCount(), clip.boneCount());
        assertEquals(49, clip.frameCount());
        assertEquals(24f, clip.frameRate(), 1e-4);
        SkeletonImporter.SkinWeights skin = SkeletonImporter.SkinWeights.fromBytes(
                first.artifact(SkeletonImporter.SKIN_ARTIFACT));
        assertEquals(114, skin.vertexCount());
        assertThrows(IllegalArgumentException.class, () -> SkeletonImporter.importRig(
                "; FBX 7.4.0 project file".getBytes(StandardCharsets.UTF_8), SkeletonImporter.Options.defaults()));
    }

    // ---------------- FBX ----------------

    /** Minimaler FBX-7.4-Binärschreiber (32-Bit-Offsets, zlib-komprimierte Arrays). */
    private record FbxNode(String name, Object[] props, List<FbxNode> children) {
        FbxNode(String name, Object... props) {
            this(name, props, new ArrayList<>());
        }

        FbxNode add(FbxNode child) {
            children.add(child);
            return this;
        }
    }

    private static byte[] fbxProps(Object[] props) {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        for (Object p : props) {
            ByteBuffer b;
            if (p instanceof Long l) {
                b = le(9).put((byte) 'L').putLong(l);
            } else if (p instanceof Integer i) {
                b = le(5).put((byte) 'I').putInt(i);
            } else if (p instanceof Double d) {
                b = le(9).put((byte) 'D').putDouble(d);
            } else if (p instanceof String s) {
                byte[] raw = s.getBytes(StandardCharsets.UTF_8);
                b = le(5 + raw.length).put((byte) 'S').putInt(raw.length).put(raw);
            } else if (p instanceof double[] d) {
                ByteBuffer raw = le(d.length * 8);
                for (double v : d) {
                    raw.putDouble(v);
                }
                b = array('d', d.length, raw.array());
            } else if (p instanceof long[] l) {
                ByteBuffer raw = le(l.length * 8);
                for (long v : l) {
                    raw.putLong(v);
                }
                b = array('l', l.length, raw.array());
            } else if (p instanceof int[] ia) {
                ByteBuffer raw = le(ia.length * 4);
                for (int v : ia) {
                    raw.putInt(v);
                }
                b = array('i', ia.length, raw.array());
            } else {
                float[] f = (float[]) p;
                ByteBuffer raw = le(f.length * 4);
                for (float v : f) {
                    raw.putFloat(v);
                }
                b = array('f', f.length, raw.array());
            }
            out.writeBytes(b.array());
        }
        return out.toByteArray();
    }

    private static ByteBuffer array(char type, int count, byte[] raw) {
        Deflater deflater = new Deflater();
        deflater.setInput(raw);
        deflater.finish();
        byte[] buf = new byte[raw.length + 64];
        int len = deflater.deflate(buf);
        deflater.end();
        return le(13 + len).put((byte) type).putInt(count).putInt(1).putInt(len).put(buf, 0, len);
    }

    private static ByteBuffer le(int size) {
        return ByteBuffer.allocate(size).order(ByteOrder.LITTLE_ENDIAN);
    }

    private static byte[] fbxNode(int start, FbxNode node) {
        byte[] props = fbxProps(node.props());
        byte[] name = node.name().getBytes(StandardCharsets.US_ASCII);
        int headerLen = 13 + name.length;
        ByteArrayOutputStream children = new ByteArrayOutputStream();
        int pos = start + headerLen + props.length;
        for (FbxNode c : node.children()) {
            byte[] cb = fbxNode(pos, c);
            children.writeBytes(cb);
            pos += cb.length;
        }
        if (!node.children().isEmpty()) {
            children.writeBytes(new byte[13]);
            pos += 13;
        }
        ByteBuffer header = le(headerLen).putInt(pos).putInt(node.props().length).putInt(props.length)
                .put((byte) name.length).put(name);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes(header.array());
        out.writeBytes(props);
        out.writeBytes(children.toByteArray());
        return out.toByteArray();
    }

    private static FbxNode p70(Object[]... entries) {
        FbxNode node = new FbxNode("Properties70");
        for (Object[] e : entries) {
            node.add(new FbxNode("P", e));
        }
        return node;
    }

    private static Object[] pvec(String name, double x, double y, double z) {
        return new Object[] {name, name, "", "A", x, y, z};
    }

    // Skelett der FBX-Szene (cm, Z oben): Hüfte → Wirbelsäule → Hals → Kopf, Hüfte → Oberschenkel
    private static final String[] FBX_BONES = {"Hips", "Spine", "Neck", "Head", "Thigh"};
    private static final int[] FBX_PARENT = {-1, 0, 1, 2, 0};
    private static final double[][] FBX_T = {{0, 0, 100}, {0, 0, 20}, {0, 0, 40}, {0, 0, 15}, {10, 0, -5}};
    private static final double[][] FBX_R = {{0, 0, 15}, {10, 0, 0}, {0, 5, 0}, {0, 0, 0}, {180, 0, 0}};
    private static final double[][] FBX_PRE = {{0, 0, 0}, {0, 0, 0}, {0, 0, 0}, {0, 0, 0}, {0, 0, 5}};

    /** Unabhängige Rotationsmatrix (Grad, FBX eEulerXYZ: Rz · Ry · Rx). */
    private static double[] eulerMatrix(double[] deg) {
        double[] rx = axisMatrix(0, Math.toRadians(deg[0]));
        double[] ry = axisMatrix(1, Math.toRadians(deg[1]));
        double[] rz = axisMatrix(2, Math.toRadians(deg[2]));
        return SkeletonImporter.mul(rz, SkeletonImporter.mul(ry, rx));
    }

    private static double[] axisMatrix(int axis, double a) {
        double c = Math.cos(a);
        double s = Math.sin(a);
        double[] m = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1};
        int i = (axis + 1) % 3;
        int j = (axis + 2) % 3;
        m[i * 4 + i] = c;
        m[i * 4 + j] = s;
        m[j * 4 + i] = -s;
        m[j * 4 + j] = c;
        return m;
    }

    private static double[][] fbxGlobals(double hipsX, double spineRotZ) {
        double[][] g = new double[FBX_BONES.length][];
        for (int b = 0; b < FBX_BONES.length; b++) {
            double[] t = FBX_T[b].clone();
            double[] r = FBX_R[b].clone();
            if (b == 0) {
                t[0] = hipsX;
            }
            if (b == 1) {
                r[2] = spineRotZ;
            }
            double[] translation = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, t[0], t[1], t[2], 1};
            double[] local = SkeletonImporter.mul(translation,
                    SkeletonImporter.mul(eulerMatrix(FBX_PRE[b]), eulerMatrix(r)));
            g[b] = FBX_PARENT[b] < 0 ? local : SkeletonImporter.mul(g[FBX_PARENT[b]], local);
        }
        return g;
    }

    private static byte[] fbxScene(double[] vertices, int[][] influenceBones, double[][] influenceWeights) {
        double[][] bind = fbxGlobals(FBX_T[0][0], FBX_R[1][2]);
        FbxNode global = new FbxNode("GlobalSettings").add(p70(
                new Object[] {"UpAxis", "int", "Integer", "", 2},
                new Object[] {"UpAxisSign", "int", "Integer", "", 1},
                new Object[] {"UnitScaleFactor", "double", "Number", "", 1.0}));
        FbxNode objects = new FbxNode("Objects");
        FbxNode connections = new FbxNode("Connections");
        long modelBase = 1000;
        for (int b = 0; b < FBX_BONES.length; b++) {
            objects.add(new FbxNode("Model", modelBase + b, FBX_BONES[b] + "\0\1Model", "LimbNode").add(p70(
                    pvec("Lcl Translation", FBX_T[b][0], FBX_T[b][1], FBX_T[b][2]),
                    pvec("Lcl Rotation", FBX_R[b][0], FBX_R[b][1], FBX_R[b][2]),
                    pvec("Lcl Scaling", 1, 1, 1),
                    pvec("PreRotation", FBX_PRE[b][0], FBX_PRE[b][1], FBX_PRE[b][2]))));
            connections.add(new FbxNode("C", "OO", modelBase + b, FBX_PARENT[b] < 0 ? 0L : modelBase + FBX_PARENT[b]));
        }
        objects.add(new FbxNode("Geometry", 2000L, "Body\0\1Geometry", "Mesh")
                .add(new FbxNode("Vertices", (Object) vertices)));
        objects.add(new FbxNode("Model", 2001L, "Body\0\1Model", "Mesh"));
        connections.add(new FbxNode("C", "OO", 2000L, 2001L));
        objects.add(new FbxNode("Deformer", 3000L, "Skin\0\1Deformer", "Skin"));
        connections.add(new FbxNode("C", "OO", 3000L, 2000L));
        double[] identity = {1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1, 0, 0, 0, 0, 1};
        for (int b = 0; b < FBX_BONES.length; b++) {
            List<Integer> idx = new ArrayList<>();
            List<Double> w = new ArrayList<>();
            for (int v = 0; v < influenceBones.length; v++) {
                for (int k = 0; k < influenceBones[v].length; k++) {
                    if (influenceBones[v][k] == b) {
                        idx.add(v);
                        w.add(influenceWeights[v][k]);
                    }
                }
            }
            long id = 3100L + b;
            objects.add(new FbxNode("Deformer", id, "Cluster " + b + "\0\1SubDeformer", "Cluster")
                    .add(new FbxNode("Indexes", (Object) idx.stream().mapToInt(Integer::intValue).toArray()))
                    .add(new FbxNode("Weights", (Object) w.stream().mapToDouble(Double::doubleValue).toArray()))
                    .add(new FbxNode("Transform", (Object) identity))
                    .add(new FbxNode("TransformLink", (Object) bind[b])));
            connections.add(new FbxNode("C", "OO", id, 3000L));
            connections.add(new FbxNode("C", "OO", modelBase + b, id));
        }
        // Animation: Hüfte X 0 → 30 cm, Wirbelsäule Z 0° → 40° → -20° über 1 s
        long tick = 46_186_158_000L;
        objects.add(new FbxNode("AnimationStack", 4000L, "Take 001\0\1AnimStack", ""));
        objects.add(new FbxNode("AnimationLayer", 4001L, "BaseLayer\0\1AnimLayer", ""));
        connections.add(new FbxNode("C", "OO", 4001L, 4000L));
        objects.add(new FbxNode("AnimationCurveNode", 4100L, "T\0\1AnimCurveNode", "")
                .add(p70(new Object[] {"d|X", "Number", "", "A", 0.0}, new Object[] {"d|Y", "Number", "", "A", 0.0},
                        new Object[] {"d|Z", "Number", "", "A", 100.0})));
        objects.add(new FbxNode("AnimationCurve", 4101L, "\0\1AnimCurve", "")
                .add(new FbxNode("KeyTime", (Object) new long[] {0, tick}))
                .add(new FbxNode("KeyValueFloat", (Object) new float[] {0f, 30f})));
        objects.add(new FbxNode("AnimationCurveNode", 4200L, "R\0\1AnimCurveNode", "")
                .add(p70(new Object[] {"d|X", "Number", "", "A", 10.0}, new Object[] {"d|Y", "Number", "", "A", 0.0},
                        new Object[] {"d|Z", "Number", "", "A", 0.0})));
        objects.add(new FbxNode("AnimationCurve", 4201L, "\0\1AnimCurve", "")
                .add(new FbxNode("KeyTime", (Object) new long[] {0, tick / 2, tick}))
                .add(new FbxNode("KeyValueFloat", (Object) new float[] {0f, 40f, -20f})));
        connections.add(new FbxNode("C", "OO", 4100L, 4001L));
        connections.add(new FbxNode("C", "OO", 4200L, 4001L));
        connections.add(new FbxNode("C", "OP", 4100L, modelBase, "Lcl Translation"));
        connections.add(new FbxNode("C", "OP", 4200L, modelBase + 1, "Lcl Rotation"));
        connections.add(new FbxNode("C", "OP", 4101L, 4100L, "d|X"));
        connections.add(new FbxNode("C", "OP", 4201L, 4200L, "d|Z"));

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        out.writeBytes("Kaydara FBX Binary  \0".getBytes(StandardCharsets.ISO_8859_1));
        out.write(0x1A);
        out.write(0);
        out.writeBytes(le(4).putInt(7400).array());
        for (FbxNode top : List.of(global, objects, connections)) {
            out.writeBytes(fbxNode(out.size(), top));
        }
        out.writeBytes(new byte[13]);
        return out.toByteArray();
    }

    @Test
    void fbxBinaryRigIsNormalizedToYUpMetersAndPlaysWithoutDistortion() {
        double[][] bind = fbxGlobals(FBX_T[0][0], FBX_R[1][2]);
        int count = FBX_BONES.length * 4;
        double[] vertices = new double[count * 3];
        int[][] bones = new int[count][];
        double[][] weights = new double[count][];
        for (int b = 0; b < FBX_BONES.length; b++) {
            for (int k = 0; k < 4; k++) {
                int v = b * 4 + k;
                vertices[v * 3] = bind[b][12] + (k - 1.5) * 3;
                vertices[v * 3 + 1] = bind[b][13] + (k % 2) * 4;
                vertices[v * 3 + 2] = bind[b][14] + 2;
                int parent = Math.max(0, FBX_PARENT[b]);
                bones[v] = parent == b ? new int[] {b} : new int[] {b, parent};
                weights[v] = parent == b ? new double[] {1.0} : new double[] {0.75, 0.25};
            }
        }
        byte[] fbx = fbxScene(vertices, bones, weights);
        SkeletonImporter.Result r = SkeletonImporter.importRig(fbx, new SkeletonImporter.Options(30f, 0, 0));
        assertEquals(SkeletonImporter.SourceFormat.FBX_BINARY, r.format());
        assertEquals(5, r.skeleton().boneCount());
        assertEquals("Take 001", r.clips().get(0).name());
        assertEquals(1f, r.clips().get(0).duration(), 1e-5);
        // Normalisierung: Hüfte 100 cm über dem Boden (Z oben) → 1 m auf +Y
        float[] model = new float[5 * 16];
        r.skeleton().computeModelMatrices(new PoseBuffer(r.skeleton(), 1), 0, model);
        assertEquals(1.0, model[13], 1e-5);
        assertEquals(0.0, model[14], 1e-5);

        float[] positions = new float[vertices.length];
        for (int i = 0; i < vertices.length; i++) {
            positions[i] = (float) vertices[i];
        }
        double maxError = 0;
        for (int f = 0; f <= 30; f++) {
            float t = f / 30f;
            double hipsX = 30.0 * t;
            double spineZ = t <= 0.5 ? 80.0 * t : 40.0 - 120.0 * (t - 0.5);
            double[][] g = fbxGlobals(hipsX, spineZ);
            double[] reference = new double[vertices.length];
            for (int v = 0; v < count; v++) {
                for (int k = 0; k < bones[v].length; k++) {
                    int bone = bones[v][k];
                    double[] jm = SkeletonImporter.mul(g[bone], SkeletonImporter.invertAffine(bind[bone]));
                    double x = vertices[v * 3];
                    double y = vertices[v * 3 + 1];
                    double z = vertices[v * 3 + 2];
                    double sx = jm[0] * x + jm[4] * y + jm[8] * z + jm[12];
                    double sy = jm[1] * x + jm[5] * y + jm[9] * z + jm[13];
                    double sz = jm[2] * x + jm[6] * y + jm[10] * z + jm[14];
                    // Engine-Konvention: Z oben → Y oben, cm → m: (x, y, z) → 0,01 · (x, z, −y)
                    reference[v * 3] += weights[v][k] * sx * 0.01;
                    reference[v * 3 + 1] += weights[v][k] * sz * 0.01;
                    reference[v * 3 + 2] += weights[v][k] * -sy * 0.01;
                }
            }
            maxError = Math.max(maxError, maxDistance(importedSkinning(r, positions, t), reference));
        }
        System.out.printf("FBX-Binär: max. Vertex-Abweichung %.4f mm (Z-up/cm → Y-up/m)%n", maxError * 1000);
        assertTrue(maxError < 1e-4, "FBX-Abweichung " + maxError * 1000 + " mm");
        assertNotNull(SkeletonImporter.SkinWeights.fromBytes(r.skin().toBytes()));
        assertArrayEquals(r.skin().bones(), SkeletonImporter.SkinWeights.fromBytes(r.skin().toBytes()).bones());
    }
}
