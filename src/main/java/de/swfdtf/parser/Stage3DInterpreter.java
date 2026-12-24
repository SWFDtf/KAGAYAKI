package de.swfdtf.parser;

import de.swfdtf.graphics.stage3d.Stage3D;
import de.swfdtf.graphics.stage3d.Stage3DAnimator;
import de.swfdtf.graphics.stage3d.Stage3DBuiltins;
import de.swfdtf.graphics.stage3d.Stage3DInput;
import de.swfdtf.graphics.stage3d.Stage3DMeshes;
import de.swfdtf.graphics.stage3d.Stage3DSettings;
import de.swfdtf.graphics.stage3d.Stage3DSimulation;
import de.swfdtf.graphics.stage3d.Stage3DSnapshot;
import de.swfdtf.graphics.stage3d.Stage3DViews;
import de.swfdtf.state.StateStore;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

/**
 * Fuehrt die 3D-Anweisungen auf der {@link Stage3D} aus. Unbekannte Objekte, Raeume und ids sind Fehler mit
 * Datei und Zeile.
 */
final class Stage3DInterpreter {

    private final Stage3D stage;
    private final Stage3DAnimator animator;
    private final Stage3DSimulation simulation;
    private Stage3DInput input = Stage3DInput.NONE;
    private boolean paused;
    private final StateStore state;
    private final Function<String, Object> evaluator;
    private final Map<String, VJavaAst.Room3DDecl> rooms = new LinkedHashMap<>();
    /** Namen, die irgendwo im Projekt ein Objekt bezeichnen; ein Zugriff ohne platziertes Objekt ist ein Fehler. */
    private final Set<String> ids = new HashSet<>();

    Stage3DInterpreter(Stage3D stage, StateStore state, Function<String, Object> evaluator, Stage3DMeshes meshes) {
        this.stage = stage;
        this.animator = new Stage3DAnimator(stage);
        this.simulation = new Stage3DSimulation(stage);
        this.simulation.setMeshes(meshes);
        this.state = state;
        this.evaluator = evaluator;
    }

    /** Registriert Vorlagen und Raeume des Projekts. */
    void define(VJavaAst.ProjectAst project) {
        rooms.clear();
        ids.clear();
        project.labels().values().forEach(label -> collectIds(label.statements()));
        Stage3DBuiltins.define(stage);
        simulation.configure(Stage3DSettings.from(project.configValues()));
        for (VJavaAst.Declaration3D declaration : project.declarations3d()) {
            if (declaration instanceof VJavaAst.Object3DDecl object) {
                stage.define(object.object());
            } else if (declaration instanceof VJavaAst.Room3DDecl room) {
                rooms.put(room.name(), room);
                ids.add(room.name());
                collectIds(room.statements());
                if (room.floor() != null) {
                    stage.define(room.floor());
                }
            }
        }
    }

    private void collectIds(List<VJavaAst.Statement> statements) {
        for (VJavaAst.Statement statement : statements) {
            if (statement instanceof VJavaAst.Spawn3DStatement spawn) {
                ids.add(spawn.id());
            } else if (statement instanceof VJavaAst.Explore3DStatement) {
                // Die Figur entsteht beim ersten Erkunden, ein Zugriff davor ist ein Fehler.
                ids.add(Stage3DSimulation.PLAYER);
            }
            ScriptRuntime.childBlocks(statement).forEach(this::collectIds);
        }
    }

    /** Siehe {@link ScriptRuntime#reapplyRooms3d}. */
    void reapply(Stage3DInterpreter previous) {
        // scene3d leert die Buehne, also ist hoechstens ein Raum gezeigt. Zeilennummern zaehlen zum Vergleich,
        // deshalb gelten auch unveraenderte Raeume derselben Datei als geaendert.
        for (VJavaAst.Room3DDecl old : previous.rooms.values()) {
            if (shown(old)) {
                VJavaAst.Room3DDecl room = rooms.get(old.name());
                if (room != null && !room.equals(old)) {
                    rebuild(old, room);
                }
                return;
            }
        }
    }

