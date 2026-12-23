package de.swfdtf.graphics;

import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Importiertes glTF-2.0-Modell ({@code #5633}). Geometrie liegt als {@link GltfAccessor}-Sicht vor; die Methoden
 * {@code to…} wandeln auf Wunsch in die Engine-Formate {@link Mesh3D}, {@link Material3D}, {@link Camera3D},
 * {@link SkeletonAsset} und {@link ClipAsset} um (dabei wird auf den Heap kopiert).
 */
public final class GltfModel {

    /**
     * Teilnetz eines Meshes.
     *
     * @param attributes Attribute nach glTF-Name ({@code POSITION}, {@code NORMAL}, …)
     * @param indices    Indizes oder {@code null}
     * @param material   Materialindex oder -1
     * @param mode       glTF-Primitivmodus (identisch zur GL-Konstante)
     * @param targets    Morph-Targets
     */
    public record Primitive(Map<String, GltfAccessor> attributes, GltfAccessor indices, int material, int mode,
                            List<Map<String, GltfAccessor>> targets) {
    }

    /**
     * Mesh.
     *
     * @param name       Name
     * @param primitives Teilnetze
     * @param weights    Standardgewichte der Morph-Targets
     */
    public record Mesh(String name, List<Primitive> primitives, float[] weights) {
    }

    /**
     * PBR-Metallic-Roughness-Material; Bildindizes sind -1, wenn keine Textur gesetzt ist.
     *
     * @param name                   Name
     * @param baseColor              RGBA-Faktor
     * @param metallic               Metallizität
     * @param roughness              Rauheit
     * @param emissive               RGB-Emission
     * @param baseColorImage         Bild der Grundfarbe
     * @param metallicRoughnessImage Bild für Metallizität/Rauheit
     * @param normalImage            Normal-Map
     * @param occlusionImage         Occlusion-Map
     * @param emissiveImage          Emissions-Map
     * @param alphaMode              {@code OPAQUE}, {@code MASK} oder {@code BLEND}
     * @param alphaCutoff            Schwellwert bei {@code MASK}
     * @param doubleSided            beidseitig
     */
    public record Material(String name, float[] baseColor, float metallic, float roughness, float[] emissive,
                           int baseColorImage, int metallicRoughnessImage, int normalImage, int occlusionImage,
                           int emissiveImage, String alphaMode, float alphaCutoff, boolean doubleSided) {
    }

    /**
     * Bild in kodierter Form (PNG/JPEG).
     *
     * @param uri  relative Quelle oder {@code null} bei eingebetteten Bildern
     * @param data kodierte Bytes (Off-Heap, für STB direkt nutzbar)
     */
    public record Image(String uri, ByteBuffer data) {
    }

    /**
     * Szenenknoten.
     *
     * @param name     Name (eindeutig nicht garantiert)
     * @param parent   Elternknoten oder -1
     * @param children Kinder
     * @param trs      Translation, Rotation (xyzw), Skalierung (10 Werte)
     * @param mesh     Mesh-Index oder -1
     * @param skin     Skin-Index oder -1
     * @param camera   Kamera-Index oder -1
     */
    public record Node(String name, int parent, int[] children, float[] trs, int mesh, int skin, int camera) {
    }

    /**
     * Kamera.
     *
     * @param name        Name
     * @param perspective perspektivisch oder orthografisch
     * @param yfov        vertikaler Öffnungswinkel in Radiant
     * @param aspectRatio Seitenverhältnis (0 = nicht angegeben)
     * @param xmag        halbe Breite (orthografisch)
     * @param ymag        halbe Höhe (orthografisch)
     * @param znear       nahe Ebene
     * @param zfar        ferne Ebene (0 = unendlich)
     */
    public record Camera(String name, boolean perspective, float yfov, float aspectRatio, float xmag, float ymag,
                         float znear, float zfar) {
    }

    /**
     * Skin.
     *
     * @param name                Name
     * @param joints              Gelenk-Knoten
     * @param inverseBindMatrices MAT4-Accessor oder {@code null}
     */
    public record Skin(String name, int[] joints, GltfAccessor inverseBindMatrices) {
    }

    /**
     * Animationskanal.
     *
     * @param node          Zielknoten
     * @param path          {@code translation}, {@code rotation}, {@code scale} oder {@code weights}
     * @param interpolation {@code LINEAR}, {@code STEP} oder {@code CUBICSPLINE}
     * @param times         Schlüsselzeiten in Sekunden
     * @param values        Schlüsselwerte
     */
    public record Channel(int node, String path, String interpolation, float[] times, float[] values) {

        /**
         * Wertet den Kanal aus.
         *
         * @param time Zeit in Sekunden (wird auf den Schlüsselbereich begrenzt)
         * @return Werte (3, 4 oder Anzahl der Morph-Targets)
         */
        public float[] sample(float time) {
            boolean cubic = "CUBICSPLINE".equals(interpolation);
            int keys = times.length;
            int width = values.length / keys / (cubic ? 3 : 1);
            int keyStride = cubic ? 3 * width : width;
            int value = cubic ? width : 0;
            int k = Arrays.binarySearch(times, time);
            int k0 = k >= 0 ? k : Math.max(0, -k - 2);
            int k1 = Math.min(keys - 1, k0 + 1);
            float[] out = new float[width];
            float dt = times[k1] - times[k0];
            float u = dt > 0f ? Math.clamp((time - times[k0]) / dt, 0f, 1f) : 0f;
            boolean rotation = "rotation".equals(path);
            if ("STEP".equals(interpolation)) {
                System.arraycopy(values, (u >= 1f ? k1 : k0) * keyStride, out, 0, width);
            } else if (cubic) {
                float u2 = u * u;
                float u3 = u2 * u;
                for (int c = 0; c < width; c++) {
                    out[c] = (2 * u3 - 3 * u2 + 1) * values[k0 * keyStride + value + c]
                            + (u3 - 2 * u2 + u) * dt * values[k0 * keyStride + 2 * width + c]
                            + (-2 * u3 + 3 * u2) * values[k1 * keyStride + value + c]
                            + (u3 - u2) * dt * values[k1 * keyStride + c];
                }
            } else if (rotation) {
                Quaternionf q = new Quaternionf(values[k0 * 4], values[k0 * 4 + 1], values[k0 * 4 + 2],
                        values[k0 * 4 + 3]);
                q.slerp(new Quaternionf(values[k1 * 4], values[k1 * 4 + 1], values[k1 * 4 + 2], values[k1 * 4 + 3]), u);
                out[0] = q.x;
                out[1] = q.y;
                out[2] = q.z;
                out[3] = q.w;
            } else {
                for (int c = 0; c < width; c++) {
                    out[c] = values[k0 * keyStride + c] * (1f - u) + values[k1 * keyStride + c] * u;
                }
            }
            if (rotation) {
                PoseMath.normalize(out, 0);
            }
            return out;
        }
    }

    /**
     * Animation.
     *
     * @param name     Name
     * @param channels Kanäle
     */
    public record Animation(String name, List<Channel> channels) {

        /**
         * Liefert die Dauer.
         *
         * @return letzte Schlüsselzeit in Sekunden
         */
        public float duration() {
            float d = 0f;
            for (Channel c : channels) {
                d = Math.max(d, c.times()[c.times().length - 1]);
            }
            return d;
        }
    }

    /**
     * Aus einem Skin gebautes Engine-Skelett.
     *
     * @param skeleton    Skelett (Gelenke samt Vorfahren, Eltern vor Kindern)
     * @param jointToBone Knochenindex je Skin-Gelenk (Werte aus {@code JOINTS_0})
     * @param boneToNode  Knoten je Knochen
     */
    public record Rig(SkeletonAsset skeleton, int[] jointToBone, int[] boneToNode) {
    }

    private final List<Mesh> meshes;
    private final List<Material> materials;
    private final List<Image> images;
    private final List<Node> nodes;
    private final List<Camera> cameras;
    private final List<Skin> skins;
    private final List<Animation> animations;
    private final int[] roots;
    private final List<GltfMaterialExtensions> extensions;

    GltfModel(List<Mesh> meshes, List<Material> materials, List<Image> images, List<Node> nodes,
              List<Camera> cameras, List<Skin> skins, List<Animation> animations, int[] roots,
              List<GltfMaterialExtensions> extensions) {
        this.extensions = List.copyOf(extensions);
        this.meshes = List.copyOf(meshes);
        this.materials = List.copyOf(materials);
        this.images = List.copyOf(images);
        this.nodes = List.copyOf(nodes);
        this.cameras = List.copyOf(cameras);
        this.skins = List.copyOf(skins);
        this.animations = List.copyOf(animations);
        this.roots = roots;
    }

    /**
     * Liefert Clearcoat-, Sheen- und Iridescence-Daten eines Materials ({@code #1654}).
     *
     * @param index Materialindex
     * @return Erweiterungsdaten (Spec-Standardwerte, wenn die Erweiterung fehlt)
     */
    public GltfMaterialExtensions materialExtensions(int index) {
        return extensions.get(index);
    }

    /**
     * Liefert die Meshes.
     *
     * @return Meshes
     */
    public List<Mesh> meshes() {
        return meshes;
    }

    /**
     * Liefert die Materialien.
     *
     * @return Materialien
     */
    public List<Material> materials() {
        return materials;
    }

    /**
     * Liefert die Bilder.
     *
     * @return Bilder
     */
    public List<Image> images() {
        return images;
    }

    /**
     * Liefert die Knoten.
     *
     * @return Knoten
     */
    public List<Node> nodes() {
        return nodes;
    }

    /**
     * Liefert die Kameras.
     *
     * @return Kameras
     */
    public List<Camera> cameras() {
        return cameras;
    }

    /**
     * Liefert die Skins.
     *
     * @return Skins
     */
    public List<Skin> skins() {
        return skins;
    }

    /**
     * Liefert die Animationen.
     *
     * @return Animationen
     */
    public List<Animation> animations() {
        return animations;
    }

    /**
     * Wandelt ein Material in das Engine-Format um.
     *
     * @param index Materialindex
     * @return {@link Material3D}; Texturpfade nur für externe Bilder
     */
    public Material3D toMaterial3D(int index) {
        Material m = materials.get(index);
        float emissive = Math.max(m.emissive()[0], Math.max(m.emissive()[1], m.emissive()[2]));
        return new Material3D(m.name(), Material3D.ShaderStyle.PBR, m.baseColor(), m.metallic(), m.roughness(),
                emissive, 2, m.alphaCutoff(), "BLEND".equals(m.alphaMode()), imageUri(m.baseColorImage()),
                imageUri(m.normalImage()));
    }

    private String imageUri(int image) {
        return image < 0 ? null : images.get(image).uri();
    }

    /**
     * Wandelt ein Mesh in das Engine-Format um; jedes Dreiecks-Primitiv wird zum SubMesh. Punkt- und
     * Linien-Primitive kennt {@link Mesh3D} nicht, sie werden ausgelassen.
     *
     * @param index        Mesh-Index
     * @param morphWeights Gewichte der Morph-Targets oder {@code null} für die Standardgewichte
     * @return {@link Mesh3D} mit Materialtabelle
     * @throws IllegalArgumentException wenn das Mesh keine Dreiecke enthält
     */
    public Mesh3D toMesh3D(int index, float[] morphWeights) {
        Mesh mesh = meshes.get(index);
        float[] weights = morphWeights != null ? morphWeights : mesh.weights();
        List<Primitive> triangles = mesh.primitives().stream().filter(p -> p.mode() >= 4).toList();
        int vertices = triangles.stream().mapToInt(p -> p.attributes().get("POSITION").count()).sum();
        if (vertices == 0) {
            throw new IllegalArgumentException("Mesh ohne Dreiecke: " + mesh.name());
        }
        float[] positions = new float[vertices * 3];
        float[] normals = new float[vertices * 3];
        float[] uvs = new float[vertices * 2];
        boolean hasNormals = true;
        List<int[]> indexParts = new ArrayList<>();
        List<Mesh3D.SubMesh> subMeshes = new ArrayList<>();
        Map<String, Material3D> used = new LinkedHashMap<>();
        int base = 0;
        int first = 0;
        for (Primitive p : triangles) {
            GltfAccessor pos = p.attributes().get("POSITION");
            int n = pos.count();
            System.arraycopy(pos.toFloats(), 0, positions, base * 3, n * 3);
            for (int t = 0; t < p.targets().size() && t < weights.length; t++) {
                GltfAccessor delta = p.targets().get(t).get("POSITION");
                for (int i = 0; delta != null && i < n * 3; i++) {
                    positions[base * 3 + i] += weights[t] * delta.getFloat(i / 3, i % 3);
                }
            }
            GltfAccessor normal = p.attributes().get("NORMAL");
            if (normal != null) {
                System.arraycopy(normal.toFloats(), 0, normals, base * 3, n * 3);
            } else {
                hasNormals = false;
            }
            GltfAccessor uv = p.attributes().get("TEXCOORD_0");
            if (uv != null) {
                System.arraycopy(uv.toFloats(), 0, uvs, base * 2, n * 2);
            }
            int[] indices = triangulate(p, base);
            indexParts.add(indices);
            String name = "default";
            if (p.material() >= 0) {
                name = materials.get(p.material()).name();
                used.put(name, toMaterial3D(p.material()));
            }
            subMeshes.add(new Mesh3D.SubMesh(name, first, indices.length));
            first += indices.length;
            base += n;
        }
        int[] indices = new int[first];
        int o = 0;
        for (int[] part : indexParts) {
            System.arraycopy(part, 0, indices, o, part.length);
            o += part.length;
        }
        return new Mesh3D(mesh.name(), positions, hasNormals ? normals : null, uvs, indices, subMeshes, used);
    }

    private static int[] triangulate(Primitive p, int base) {
        GltfAccessor indices = p.indices();
        int n = indices != null ? indices.count() : p.attributes().get("POSITION").count();
        int triangles = p.mode() == 4 ? n / 3 : Math.max(0, n - 2);
        int[] out = new int[triangles * 3];
        for (int t = 0; t < triangles; t++) {
            for (int k = 0; k < 3; k++) {
                int at = switch (p.mode()) {
                    case 4 -> t * 3 + k;
                    case 5 -> t + (k == 0 || (t & 1) == 0 ? k : 3 - k);
                    default -> k == 0 ? 0 : t + k;
                };
                out[t * 3 + k] = base + (indices != null ? indices.getInt(at, 0) : at);
            }
        }
        return out;
    }

    /**
     * Berechnet die Weltmatrizen aller Knoten.
     *
     * @param animation Animationsindex oder -1 für die Ruhelage
     * @param time      Zeit in Sekunden
     * @return Matrix je Knoten
     */
    public Matrix4f[] worldMatrices(int animation, float time) {
        float[][] trs = new float[nodes.size()][];
        for (int i = 0; i < trs.length; i++) {
            trs[i] = nodes.get(i).trs().clone();
        }
        if (animation >= 0) {
            for (Channel c : animations.get(animation).channels()) {
                int offset = trsOffset(c.path());
                if (offset >= 0) {
                    float[] v = c.sample(time);
                    System.arraycopy(v, 0, trs[c.node()], offset, v.length);
                }
            }
        }
        Matrix4f[] world = new Matrix4f[nodes.size()];
        for (int root = 0; root < nodes.size(); root++) {
            if (nodes.get(root).parent() < 0) {
                compose(root, new Matrix4f(), trs, world);
            }
        }
        return world;
    }

    private void compose(int node, Matrix4f parent, float[][] trs, Matrix4f[] world) {
        float[] t = trs[node];
        world[node] = new Matrix4f(parent).translate(t[0], t[1], t[2])
                .rotate(new Quaternionf(t[3], t[4], t[5], t[6])).scale(t[7], t[8], t[9]);
        for (int child : nodes.get(node).children()) {
            compose(child, world[node], trs, world);
        }
    }

    private static int trsOffset(String path) {
        return switch (path) {
            case "translation" -> 0;
            case "rotation" -> 3;
            case "scale" -> 7;
            default -> -1;
        };
    }

    /**
     * Liefert die Wurzelknoten der Standardszene.
     *
     * @return Knotenindizes
     */
    public int[] rootNodes() {
        return roots.clone();
    }

    /**
     * Baut aus der Kamera eines Knotens eine Engine-Kamera. {@link Camera3D} hat feste Clip-Ebenen und begrenzt den
     * Öffnungswinkel auf 50–110 Grad sowie die orthografische Halbhöhe auf mindestens 0,5; die Originalwerte
     * bleiben in {@link Camera} verfügbar.
     *
     * @param node Knoten mit Kamera
     * @return {@link Camera3D}
     */
    public Camera3D toCamera3D(int node) {
        Camera source = cameras.get(nodes.get(node).camera());
        Matrix4f world = worldMatrices(-1, 0f)[node];
        Vector3f position = world.getTranslation(new Vector3f());
        Vector3f forward = world.transformDirection(new Vector3f(0f, 0f, -1f)).normalize().add(position);
        Camera3D camera = new Camera3D();
        camera.setPosition(position.x, position.y, position.z);
        camera.setLookAt(forward.x, forward.y, forward.z);
        if (source.perspective()) {
            camera.setProjectionMode(Camera3D.ProjectionMode.PERSPECTIVE);
            camera.setFovDegrees((float) Math.toDegrees(source.yfov()));
        } else {
            camera.setProjectionMode(Camera3D.ProjectionMode.ORTHOGRAPHIC);
            camera.setOrthoHalfExtent(source.ymag());
        }
        return camera;
    }

    /**
     * Baut aus einem Skin ein {@link SkeletonAsset}; nötige Nicht-Gelenk-Vorfahren werden mit aufgenommen.
     *
     * @param skin Skin-Index
     * @return Rig
     */
    public Rig toRig(int skin) {
        Skin s = skins.get(skin);
        boolean[] required = new boolean[nodes.size()];
        for (int joint : s.joints()) {
            for (int n = joint; n >= 0 && !required[n]; n = nodes.get(n).parent()) {
                required[n] = true;
            }
        }
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < nodes.size(); i++) {
            if (required[i] && nodes.get(i).parent() < 0) {
                order.add(i);
            }
        }
        for (int i = 0; i < order.size(); i++) {
            for (int child : nodes.get(order.get(i)).children()) {
                if (required[child]) {
                    order.add(child);
                }
            }
        }
        int count = order.size();
        int[] boneOfNode = new int[nodes.size()];
        Arrays.fill(boneOfNode, -1);
        String[] names = new String[count];
        int[] parents = new int[count];
        int[] boneToNode = new int[count];
        float[] bind = new float[count * PoseBuffer.FLOATS_PER_BONE];
        float[] inverseBind = new float[count * 16];
        Set<String> taken = new HashSet<>();
        for (int b = 0; b < count; b++) {
            int node = order.get(b);
            Node n = nodes.get(node);
            boneOfNode[node] = b;
            boneToNode[b] = node;
            names[b] = taken.add(n.name()) ? n.name() : n.name() + "#" + node;
            parents[b] = n.parent() < 0 ? -1 : boneOfNode[n.parent()];
            System.arraycopy(n.trs(), 0, bind, b * PoseBuffer.FLOATS_PER_BONE, PoseBuffer.FLOATS_PER_BONE);
            for (int d = 0; d < 16; d += 5) {
                inverseBind[b * 16 + d] = 1f;
            }
        }
        int[] jointToBone = new int[s.joints().length];
        for (int j = 0; j < jointToBone.length; j++) {
            jointToBone[j] = boneOfNode[s.joints()[j]];
            if (s.inverseBindMatrices() != null) {
                for (int c = 0; c < 16; c++) {
                    inverseBind[jointToBone[j] * 16 + c] = s.inverseBindMatrices().getFloat(j, c);
                }
            }
        }
        return new Rig(new SkeletonAsset(s.name(), names, parents, bind, inverseBind), jointToBone, boneToNode);
    }

    /**
     * Tastet eine Animation für ein Rig in festem Raster zu einem {@link ClipAsset} ab.
     *
     * @param animation Animationsindex
     * @param rig       Ziel-Rig
     * @param frameRate Abtastrate in Hz
     * @return Clip
     */
    public ClipAsset toClip(int animation, Rig rig, float frameRate) {
        Animation a = animations.get(animation);
        int bones = rig.boneToNode().length;
        int f = PoseBuffer.FLOATS_PER_BONE;
        int frames = (int) Math.ceil(a.duration() * frameRate - 1e-4f) + 1;
        float[] samples = new float[Math.multiplyExact(frames, bones * f)];
        for (int frame = 0; frame < frames; frame++) {
            for (int b = 0; b < bones; b++) {
                System.arraycopy(nodes.get(rig.boneToNode()[b]).trs(), 0, samples, (frame * bones + b) * f, f);
            }
            for (Channel c : a.channels()) {
                int offset = trsOffset(c.path());
                for (int b = 0; offset >= 0 && b < bones; b++) {
                    if (rig.boneToNode()[b] == c.node()) {
                        float[] v = c.sample(frame / frameRate);
                        System.arraycopy(v, 0, samples, (frame * bones + b) * f + offset, v.length);
                    }
                }
            }
        }
        return new ClipAsset(a.name(), bones, frames, frameRate, samples);
    }
}
