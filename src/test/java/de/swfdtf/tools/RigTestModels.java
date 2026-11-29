package de.swfdtf.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.SplittableRandom;

/**
 * Prozedurale Rig-Testmodelle für {@code #4827} samt unabhängiger Referenz-Auswertung („Referenzviewer“).
 *
 * <p>Nachgebaut ist die Struktur der Khronos-Beispielmodelle {@code RiggedFigure} und {@code CesiumMan}:
 * 19 Gelenke unter einem Nicht-Gelenk-Wurzelknoten mit Z-up→Y-up-Rotation, ein geskinntes Mesh mit
 * {@code JOINTS_0}/{@code WEIGHTS_0} und eine Animation mit Rotations-, Translations- und Skalierungskanälen
 * ({@code LINEAR}, {@code STEP}, {@code CUBICSPLINE}). Die Original-Dateien werden nicht heruntergeladen.</p>
 */
final class RigTestModels {

    static final String[] JOINTS = {"Hips", "Spine", "Chest", "Neck", "Head",
        "ShoulderL", "UpperArmL", "ForeArmL", "HandL", "ShoulderR", "UpperArmR", "ForeArmR", "HandR",
        "ThighL", "ShinL", "FootL", "ThighR", "ShinR", "FootR"};
    static final int[] JOINT_PARENT = {-1, 0, 1, 2, 3, 2, 5, 6, 7, 2, 9, 10, 11, 0, 13, 14, 0, 16, 17};
    static final double[][] OFFSETS = {
        {0, 0, 0.95}, {0, 0, 0.15}, {0, 0, 0.2}, {0, 0, 0.2}, {0, 0, 0.1},
        {0.08, 0, 0.12}, {0.12, 0, 0}, {0.27, 0, 0}, {0.25, 0, 0},
        {-0.08, 0, 0.12}, {-0.12, 0, 0}, {-0.27, 0, 0}, {-0.25, 0, 0},
        {0.1, 0, -0.05}, {0, 0, -0.45}, {0, 0, -0.42}, {-0.1, 0, -0.05}, {0, 0, -0.45}, {0, 0, -0.42}
    };

    /** Lokaler Zustand eines Knotens zu einer Zeit. */
    static final class Node {
        double[] t = {0, 0, 0};
        double[] r = {0, 0, 0, 1};
        double[] s = {1, 1, 1};
    }

    /** Animationskanal: Knoten, Pfad (0 = T, 1 = R, 2 = S), Interpolation, Zeiten, Werte. */
    record Channel(int node, int path, String interpolation, float[] times, float[] values) {
    }

    /** Vollständiges Modell (Knoten 0 = Armature, 1..19 = Gelenke, 20 = Mesh-Knoten). */
    static final class Model {
        final String name;
        final Node[] rest = new Node[21];
        final boolean armatureMatrix;
        final List<Channel> channels = new ArrayList<>();
        float[] positions;
        int[] joints;
        float[] weights;
        double[][] inverseBind = new double[19][];

        Model(String name, boolean armatureMatrix) {
            this.name = name;
            this.armatureMatrix = armatureMatrix;
        }

        int parentNode(int node) {
            if (node == 0 || node == 20) {
                return -1;
            }
            int j = node - 1;
            return JOINT_PARENT[j] < 0 ? 0 : JOINT_PARENT[j] + 1;
        }
    }

    private RigTestModels() {
    }

    /** RiggedFigure-artig: Armature per TRS, normalisierte {@code UNSIGNED_BYTE}-Gewichte. */
    static Model riggedFigure() {
        return build("RiggedFigure", false, 11);
    }

    /** CesiumMan-artig: Armature per {@code matrix}, Float-Gewichte, mehr Keyframes. */
    static Model cesiumMan() {
        return build("CesiumMan", true, 23);
    }