    /** Am Boden erkannt; ohne Boden daran, dass alle eigenen Objekte mit ihrer Vorlage dastehen. */
    private boolean shown(VJavaAst.Room3DDecl room) {
        if (room.floor() != null) {
            return placedAs(room.name(), room.floor().name());
        }
        List<VJavaAst.Spawn3DStatement> spawns = spawns(room);
        return !spawns.isEmpty() && spawns.stream().allMatch(s -> placedAs(s.id(), s.meshAsset()));
    }

    private boolean placedAs(String id, String object) {
        Stage3D.Instance instance = stage.instance(id);
        return instance != null && instance.object().equals(object);
    }

    private static List<VJavaAst.Spawn3DStatement> spawns(VJavaAst.Room3DDecl room) {
        return room.statements().stream().filter(VJavaAst.Spawn3DStatement.class::isInstance)
                .map(VJavaAst.Spawn3DStatement.class::cast).toList();
    }

    private void rebuild(VJavaAst.Room3DDecl old, VJavaAst.Room3DDecl room) {
        boolean active = stage.active();
        List<String> ids3d = new ArrayList<>(spawns(old).stream().map(VJavaAst.Spawn3DStatement::id).toList());
        if (old.floor() != null) {
            ids3d.add(old.name());
        }
        ids3d.forEach(id -> {
            animator.cancel(id);
            stage.remove(id);
        });
        resetSettings(old);
        if (room.floor() != null) {
            stage.spawn(room.name(), room.floor().name(), 0, 0, 0);
        }
        room.statements().stream().filter(s -> !(s instanceof VJavaAst.Camera3DStatement)).forEach(this::execute);
        stage.setActive(active);
    }

    /** Nimmt zurueck, was der alte Raum an Licht und Umgebung gesetzt hat; der neue setzt seines danach. */
    private void resetSettings(VJavaAst.Room3DDecl old) {
        Stage3D initial = new Stage3D();
        for (VJavaAst.Statement s : old.statements()) {
            if (s instanceof VJavaAst.Light3DStatement light) {
                stage.removeLight(light.id());
            } else if (s instanceof VJavaAst.Fog3DStatement) {
                stage.setFog(initial.fogHex(), initial.fogDensity());
            } else if (s instanceof VJavaAst.Sun3DStatement) {
                stage.setSun(initial.sun());
                stage.setAmbientHex(initial.ambientHex());
            } else if (s instanceof VJavaAst.Sky3DStatement) {
                stage.setSky(initial.skyHex(), initial.skyTexture());
            } else if (s instanceof VJavaAst.Bloom3DStatement) {
                stage.setBloom(initial.bloom());
            }
        }
    }

    void update(double seconds) {
        animator.update((float) seconds);
    }

    void reset() {
        animator.reset();
        simulation.reset();
    }

    Stage3DSnapshot capture() {
        return simulation.capture(animator.capture());
    }

    Stage3DSimulation simulation() {
        return simulation;
    }

    void input(Stage3DInput value, boolean menuOpen) {
        input = value;
        paused = menuOpen;
    }

    /**
     * Rechnet Figur, Physik und Zonen weiter.
     *
     * @param walking Steuerung erlaubt
     * @return Sprungziel oder {@code null}
     */
    String simulate(double seconds, boolean walking) {
        if (paused) {
            simulation.releasePointers();
            return null;
        }
        Object speed = state.get("scene3d.wasd.speed");
        simulation.setSpeed(speed instanceof Number n ? n.floatValue() : 0);
        String label = simulation.update((float) seconds, walking, input);
        input = Stage3DInput.NONE;
        return label;
    }

    void restore(Stage3DSnapshot snapshot) {
        if (snapshot == null || snapshot.camera() == null || snapshot.sun() == null) {
            animator.reset();
            simulation.reset();
        } else {
            animator.restore(snapshot);
            simulation.restore(snapshot.world());
        }
    }

