package de.swfdtf.graphics.stage3d;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Weiche Uebergaenge auf der {@link Stage3D} sowie deren Speichern und Wiederherstellen.
 *
 * <p>Blickrichtung: {@code (-sin(yaw)*cos(pitch), sin(pitch), -cos(yaw)*cos(pitch))}, also die Drehung um +Y wie
 * bei Objekten; positiver Gierwinkel dreht nach links (-X).</p>
 */
public final class Stage3DAnimator {

    /** {@link #animate}-Ziel der Kamera. */
    public static final String CAMERA = "";

    private final Stage3D stage;
    private final Map<String, Stage3DSnapshot.Transition> running = new LinkedHashMap<>();

    /**
     * Animator fuer eine Buehne.
     *
     * @param stage Buehne
     */
    public Stage3DAnimator(Stage3D stage) {
        this.stage = stage;
    }

    /**
     * Aendert eine Eigenschaft, sofort oder ueber eine Dauer; ersetzt einen laufenden Uebergang derselben.
     * Objekte: {@code position}, {@code rotation}, {@code scale}, {@code color} (RGB 0..255). Kamera:
     * {@code position} und {@code look} (Zielpunkt).
     *
     * @param target   Objekt-id oder {@link #CAMERA}
     * @param property Eigenschaft
     * @param values   Zielwerte
     * @param seconds  Dauer; 0 wirkt sofort
     */
    public void animate(String target, String property, List<Float> values, float seconds) {
        cancel(target, property);
        Stage3DSnapshot.Transition transition = new Stage3DSnapshot.Transition(target, property,
                current(target, property), values, Math.max(0, seconds), 0);
        if (seconds > 0) {
            running.put(key(target, property), transition);
        } else {
            apply(transition, 1);
        }
    }

    /**
     * Bricht einen Uebergang ab.
     *
     * @param target   Objekt-id oder {@link #CAMERA}
     * @param property Eigenschaft
     */
    public void cancel(String target, String property) {
        running.remove(key(target, property));
    }

    /**
     * Bricht alle Uebergaenge eines Objekts ab.
     *
     * @param target Objekt-id
     */
    public void cancel(String target) {
        running.values().removeIf(t -> t.target().equals(target));
    }

    /**
     * Schreitet Uebergaenge und Animationszeiten fort.
     *
     * @param seconds vergangene Zeit
     */
    public void update(float seconds) {
        for (Stage3D.Instance instance : stage.instances()) {
            if (!instance.animation().isEmpty()) {
                instance.setAnimation(instance.animation(), instance.animationSeconds() + seconds);
            }
        }
        for (var iterator = running.entrySet().iterator(); iterator.hasNext(); ) {
            var entry = iterator.next();
            var t = entry.getValue();
            float elapsed = Math.min(t.duration(), t.elapsed() + seconds);
            apply(t, elapsed / t.duration());
            if (elapsed >= t.duration()) {
                iterator.remove();
            } else {
                entry.setValue(new Stage3DSnapshot.Transition(t.target(), t.property(), t.from(), t.to(),
                        t.duration(), elapsed));
            }
        }
    }

    /** Leert die Buehne und stellt Kamera und Umgebung auf die Anfangswerte; Vorlagen bleiben. */
    public void reset() {
        restore(new Stage3DAnimator(new Stage3D()).capture());
    }

    /**
     * Haelt den Stand fest.
     *
     * @return unveraenderlicher Stand
     */
    public Stage3DSnapshot capture() {
        List<Stage3DSnapshot.Node> nodes = new ArrayList<>();
        for (Stage3D.Instance i : stage.instances()) {
            Vector3f p = i.position();
            Vector3f r = i.rotation();
            nodes.add(new Stage3DSnapshot.Node(i.id(), i.object(), p.x, p.y, p.z, r.x, r.y, r.z, i.scale(),
                    i.visible(), i.colorHex(), i.animation(), i.animationSeconds()));
        }
        Vector3f eye = stage.cameraPosition();
        return new Stage3DSnapshot(nodes, stage.lights(), new Stage3DSnapshot.Camera(eye.x, eye.y, eye.z,
                stage.cameraYaw(), stage.cameraPitch(), stage.fovDegrees()), stage.sun(), stage.ambientHex(),
                stage.skyHex(), stage.skyTexture(), stage.fogHex(), stage.fogDensity(), stage.bloom(),
                stage.active(), List.copyOf(running.values()), null);
    }