    private static Model build(String name, boolean matrix, long seed) {
        SplittableRandom random = new SplittableRandom(seed);
        Model m = new Model(name, matrix);
        for (int i = 0; i < 21; i++) {
            m.rest[i] = new Node();
        }
        double h = Math.sqrt(0.5);
        m.rest[0].r = new double[] {-h, 0, 0, h};
        m.rest[0].s = new double[] {0.01, 0.01, 0.01};
        for (int j = 0; j < 19; j++) {
            m.rest[j + 1].t = new double[] {OFFSETS[j][0] * 100, OFFSETS[j][1] * 100, OFFSETS[j][2] * 100};
            m.rest[j + 1].r = normalize(new double[] {random.nextDouble() * 0.2 - 0.1, random.nextDouble() * 0.2 - 0.1,
                random.nextDouble() * 0.2 - 0.1, 1});
        }
        // Bind-Globals und inverse Bind-Matrizen
        double[][] bindGlobal = globals(m, -1);
        for (int j = 0; j < 19; j++) {
            m.inverseBind[j] = SkeletonImporter.invertAffine(bindGlobal[j + 1]);
        }
        // Mesh: je Gelenk 6 Vertices um die Gelenkposition, Einfluss Gelenk (0,7) + Eltern (0,3)
        int vertices = 19 * 6;
        m.positions = new float[vertices * 3];
        m.joints = new int[vertices * 4];
        m.weights = new float[vertices * 4];
        for (int j = 0; j < 19; j++) {
            double[] g = bindGlobal[j + 1];
            for (int k = 0; k < 6; k++) {
                int v = j * 6 + k;
                m.positions[v * 3] = (float) (g[12] + (k % 3 - 1) * 0.04);
                m.positions[v * 3 + 1] = (float) (g[13] + (k / 3) * 0.03);
                m.positions[v * 3 + 2] = (float) (g[14] + 0.02 * k);
                m.joints[v * 4] = j;
                m.joints[v * 4 + 1] = Math.max(0, JOINT_PARENT[j]);
                // RiggedFigure: auf UNSIGNED_BYTE quantisierte Gewichte, die exakt 255 ergeben
                float major = matrix ? 0.7f : 179f / 255f;
                m.weights[v * 4] = JOINT_PARENT[j] < 0 ? 1f : major;
                m.weights[v * 4 + 1] = JOINT_PARENT[j] < 0 ? 0f : 1f - major;
            }
        }
        // Animation: 2 s, Keys alle 0,25 s (CesiumMan: alle 1/12 s)
        float step = matrix ? 1f / 12f : 0.25f;
        int keys = Math.round(2f / step) + 1;
        float[] times = new float[keys];
        for (int k = 0; k < keys; k++) {
            times[k] = k * step;
        }
        for (int j = 0; j < 19; j++) {
            if (j % 4 == 3) {
                continue;
            }
            float[] rot = new float[keys * 4];
            for (int k = 0; k < keys; k++) {
                double[] q = normalize(new double[] {Math.sin(k * 0.7 + j) * 0.4, Math.cos(k * 0.5 + j) * 0.3,
                    Math.sin(k * 0.3 + 2 * j) * 0.35, 1});
                if (k % 2 == 1) {
                    q = new double[] {-q[0], -q[1], -q[2], -q[3]};
                }
                for (int c = 0; c < 4; c++) {
                    rot[k * 4 + c] = (float) q[c];
                }
            }
            m.channels.add(new Channel(j + 1, 1, j == 7 ? "STEP" : "LINEAR", times, rot));
        }
        float[] hips = new float[keys * 3];
        for (int k = 0; k < keys; k++) {
            hips[k * 3] = (float) (k * 4.0);
            hips[k * 3 + 1] = (float) (Math.sin(k) * 3);
            hips[k * 3 + 2] = (float) (95 + Math.cos(k) * 2);
        }
        m.channels.add(new Channel(1, 0, "LINEAR", times, hips));
        // CUBICSPLINE-Translation des Kopfes: [in-tangent, value, out-tangent] je Key
        float[] head = new float[keys * 9];
        for (int k = 0; k < keys; k++) {
            for (int c = 0; c < 3; c++) {
                head[k * 9 + c] = (float) (Math.cos(k + c) * 4);
                head[k * 9 + 3 + c] = (float) (m.rest[5].t[c] + Math.sin(k * 0.9 + c) * 2);
                head[k * 9 + 6 + c] = (float) (Math.sin(k - c) * 4);
            }
        }
        m.channels.add(new Channel(5, 0, "CUBICSPLINE", times, head));
        float[] scale = new float[keys * 3];
        for (int k = 0; k < keys; k++) {
            float s = 1f + 0.2f * (k % 3);
            scale[k * 3] = s;
            scale[k * 3 + 1] = s;
            scale[k * 3 + 2] = s;
        }
        m.channels.add(new Channel(9, 2, "LINEAR", times, scale));
        return m;
    }

    static double[] normalize(double[] q) {
        double l = Math.sqrt(q[0] * q[0] + q[1] * q[1] + q[2] * q[2] + q[3] * q[3]);
        return new double[] {q[0] / l, q[1] / l, q[2] / l, q[3] / l};
    }

