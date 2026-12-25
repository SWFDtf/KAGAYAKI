package de.swfdtf.parser;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.ResourceProvider;
import de.swfdtf.graphics.GltfImporter;
import de.swfdtf.graphics.GltfModel;
import de.swfdtf.graphics.Mesh3D;
import de.swfdtf.graphics.stage3d.Stage3DBuiltins;
import de.swfdtf.graphics.stage3d.Stage3DMeshes;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * Liest Modelldreiecke fuer Kollision und Anklicken, ohne Grafikschnittstelle. Die Plattform registriert ihn als
 * Dienst {@link Stage3DMeshes}; die Laufzeit kennt ihn nicht, damit der Web-Build den Modellimport nicht mitzieht.
 */
public final class Stage3DMeshLoader implements Stage3DMeshes {

    private final GltfImporter.Resolver source;
    private final Consumer<String> warnings;

    /**
     * Lader fuer das Projekt der Engine (Ordner oder Archiv).
     *
     * @param api Engine
     */
    public Stage3DMeshLoader(EngineAPI api) {
        this(path -> projectBytes(api, path), api::logWarn);
    }

    /**
     * Lader mit eigener Dateiquelle (Web).
     *
     * @param source   Inhalt eines Asset-Pfads
     * @param warnings Empfaenger fuer Meldungen
     */
    public Stage3DMeshLoader(GltfImporter.Resolver source, Consumer<String> warnings) {
        this.source = source;
        this.warnings = warnings;
    }

    private static byte[] projectBytes(EngineAPI api, String path) throws IOException {
        Path root = api.getConfig().projectDir().toAbsolutePath().normalize();
        ResourceProvider provider = api.getService(ResourceProvider.class);
        for (String folder : Stage3DBuiltins.ASSET_FOLDERS) {
            Path file = root.resolve(folder + path).normalize();
            if (!file.startsWith(root)) {
                continue;
            }
            if (Files.isRegularFile(file)) {
                return Files.readAllBytes(file);
            }
            String key = root.relativize(file).toString().replace('\\', '/');
            if (provider != null && provider.contains(key)) {
                return provider.readBytes(key);
            }
        }
        throw new IOException("Asset nicht gefunden: " + path);
    }

    @Override
    public float[] triangles(String path) {
        try {
            if (path.toLowerCase(Locale.ROOT).endsWith(".obj")) {
                Mesh3D mesh = Mesh3D.parseObj(new String(source.read(path), StandardCharsets.UTF_8), null, path);
                return expand(mesh.getPositions(), mesh.getIndices(), new Matrix4f());
            }
            String folder = path.substring(0, path.lastIndexOf('/') + 1);
            return gltf(GltfImporter.load(source.read(path), relative -> source.read(folder + relative)));
        } catch (IOException | RuntimeException e) {
            warnings.accept("Kollisionsmodell '" + path + "': " + e.getMessage());
            return new float[0];
        }
    }

    private static float[] gltf(GltfModel model) {
        Matrix4f[] world = model.worldMatrices(-1, 0);
        List<float[]> parts = new ArrayList<>();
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
            if (node.mesh() >= 0
                    && model.meshes().get(node.mesh()).primitives().stream().anyMatch(p -> p.mode() >= 4)) {
                Mesh3D mesh = model.toMesh3D(node.mesh(), null);
                // Gehaeutete Netze liegen schon im Modellraum.
                parts.add(expand(mesh.getPositions(), mesh.getIndices(),
                        node.skin() >= 0 ? new Matrix4f() : world[index]));
            }
        }
        float[] out = new float[parts.stream().mapToInt(p -> p.length).sum()];
        int at = 0;
        for (float[] part : parts) {
            System.arraycopy(part, 0, out, at, part.length);
            at += part.length;
        }
        return out;
    }

    private static float[] expand(float[] positions, int[] indices, Matrix4f local) {
        float[] out = new float[indices.length / 3 * 9];
        Vector3f v = new Vector3f();
        for (int i = 0; i < out.length / 3; i++) {
            int at = indices[i] * 3;
            local.transformPosition(v.set(positions[at], positions[at + 1], positions[at + 2]));
            out[i * 3] = v.x;
            out[i * 3 + 1] = v.y;
            out[i * 3 + 2] = v.z;
        }
        return out;
    }
}