    /**
     * Stellt einen Stand wieder her. Modelle ohne {@code object3d} erhalten ihre Vorlage neu.
     *
     * @param snapshot Stand
     */
    public void restore(Stage3DSnapshot snapshot) {
        stage.clear();
        running.clear();
        for (Stage3DSnapshot.Node n : snapshot.nodes()) {
            if (stage.object(n.object()) == null && Stage3DBuiltins.isMeshPath(n.object())) {
                stage.define(Stage3DBuiltins.mesh(n.object()));
            }
            Stage3D.Instance i = stage.spawn(n.id(), n.object(), n.x(), n.y(), n.z());
            i.rotation().set(n.rx(), n.ry(), n.rz());
            i.setScale(n.scale());
            i.setVisible(n.visible());
            i.setColorHex(n.colorHex());
            i.setAnimation(n.animation(), n.animationSeconds());
        }
        snapshot.lights().forEach(stage::setLight);
        Stage3DSnapshot.Camera c = snapshot.camera();
        stage.cameraPosition().set(c.x(), c.y(), c.z());
        stage.setCameraAngles(c.yaw(), c.pitch());
        stage.setFovDegrees(c.fov());
        stage.setSun(snapshot.sun());
        stage.setAmbientHex(snapshot.ambientHex());
        stage.setSky(snapshot.skyHex(), snapshot.skyTexture());
        stage.setFog(snapshot.fogHex(), snapshot.fogDensity());
        stage.setBloom(snapshot.bloom());
        stage.setActive(snapshot.active());
        snapshot.transitions().forEach(t -> running.put(key(t.target(), t.property()), t));
    }

    private static String key(String target, String property) {
        return target + '\n' + property;
    }

    private List<Float> current(String target, String property) {
        if (CAMERA.equals(target)) {
            Vector3f eye = stage.cameraPosition();
            return "look".equals(property) ? List.of(stage.cameraYaw(), stage.cameraPitch())
                    : List.of(eye.x, eye.y, eye.z);
        }
        Stage3D.Instance i = stage.instance(target);
        return switch (property) {
            case "position" -> List.of(i.position().x, i.position().y, i.position().z);
            case "rotation" -> List.of(i.rotation().x, i.rotation().y, i.rotation().z);
            case "scale" -> List.of(i.scale());
            default -> rgb(color(i));
        };
    }

    private String color(Stage3D.Instance instance) {
        if (!instance.colorHex().isEmpty()) {
            return instance.colorHex();
        }
        Object3D object = stage.object(instance.object());
        return object != null ? object.colorHex() : "#ffffff";
    }

    /**
     * Zerlegt {@code #rrggbb}.
     *
     * @param hex Farbe
     * @return Rot, Gruen, Blau (0..255)
     * @throws IllegalArgumentException bei anderem Format
     */
    public static List<Float> rgb(String hex) {
        if (hex == null || !hex.matches("#[0-9a-fA-F]{6}")) {
            throw new IllegalArgumentException("Expected colour '#rrggbb', got '" + hex + "'");
        }
        int value = Integer.parseInt(hex.substring(1), 16);
        return List.of((float) (value >> 16), (float) (value >> 8 & 0xff), (float) (value & 0xff));
    }

    private void apply(Stage3DSnapshot.Transition t, float fraction) {
        float f = fraction * fraction * (3 - 2 * fraction);
        if (CAMERA.equals(t.target())) {
            if ("look".equals(t.property())) {
                look(t, f);
            } else {
                stage.cameraPosition().set(mix(t, 0, f), mix(t, 1, f), mix(t, 2, f));
            }
            return;
        }
        Stage3D.Instance i = stage.instance(t.target());
        if (i == null) {
            return;
        }
        switch (t.property()) {
            case "position" -> i.position().set(mix(t, 0, f), mix(t, 1, f), mix(t, 2, f));
            case "rotation" -> i.rotation().set(mix(t, 0, f), mix(t, 1, f), mix(t, 2, f));
            case "scale" -> i.setScale(mix(t, 0, f));
            default -> i.setColorHex(String.format(Locale.ROOT, "#%02x%02x%02x",
                    Math.round(mix(t, 0, f)), Math.round(mix(t, 1, f)), Math.round(mix(t, 2, f))));
        }
    }

    private static float mix(Stage3DSnapshot.Transition t, int index, float f) {
        float from = t.from().get(index);
        float to = t.to().get(index);
        return f >= 1 ? to : from + (to - from) * f;
    }

    /** Zielwinkel gelten vom Ende einer laufenden Kamerafahrt aus; Gieren nimmt den kuerzeren Weg. */
    private void look(Stage3DSnapshot.Transition t, float f) {
        Stage3DSnapshot.Transition move = running.get(key(CAMERA, "position"));
        Vector3f eye = move == null ? stage.cameraPosition()
                : new Vector3f(move.to().get(0), move.to().get(1), move.to().get(2));
        float x = t.to().get(0) - eye.x;
        float y = t.to().get(1) - eye.y;
        float z = t.to().get(2) - eye.z;
        if (x == 0 && y == 0 && z == 0) {
            return;
        }
        float yaw = x == 0 && z == 0 ? t.from().get(0) : (float) Math.toDegrees(Math.atan2(-x, -z));
        float pitch = (float) Math.toDegrees(Math.atan2(y, Math.hypot(x, z)));
        float turn = (yaw - t.from().get(0)) % 360;
        turn = turn > 180 ? turn - 360 : turn < -180 ? turn + 360 : turn;
        stage.setCameraAngles(f >= 1 ? yaw : t.from().get(0) + turn * f,
                t.from().get(1) + (pitch - t.from().get(1)) * f);
    }
}