    /** Namensaufloesung fuer Ausdruecke, nachdem keine Variable passt. */
    Object lookup(String name, VJavaAst.Statement at) {
        Stage3D.Instance instance = stage.instance(name);
        if (instance != null) {
            return Stage3DViews.of(instance);
        }
        if (ids.contains(name)) {
            throw fail("Unknown 3D id '" + name + "' (not placed)",
                    at != null ? at.sourceFile() : "?", at != null ? at.lineNumber() : 0);
        }
        return null;
    }

    /**
     * Fuehrt eine 3D-Anweisung aus.
     *
     * @return {@code false}, wenn {@code stmt} keine ist
     */
    boolean execute(VJavaAst.Statement stmt) {
        if (stmt instanceof VJavaAst.Scene3DStatement s) {
            enter(s);
        } else if (stmt instanceof VJavaAst.Spawn3DStatement s) {
            spawn(s);
        } else if (stmt instanceof VJavaAst.Despawn3DStatement s) {
            require(s.id(), s.sourceFile(), s.lineNumber());
            animator.cancel(s.id());
            stage.remove(s.id());
        } else if (stmt instanceof VJavaAst.Set3DStatement s) {
            set(s);
        } else if (stmt instanceof VJavaAst.Camera3DStatement s) {
            camera(s);
        } else if (stmt instanceof VJavaAst.Fog3DStatement s) {
            stage.setFog(color(s.colorHex(), s.sourceFile(), s.lineNumber()),
                    number(s.density(), s.sourceFile(), s.lineNumber()));
        } else if (stmt instanceof VJavaAst.Material3DStatement s) {
            Stage3D.Instance instance = require(s.targetId(), s.sourceFile(), s.lineNumber());
            animator.cancel(s.targetId(), "color");
            instance.setColorHex(color(s.tintHex(), s.sourceFile(), s.lineNumber()));
        } else if (stmt instanceof VJavaAst.Light3DStatement s) {
            light(s);
        } else if (stmt instanceof VJavaAst.Sun3DStatement s) {
            sun(s);
        } else if (stmt instanceof VJavaAst.Sky3DStatement s) {
            stage.setSky(s.color() != null ? color(s.color(), s.sourceFile(), s.lineNumber()) : stage.skyHex(),
                    s.texture());
        } else if (stmt instanceof VJavaAst.Bloom3DStatement s) {
            stage.setBloom(s.enabled());
        } else if (stmt instanceof VJavaAst.Hide3DStatement) {
            stage.setActive(false);
        } else if (stmt instanceof VJavaAst.Explore3DStatement s) {
            if ("off".equals(s.mode())) {
                simulation.stop();
            } else {
                animator.cancel(Stage3DAnimator.CAMERA);
                simulation.explore(s.mode());
            }
        } else if (stmt instanceof VJavaAst.Zone3DStatement s) {
            zone(s);
        } else {
            return false;
        }
        return true;
    }

    /**
     * Behandelt {@code $ <id>.<eigenschaft> = wert}. Variablen gleichen Namens haben Vorrang.
     *
     * @return {@code false}, wenn {@code name} kein Objekt meint
     */
    boolean assign(String name, Object value, String file, int line) {
        int dot = name.indexOf('.');
        if (dot <= 0 || state.has(name.substring(0, dot))) {
            return false;
        }
        String id = name.substring(0, dot);
        Stage3D.Instance instance = stage.instance(id);
        if (instance == null) {
            if (ids.contains(id)) {
                throw fail("Unknown 3D id '" + id + "' (not placed)", file, line);
            }
            return false;
        }
        String property = name.substring(dot + 1);
        switch (property) {
            case "x", "position.x" -> move(instance, "position", 0, value, file, line);
            case "y", "position.y" -> move(instance, "position", 1, value, file, line);
            case "z", "position.z" -> move(instance, "position", 2, value, file, line);
            case "rotation.x" -> move(instance, "rotation", 0, value, file, line);
            case "rotation.y" -> move(instance, "rotation", 1, value, file, line);
            case "rotation.z" -> move(instance, "rotation", 2, value, file, line);
            case "scale" -> {
                animator.cancel(id, "scale");
                instance.setScale(finite(value, name, file, line));
            }
            case "visible" -> instance.setVisible(truth(value, name, file, line));
            case "color" -> {
                animator.cancel(id, "color");
                instance.setColorHex(hex(String.valueOf(value), file, line));
            }
            case "animation" -> instance.setAnimation(String.valueOf(value), 0);
            default -> throw fail("Unknown 3D property '" + property + "' of '" + id + "'", file, line);
        }
        return true;
    }