    /** Referenz-Auswertung: globale Matrizen aller Knoten zur Zeit {@code t} ({@code t < 0} = Bind-Pose). */
    static double[][] globals(Model m, double t) {
        Node[] local = new Node[21];
        for (int i = 0; i < 21; i++) {
            Node n = new Node();
            n.t = m.rest[i].t.clone();
            n.r = m.rest[i].r.clone();
            n.s = m.rest[i].s.clone();
            local[i] = n;
        }
        if (t >= 0) {
            for (Channel c : m.channels) {
                double[] v = evaluate(c, t);
                Node n = local[c.node()];
                if (c.path() == 0) {
                    n.t = v;
                } else if (c.path() == 1) {
                    n.r = v;
                } else {
                    n.s = v;
                }
            }
        }
        double[][] global = new double[21][];
        for (int i = 0; i < 21; i++) {
            Node n = local[i];
            double[] l = SkeletonImporter.trsMatrix(n.t, n.r, n.s[0], n.s[1], n.s[2]);
            int p = m.parentNode(i);
            global[i] = p < 0 ? l : SkeletonImporter.mul(global[p], l);
        }
        return global;
    }

    /** Unabhängige Kanal-Auswertung nach glTF-2.0-Spezifikation (Slerp für Rotation, Hermite für Cubic). */
    static double[] evaluate(Channel c, double t) {
        int width = c.path() == 1 ? 4 : 3;
        boolean cubic = "CUBICSPLINE".equals(c.interpolation());
        int stride = cubic ? 3 * width : width;
        int vo = cubic ? width : 0;
        float[] times = c.times();
        int n = times.length;
        int k0 = 0;
        while (k0 + 1 < n && times[k0 + 1] <= t) {
            k0++;
        }
        double[] out = new double[width];
        if (k0 == n - 1 || t <= times[0]) {
            int k = t <= times[0] ? 0 : n - 1;
            for (int i = 0; i < width; i++) {
                out[i] = c.values()[k * stride + vo + i];
            }
            return width == 4 ? normalize(out) : out;
        }
        int k1 = k0 + 1;
        double dt = times[k1] - times[k0];
        double u = (t - times[k0]) / dt;
        if ("STEP".equals(c.interpolation())) {
            for (int i = 0; i < width; i++) {
                out[i] = c.values()[k0 * stride + i];
            }
        } else if (cubic) {
            for (int i = 0; i < width; i++) {
                double p0 = c.values()[k0 * stride + width + i];
                double m0 = c.values()[k0 * stride + 2 * width + i] * dt;
                double p1 = c.values()[k1 * stride + width + i];
                double m1 = c.values()[k1 * stride + i] * dt;
                double u2 = u * u;
                double u3 = u2 * u;
                out[i] = (2 * u3 - 3 * u2 + 1) * p0 + (u3 - 2 * u2 + u) * m0 + (-2 * u3 + 3 * u2) * p1
                        + (u3 - u2) * m1;
            }
        } else if (width == 4) {
            double[] a = new double[4];
            double[] b = new double[4];
            double dot = 0;
            for (int i = 0; i < 4; i++) {
                a[i] = c.values()[k0 * 4 + i];
                b[i] = c.values()[k1 * 4 + i];
                dot += a[i] * b[i];
            }
            if (dot < 0) {
                dot = -dot;
                for (int i = 0; i < 4; i++) {
                    b[i] = -b[i];
                }
            }
            double theta = Math.acos(Math.min(1, dot));
            double wa = theta < 1e-6 ? 1 - u : Math.sin((1 - u) * theta) / Math.sin(theta);
            double wb = theta < 1e-6 ? u : Math.sin(u * theta) / Math.sin(theta);
            for (int i = 0; i < 4; i++) {
                out[i] = a[i] * wa + b[i] * wb;
            }
            return normalize(out);
        } else {
            for (int i = 0; i < width; i++) {
                double a = c.values()[k0 * stride + i];
                out[i] = a + (c.values()[k1 * stride + i] - a) * u;
            }
        }
        return width == 4 ? normalize(out) : out;
    }

