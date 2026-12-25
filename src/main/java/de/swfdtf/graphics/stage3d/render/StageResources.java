package de.swfdtf.graphics.stage3d.render;

import de.swfdtf.graphics.GltfAccessor;
import de.swfdtf.graphics.GltfImporter;
import de.swfdtf.graphics.GltfModel;
import de.swfdtf.graphics.Material3D;
import de.swfdtf.graphics.Mesh3D;
import de.swfdtf.graphics.stage3d.Gl3;
import de.swfdtf.graphics.stage3d.Object3D;
import de.swfdtf.graphics.stage3d.Stage3DAssets;
import de.swfdtf.graphics.stage3d.Stage3DBuiltins;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Deque;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Consumer;

/**
 * Netze, Texturen und glTF-Modelle auf der GPU, je einmal geladen. Fehlschlaege werden gemerkt und einmal
 * gemeldet; gezeichnet wird dann ein Ersatz.
 */
final class StageResources {

    /** Ein hochgeladenes Netz mit Huellquader in Modellkoordinaten. */
    record Mesh(int id, int indexCount, Vector3f min, Vector3f max) {
    }

    private static final float[] MISSING = {1, 0, 1};
    private static final int[] RIGID = {3, 3, 2};
    private static final int[] SKINNED = {3, 3, 2, 4, 4};
    private static final int SKINNED_STRIDE = 16;

    private final Gl3 gl;
    private final Stage3DAssets assets;
    private final Consumer<String> warnings;
    private final Map<String, Mesh> meshes = new HashMap<>();
    private final Map<String, Integer> textures = new HashMap<>();
    private final Map<String, StageModel> models = new HashMap<>();
    private final List<Integer> ownedMeshes = new ArrayList<>();
    private final List<Integer> ownedTextures = new ArrayList<>();
    private int white;

    StageResources(Gl3 gl, Stage3DAssets assets, Consumer<String> warnings) {
        this.gl = gl;
        this.assets = assets;
        this.warnings = warnings;
    }

    int white() {
        if (white == 0) {
            white = gl.createTexture(1, 1, Gl3.TextureFormat.RGBA8, new byte[] {-1, -1, -1, -1}, true, false);
            ownedTextures.add(white);
        }
        return white;
    }

    Mesh shape(Object3D.Shape shape, float x, float y, float z) {
        return meshes.computeIfAbsent(shape + ":" + x + ":" + y + ":" + z, key -> {
            StageGeometry.Data data = StageGeometry.of(shape, x, y, z);
            return upload(data.vertices(), data.indices());
        });
    }

    /** Textur eines Asset-Pfads; 0 bei leerem Pfad oder Fehler. */
    int texture(String path, boolean repeat) {
        if (path.isEmpty()) {
            return 0;
        }
        return textures.computeIfAbsent(repeat + path, key -> {
            try {
                return upload(assets.image(path), repeat);
            } catch (IOException | RuntimeException e) {
                warnings.accept("Textur '" + path + "': " + e.getMessage());
                return 0;
            }
        });
    }

    /** Ein Modell; bei Fehlern ein magentafarbener Wuerfel. */
    StageModel model(String path) {
        StageModel cached = models.get(path);
        if (cached == null) {
            try {
                if (Stage3DBuiltins.FIGURE.equals(path)) {
                    cached = StageFigure.build(this);
                } else if (path.toLowerCase(Locale.ROOT).endsWith(".obj")) {
                    cached = StageModel.still(loadObj(path));
                } else {
                    cached = load(path);
                }
            } catch (IOException | RuntimeException e) {
                warnings.accept("Modell '" + path + "': " + e.getMessage());
                cached = StageModel.still(List.of(StageModel.Part.rigid(shape(Object3D.Shape.BOX, 1, 1, 1), -1, 0,
                        MISSING, 0, false)));
            }
            models.put(path, cached);
        }
        return cached;
    }

    void warn(String message) {
        warnings.accept(message);
    }

