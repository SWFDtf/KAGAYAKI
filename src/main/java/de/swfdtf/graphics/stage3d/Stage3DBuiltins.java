package de.swfdtf.graphics.stage3d;

import java.util.List;
import java.util.Locale;
import java.util.Set;

/** Eingebaute Grundkoerper und Raeume ({@code scene3d courtyard}); Laufzeit und Linter teilen die Namen. */
public final class Stage3DBuiltins {

    /** Grundkoerper, die ohne {@code object3d} platziert werden koennen. */
    public static final List<String> SHAPES = List.of("cube", "sphere", "plane", "cylinder");

    /** Eingebaute Raeume. */
    public static final Set<String> ROOMS = Set.of("hall", "courtyard", "arena", "default", "empty");

    /** Vorlage der eingebauten Figur; der Renderer erzeugt sie mit den Animationen {@code idle} und {@code walk}. */
    public static final String FIGURE = "@figure";

    /** Ordner, unter denen 3D-Modelle und -Texturen relativ zum Projekt gesucht werden. */
    public static final List<String> ASSET_FOLDERS = List.of("", "assets/", "assets/images/", "assets/models/");

    private Stage3DBuiltins() {
    }

    /**
     * Ob ein Name ein Modellpfad ist.
     *
     * @param name Name aus {@code spawn3d}/{@code scene3d}
     * @return {@code true} bei Pfad oder Modell-Endung
     */
    public static boolean isMeshPath(String name) {
        String lower = name.toLowerCase(Locale.ROOT);
        return lower.indexOf('/') >= 0 || lower.endsWith(".glb") || lower.endsWith(".gltf") || lower.endsWith(".obj");
    }

    /**
     * Vorlage eines Grundkoerpers.
     *
     * @param name einer aus {@link #SHAPES}
     * @return Vorlage
     */
    public static Object3D shape(String name) {
        Object3D.Shape shape = switch (name) {
            case "sphere" -> Object3D.Shape.SPHERE;
            case "plane" -> Object3D.Shape.PLANE;
            case "cylinder" -> Object3D.Shape.CYLINDER;
            default -> Object3D.Shape.BOX;
        };
        return template(name, shape, 1, shape == Object3D.Shape.PLANE ? 0 : 1, 1, "#ffffff");
    }

    /**
     * Vorlage fuer ein Modell ohne {@code object3d}.
     *
     * @param path Asset-Pfad
     * @return Vorlage
     */
    public static Object3D mesh(String path) {
        return new Object3D(path, Object3D.Shape.MESH, path, 1, 1, 1, "", "#ffffff", 1, 1, true, false, 1, "", "");
    }

    /**
     * Vorlage der eingebauten Figur: 0,6 x 1,8 x 0,4 m, Fuesse im Ursprung, Blick nach -Z, laeuft {@code idle}.
     *
     * @return Vorlage {@link #FIGURE}
     */
    public static Object3D figure() {
        return new Object3D(FIGURE, Object3D.Shape.MESH, FIGURE, 0.6f, 1.8f, 0.4f, "", "#ffffff", 1, 1, true, false,
                70, "", "idle");
    }

    /**
     * Registriert die Vorlagen der Grundkoerper und eingebauten Raeume.
     *
     * @param stage Buehne
     */
    public static void define(Stage3D stage) {
        SHAPES.forEach(name -> stage.define(shape(name)));
        stage.define(figure());
        stage.define(template("hall#floor", Object3D.Shape.PLANE, 12, 0, 20, "#8a8078"));
        stage.define(template("hall#pillar", Object3D.Shape.CYLINDER, 0.8f, 4, 0.8f, "#c8c0b0"));
        stage.define(template("courtyard#floor", Object3D.Shape.PLANE, 16, 0, 16, "#7d8570"));
        stage.define(template("courtyard#wall", Object3D.Shape.BOX, 16, 3, 0.4f, "#9a9288"));
        stage.define(template("arena#floor", Object3D.Shape.PLANE, 30, 0, 30, "#b09a70"));
        stage.define(template("default#floor", Object3D.Shape.PLANE, 10, 0, 10, "#808080"));
    }

    /**
     * Baut einen eingebauten Raum in die geleerte Buehne. Der Boden traegt den Raumnamen als id.
     *
     * @param stage Buehne
     * @param room  einer aus {@link #ROOMS}
     */
    public static void build(Stage3D stage, String room) {
        if ("empty".equals(room)) {
            return;
        }
        stage.spawn(room, room + "#floor", 0, 0, 0);
        if ("hall".equals(room)) {
            for (int i = 0; i < 4; i++) {
                stage.spawn(room + "_pillar" + (i + 1), "hall#pillar", i % 2 == 0 ? -4 : 4, 0, i < 2 ? -6 : 2);
            }
        } else if ("courtyard".equals(room)) {
            stage.spawn(room + "_wall1", "courtyard#wall", 0, 0, -8);
            stage.spawn(room + "_wall2", "courtyard#wall", -8, 0, 0).rotation().y = 90;
            stage.spawn(room + "_wall3", "courtyard#wall", 8, 0, 0).rotation().y = 90;
        }
    }

    private static Object3D template(String name, Object3D.Shape shape, float x, float y, float z, String color) {
        return new Object3D(name, shape, "", x, y, z, "", color, 1, 1, true, false, 1, "", "");
    }
}
