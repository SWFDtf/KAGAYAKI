package de.swfdtf.graphics.stage3d.render;

import de.swfdtf.graphics.GltfImporter;
import de.swfdtf.graphics.GltfModel;
import de.swfdtf.graphics.Material3D;
import de.swfdtf.graphics.Mesh3D;
import de.swfdtf.graphics.stage3d.Gl3;
import de.swfdtf.graphics.stage3d.Object3D;
import de.swfdtf.graphics.stage3d.Stage3DAssets;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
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

    /** Teil eines Modells; {@code texture} 0 heisst ohne. Farbe linear. */
    record Part(Mesh mesh, Matrix4f local, int texture, float[] color, float cutoff, boolean doubleSided) {
    }

    private static final float[] MISSING = {1, 0, 1};

    private final Gl3 gl;
    private final Stage3DAssets assets;
    private final Consumer<String> warnings;
    private final Map<String, Mesh> meshes = new HashMap<>();
    private final Map<String, Integer> textures = new HashMap<>();
    private final Map<String, List<Part>> models = new HashMap<>();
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

    /** Teile eines Modells; bei Fehlern ein magentafarbener Wuerfel. */
    List<Part> model(String path) {
        List<Part> cached = models.get(path);
        if (cached == null) {
            try {
                cached = path.toLowerCase(Locale.ROOT).endsWith(".obj") ? loadObj(path) : load(path);
            } catch (IOException | RuntimeException e) {
                warnings.accept("Modell '" + path + "': " + e.getMessage());
                cached = List.of(new Part(shape(Object3D.Shape.BOX, 1, 1, 1), new Matrix4f(), 0, MISSING, 0, false));
            }
            models.put(path, cached);
        }
        return cached;
    }

    /**
     * OBJ: eine {@code .mtl} ist freiwillig. Ohne {@code vn} werden Flaechennormalen gerechnet; mit {@code vn} wird
     * die Wicklung an sie angeglichen, weil von Hand geschriebene Dateien sie oft verdrehen.
     */
    private List<Part> loadObj(String path) throws IOException {
        String folder = path.substring(0, path.lastIndexOf('/') + 1);
        String source = new String(assets.bytes(path), StandardCharsets.UTF_8);
        String library = null;
        boolean authored = true;
        for (String line : source.split("\\R")) {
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
        List<Part> out = new ArrayList<>();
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
            out.add(new Part(upload(vertices, own), new Matrix4f(), texture, color, 0.5f, true));
        }
        return out;
    }

    private List<Part> load(String path) throws IOException {
        String folder = path.substring(0, path.lastIndexOf('/') + 1);
        GltfModel model = GltfImporter.load(assets.bytes(path), relative -> assets.bytes(folder + relative));
        int[] images = new int[model.images().size()];
        for (int i = 0; i < images.length; i++) {
            ByteBuffer data = model.images().get(i).data().duplicate();
            byte[] encoded = new byte[data.remaining()];
            data.get(encoded);
            images[i] = upload(assets.decode(encoded, path + "#" + i), true);
        }
        Matrix4f[] world = model.worldMatrices(-1, 0);
        List<List<Part>> perMesh = new ArrayList<>();
        for (int i = 0; i < model.meshes().size(); i++) {
            perMesh.add(parts(model, i, images));
        }
        List<Part> out = new ArrayList<>();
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
                // Gehaeutete Netze liegen schon im Modellraum; ihre Knotenlage zaehlt laut glTF nicht.
                Matrix4f local = node.skin() >= 0 ? new Matrix4f() : world[index];
                for (Part p : perMesh.get(node.mesh())) {
                    out.add(new Part(p.mesh(), local, p.texture(), p.color(), p.cutoff(), p.doubleSided()));
                }
            }
        }
        return out;
    }

    private List<Part> parts(GltfModel model, int index, int[] images) {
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
        float[] vertices = new float[mesh.getVertexCount() * StageGeometry.STRIDE];
        for (int v = 0; v < mesh.getVertexCount(); v++) {
            int at = v * StageGeometry.STRIDE;
            System.arraycopy(positions, v * 3, vertices, at, 3);
            System.arraycopy(normals, v * 3, vertices, at + 3, 3);
            System.arraycopy(uvs, v * 2, vertices, at + 6, 2);
        }
        List<Part> out = new ArrayList<>();
        for (int s = 0; s < triangles.size(); s++) {
            Mesh3D.SubMesh range = mesh.getSubMeshes().get(s);
            int[] own = new int[range.indexCount()];
            System.arraycopy(indices, range.firstIndex(), own, 0, own.length);
            int material = triangles.get(s).material();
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
            out.add(new Part(upload(vertices, own), new Matrix4f(), texture, color, cutoff, doubleSided));
        }
        return out;
    }

    private Mesh upload(float[] vertices, int[] indices) {
        Vector3f min = new Vector3f(Float.MAX_VALUE);
        Vector3f max = new Vector3f(-Float.MAX_VALUE);
        Vector3f point = new Vector3f();
        for (int index : indices) {
            int at = index * StageGeometry.STRIDE;
            point.set(vertices[at], vertices[at + 1], vertices[at + 2]);
            min.min(point);
            max.max(point);
        }
        int id = gl.createMesh(vertices, new int[] {3, 3, 2}, indices);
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
