package de.swfdtf.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Liest Skelett, Skin und Animationen aus glTF 2.0 ({@code .gltf} mit eingebetteten {@code data:}-Puffern oder
 * {@code .glb}) in ein {@link ImportedRig} ({@code #4827}).
 *
 * <p>Unterstützt: Knoten-TRS oder {@code matrix}, Skins mit {@code inverseBindMatrices}, {@code JOINTS_0}/
 * {@code WEIGHTS_0} (Float oder normalisierte Ganzzahlen), Animationen mit {@code LINEAR} (Rotation per Slerp),
 * {@code STEP} und {@code CUBICSPLINE}. Externe Puffer-Dateien und Sparse-Accessoren werden abgelehnt (der Importer
 * ist eine reine Funktion der Quellbytes).</p>
 */
final class GltfSkeletonReader {

    private static final int GLB_MAGIC = 0x46546C67;
    private static final int CHUNK_JSON = 0x4E4F534A;
    private static final int CHUNK_BIN = 0x004E4942;

    private final JsonObject root;
    private final List<ByteBuffer> buffers = new ArrayList<>();

    private GltfSkeletonReader(JsonObject root, ByteBuffer glbBin) {
        this.root = root;
        JsonArray bufs = array(root, "buffers");
        for (int i = 0; i < bufs.size(); i++) {
            JsonObject b = bufs.get(i).getAsJsonObject();
            if (b.has("uri")) {
                String uri = b.get("uri").getAsString();
                int comma = uri.indexOf(',');
                if (!uri.startsWith("data:") || comma < 0 || !uri.substring(0, comma).endsWith(";base64")) {
                    throw new IllegalArgumentException("Nur eingebettete data:-Puffer werden unterstützt");
                }
                buffers.add(ByteBuffer.wrap(Base64.getDecoder().decode(uri.substring(comma + 1)))
                        .order(ByteOrder.LITTLE_ENDIAN));
            } else if (glbBin != null && i == 0) {
                buffers.add(glbBin);
            } else {
                throw new IllegalArgumentException("Puffer " + i + " ohne Daten");
            }
        }
    }

    static boolean isGlb(byte[] source) {
        return source.length >= 12 && ByteBuffer.wrap(source).order(ByteOrder.LITTLE_ENDIAN).getInt(0) == GLB_MAGIC;
    }

    /**
     * Liest glTF/GLB.
     *
     * @param source Quellbytes
     * @param skinIndex zu importierender Skin
     * @return Rig
     */
    static ImportedRig read(byte[] source, int skinIndex) {
        try {
            GltfSkeletonReader reader;
            if (isGlb(source)) {
                ByteBuffer in = ByteBuffer.wrap(source).order(ByteOrder.LITTLE_ENDIAN);
                if (in.getInt(4) != 2) {
                    throw new IllegalArgumentException("Nur GLB Version 2");
                }
                int pos = 12;
                JsonObject json = null;
                ByteBuffer bin = null;
                while (pos + 8 <= source.length) {
                    int len = in.getInt(pos);
                    int type = in.getInt(pos + 4);
                    if (type == CHUNK_JSON) {
                        json = JsonParser.parseString(new String(source, pos + 8, len, StandardCharsets.UTF_8))
                                .getAsJsonObject();
                    } else if (type == CHUNK_BIN) {
                        bin = ByteBuffer.wrap(Arrays.copyOfRange(source, pos + 8, pos + 8 + len))
                                .order(ByteOrder.LITTLE_ENDIAN);
                    }
                    pos += 8 + len;
                }
                if (json == null) {
                    throw new IllegalArgumentException("GLB ohne JSON-Chunk");
                }
                reader = new GltfSkeletonReader(json, bin);
            } else {
                JsonObject json = JsonParser.parseString(new String(source, StandardCharsets.UTF_8))
                        .getAsJsonObject();
                reader = new GltfSkeletonReader(json, null);
            }
            return reader.build(skinIndex);
        } catch (RuntimeException e) {
            if (e instanceof IllegalArgumentException) {
                throw e;
            }
            throw new IllegalArgumentException("Ungültiges glTF: " + e.getMessage(), e);
        }
    }

    private ImportedRig build(int skinIndex) {
        JsonArray nodes = array(root, "nodes");
        JsonArray skins = array(root, "skins");
        if (skinIndex < 0 || skinIndex >= skins.size()) {
            throw new IllegalArgumentException("glTF enthält keinen Skin " + skinIndex);
        }
        JsonObject skin = skins.get(skinIndex).getAsJsonObject();
        JsonArray jointsJson = skin.getAsJsonArray("joints");
        int[] joints = new int[jointsJson.size()];
        for (int i = 0; i < joints.length; i++) {
            joints[i] = jointsJson.get(i).getAsInt();
        }
        int n = nodes.size();
        int[] parentOf = new int[n];
        Arrays.fill(parentOf, -1);
        for (int i = 0; i < n; i++) {
            JsonObject node = nodes.get(i).getAsJsonObject();
            if (node.has("children")) {
                for (JsonElement c : node.getAsJsonArray("children")) {
                    parentOf[c.getAsInt()] = i;
                }
            }
        }
        boolean[] required = new boolean[n];
        for (int j : joints) {
            for (int p = j; p >= 0 && !required[p]; p = parentOf[p]) {
                required[p] = true;
            }
        }
        float[] ibmData = skin.has("inverseBindMatrices")
                ? readFloats(skin.get("inverseBindMatrices").getAsInt()) : null;
        ImportedRig rig = new ImportedRig();
        int[] boneOfNode = new int[n];
        Arrays.fill(boneOfNode, -1);
        for (int i = 0; i < n; i++) {
            if (parentOf[i] < 0) {
                addSubtree(i, -1, nodes, required, joints, ibmData, rig, boneOfNode);
            }
        }
        readSkinWeights(skinIndex, nodes, joints, boneOfNode, rig);
        readAnimations(rig, boneOfNode);
        return rig;
    }

    private void addSubtree(int node, int parentBone, JsonArray nodes, boolean[] required, int[] joints,
                            float[] ibmData, ImportedRig rig, int[] boneOfNode) {
        if (!required[node]) {
            return;
        }
        JsonObject json = nodes.get(node).getAsJsonObject();
        String name = json.has("name") ? json.get("name").getAsString() : "node" + node;
        float[] ibm = null;
        for (int j = 0; j < joints.length; j++) {
            if (joints[j] == node) {
                ibm = ibmData == null ? identity() : Arrays.copyOfRange(ibmData, j * 16, j * 16 + 16);
            }
        }
        String unique = name;
        for (int k = 2; rig.names.contains(unique); k++) {
            unique = name + "_" + k;
        }
        int bone = rig.add(unique, parentBone, nodeTrs(json), ibm);
        boneOfNode[node] = bone;
        if (json.has("children")) {
            for (JsonElement c : json.getAsJsonArray("children")) {
                addSubtree(c.getAsInt(), bone, nodes, required, joints, ibmData, rig, boneOfNode);
            }
        }
    }

    private static float[] identity() {
        float[] m = new float[16];
        m[0] = 1f;
        m[5] = 1f;
        m[10] = 1f;
        m[15] = 1f;
        return m;
    }

    private static float[] nodeTrs(JsonObject node) {
        float[] trs = {0f, 0f, 0f, 0f, 0f, 0f, 1f, 1f, 1f, 1f};
        if (node.has("matrix")) {
            JsonArray m = node.getAsJsonArray("matrix");
            double[] d = new double[16];
            for (int i = 0; i < 16; i++) {
                d[i] = m.get(i).getAsDouble();
            }
            SkeletonImporter.decompose(d, trs);
            return trs;
        }
        copy(node, "translation", trs, 0, 3);
        copy(node, "rotation", trs, 3, 4);
        copy(node, "scale", trs, 7, 3);
        return trs;
    }

    private static void copy(JsonObject node, String key, float[] out, int offset, int n) {
        if (node.has(key)) {
            JsonArray a = node.getAsJsonArray(key);
            for (int i = 0; i < n; i++) {
                out[offset + i] = a.get(i).getAsFloat();
            }
        }
    }

    private void readSkinWeights(int skinIndex, JsonArray nodes, int[] joints, int[] boneOfNode, ImportedRig rig) {
        List<int[]> jointLists = new ArrayList<>();
        List<float[]> weightLists = new ArrayList<>();
        int total = 0;
        JsonArray meshes = array(root, "meshes");
        for (JsonElement e : nodes) {
            JsonObject node = e.getAsJsonObject();
            if (!node.has("mesh") || !node.has("skin") || node.get("skin").getAsInt() != skinIndex) {
                continue;
            }
            JsonObject mesh = meshes.get(node.get("mesh").getAsInt()).getAsJsonObject();
            for (JsonElement p : mesh.getAsJsonArray("primitives")) {
                JsonObject attributes = p.getAsJsonObject().getAsJsonObject("attributes");
                if (!attributes.has("JOINTS_0") || !attributes.has("WEIGHTS_0")) {
                    continue;
                }
                float[] js = readFloats(attributes.get("JOINTS_0").getAsInt());
                float[] ws = readFloats(attributes.get("WEIGHTS_0").getAsInt());
                int[] bones = new int[js.length];
                for (int i = 0; i < js.length; i++) {
                    int joint = (int) js[i];
                    if (joint < 0 || joint >= joints.length) {
                        throw new IllegalArgumentException("Ungültiger Gelenkindex " + joint);
                    }
                    bones[i] = boneOfNode[joints[joint]];
                }
                jointLists.add(bones);
                weightLists.add(ws);
                total += js.length / 4;
            }
        }
        rig.vertexCount = total;
        rig.skinBones = new int[total * 4];
        rig.skinWeights = new float[total * 4];
        int o = 0;
        for (int k = 0; k < jointLists.size(); k++) {
            System.arraycopy(jointLists.get(k), 0, rig.skinBones, o, jointLists.get(k).length);
            System.arraycopy(weightLists.get(k), 0, rig.skinWeights, o, weightLists.get(k).length);
            o += jointLists.get(k).length;
        }
    }

    private void readAnimations(ImportedRig rig, int[] boneOfNode) {
        JsonArray animations = array(root, "animations");
        for (int a = 0; a < animations.size(); a++) {
            JsonObject anim = animations.get(a).getAsJsonObject();
            JsonArray samplers = anim.getAsJsonArray("samplers");
            Map<Integer, Channel[]> byBone = new LinkedHashMap<>();
            double duration = 0;
            for (JsonElement ce : anim.getAsJsonArray("channels")) {
                JsonObject channel = ce.getAsJsonObject();
                JsonObject target = channel.getAsJsonObject("target");
                if (!target.has("node")) {
                    continue;
                }
                int bone = boneOfNode[target.get("node").getAsInt()];
                String path = target.get("path").getAsString();
                int slot = switch (path) {
                    case "translation" -> 0;
                    case "rotation" -> 1;
                    case "scale" -> 2;
                    default -> -1;
                };
                if (bone < 0 || slot < 0) {
                    continue;
                }
                JsonObject sampler = samplers.get(channel.get("sampler").getAsInt()).getAsJsonObject();
                float[] times = readFloats(sampler.get("input").getAsInt());
                float[] values = readFloats(sampler.get("output").getAsInt());
                String interpolation = sampler.has("interpolation") ? sampler.get("interpolation").getAsString()
                        : "LINEAR";
                Channel ch = new Channel(times, values, slot == 1 ? 4 : 3, interpolation, slot == 1);
                byBone.computeIfAbsent(bone, k -> new Channel[3])[slot] = ch;
                if (times.length > 0) {
                    duration = Math.max(duration, times[times.length - 1]);
                }
            }
            String name = anim.has("name") ? anim.get("name").getAsString() : "animation" + a;
            Channel[][] table = new Channel[rig.boneCount()][];
            for (Map.Entry<Integer, Channel[]> e : byBone.entrySet()) {
                table[e.getKey()] = e.getValue();
            }
            rig.animations.add(new ImportedRig.Animation(name, duration, (bone, time, rest, out) -> {
                System.arraycopy(rest, 0, out, 0, 10);
                Channel[] chans = table[bone];
                if (chans == null) {
                    return;
                }
                for (int s = 0; s < 3; s++) {
                    if (chans[s] != null) {
                        chans[s].evaluate(time, out, s == 0 ? 0 : s == 1 ? 3 : 7);
                    }
                }
            }));
        }
    }

    /** Abtastbarer glTF-Animationskanal. */
    private record Channel(float[] times, float[] values, int width, String interpolation, boolean rotation) {

        void evaluate(double t, float[] out, int offset) {
            int keys = times.length;
            boolean cubic = "CUBICSPLINE".equals(interpolation);
            int stride = cubic ? 3 * width : width;
            int valueOffset = cubic ? width : 0;
            if (keys == 0) {
                return;
            }
            if (t <= times[0] || keys == 1) {
                System.arraycopy(values, valueOffset, out, offset, width);
                normalizeIfRotation(out, offset);
                return;
            }
            if (t >= times[keys - 1]) {
                System.arraycopy(values, (keys - 1) * stride + valueOffset, out, offset, width);
                normalizeIfRotation(out, offset);
                return;
            }
            int k = Arrays.binarySearch(times, (float) t);
            if (k >= 0) {
                System.arraycopy(values, k * stride + valueOffset, out, offset, width);
                normalizeIfRotation(out, offset);
                return;
            }
            int k1 = -k - 1;
            int k0 = k1 - 1;
            double dt = times[k1] - times[k0];
            double u = (t - times[k0]) / dt;
            if ("STEP".equals(interpolation)) {
                System.arraycopy(values, k0 * stride, out, offset, width);
            } else if (cubic) {
                double u2 = u * u;
                double u3 = u2 * u;
                for (int c = 0; c < width; c++) {
                    double p0 = values[k0 * stride + width + c];
                    double m0 = values[k0 * stride + 2 * width + c] * dt;
                    double p1 = values[k1 * stride + width + c];
                    double m1 = values[k1 * stride + c] * dt;
                    out[offset + c] = (float) ((2 * u3 - 3 * u2 + 1) * p0 + (u3 - 2 * u2 + u) * m0
                            + (-2 * u3 + 3 * u2) * p1 + (u3 - u2) * m1);
                }
            } else if (rotation) {
                SkeletonImporter.slerp(values, k0 * 4, values, k1 * 4, u, out, offset);
                return;
            } else {
                for (int c = 0; c < width; c++) {
                    double a = values[k0 * stride + c];
                    double b = values[k1 * stride + c];
                    out[offset + c] = (float) (a + (b - a) * u);
                }
            }
            normalizeIfRotation(out, offset);
        }

        private void normalizeIfRotation(float[] out, int offset) {
            if (rotation) {
                double l = Math.sqrt(out[offset] * out[offset] + out[offset + 1] * out[offset + 1]
                        + out[offset + 2] * out[offset + 2] + out[offset + 3] * out[offset + 3]);
                if (l > 0) {
                    for (int c = 0; c < 4; c++) {
                        out[offset + c] = (float) (out[offset + c] / l);
                    }
                }
            }
        }
    }

    private float[] readFloats(int accessorIndex) {
        JsonObject accessor = array(root, "accessors").get(accessorIndex).getAsJsonObject();
        if (accessor.has("sparse")) {
            throw new IllegalArgumentException("Sparse-Accessoren werden nicht unterstützt");
        }
        int count = accessor.get("count").getAsInt();
        int components = switch (accessor.get("type").getAsString()) {
            case "SCALAR" -> 1;
            case "VEC2" -> 2;
            case "VEC3" -> 3;
            case "VEC4" -> 4;
            case "MAT4" -> 16;
            default -> throw new IllegalArgumentException("Nicht unterstützter Accessor-Typ");
        };
        int componentType = accessor.get("componentType").getAsInt();
        boolean normalized = accessor.has("normalized") && accessor.get("normalized").getAsBoolean();
        int size = switch (componentType) {
            case 5120, 5121 -> 1;
            case 5122, 5123 -> 2;
            case 5125, 5126 -> 4;
            default -> throw new IllegalArgumentException("Unbekannter componentType " + componentType);
        };
        float[] out = new float[count * components];
        if (!accessor.has("bufferView")) {
            return out;
        }
        JsonObject view = array(root, "bufferViews").get(accessor.get("bufferView").getAsInt()).getAsJsonObject();
        ByteBuffer buffer = buffers.get(view.get("buffer").getAsInt());
        int base = (view.has("byteOffset") ? view.get("byteOffset").getAsInt() : 0)
                + (accessor.has("byteOffset") ? accessor.get("byteOffset").getAsInt() : 0);
        int stride = view.has("byteStride") ? view.get("byteStride").getAsInt() : components * size;
        for (int i = 0; i < count; i++) {
            for (int c = 0; c < components; c++) {
                int at = base + i * stride + c * size;
                float v = switch (componentType) {
                    case 5126 -> buffer.getFloat(at);
                    case 5121 -> normalized ? (buffer.get(at) & 0xFF) / 255f : buffer.get(at) & 0xFF;
                    case 5123 -> normalized ? (buffer.getShort(at) & 0xFFFF) / 65535f : buffer.getShort(at) & 0xFFFF;
                    case 5120 -> normalized ? Math.max(buffer.get(at) / 127f, -1f) : buffer.get(at);
                    case 5122 -> normalized ? Math.max(buffer.getShort(at) / 32767f, -1f) : buffer.getShort(at);
                    default -> buffer.getInt(at);
                };
                out[i * components + c] = v;
            }
        }
        return out;
    }

    private static JsonArray array(JsonObject obj, String key) {
        return obj.has(key) ? obj.getAsJsonArray(key) : new JsonArray();
    }
}