    /**
     * OBJ: eine {@code .mtl} ist freiwillig. Ohne {@code vn} werden Flaechennormalen gerechnet; mit {@code vn} wird
     * die Wicklung an sie angeglichen, weil von Hand geschriebene Dateien sie oft verdrehen.
     */
    private List<StageModel.Part> loadObj(String path) throws IOException {
        String folder = path.substring(0, path.lastIndexOf('/') + 1);
        String source = new String(assets.bytes(path), StandardCharsets.UTF_8);
        String library = null;
        boolean authored = true;
        for (String line : source.split("\\r\\n|\\r|\\n")) {
            String[] words = line.trim().split("\\s+");
            if ("mtllib".equals(words[0]) && words.length > 1) {
                try {
                    library = new String(assets.bytes(folder + words[1]), StandardCharsets.UTF_8);
                } catch (IOException e) {
                    warnings.accept("Material '" + folder + words[1] + "': " + e.getMessage());
                }
            } else if ("f".equals(words[0])) {
                for (int i = 1; i < words.length; i++) {
                    authored &= words[i].matches("[^/]*/[^/]*/[^/]+");
                }
            }
        }
        Mesh3D mesh = Mesh3D.parseObj(source, library, path);
        float[] positions = mesh.getPositions();
        float[] normals = mesh.getNormals();
        float[] uvs = mesh.getUvs();
        int[] indices = mesh.getIndices();
        List<StageModel.Part> out = new ArrayList<>();
        for (Mesh3D.SubMesh range : mesh.getSubMeshes()) {
            float[] vertices = new float[range.indexCount() * StageGeometry.STRIDE];
            int[] own = new int[range.indexCount()];
            for (int t = 0; t + 2 < range.indexCount(); t += 3) {
                int[] corner = {indices[range.firstIndex() + t], indices[range.firstIndex() + t + 1],
                    indices[range.firstIndex() + t + 2]};
                Vector3f a = new Vector3f().set(positions[corner[0] * 3], positions[corner[0] * 3 + 1],
                        positions[corner[0] * 3 + 2]);
                Vector3f face = new Vector3f().set(positions[corner[1] * 3], positions[corner[1] * 3 + 1],
                        positions[corner[1] * 3 + 2]).sub(a);
                face.cross(new Vector3f().set(positions[corner[2] * 3], positions[corner[2] * 3 + 1],
                        positions[corner[2] * 3 + 2]).sub(a));
                Vector3f given = new Vector3f();
                for (int c : corner) {
                    given.add(normals[c * 3], normals[c * 3 + 1], normals[c * 3 + 2]);
                }
                if (authored && face.dot(given) < 0) {
                    int swap = corner[1];
                    corner[1] = corner[2];
                    corner[2] = swap;
                }
                face.normalize();
                for (int k = 0; k < 3; k++) {
                    int v = corner[k];
                    int at = (t + k) * StageGeometry.STRIDE;
                    System.arraycopy(positions, v * 3, vertices, at, 3);
                    if (authored) {
                        System.arraycopy(normals, v * 3, vertices, at + 3, 3);
                    } else {
                        vertices[at + 3] = face.x;
                        vertices[at + 4] = face.y;
                        vertices[at + 5] = face.z;
                    }
                    // OBJ zaehlt v von unten, die Texturen hier von oben.
                    vertices[at + 6] = uvs[v * 2];
                    vertices[at + 7] = 1 - uvs[v * 2 + 1];
                    own[t + k] = t + k;
                }
            }
            Material3D material = mesh.getParsedMaterials().get(range.materialName());
            float[] color = {1, 1, 1};
            int texture = 0;
            if (material != null) {
                float[] rgba = material.getAlbedoRgba();
                color = new float[] {rgba[0], rgba[1], rgba[2]};
                if (material.getAlbedoTexturePath() != null) {
                    texture = texture(folder + material.getAlbedoTexturePath(), true);
                }
            }
            out.add(StageModel.Part.rigid(upload(vertices, own), -1, texture, color, 0.5f, true));
        }
        return out;
    }

    /** Netz eines Teilnetzes; {@code joints} sind die belegten Plaetze im Skin, leer ohne Haeutung. */
    private record Piece(Mesh mesh, int[] joints, float[][] bounds, int texture, float[] color, float cutoff,
                         boolean doubleSided) {
    }

