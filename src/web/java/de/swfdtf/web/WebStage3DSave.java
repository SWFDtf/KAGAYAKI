package de.swfdtf.web;

import de.swfdtf.graphics.stage3d.Stage3D;
import de.swfdtf.graphics.stage3d.Stage3DSnapshot;

import java.util.ArrayList;
import java.util.List;

/** Die Zeilen {@code 3d...} des Web-Spielstands: jeder Bestandteil von {@link Stage3DSnapshot}. */
final class WebStage3DSave {

    private final List<Stage3DSnapshot.Node> nodes = new ArrayList<>();
    private final List<Stage3D.PointLight> lights = new ArrayList<>();
    private final List<Stage3DSnapshot.Transition> transitions = new ArrayList<>();
    private final List<Stage3DSnapshot.Zone> zones = new ArrayList<>();
    private final List<String> inside = new ArrayList<>();
    private final List<Stage3DSnapshot.Body> bodies = new ArrayList<>();
    private String[] head;
    private String[] world;
    private Stage3DSnapshot.Camera camera;
    private Stage3D.Sun sun;
    private List<Float> path = List.of();
    private List<Float> home = List.of();

    static void encode(StringBuilder out, Stage3DSnapshot s) {
        if (s == null) {
            return;
        }
        row(out, "3d", s.ambientHex(), s.skyHex(), s.skyTexture(), s.fogHex(), s.fogDensity(), s.bloom(),
                s.active());
        Stage3DSnapshot.Camera c = s.camera();
        if (c != null) {
            row(out, "3d.camera", c.x(), c.y(), c.z(), c.yaw(), c.pitch(), c.fov());
        }
        Stage3D.Sun sun = s.sun();
        if (sun != null) {
            row(out, "3d.sun", sun.dirX(), sun.dirY(), sun.dirZ(), sun.colorHex(), sun.strength(), sun.shadows());
        }
        s.nodes().forEach(n -> row(out, "3d.node", n.id(), n.object(), n.x(), n.y(), n.z(), n.rx(), n.ry(), n.rz(),
                n.scale(), n.visible(), n.colorHex(), n.animation(), n.animationSeconds()));
        s.lights().forEach(l -> row(out, "3d.light", l.id(), l.x(), l.y(), l.z(), l.colorHex(), l.strength(),
                l.range()));
        s.transitions().forEach(t -> row(out, "3d.tween", t.target(), t.property(), t.duration(), t.elapsed(),
                join(t.from()), join(t.to())));
        Stage3DSnapshot.World w = s.world();
        if (w == null) {
            return;
        }
        row(out, "3d.world", w.exploring(), w.camera(), w.yaw(), w.pitch(), w.verticalSpeed(), w.accumulator(),
                w.stuck(), w.room());
        w.zones().forEach(z -> row(out, "3d.zone", z.id(), z.x(), z.y(), z.z(), z.width(), z.height(), z.depth(),
                z.label()));
        w.inside().forEach(id -> row(out, "3d.inside", id));
        row(out, "3d.path", join(w.path()));
        row(out, "3d.home", join(w.home()));
        w.bodies().forEach(b -> row(out, "3d.body", b.id(), b.vx(), b.vy(), b.vz(), b.x(), b.y(), b.z()));
    }

    /** Nimmt eine Zeile; {@code false}, wenn sie nicht zur Buehne gehoert. */
    boolean read(String[] f) {
        switch (f[0]) {
            case "3d" -> head = f;
            case "3d.camera" -> camera = new Stage3DSnapshot.Camera(num(f[1]), num(f[2]), num(f[3]), num(f[4]),
                    num(f[5]), num(f[6]));
            case "3d.sun" -> sun = new Stage3D.Sun(num(f[1]), num(f[2]), num(f[3]), f[4], num(f[5]), flag(f[6]));
            case "3d.node" -> nodes.add(new Stage3DSnapshot.Node(f[1], f[2], num(f[3]), num(f[4]), num(f[5]),
                    num(f[6]), num(f[7]), num(f[8]), num(f[9]), flag(f[10]), f[11], f[12], num(f[13])));
            case "3d.light" -> lights.add(new Stage3D.PointLight(f[1], num(f[2]), num(f[3]), num(f[4]), f[5],
                    num(f[6]), num(f[7])));
            case "3d.tween" -> transitions.add(new Stage3DSnapshot.Transition(f[1], f[2], split(f[5]), split(f[6]),
                    num(f[3]), num(f[4])));
            case "3d.world" -> world = f;
            case "3d.zone" -> zones.add(new Stage3DSnapshot.Zone(f[1], num(f[2]), num(f[3]), num(f[4]), num(f[5]),
                    num(f[6]), num(f[7]), f[8]));
            case "3d.inside" -> inside.add(f[1]);
            case "3d.path" -> path = split(f[1]);
            case "3d.home" -> home = split(f[1]);
            case "3d.body" -> bodies.add(new Stage3DSnapshot.Body(f[1], num(f[2]), num(f[3]), num(f[4]), num(f[5]),
                    num(f[6]), num(f[7])));
            default -> {
                return false;
            }
        }
        return true;
    }

    /** Der gelesene Stand; {@code null} fuer Staende ohne Buehne. */
    Stage3DSnapshot snapshot() {
        if (head == null) {
            return null;
        }
        Stage3DSnapshot.World walk = world == null ? null : new Stage3DSnapshot.World(flag(world[1]), world[2],
                num(world[3]), num(world[4]), num(world[5]), Double.parseDouble(world[6]), zones, inside, path,
                Integer.parseInt(world[7]), home, bodies, world[8]);
        return new Stage3DSnapshot(nodes, lights, camera, sun, head[1], head[2], head[3], head[4], num(head[5]),
                flag(head[6]), flag(head[7]), transitions, walk);
    }

    private static void row(StringBuilder out, String kind, Object... values) {
        String[] fields = new String[values.length];
        for (int i = 0; i < values.length; i++) {
            fields[i] = values[i] == null ? null : values[i].toString();
        }
        WebSaveCodec.line(out, kind, fields);
    }

    private static String join(List<Float> values) {
        StringBuilder out = new StringBuilder();
        for (Float value : values) {
            out.append(out.isEmpty() ? "" : ",").append(value.floatValue());
        }
        return out.toString();
    }

    private static List<Float> split(String text) {
        List<Float> out = new ArrayList<>();
        if (!text.isEmpty()) {
            for (String value : text.split(",")) {
                out.add(Float.valueOf(value));
            }
        }
        return out;
    }

    private static float num(String text) {
        return Float.parseFloat(text);
    }

    private static boolean flag(String text) {
        return Boolean.parseBoolean(text);
    }
}
