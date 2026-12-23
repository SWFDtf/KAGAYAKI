package de.swfdtf.graphics;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import de.swfdtf.math.Vec3;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Base64;
import java.util.List;
import java.util.Objects;

/**
 * glTF-Kamera-Austausch für Kamerarails und Blender-Fahrten (Kapitel 4, {@code #1800}).
 *
 * <p>Exportiert Kamerapositionen und Blickrichtungen als glTF-2.0-Node-Animation (Kanäle {@code translation}
 * und {@code rotation}, Interpolation {@code LINEAR}) zusammen mit einer perspektivischen Kamera mit statischem
 * {@code yfov} in Radiant. Der Import wertet die Animation über {@link GltfModel#worldMatrices(int, float)} aus,
 * Elternknoten-Transformationen fließen also mit ein.</p>
 *
 * <p>Nicht unterstützt: animiertes Sichtfeld (benötigt {@code KHR_animation_pointer}). Der Export schreibt ein
 * statisches {@code yfov}. Die Blickrichtung wird als Vorwärtsvektor gespeichert, nicht als Blickziel mit Abstand.</p>
 */
public final class CameraAnimationGltf {

    private static final int COMPONENT_FLOAT = 5126;
    private static final Vector3f FORWARD = new Vector3f(0.0f, 0.0f, -1.0f);
    private static final Vector3f UP = new Vector3f(0.0f, 1.0f, 0.0f);
    private static final double ZNEAR = 0.1;

    private CameraAnimationGltf() {
    }

    /**
     * Ein Kamera-Keyframe.
     *
     * @param time     Zeit in Sekunden, streng aufsteigend über die Liste
     * @param position Kameraposition in Weltkoordinaten
     * @param forward  Blickrichtung, wird normiert
     */
    public record Key(double time, Vec3 position, Vec3 forward) {

        /**
         * Prüft Zeit und Richtung und normiert die Richtung.
         *
         * @throws NullPointerException     wenn ein Argument {@code null} ist
         * @throws IllegalArgumentException wenn die Zeit ungültig oder die Blickrichtung null-lang ist
         */
        public Key {
            Objects.requireNonNull(position, "position");
            Objects.requireNonNull(forward, "forward");
            if (!(time >= 0.0) || !Double.isFinite(time)) {
                throw new IllegalArgumentException("Zeit muss endlich und nicht negativ sein: " + time);
            }
            if (forward.length() == 0.0) {
                throw new IllegalArgumentException("Blickrichtung darf nicht null sein");
            }
            forward = forward.normalize();
        }
    }

    /**
     * Ergebnis eines Imports.
     *
     * @param yfovRadians vertikales Sichtfeld in Radiant
     * @param keys        Keyframes der Kamera in Weltkoordinaten
     */
    public record Track(double yfovRadians, List<Key> keys) {
    }

    /**
     * Erzeugt das glTF-JSON mit eingebettetem Puffer (base64-{@code data:}-URI).
     *
     * @param yfovRadians vertikales Sichtfeld in Radiant, zwischen 0 und pi
     * @param keys        mindestens ein Keyframe, streng aufsteigende Zeiten
     * @return vollständige glTF-Datei als Text
     * @throws IllegalArgumentException bei ungültigen Argumenten
     */
    public static String export(double yfovRadians, List<Key> keys) {
        requireTrack(yfovRadians, keys);
        int n = keys.size();
        ByteBuffer bin = ByteBuffer.allocate(n * 4 + n * 12 + n * 16).order(ByteOrder.LITTLE_ENDIAN);
        for (Key key : keys) {
            bin.putFloat((float) key.time());
        }
        for (Key key : keys) {
            bin.putFloat((float) key.position().x()).putFloat((float) key.position().y())
                    .putFloat((float) key.position().z());
        }
        Quaternionf previous = null;
        for (Key key : keys) {
            Quaternionf q = lookRotation(key.forward());
            if (previous != null && q.x * previous.x + q.y * previous.y + q.z * previous.z + q.w * previous.w < 0.0f) {
                q.set(-q.x, -q.y, -q.z, -q.w);
            }
            bin.putFloat(q.x).putFloat(q.y).putFloat(q.z).putFloat(q.w);
            previous = q;
        }
        String uri = "data:application/octet-stream;base64," + Base64.getEncoder().encodeToString(bin.array());

        JsonObject root = new JsonObject();
        JsonObject asset = new JsonObject();
        asset.addProperty("version", "2.0");
        asset.addProperty("generator", "KAGAYAKI");
        root.add("asset", asset);
        root.addProperty("scene", 0);

        JsonObject scene = new JsonObject();
        scene.add("nodes", ints(0));
        root.add("scenes", array(scene));

        JsonObject node = new JsonObject();
        node.addProperty("name", "Camera");
        node.addProperty("camera", 0);
        root.add("nodes", array(node));

        JsonObject perspective = new JsonObject();
        perspective.addProperty("yfov", yfovRadians);
        perspective.addProperty("znear", ZNEAR);
        JsonObject camera = new JsonObject();
        camera.addProperty("type", "perspective");
        camera.add("perspective", perspective);
        root.add("cameras", array(camera));

        JsonObject buffer = new JsonObject();
        buffer.addProperty("byteLength", bin.capacity());
        buffer.addProperty("uri", uri);
        root.add("buffers", array(buffer));
        root.add("bufferViews", array(view(0, n * 4), view(n * 4, n * 12), view(n * 16, n * 16)));

        JsonObject timeAccessor = accessor(0, n, "SCALAR");
        timeAccessor.add("min", floats(keys.get(0).time()));
        timeAccessor.add("max", floats(keys.get(n - 1).time()));
        root.add("accessors", array(timeAccessor, accessor(1, n, "VEC3"), accessor(2, n, "VEC4")));

        JsonObject animation = new JsonObject();
        animation.addProperty("name", "CameraPath");
        animation.add("samplers", array(sampler(0, 1), sampler(0, 2)));
        animation.add("channels", array(channel(0, "translation"), channel(1, "rotation")));
        root.add("animations", array(animation));
        return root.toString();
    }