    private void move(Stage3D.Instance instance, String property, int axis, Object value, String file, int line) {
        animator.cancel(instance.id(), property);
        var vector = "position".equals(property) ? instance.position() : instance.rotation();
        vector.setComponent(axis, finite(value, property, file, line));
    }

    private void enter(VJavaAst.Scene3DStatement s) {
        String name = s.prefabOrAsset();
        VJavaAst.Room3DDecl room = rooms.get(name);
        boolean builtin = Stage3DBuiltins.ROOMS.contains(name);
        if (room == null && !builtin) {
            template(name, "3D room", s.sourceFile(), s.lineNumber());
        }
        animator.reset();
        simulation.roomChanged(room == null && !builtin ? name : "");
        stage.setActive(true);
        if (room != null) {
            if (room.floor() != null) {
                stage.spawn(name, room.floor().name(), 0, 0, 0);
            }
            room.statements().forEach(this::execute);
        } else if (builtin) {
            Stage3DBuiltins.build(stage, name);
        } else {
            stage.spawn(name, name, 0, 0, 0);
        }
    }

    private void template(String name, String kind, String file, int line) {
        if (stage.object(name) != null) {
            return;
        }
        if (!Stage3DBuiltins.isMeshPath(name)) {
            throw fail("Unknown " + kind + " '" + name + "'", file, line);
        }
        stage.define(Stage3DBuiltins.mesh(name));
    }

    private void spawn(VJavaAst.Spawn3DStatement s) {
        float x = number(s.x(), s.sourceFile(), s.lineNumber());
        float y = number(s.y(), s.sourceFile(), s.lineNumber());
        float z = number(s.z(), s.sourceFile(), s.lineNumber());
        template(s.meshAsset(), "3D object", s.sourceFile(), s.lineNumber());
        animator.cancel(s.id());
        stage.spawn(s.id(), s.meshAsset(), x, y, z);
    }

    private void set(VJavaAst.Set3DStatement s) {
        String file = s.sourceFile();
        int line = s.lineNumber();
        Stage3D.Instance instance = require(s.id(), file, line);
        float seconds = number(s.duration(), file, line);
        String first = s.values().get(0);
        switch (s.property()) {
            case "visible" -> instance.setVisible(truth(value(first, file, line), first, file, line));
            case "animation" -> instance.setAnimation(animation(first, file, line), 0);
            case "color" -> animator.animate(s.id(), "color",
                    Stage3DAnimator.rgb(color(first, file, line)), seconds);
            default -> animator.animate(s.id(), s.property(), numbers(s.values(), file, line), seconds);
        }
    }

    private void camera(VJavaAst.Camera3DStatement s) {
        List<Float> target = numbers(List.of(s.x(), s.y(), s.z()), s.sourceFile(), s.lineNumber());
        animator.animate(Stage3DAnimator.CAMERA, "move".equals(s.mode()) ? "position" : "look", target,
                number(s.duration(), s.sourceFile(), s.lineNumber()));
    }