    private StageModel load(String path) throws IOException {
        String folder = path.substring(0, path.lastIndexOf('/') + 1);
        GltfModel model = GltfImporter.load(assets.bytes(path), relative -> assets.bytes(folder + relative));
        int[] images = new int[model.images().size()];
        for (int i = 0; i < images.length; i++) {
            ByteBuffer data = model.images().get(i).data().duplicate();
            byte[] encoded = new byte[data.remaining()];
            data.get(encoded);
            images[i] = upload(assets.decode(encoded, path + "#" + i), true);
        }
        List<List<Piece>> perMesh = new ArrayList<>();
        for (int i = 0; i < model.meshes().size(); i++) {
            perMesh.add(pieces(model, i, images, path));
        }
        List<StageModel.Part> out = new ArrayList<>();
        Deque<Integer> open = new ArrayDeque<>();
        for (int root : model.rootNodes()) {
            open.add(root);
        }
        while (!open.isEmpty()) {
            int index = open.poll();
            GltfModel.Node node = model.nodes().get(index);
            for (int child : node.children()) {
                open.add(child);
            }
            if (node.mesh() >= 0) {
                for (Piece piece : perMesh.get(node.mesh())) {
                    out.add(part(model, index, piece));
                }
            }
        }
        Map<String, GltfModel.Animation> animations = new LinkedHashMap<>();
        for (GltfModel.Animation animation : model.animations()) {
            animations.put(animation.name(), animation);
        }
        return new StageModel(model.nodes(), animations, out);
    }

    private static StageModel.Part part(GltfModel model, int index, Piece piece) {
        GltfModel.Node node = model.nodes().get(index);
        if (node.skin() < 0 || piece.joints().length == 0) {
            return StageModel.Part.rigid(piece.mesh(), index, piece.texture(), piece.color(), piece.cutoff(),
                    piece.doubleSided());
        }
        GltfModel.Skin skin = model.skins().get(node.skin());
        int[] joints = new int[piece.joints().length];
        Matrix4f[] inverseBind = new Matrix4f[joints.length];
        for (int j = 0; j < joints.length; j++) {
            joints[j] = skin.joints()[piece.joints()[j]];
            inverseBind[j] = new Matrix4f();
            if (skin.inverseBindMatrices() != null) {
                float[] values = new float[16];
                for (int c = 0; c < 16; c++) {
                    values[c] = skin.inverseBindMatrices().getFloat(piece.joints()[j], c);
                }
                inverseBind[j].set(values);
            }
        }
        return new StageModel.Part(piece.mesh(), index, joints, inverseBind, piece.bounds(), piece.texture(),
                piece.color(), piece.cutoff(), piece.doubleSided());
    }