    /**
     * Schreibt das Ergebnis von {@link #export(double, List)} in eine Datei.
     *
     * @param file        Zieldatei
     * @param yfovRadians vertikales Sichtfeld in Radiant
     * @param keys        Keyframes
     * @throws IOException bei Schreibfehlern
     */
    public static void write(Path file, double yfovRadians, List<Key> keys) throws IOException {
        Files.writeString(file, export(yfovRadians, keys));
    }

    /**
     * Liest die erste Kamera-Animation einer glTF- oder GLB-Datei aus.
     *
     * <p>Positionen und Blickrichtungen werden an den Zeitpunkten des Translationskanals über die Weltmatrix
     * des Kameraknotens ausgewertet.</p>
     *
     * @param file glTF- oder GLB-Datei
     * @return Sichtfeld und Keyframes
     * @throws IOException              bei Lesefehlern
     * @throws IllegalArgumentException wenn die Datei keine perspektivische Kamera mit Animation enthält
     */
    public static Track read(Path file) throws IOException {
        GltfModel model = GltfImporter.load(file);
        int cameraNode = -1;
        for (int i = 0; i < model.nodes().size(); i++) {
            if (model.nodes().get(i).camera() >= 0) {
                cameraNode = i;
                break;
            }
        }
        if (cameraNode < 0 || model.animations().isEmpty()) {
            throw new IllegalArgumentException("Keine Kamera mit Animation in " + file);
        }
        GltfModel.Camera source = model.cameras().get(model.nodes().get(cameraNode).camera());
        if (!source.perspective()) {
            throw new IllegalArgumentException("Nur perspektivische Kameras werden importiert");
        }
        float[] times = null;
        for (GltfModel.Channel channel : model.animations().get(0).channels()) {
            if (channel.node() == cameraNode && "translation".equals(channel.path())) {
                times = channel.times();
            }
        }
        if (times == null) {
            throw new IllegalArgumentException("Kamera ohne Translationskanal");
        }
        List<Key> keys = new ArrayList<>(times.length);
        for (float time : times) {
            Matrix4f world = model.worldMatrices(0, time)[cameraNode];
            Vector3f p = world.getTranslation(new Vector3f());
            Vector3f f = world.transformDirection(new Vector3f(FORWARD)).normalize();
            keys.add(new Key(time, new Vec3(p.x, p.y, p.z), new Vec3(f.x, f.y, f.z)));
        }
        return new Track(source.yfov(), keys);
    }

    private static Quaternionf lookRotation(Vec3 forward) {
        Vector3f f = new Vector3f((float) forward.x(), (float) forward.y(), (float) forward.z());
        Vector3f up = Math.abs(f.dot(UP)) > 0.999f ? new Vector3f(0.0f, 0.0f, 1.0f) : new Vector3f(UP);
        Matrix4f view = new Matrix4f().lookAt(0.0f, 0.0f, 0.0f, f.x, f.y, f.z, up.x, up.y, up.z);
        return view.invert(new Matrix4f()).getNormalizedRotation(new Quaternionf());
    }

    private static void requireTrack(double yfovRadians, List<Key> keys) {
        if (!Double.isFinite(yfovRadians) || !(yfovRadians > 0.0 && yfovRadians < Math.PI)) {
            throw new IllegalArgumentException("yfov muss in (0, pi) liegen: " + yfovRadians);
        }
        if (keys.isEmpty()) {
            throw new IllegalArgumentException("mindestens ein Keyframe nötig");
        }
        for (int i = 1; i < keys.size(); i++) {
            if (!(keys.get(i).time() > keys.get(i - 1).time())) {
                throw new IllegalArgumentException("Zeiten müssen streng aufsteigen");
            }
        }
    }

    private static JsonObject view(int offset, int length) {
        JsonObject v = new JsonObject();
        v.addProperty("buffer", 0);
        v.addProperty("byteOffset", offset);
        v.addProperty("byteLength", length);
        return v;
    }

    private static JsonObject accessor(int view, int count, String type) {
        JsonObject a = new JsonObject();
        a.addProperty("bufferView", view);
        a.addProperty("componentType", COMPONENT_FLOAT);
        a.addProperty("count", count);
        a.addProperty("type", type);
        return a;
    }

    private static JsonObject sampler(int input, int output) {
        JsonObject s = new JsonObject();
        s.addProperty("input", input);
        s.addProperty("output", output);
        s.addProperty("interpolation", "LINEAR");
        return s;
    }

    private static JsonObject channel(int sampler, String path) {
        JsonObject target = new JsonObject();
        target.addProperty("node", 0);
        target.addProperty("path", path);
        JsonObject c = new JsonObject();
        c.addProperty("sampler", sampler);
        c.add("target", target);
        return c;
    }

    private static JsonArray ints(int... values) {
        JsonArray a = new JsonArray();
        for (int v : values) {
            a.add(v);
        }
        return a;
    }

    private static JsonArray floats(double... values) {
        JsonArray a = new JsonArray();
        for (double v : values) {
            a.add(v);
        }
        return a;
    }

    private static JsonArray array(JsonElement... items) {
        JsonArray a = new JsonArray();
        for (JsonElement item : items) {
            a.add(item);
        }
        return a;
    }
}