    private void light(VJavaAst.Light3DStatement s) {
        String file = s.sourceFile();
        int line = s.lineNumber();
        if (s.position().isEmpty()) {
            if (!stage.removeLight(s.id())) {
                throw fail("Unknown light3d id '" + s.id() + "'", file, line);
            }
            return;
        }
        List<Float> p = numbers(s.position(), file, line);
        stage.setLight(new Stage3D.PointLight(s.id(), p.get(0), p.get(1), p.get(2), color(s.color(), file, line),
                number(s.strength(), file, line), number(s.range(), file, line)));
    }

    private void sun(VJavaAst.Sun3DStatement s) {
        String file = s.sourceFile();
        int line = s.lineNumber();
        Stage3D.Sun old = stage.sun();
        List<Float> d = s.direction().isEmpty() ? List.of(old.dirX(), old.dirY(), old.dirZ())
                : numbers(s.direction(), file, line);
        stage.setSun(new Stage3D.Sun(d.get(0), d.get(1), d.get(2),
                s.color() != null ? color(s.color(), file, line) : old.colorHex(),
                s.strength() != null ? number(s.strength(), file, line) : old.strength(),
                s.shadows() != null ? s.shadows() : old.shadows()));
        if (s.ambient() != null) {
            stage.setAmbientHex(color(s.ambient(), file, line));
        }
    }

    private void zone(VJavaAst.Zone3DStatement s) {
        if (s.box().isEmpty()) {
            if (!simulation.removeZone(s.id())) {
                throw fail("Unknown zone3d id '" + s.id() + "'", s.sourceFile(), s.lineNumber());
            }
            return;
        }
        List<Float> b = numbers(s.box(), s.sourceFile(), s.lineNumber());
        simulation.zone(new Stage3DSnapshot.Zone(s.id(), b.get(0), b.get(1), b.get(2), b.get(3), b.get(4), b.get(5),
                s.targetLabel()));
    }

    private Stage3D.Instance require(String id, String file, int line) {
        Stage3D.Instance instance = stage.instance(id);
        if (instance == null) {
            throw fail("Unknown 3D id '" + id + "'", file, line);
        }
        return instance;
    }

    private Object value(String expression, String file, int line) {
        try {
            return evaluator.apply(expression);
        } catch (RuntimeException ex) {
            throw new ScriptExecutionException("Invalid 3D value '" + expression + "': " + ex.getMessage()
                    + " at " + file + ":" + line, ex);
        }
    }

    private float number(String expression, String file, int line) {
        return finite(value(expression, file, line), expression, file, line);
    }

    private List<Float> numbers(List<String> expressions, String file, int line) {
        List<Float> result = new ArrayList<>(expressions.size());
        expressions.forEach(e -> result.add(number(e, file, line)));
        return result;
    }

    private static float finite(Object value, String what, String file, int line) {
        if (value instanceof Number n && Float.isFinite(n.floatValue())) {
            return n.floatValue();
        }
        throw fail("Expected a number for '" + what + "', got " + value, file, line);
    }

    private static boolean truth(Object value, String what, String file, int line) {
        if (value instanceof Boolean || value instanceof Number) {
            return ConditionEvaluator.isTruthy(value);
        }
        throw fail("Expected true or false for '" + what + "', got " + value, file, line);
    }

    /** {@code #rrggbb} woertlich, sonst Ausdruck. */
    private String color(String word, String file, int line) {
        return hex(word.startsWith("#") ? word : String.valueOf(value(word, file, line)), file, line);
    }

    private static String hex(String color, String file, int line) {
        if (!color.matches("#[0-9a-fA-F]{6}")) {
            throw fail("Expected colour '#rrggbb', got '" + color + "'", file, line);
        }
        return color;
    }

    /** Variable oder Ausdruck in Anfuehrungszeichen, sonst der Name selbst. */
    private String animation(String word, String file, int line) {
        String name = VJavaStage3DDslParser.unquote(word);
        if (name.equals(word) && state.has(word)) {
            return String.valueOf(value(word, file, line));
        }
        return name;
    }

    private static ScriptExecutionException fail(String message, String file, int line) {
        return new ScriptExecutionException(message + " at " + file + ":" + line);
    }
}