    /** Referenz-Skinning aller Vertices zur Zeit {@code t} (Szenenraum). */
    static double[] referenceSkinning(Model m, double t) {
        double[][] g = globals(m, t);
        int vertices = m.positions.length / 3;
        double[] out = new double[vertices * 3];
        for (int v = 0; v < vertices; v++) {
            for (int k = 0; k < 4; k++) {
                double w = m.weights[v * 4 + k];
                if (w == 0) {
                    continue;
                }
                int j = m.joints[v * 4 + k];
                double[] jm = SkeletonImporter.mul(g[j + 1], m.inverseBind[j]);
                double x = m.positions[v * 3];
                double y = m.positions[v * 3 + 1];
                double z = m.positions[v * 3 + 2];
                out[v * 3] += w * (jm[0] * x + jm[4] * y + jm[8] * z + jm[12]);
                out[v * 3 + 1] += w * (jm[1] * x + jm[5] * y + jm[9] * z + jm[13]);
                out[v * 3 + 2] += w * (jm[2] * x + jm[6] * y + jm[10] * z + jm[14]);
            }
        }
        return out;
    }

    // ---------------- glTF-Schreiber ----------------

    /** Schreibt das Modell als glTF-JSON mit Base64-Puffer oder als GLB. */
    static byte[] toGltf(Model m, boolean glb) {
        ByteArrayOutputStream bin = new ByteArrayOutputStream();
        JsonArray views = new JsonArray();
        JsonArray accessors = new JsonArray();
        boolean byteWeights = !m.armatureMatrix;
        int ibm = accessor(bin, views, accessors, floats(flatten(m.inverseBind)), 5126, "MAT4", 19, false);
        int pos = accessor(bin, views, accessors, floats(m.positions), 5126, "VEC3", m.positions.length / 3, false);
        byte[] jointBytes = new byte[m.joints.length];
        for (int i = 0; i < m.joints.length; i++) {
            jointBytes[i] = (byte) m.joints[i];
        }
        int joints = accessor(bin, views, accessors, jointBytes, 5121, "VEC4", m.joints.length / 4, false);
        int weights;
        if (byteWeights) {
            byte[] w = new byte[m.weights.length];
            for (int i = 0; i < w.length; i++) {
                w[i] = (byte) Math.round(m.weights[i] * 255f);
            }
            weights = accessor(bin, views, accessors, w, 5121, "VEC4", m.weights.length / 4, true);
        } else {
            weights = accessor(bin, views, accessors, floats(m.weights), 5126, "VEC4", m.weights.length / 4, false);
        }
        JsonObject json = new JsonObject();
        JsonObject asset = new JsonObject();
        asset.addProperty("version", "2.0");
        asset.addProperty("generator", "KAGAYAKI-Test " + m.name);
        json.add("asset", asset);
        JsonArray nodes = new JsonArray();
        for (int i = 0; i < 21; i++) {
            JsonObject node = new JsonObject();
            if (i == 0) {
                node.addProperty("name", "Armature");
                JsonArray children = new JsonArray();
                children.add(1);
                children.add(20);
                node.add("children", children);
                if (m.armatureMatrix) {
                    JsonArray matrix = new JsonArray();
                    for (double d : SkeletonImporter.trsMatrix(m.rest[0].t, m.rest[0].r, m.rest[0].s[0],
                            m.rest[0].s[1], m.rest[0].s[2])) {
                        matrix.add(d);
                    }
                    node.add("matrix", matrix);
                } else {
                    node.add("rotation", array(m.rest[0].r));
                    node.add("scale", array(m.rest[0].s));
                }
            } else if (i == 20) {
                node.addProperty("name", "Mesh");
                node.addProperty("mesh", 0);
                node.addProperty("skin", 0);
            } else {
                int j = i - 1;
                node.addProperty("name", JOINTS[j]);
                node.add("translation", array(m.rest[i].t));
                node.add("rotation", array(m.rest[i].r));
                JsonArray children = new JsonArray();
                for (int c = 0; c < 19; c++) {
                    if (JOINT_PARENT[c] == j) {
                        children.add(c + 1);
                    }
                }
                if (!children.isEmpty()) {
                    node.add("children", children);
                }
            }
            nodes.add(node);
        }
        json.add("nodes", nodes);
        JsonObject scene = new JsonObject();
        JsonArray sceneNodes = new JsonArray();
        sceneNodes.add(0);
        scene.add("nodes", sceneNodes);
        JsonArray scenes = new JsonArray();
        scenes.add(scene);
        json.add("scenes", scenes);
        JsonObject skin = new JsonObject();
        JsonArray skinJoints = new JsonArray();
        for (int j = 0; j < 19; j++) {
            skinJoints.add(j + 1);
        }
        skin.add("joints", skinJoints);
        skin.addProperty("inverseBindMatrices", ibm);
        JsonArray skins = new JsonArray();
        skins.add(skin);
        json.add("skins", skins);
        JsonObject attributes = new JsonObject();
        attributes.addProperty("POSITION", pos);
        attributes.addProperty("JOINTS_0", joints);
        attributes.addProperty("WEIGHTS_0", weights);
        JsonObject primitive = new JsonObject();
        primitive.add("attributes", attributes);
        JsonArray primitives = new JsonArray();
        primitives.add(primitive);
        JsonObject mesh = new JsonObject();
        mesh.add("primitives", primitives);
        JsonArray meshes = new JsonArray();
        meshes.add(mesh);
        json.add("meshes", meshes);
        JsonArray samplers = new JsonArray();
        JsonArray channels = new JsonArray();
        for (Channel c : m.channels) {
            int width = c.path() == 1 ? 4 : 3;
            int input = accessor(bin, views, accessors, floats(c.times()), 5126, "SCALAR", c.times().length, false);
            int count = c.values().length / width;
            int output = accessor(bin, views, accessors, floats(c.values()), 5126, width == 4 ? "VEC4" : "VEC3",
                    count, false);
            JsonObject sampler = new JsonObject();
            sampler.addProperty("input", input);
            sampler.addProperty("output", output);
            sampler.addProperty("interpolation", c.interpolation());
            samplers.add(sampler);
            JsonObject channel = new JsonObject();
            channel.addProperty("sampler", samplers.size() - 1);
            JsonObject target = new JsonObject();
            target.addProperty("node", c.node());
            target.addProperty("path", c.path() == 0 ? "translation" : c.path() == 1 ? "rotation" : "scale");
            channel.add("target", target);
            channels.add(channel);
        }
        JsonObject animation = new JsonObject();
        animation.addProperty("name", m.name + " Walk");
        animation.add("samplers", samplers);
        animation.add("channels", channels);
        JsonArray animations = new JsonArray();
        animations.add(animation);
        json.add("animations", animations);
        json.add("bufferViews", views);
        json.add("accessors", accessors);
        byte[] data = bin.toByteArray();
        JsonObject buffer = new JsonObject();
        buffer.addProperty("byteLength", data.length);
        if (!glb) {
            buffer.addProperty("uri", "data:application/octet-stream;base64,"
                    + Base64.getEncoder().encodeToString(data));
        }
        JsonArray buffers = new JsonArray();
        buffers.add(buffer);
        json.add("buffers", buffers);
        byte[] text = json.toString().getBytes(StandardCharsets.UTF_8);
        if (!glb) {
            return text;
        }
        int jsonLen = (text.length + 3) & ~3;
        int binLen = (data.length + 3) & ~3;
        ByteBuffer out = ByteBuffer.allocate(12 + 8 + jsonLen + 8 + binLen).order(ByteOrder.LITTLE_ENDIAN);
        out.putInt(0x46546C67).putInt(2).putInt(out.capacity());
        out.putInt(jsonLen).putInt(0x4E4F534A).put(text);
        for (int i = text.length; i < jsonLen; i++) {
            out.put((byte) ' ');
        }
        out.putInt(binLen).putInt(0x004E4942).put(data);
        return out.array();
    }

