package de.swfdtf.graphics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.IOException;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.MappedByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * glTF-2.0-Importer ({@code #5633}) für {@code .gltf} (externe oder {@code data:}-Puffer) und {@code .glb}. Dateien
 * werden gemappt; BIN-Chunk und externe Puffer bleiben Off-Heap, Accessoren sind Sichten darauf ({@code #5634}).
 * Auf den Heap gelangen nur JSON, Struktur und Animationsschlüssel. Das Mapping wird vom Garbage Collector
 * freigegeben (Java 21 bietet ohne Preview kein deterministisches Unmapping).
 */
public final class GltfImporter {

    private static final int GLB_MAGIC = 0x46546C67;
    private static final int CHUNK_JSON = 0x4E4F534A;
    private static final int CHUNK_BIN = 0x004E4942;

    private final JsonObject root;
    private final Source external;
    private final List<ByteBuffer> buffers = new ArrayList<>();
    private final List<ByteBuffer> views = new ArrayList<>();
    private final List<GltfAccessor> accessors = new ArrayList<>();

    private GltfImporter(JsonObject root, Source external) {
        this.root = root;
        this.external = external;
    }

    /** Öffnet einen geprüften relativen Verweis; der Dateiweg mappt, ohne auf den Heap zu kopieren. */
    private interface Source {
        ByteBuffer open(String relativePath) throws IOException;
    }

    /** Liefert Dateien, auf die ein Modell verweist. */
    @FunctionalInterface
    public interface Resolver {
        /**
         * Liest eine Datei neben dem Modell.
         *
         * @param relativePath geprüfter Pfad relativ zum Modellordner, ohne {@code ..}
         * @return Inhalt
         * @throws IOException wenn die Datei nicht lesbar ist
         */
        byte[] read(String relativePath) throws IOException;
    }

    /**
     * Importiert eine Datei.
     *
     * @param file {@code .gltf} oder {@code .glb}
     * @return Modell
     * @throws IOException              wenn die Datei nicht lesbar ist
     * @throws IllegalArgumentException bei ungültigem Inhalt oder nicht unterstützten Pflicht-Erweiterungen
     */
    public static GltfModel load(Path file) throws IOException {
        Path baseDir = file.toAbsolutePath().getParent();
        return parse(map(file), relative -> map(baseDir.resolve(relative)));
    }

    /**
     * Importiert ein Modell aus dem Speicher, etwa aus einem Archiv oder auf Plattformen ohne Dateisystem.
     *
     * @param content  Inhalt einer {@code .gltf}- oder {@code .glb}-Datei
     * @param external Zugriff auf externe Puffer und Bilder
     * @return Modell
     * @throws IOException              wenn eine verwiesene Datei nicht lesbar ist
     * @throws IllegalArgumentException bei ungültigem Inhalt oder nicht unterstützten Pflicht-Erweiterungen
     */
    public static GltfModel load(byte[] content, Resolver external) throws IOException {
        return parse(direct(content), relative -> direct(external.read(relative)));
    }

    private static ByteBuffer direct(byte[] bytes) {
        return ByteBuffer.allocateDirect(bytes.length).order(ByteOrder.LITTLE_ENDIAN).put(0, bytes);
    }

    private static GltfModel parse(ByteBuffer data, Source external) throws IOException {
        try {
            JsonObject json;
            ByteBuffer bin = null;
            if (data.limit() >= 12 && data.getInt(0) == GLB_MAGIC) {
                if (data.getInt(4) != 2 || Integer.toUnsignedLong(data.getInt(8)) > data.limit()) {
                    throw new IllegalArgumentException("GLB-Version oder -Länge ungültig");
                }
                json = null;
                for (int pos = 12; pos + 8 <= data.getInt(8); ) {
                    int length = data.getInt(pos);
                    int type = data.getInt(pos + 4);
                    ByteBuffer chunk = slice(data, pos + 8, length);
                    if (type == CHUNK_JSON) {
                        json = parseJson(chunk);
                    } else if (type == CHUNK_BIN) {
                        bin = chunk;
                    }
                    pos += 8 + length;
                }
                if (json == null) {
                    throw new IllegalArgumentException("GLB ohne JSON-Chunk");
                }
            } else {
                json = parseJson(data);
            }
            return new GltfImporter(json, external).read(bin);
        } catch (IOException | IllegalArgumentException e) {
            throw e;
        } catch (RuntimeException e) {
            throw new IllegalArgumentException("Ungültiges glTF: " + e, e);
        }
    }

    private static ByteBuffer map(Path file) throws IOException {
        try (FileChannel channel = FileChannel.open(file, StandardOpenOption.READ)) {
            MappedByteBuffer mapped = channel.map(FileChannel.MapMode.READ_ONLY, 0, channel.size());
            return mapped.order(ByteOrder.LITTLE_ENDIAN);
        }
    }

    private static ByteBuffer slice(ByteBuffer source, int offset, int length) {
        return source.slice(offset, length).order(ByteOrder.LITTLE_ENDIAN);
    }

    private static JsonObject parseJson(ByteBuffer utf8) {
        return JsonParser.parseString(StandardCharsets.UTF_8.decode(utf8.duplicate()).toString()).getAsJsonObject();
    }

    private GltfModel read(ByteBuffer glbBin) throws IOException {
        if (!string(root.getAsJsonObject("asset"), "version", "").startsWith("2.")) {
            throw new IllegalArgumentException("Nur glTF 2.x");
        }
        for (JsonElement required : array(root, "extensionsRequired")) {
            if (GltfMaterialExtensions.SUPPORTED.contains(required.getAsString())) {
                continue;
            }
            throw new IllegalArgumentException("Nicht unterstützte Erweiterungen: " + root.get("extensionsRequired"));
        }
        for (JsonObject b : objects(root, "buffers")) {
            ByteBuffer data = b.has("uri") ? resolve(b.get("uri").getAsString()) : glbBin;
            if (data == null) {
                throw new IllegalArgumentException("Puffer ohne Daten");
            }
            buffers.add(slice(data, 0, b.get("byteLength").getAsInt()));
        }
        for (JsonObject v : objects(root, "bufferViews")) {
            views.add(slice(buffers.get(v.get("buffer").getAsInt()), integer(v, "byteOffset", 0),
                    v.get("byteLength").getAsInt()));
        }
        for (JsonObject a : objects(root, "accessors")) {
            accessors.add(accessor(a));
        }
        List<GltfModel.Image> images = images();
        List<GltfModel.Node> nodes = nodes();
        JsonArray scenes = array(root, "scenes");
        int[] roots = scenes.isEmpty() ? new int[0]
                : ints(scenes.get(integer(root, "scene", 0)).getAsJsonObject(), "nodes");
        return new GltfModel(meshes(), materials(), images, nodes, cameras(), skins(), animations(), roots,
                GltfMaterialExtensions.read(objects(root, "materials"), objects(root, "textures")));
    }

    private ByteBuffer resolve(String uri) throws IOException {
        if (uri.startsWith("data:")) {
            int comma = uri.indexOf(',');
            if (comma < 0 || !uri.substring(0, comma).endsWith(";base64")) {
                throw new IllegalArgumentException("Nur base64-data:-URIs");
            }
            return direct(Base64.getDecoder().decode(uri.substring(comma + 1)));
        }
        try {
            URI parsed = new URI(uri.replace(" ", "%20"));
            Path target = parsed.getScheme() == null && parsed.getPath() != null
                    ? Path.of(parsed.getPath()).normalize() : null;
            // Verweise außerhalb des Modellordners ablehnen (fremde Dateien)
            if (target == null || target.isAbsolute() || target.startsWith("..")) {
                throw new IllegalArgumentException("Unzulässige URI: " + uri);
            }
            return external.open(target.toString().replace('\\', '/'));
        } catch (URISyntaxException e) {
            throw new IllegalArgumentException("Unzulässige URI: " + uri, e);
        }
    }

    private GltfAccessor accessor(JsonObject a) {
        int componentType = a.get("componentType").getAsInt();
        int components = switch (a.get("type").getAsString()) {
            case "SCALAR" -> 1;
            case "VEC2" -> 2;
            case "VEC3" -> 3;
            case "VEC4", "MAT2" -> 4;
            case "MAT3" -> 9;
            case "MAT4" -> 16;
            default -> throw new IllegalArgumentException("Unbekannter Accessor-Typ");
        };
        int count = a.get("count").getAsInt();
        boolean normalized = a.has("normalized") && a.get("normalized").getAsBoolean();
        int element = components * GltfAccessor.componentSize(componentType);
        GltfAccessor base = null;
        if (a.has("bufferView")) {
            int view = a.get("bufferView").getAsInt();
            int stride = integer(array(root, "bufferViews").get(view).getAsJsonObject(), "byteStride", element);
            base = new GltfAccessor(views.get(view), integer(a, "byteOffset", 0), stride, componentType, components,
                    count, normalized);
            if (!a.has("sparse")) {
                return base;
            }
        }
        // ohne BufferView (Nullen) oder sparse: dichte Off-Heap-Kopie
        ByteBuffer dense = ByteBuffer.allocateDirect(Math.multiplyExact(count, element)).order(ByteOrder.LITTLE_ENDIAN);
        if (base != null) {
            for (int i = 0; i < count; i++) {
                dense.put(i * element, base.view(), base.offset() + i * base.stride(), element);
            }
        }
        if (a.has("sparse")) {
            JsonObject sparse = a.getAsJsonObject("sparse");
            int n = sparse.get("count").getAsInt();
            JsonObject indices = sparse.getAsJsonObject("indices");
            JsonObject values = sparse.getAsJsonObject("values");
            int indexType = indices.get("componentType").getAsInt();
            GltfAccessor at = new GltfAccessor(views.get(indices.get("bufferView").getAsInt()),
                    integer(indices, "byteOffset", 0), GltfAccessor.componentSize(indexType), indexType, 1, n, false);
            ByteBuffer source = views.get(values.get("bufferView").getAsInt());
            for (int i = 0; i < n; i++) {
                dense.put(at.getInt(i, 0) * element, source, integer(values, "byteOffset", 0) + i * element, element);
            }
        }
        return new GltfAccessor(dense, 0, element, componentType, components, count, normalized);
    }

    private List<GltfModel.Image> images() throws IOException {
        List<GltfModel.Image> out = new ArrayList<>();
        for (JsonObject i : objects(root, "images")) {
            if (i.has("uri")) {
                String uri = i.get("uri").getAsString();
                out.add(new GltfModel.Image(uri.startsWith("data:") ? null : uri, resolve(uri)));
            } else {
                out.add(new GltfModel.Image(null, views.get(i.get("bufferView").getAsInt())));
            }
        }
        return out;
    }

    private List<GltfModel.Mesh> meshes() {
        List<GltfModel.Mesh> out = new ArrayList<>();
        for (JsonObject m : objects(root, "meshes")) {
            List<GltfModel.Primitive> primitives = new ArrayList<>();
            for (JsonObject p : objects(m, "primitives")) {
                Map<String, GltfAccessor> attributes = attributes(p.getAsJsonObject("attributes"));
                if (!attributes.containsKey("POSITION")) {
                    throw new IllegalArgumentException("Primitiv ohne POSITION");
                }
                List<Map<String, GltfAccessor>> targets = new ArrayList<>();
                for (JsonObject t : objects(p, "targets")) {
                    targets.add(attributes(t));
                }
                primitives.add(new GltfModel.Primitive(attributes,
                        p.has("indices") ? accessors.get(p.get("indices").getAsInt()) : null,
                        integer(p, "material", -1), integer(p, "mode", 4), targets));
            }
            int targets = primitives.isEmpty() ? 0 : primitives.get(0).targets().size();
            float[] weights = floats(m, "weights", new float[targets]);
            out.add(new GltfModel.Mesh(string(m, "name", "mesh" + out.size()), primitives, weights));
        }
        return out;
    }

    private Map<String, GltfAccessor> attributes(JsonObject json) {
        Map<String, GltfAccessor> out = new LinkedHashMap<>();
        for (Map.Entry<String, JsonElement> e : json.entrySet()) {
            out.put(e.getKey(), accessors.get(e.getValue().getAsInt()));
        }
        return out;
    }

    private List<GltfModel.Material> materials() {
        List<GltfModel.Material> out = new ArrayList<>();
        for (JsonObject m : objects(root, "materials")) {
            JsonObject pbr = m.has("pbrMetallicRoughness") ? m.getAsJsonObject("pbrMetallicRoughness")
                    : new JsonObject();
            out.add(new GltfModel.Material(string(m, "name", "material" + out.size()),
                    floats(pbr, "baseColorFactor", new float[] {1f, 1f, 1f, 1f}),
                    number(pbr, "metallicFactor", 1f), number(pbr, "roughnessFactor", 1f),
                    floats(m, "emissiveFactor", new float[3]),
                    image(pbr, "baseColorTexture"), image(pbr, "metallicRoughnessTexture"),
                    image(m, "normalTexture"), image(m, "occlusionTexture"), image(m, "emissiveTexture"),
                    string(m, "alphaMode", "OPAQUE"), number(m, "alphaCutoff", 0.5f),
                    m.has("doubleSided") && m.get("doubleSided").getAsBoolean()));
        }
        return out;
    }

    private int image(JsonObject owner, String key) {
        if (!owner.has(key)) {
            return -1;
        }
        int texture = owner.getAsJsonObject(key).get("index").getAsInt();
        return integer(array(root, "textures").get(texture).getAsJsonObject(), "source", -1);
    }

    private List<GltfModel.Node> nodes() {
        List<JsonObject> json = objects(root, "nodes");
        int[] parents = new int[json.size()];
        Arrays.fill(parents, -1);
        for (int i = 0; i < json.size(); i++) {
            for (int child : ints(json.get(i), "children")) {
                if (parents[child] >= 0) {
                    throw new IllegalArgumentException("Knoten " + child + " hat mehrere Eltern");
                }
                parents[child] = i;
            }
        }
        for (int i = 0; i < parents.length; i++) {
            int steps = 0;
            for (int p = parents[i]; p >= 0; p = parents[p]) {
                if (++steps > parents.length) {
                    throw new IllegalArgumentException("Zyklus in der Knotenhierarchie");
                }
            }
        }
        List<GltfModel.Node> out = new ArrayList<>();
        for (int i = 0; i < json.size(); i++) {
            JsonObject n = json.get(i);
            out.add(new GltfModel.Node(string(n, "name", "node" + i), parents[i], ints(n, "children"), trs(n),
                    integer(n, "mesh", -1), integer(n, "skin", -1), integer(n, "camera", -1)));
        }
        return out;
    }

    private static float[] trs(JsonObject node) {
        float[] out = {0f, 0f, 0f, 0f, 0f, 0f, 1f, 1f, 1f, 1f};
        if (node.has("matrix")) {
            Matrix4f m = new Matrix4f().set(floats(node, "matrix", null));
            Vector3f t = m.getTranslation(new Vector3f());
            Vector3f s = m.getScale(new Vector3f());
            if (m.determinant3x3() < 0f) {
                s.x = -s.x;
            }
            Quaternionf q = new Matrix4f(m).scale(1f / s.x, 1f / s.y, 1f / s.z).getUnnormalizedRotation(
                    new Quaternionf()).normalize();
            return new float[] {t.x, t.y, t.z, q.x, q.y, q.z, q.w, s.x, s.y, s.z};
        }
        System.arraycopy(floats(node, "translation", new float[3]), 0, out, 0, 3);
        System.arraycopy(floats(node, "rotation", new float[] {0f, 0f, 0f, 1f}), 0, out, 3, 4);
        System.arraycopy(floats(node, "scale", new float[] {1f, 1f, 1f}), 0, out, 7, 3);
        return out;
    }

    private List<GltfModel.Camera> cameras() {
        List<GltfModel.Camera> out = new ArrayList<>();
        for (JsonObject c : objects(root, "cameras")) {
            boolean perspective = "perspective".equals(c.get("type").getAsString());
            JsonObject p = c.getAsJsonObject(perspective ? "perspective" : "orthographic");
            out.add(new GltfModel.Camera(string(c, "name", "camera" + out.size()), perspective,
                    number(p, "yfov", 0f), number(p, "aspectRatio", 0f), number(p, "xmag", 0f), number(p, "ymag", 0f),
                    number(p, "znear", 0f), number(p, "zfar", 0f)));
        }
        return out;
    }

    private List<GltfModel.Skin> skins() {
        List<GltfModel.Skin> out = new ArrayList<>();
        for (JsonObject s : objects(root, "skins")) {
            out.add(new GltfModel.Skin(string(s, "name", "skin" + out.size()), ints(s, "joints"),
                    s.has("inverseBindMatrices") ? accessors.get(s.get("inverseBindMatrices").getAsInt()) : null));
        }
        return out;
    }

    private List<GltfModel.Animation> animations() {
        List<GltfModel.Animation> out = new ArrayList<>();
        for (JsonObject a : objects(root, "animations")) {
            List<JsonObject> samplers = objects(a, "samplers");
            List<GltfModel.Channel> channels = new ArrayList<>();
            for (JsonObject c : objects(a, "channels")) {
                JsonObject target = c.getAsJsonObject("target");
                if (!target.has("node")) {
                    continue;
                }
                JsonObject sampler = samplers.get(c.get("sampler").getAsInt());
                float[] times = accessors.get(sampler.get("input").getAsInt()).toFloats();
                if (times.length == 0) {
                    throw new IllegalArgumentException("Animationssampler ohne Schlüssel");
                }
                channels.add(new GltfModel.Channel(target.get("node").getAsInt(), target.get("path").getAsString(),
                        string(sampler, "interpolation", "LINEAR"), times,
                        accessors.get(sampler.get("output").getAsInt()).toFloats()));
            }
            out.add(new GltfModel.Animation(string(a, "name", "animation" + out.size()), channels));
        }
        return out;
    }

    private static JsonArray array(JsonObject o, String key) {
        return o.has(key) ? o.getAsJsonArray(key) : new JsonArray();
    }

    private static List<JsonObject> objects(JsonObject o, String key) {
        List<JsonObject> out = new ArrayList<>();
        array(o, key).forEach(e -> out.add(e.getAsJsonObject()));
        return out;
    }

    private static int[] ints(JsonObject o, String key) {
        JsonArray a = array(o, key);
        int[] out = new int[a.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = a.get(i).getAsInt();
        }
        return out;
    }

    private static float[] floats(JsonObject o, String key, float[] fallback) {
        if (!o.has(key)) {
            return fallback;
        }
        JsonArray a = o.getAsJsonArray(key);
        float[] out = new float[a.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = a.get(i).getAsFloat();
        }
        return out;
    }

    private static int integer(JsonObject o, String key, int fallback) {
        return o.has(key) ? o.get(key).getAsInt() : fallback;
    }

    private static float number(JsonObject o, String key, float fallback) {
        return o.has(key) ? o.get(key).getAsFloat() : fallback;
    }

    private static String string(JsonObject o, String key, String fallback) {
        return o.has(key) ? o.get(key).getAsString() : fallback;
    }
}