    private List<Piece> pieces(GltfModel model, int index, int[] images, String path) {
        List<GltfModel.Primitive> triangles = model.meshes().get(index).primitives().stream()
                .filter(p -> p.mode() >= Gl3.TRIANGLES).toList();
        if (triangles.isEmpty()) {
            return List.of();
        }
        Mesh3D mesh = model.toMesh3D(index, null);
        float[] positions = mesh.getPositions();
        float[] normals = mesh.getNormals();
        float[] uvs = mesh.getUvs();
        int[] indices = mesh.getIndices();
        List<Piece> out = new ArrayList<>();
        int base = 0;
        for (int s = 0; s < triangles.size(); s++) {
            GltfModel.Primitive primitive = triangles.get(s);
            Mesh3D.SubMesh range = mesh.getSubMeshes().get(s);
            int count = primitive.attributes().get("POSITION").count();
            GltfAccessor joints = primitive.attributes().get("JOINTS_0");
            GltfAccessor weights = primitive.attributes().get("WEIGHTS_0");
            Map<Integer, Integer> slots = new LinkedHashMap<>();
            List<float[]> bounds = new ArrayList<>();
            boolean skinned = joints != null && weights != null;
            int stride = skinned ? SKINNED_STRIDE : StageGeometry.STRIDE;
            float[] vertices = new float[count * stride];
            for (int v = 0; v < count; v++) {
                int at = v * stride;
                System.arraycopy(positions, (base + v) * 3, vertices, at, 3);
                System.arraycopy(normals, (base + v) * 3, vertices, at + 3, 3);
                System.arraycopy(uvs, (base + v) * 2, vertices, at + 6, 2);
                for (int k = 0; skinned && k < 4; k++) {
                    float weight = weights.getFloat(v, k);
                    if (weight <= 0) {
                        continue;
                    }
                    int slot = slots.computeIfAbsent((int) joints.getFloat(v, k), j -> slots.size());
                    if (slot == bounds.size()) {
                        bounds.add(new float[] {Float.MAX_VALUE, Float.MAX_VALUE, Float.MAX_VALUE,
                            -Float.MAX_VALUE, -Float.MAX_VALUE, -Float.MAX_VALUE});
                    }
                    for (int c = 0; c < 3; c++) {
                        bounds.get(slot)[c] = Math.min(bounds.get(slot)[c], vertices[at + c]);
                        bounds.get(slot)[c + 3] = Math.max(bounds.get(slot)[c + 3], vertices[at + c]);
                    }
                    vertices[at + 8 + k] = slot;
                    vertices[at + 12 + k] = weight;
                }
            }
            if (slots.size() > StageShaders.MAX_JOINTS) {
                warnings.accept("Modell '" + path + "': " + slots.size() + " Gelenke in einem Teilnetz, hoechstens "
                        + StageShaders.MAX_JOINTS + "; es bleibt starr");
                slots.clear();
                bounds.clear();
                for (int v = 0; v < count; v++) {
                    Arrays.fill(vertices, v * stride + 8, (v + 1) * stride, 0);
                }
            }
            int[] own = new int[range.indexCount()];
            for (int i = 0; i < own.length; i++) {
                own[i] = indices[range.firstIndex() + i] - base;
            }
            base += count;
            int material = primitive.material();
            int texture = 0;
            float[] color = {1, 1, 1};
            float cutoff = 0;
            boolean doubleSided = false;
            if (material >= 0) {
                GltfModel.Material m = model.materials().get(material);
                texture = m.baseColorImage() < 0 ? 0 : images[m.baseColorImage()];
                color = new float[] {m.baseColor()[0], m.baseColor()[1], m.baseColor()[2]};
                // BLEND wird wie MASK gezeichnet; echtes Durchscheinen braeuchte eine sortierte Runde.
                cutoff = switch (m.alphaMode()) {
                    case "MASK" -> m.alphaCutoff();
                    case "BLEND" -> 0.5f;
                    default -> 0;
                };
                doubleSided = m.doubleSided();
            }
            out.add(new Piece(upload(vertices, skinned ? SKINNED : RIGID, own),
                    slots.keySet().stream().mapToInt(Integer::intValue).toArray(), bounds.toArray(new float[0][]),
                    texture, color, cutoff, doubleSided));
        }
        return out;
    }

    private Mesh upload(float[] vertices, int[] indices) {
        return upload(vertices, RIGID, indices);
    }

    private Mesh upload(float[] vertices, int[] sizes, int[] indices) {
        int stride = Arrays.stream(sizes).sum();
        Vector3f min = new Vector3f(Float.MAX_VALUE);
        Vector3f max = new Vector3f(-Float.MAX_VALUE);
        Vector3f point = new Vector3f();
        for (int index : indices) {
            int at = index * stride;
            point.set(vertices[at], vertices[at + 1], vertices[at + 2]);
            min.min(point);
            max.max(point);
        }
        int id = gl.createMesh(vertices, sizes, indices);
        ownedMeshes.add(id);
        return new Mesh(id, indices.length, min, max);
    }

    private int upload(Stage3DAssets.Image image, boolean repeat) {
        int texture = gl.createTexture(image.width(), image.height(), Gl3.TextureFormat.RGBA8, image.rgba(), repeat,
                true);
        ownedTextures.add(texture);
        return texture;
    }

    void dispose() {
        ownedMeshes.forEach(gl::deleteMesh);
        ownedMeshes.clear();
        ownedTextures.forEach(gl::deleteTexture);
        meshes.clear();
        ownedTextures.clear();
        textures.clear();
        models.clear();
        white = 0;
    }
}