    private static int accessor(ByteArrayOutputStream bin, JsonArray views, JsonArray accessors, byte[] data,
                                int componentType, String type, int count, boolean normalized) {
        while (bin.size() % 4 != 0) {
            bin.write(0);
        }
        JsonObject view = new JsonObject();
        view.addProperty("buffer", 0);
        view.addProperty("byteOffset", bin.size());
        view.addProperty("byteLength", data.length);
        views.add(view);
        bin.writeBytes(data);
        JsonObject accessor = new JsonObject();
        accessor.addProperty("bufferView", views.size() - 1);
        accessor.addProperty("componentType", componentType);
        accessor.addProperty("count", count);
        accessor.addProperty("type", type);
        if (normalized) {
            accessor.addProperty("normalized", true);
        }
        accessors.add(accessor);
        return accessors.size() - 1;
    }

    private static float[] flatten(double[][] matrices) {
        float[] out = new float[matrices.length * 16];
        for (int i = 0; i < matrices.length; i++) {
            for (int k = 0; k < 16; k++) {
                out[i * 16 + k] = (float) matrices[i][k];
            }
        }
        return out;
    }

    private static byte[] floats(float[] values) {
        ByteBuffer b = ByteBuffer.allocate(values.length * 4).order(ByteOrder.LITTLE_ENDIAN);
        for (float v : values) {
            b.putFloat(v);
        }
        return b.array();
    }

    private static JsonArray array(double[] values) {
        JsonArray a = new JsonArray();
        for (double v : values) {
            a.add(v);
        }
        return a;
    }
}
