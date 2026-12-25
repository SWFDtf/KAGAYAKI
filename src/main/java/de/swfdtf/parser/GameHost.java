package de.swfdtf.parser;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.game.Await;
import de.swfdtf.game.Game;
import de.swfdtf.game.GameAudio;
import de.swfdtf.game.GameCanvas;
import de.swfdtf.game.GameLog;
import de.swfdtf.game.GameScene;
import de.swfdtf.game.GameStage;
import de.swfdtf.game.GameVars;
import de.swfdtf.graphics.stage3d.Stage3D;
import de.swfdtf.graphics.stage3d.Stage3DSimulation;
import de.swfdtf.state.SaveValueCodec;
import de.swfdtf.state.StateStore;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Laufzeitseite der eigenen Java-Klassen eines {@link ScriptRuntime}: die eine Instanz je Klasse, die Engine aus
 * ihrer Sicht ({@link Game}), Ereignisse, {@code @Save}-Werte und vorgemerkte Spruenge.
 */
final class GameHost implements Game, ConditionEvaluator.ScriptObjects {

    /** Variable, unter der die {@code @Save}-Werte im Spielstand und im Rollback liegen. */
    static final String SAVE_KEY = "__java.save";

    private static final long SLOW_CALL_NANOS = 100_000_000L;

    /** Klassenname in einem Ausdruck. */
    record TypeRef(GameClass type) {
        @Override
        public String toString() {
            return type.name();
        }
    }

    /** Vorgemerkter Unterprogrammaufruf. */
    record Call(String label, Consumer<Object> onReturn) {
    }

    /** Offenes {@code await}: Ergebnis und die wartende Anweisung. */
    record Pending(Await<?> await, VJavaAst.Statement statement) {
    }

    /** Was nach der Rueckkehr aus einem {@link #call} zu tun ist. */
    private record Return(Consumer<Object> onReturn, Pending pending) {
    }

    private record Task(double[] remaining, Runnable body) {
    }

    private final ScriptRuntime runtime;
    private final EngineAPI engine;
    private final StateStore state;

    private GameCode code;
    /** Aeltere Fassungen nach einem Hot-Reload, damit alte Rollback-Punkte umgewandelt werden koennen. */
    private final List<GameCode> retired = new ArrayList<>();
    private final Map<GameClass, Object> singletons = new LinkedHashMap<>();
    private final Map<ScriptRuntime.StackFrame, Return> returns = new IdentityHashMap<>();
    private final List<Task> tasks = new ArrayList<>();
    private final Set<String> reported = new HashSet<>();
    private String pendingJump;
    private Call pendingCall;
    private Pending pending;
    private Consumer<String> errorListener = message -> { };

    private final GameVars vars = new Vars();
    private final GameScene scene = new Scene();
    private final GameAudio audio = new Audio();
    private final GameStage stage = new Stage();
    private final GameLog log = new Log();

    GameHost(ScriptRuntime runtime, EngineAPI engine, StateStore state) {
        this.runtime = runtime;
        this.engine = engine;
        this.state = state;
    }

    GameCode code() {
        return code;
    }

    void setErrorListener(Consumer<String> listener) {
        this.errorListener = listener != null ? listener : message -> { };
    }

    /** Setzt die Klassen; vorhandene {@code @Save}-Werte bleiben. */
    void setCode(GameCode next) {
        if (next == code) {
            return;
        }
        if (code != null) {
            flush();
            retired.add(code);
            // Offene await, Aufgaben und Rueckrufe gehoeren zum alten Code.
            clearControl();
        }
        code = next;
        singletons.clear();
        reported.clear();
        ConditionEvaluator.bind(state, next != null ? this : null);
        if (next != null) {
            next.onProblem(this::report);
            if (next.fullAccess()) {
                engine.logWarn("Dieses Projekt hat vollen Java-Zugriff (project.vjava.json \"java\": fullAccess): "
                        + "seine .java-Dateien duerfen Dateien, Netz und Programme benutzen.");
            }
            restore();
        }
    }

    /** Neues Spiel: alle Objekte, Aufgaben und Werte verwerfen. */
    void reset() {
        singletons.clear();
        reported.clear();
        clearControl();
        state.remove(SAVE_KEY);
    }

    /** Laden: Objekte neu anlegen, danach {@link #restore}. */
    void forget() {
        singletons.clear();
        clearControl();
    }

    void clearControl() {
        returns.clear();
        tasks.clear();
        pending = null;
        pendingJump = null;
        pendingCall = null;
    }

    // ---- Speichern und Zurueckrollen ----

    /** Schreibt die {@code @Save}-Werte in die Variablen, die der Spielstand und der Rollback sichern. */
    void flush() {
        if (code == null) {
            return;
        }
        Map<String, Object> saved = new LinkedHashMap<>();
        for (GameClass type : code.classes()) {
            // Ohne parameterlosen Konstruktor gibt es kein festes Objekt, also auch keine eigenen Werte.
            if (type.hasSaveFields() && (singletons.containsKey(type) || type.hasEmptyConstructor())) {
                try {
                    Object instance = singleton(type);
                    saved.put(type.binaryName(), type.state(instance, false));
                } catch (RuntimeException e) {
                    report(e);
                }
            }
        }
        if (!saved.isEmpty()) {
            try {
                state.set(SAVE_KEY, GameSaveCodec.encode(saved));
            } catch (RuntimeException e) {
                report(e);
            }
        }
    }

    /** Uebernimmt die gesicherten Werte und wandelt Objekte aelterer Fassungen um. */
    void restore() {
        if (code == null) {
            return;
        }
        for (String key : List.copyOf(state.keys())) {
            Object value = state.get(key);
            if (outdated(value)) {
                try {
                    state.set(key, GameSaveCodec.convert(code, value));
                } catch (RuntimeException e) {
                    report(e);
                }
            }
        }
        if (!(state.get(SAVE_KEY) instanceof String json)) {
            return;
        }
        Object decoded;
        try {
            decoded = GameSaveCodec.decode(code, json);
        } catch (RuntimeException e) {
            report(e);
            return;
        }
        if (decoded instanceof Map<?, ?> saved) {
            for (Map.Entry<?, ?> entry : saved.entrySet()) {
                GameClass type = code.byName(String.valueOf(entry.getKey()));
                if (type == null || !(entry.getValue() instanceof Map<?, ?> fields)) {
                    continue;
                }
                Map<String, Object> values = new LinkedHashMap<>();
                fields.forEach((k, v) -> values.put(String.valueOf(k), v));
                try {
                    type.apply(singleton(type), values);
                } catch (RuntimeException e) {
                    report(e);
                }
            }
        }
    }

    private boolean outdated(Object value) {
        if (value instanceof java.util.Collection<?> list) {
            return list.stream().anyMatch(this::outdated);
        }
        if (value instanceof Map<?, ?> map) {
            return map.values().stream().anyMatch(this::outdated);
        }
        if (value == null) {
            return false;
        }
        Class<?> type = value instanceof Enum<?> constant ? constant.getDeclaringClass() : value.getClass();
        return code.classOf(type) == null && SaveValueCodec.isProjectValue(value);
    }

    ClassLoader saveLoader(ClassLoader parent) {
        return code != null ? GameSaveCodec.loader(code, parent) : parent;
    }

    // ---- Ereignisse ----

    private void fire(GameClass.Kind kind, String value, Object argument) {
        if (code == null) {
            return;
        }
        for (GameClass type : code.classes()) {
            for (GameClass.Hook hook : type.hooks()) {
                if (hook.kind() == kind && (value == null || hook.value().equals(value)
                        || kind == GameClass.Kind.LABEL && hook.value().isEmpty())) {
                    run(type, hook, argument);
                }
            }
        }
    }

    private void run(GameClass type, GameClass.Hook hook, Object argument) {
        try {
            Object instance = singleton(type);
            timed(type.name() + " " + hook.kind(), () -> {
                type.fire(instance, hook, argument, this);
                return null;
            });
        } catch (GameFault e) {
            // Bereits gemeldet.
        } catch (RuntimeException e) {
            report(e);
        }
    }

    void onLabel(String label) {
        fire(GameClass.Kind.LABEL, label, label);
    }

    void onSave() {
        fire(GameClass.Kind.SAVE, null, null);
    }

    void onLoad() {
        fire(GameClass.Kind.LOAD, null, null);
    }

    void click(String id) {
        fire(GameClass.Kind.CLICK, id, null);
    }

    void zone(String id) {
        fire(GameClass.Kind.ZONE, id, null);
    }

    /** Ids mit {@code @OnClick}; sie sind auch ohne {@code onclick} anklickbar. */
    Set<String> clickIds() {
        Set<String> ids = new HashSet<>();
        if (code != null) {
            for (GameClass type : code.classes()) {
                type.hooks().stream().filter(h -> h.kind() == GameClass.Kind.CLICK).forEach(h -> ids.add(h.value()));
            }
        }
        return ids;
    }

    /** Ein Simulationsschritt: {@code @EveryFrame} und faellige {@link #after}-Aufgaben. */
    void frame(double seconds) {
        if (code == null) {
            return;
        }
        fire(GameClass.Kind.FRAME, null, seconds);
        List<Runnable> due = new ArrayList<>();
        tasks.removeIf(task -> {
            task.remaining()[0] -= seconds;
            if (task.remaining()[0] <= 0) {
                due.add(task.body());
                return true;
            }
            return false;
        });
        due.forEach(this::runSafely);
    }

    List<ScriptRuntime.Drawer> drawers() {
        List<ScriptRuntime.Drawer> drawers = new ArrayList<>();
        if (code != null) {
            for (GameClass type : code.classes()) {
                for (GameClass.Hook hook : type.hooks()) {
                    if (hook.kind() == GameClass.Kind.DRAW) {
                        drawers.add(new ScriptRuntime.Drawer(hook.value(),
                                (GameCanvas canvas) -> run(type, hook, canvas)));
                    }
                }
            }
        }
        return drawers;
    }

    private void runSafely(Runnable body) {
        try {
            body.run();
        } catch (GameFault e) {
            // Bereits gemeldet.
        } catch (RuntimeException | StackOverflowError e) {
            report(e);
        }
    }

    // ---- Vorgemerkte Ablaufaenderungen ----

    String takeJump() {
        String jump = pendingJump;
        pendingJump = null;
        return jump;
    }

    Call takeCall() {
        Call call = pendingCall;
        pendingCall = null;
        return call;
    }

    Pending pending() {
        return pending;
    }

    void setPending(Pending value) {
        pending = value;
    }

    /** Merkt sich zum Aufrufrahmen, was bei der Rueckkehr passiert. */
    void entered(ScriptRuntime.StackFrame frame, Consumer<Object> onReturn, Pending waiting) {
        returns.put(frame, new Return(onReturn, waiting));
    }

    void returned(ScriptRuntime.StackFrame frame) {
        Return target = returns.remove(frame);
        if (target != null) {
            pending = target.pending();
            runSafely(() -> target.onReturn().accept(state.get("_return")));
        }
    }

    void forgetReturns() {
        returns.clear();
    }

    // ---- Ausdruecke ----

    @Override
    public Object resolve(String name) {
        GameClass type = code != null ? code.imported(name) : null;
        return type != null ? new TypeRef(type) : null;
    }

    @Override
    public boolean owns(Object target) {
        return target instanceof TypeRef || classOf(target) != null;
    }

    private GameClass classOf(Object target) {
        if (code == null || target == null) {
            return null;
        }
        return code.classOf(target instanceof Enum<?> constant ? constant.getDeclaringClass() : target.getClass());
    }

    @Override
    public Object call(Object target, String method, List<Object> args) {
        if (target instanceof TypeRef ref) {
            GameClass type = ref.type();
            Object instance = type.isStatic(method) ? null : singleton(type);
            return timed(type.name() + "." + method, () -> type.call(instance, method, args, this));
        }
        GameClass type = classOf(target);
        return timed(type.name() + "." + method, () -> type.call(target, method, args, this));
    }

    @Override
    public Object member(Object target, String member) {
        if (target instanceof TypeRef ref) {
            GameClass type = ref.type();
            Object instance = type.type().isEnum() || type.isStatic(member) ? null : singleton(type);
            return timed(type.name() + "." + member, () -> type.member(instance, member, this));
        }
        GameClass type = classOf(target);
        return timed(type.name() + "." + member, () -> type.member(target, member, this));
    }

    @Override
    public Object construct(String name, List<Object> args) {
        GameClass type = code.imported(name);
        return timed("new " + name, () -> type.create(args, this));
    }

    private Object singleton(GameClass type) {
        Object instance = singletons.get(type);
        if (instance == null) {
            instance = timed("new " + type.name(), () -> type.create(List.of(), this));
            singletons.put(type, instance);
        }
        return instance;
    }

    private <T> T timed(String what, Supplier<T> call) {
        long start = System.nanoTime();
        try {
            return call.get();
        } catch (GameFault e) {
            report(e.getCause());
            throw e;
        } finally {
            long nanos = System.nanoTime() - start;
            if (nanos > SLOW_CALL_NANOS && reported.add("slow " + what)) {
                engine.logWarn("Java-Aufruf " + what + " dauerte " + nanos / 1_000_000 + " ms und haelt das Spiel an");
            }
        }
    }

    /** Meldet einen Fehler aus Java mit Datei und Zeile, jede Stelle einmal. */
    void report(Throwable error) {
        String location = "";
        if (code != null) {
            for (StackTraceElement element : error.getStackTrace()) {
                String source = code.sourceOf(element.getClassName());
                if (source != null) {
                    location = source + ":" + element.getLineNumber() + ": ";
                    break;
                }
            }
        }
        String message = "Java-Fehler " + location + error;
        if (reported.add(message)) {
            engine.logError(message, error);
            errorListener.accept(message);
        }
    }

    // ---- Game ----

    @Override
    public GameVars vars() {
        return vars;
    }

    @Override
    public GameScene scene() {
        return scene;
    }

    @Override
    public GameAudio audio() {
        return audio;
    }

    @Override
    public GameStage stage3d() {
        return stage;
    }

    @Override
    public GameLog log() {
        return log;
    }

    @Override
    public void jump(String label) {
        pendingJump = java.util.Objects.requireNonNull(label, "label");
        pendingCall = null;
    }

    @Override
    public void call(String label, Consumer<Object> onReturn) {
        pendingCall = new Call(java.util.Objects.requireNonNull(label, "label"),
                java.util.Objects.requireNonNull(onReturn, "onReturn"));
    }

    @Override
    public void after(double seconds, Runnable task) {
        tasks.add(new Task(new double[] {seconds}, java.util.Objects.requireNonNull(task, "task")));
    }

    private final class Vars implements GameVars {
        @Override
        public Object get(String name) {
            return state.get(name);
        }

        @Override
        public void set(String name, Object value) {
            if (value == null) {
                state.remove(name);
            } else {
                state.set(name, value);
            }
        }
    }

    private final class Scene implements GameScene {
        @Override
        public void background(String image) {
            runtime.getSceneController().setScene(image, null);
        }

        @Override
        public void show(String image, double x, double y) {
            String trimmed = image.trim();
            int space = trimmed.indexOf(' ');
            runtime.getSceneController().spawnSprite(space < 0 ? trimmed : trimmed.substring(0, space), trimmed,
                    (float) x, (float) y);
        }

        @Override
        public void hide(String tag) {
            runtime.getSceneController().hideSprite(tag, null);
        }
    }

    private final class Audio implements GameAudio {
        @Override
        public void music(String file) {
            runtime.gameAudio("play", "music", file, true);
        }

        @Override
        public void stopMusic() {
            runtime.gameAudio("stop", "music", null, false);
        }

        @Override
        public void sound(String file) {
            runtime.gameAudio("play", "sound", file, false);
        }
    }

    private final class Stage implements GameStage {
        @Override
        public void spawn(String model, String id, double x, double y, double z) {
            runtime.getStage3d().spawn(id, model, (float) x, (float) y, (float) z);
        }

        @Override
        public void despawn(String id) {
            runtime.getStage3d().remove(id);
        }

        @Override
        public void move(String id, double x, double y, double z) {
            Stage3D.Instance instance = runtime.getStage3d().instance(id);
            if (instance != null) {
                instance.position().set((float) x, (float) y, (float) z);
            }
        }

        @Override
        public double[] position(String id) {
            Stage3D world = runtime.getStage3d();
            if ("camera".equals(id)) {
                var camera = world.cameraPosition();
                return new double[] {camera.x, camera.y, camera.z};
            }
            Stage3D.Instance instance = world.instance("player".equals(id) ? Stage3DSimulation.PLAYER : id);
            if (instance == null) {
                return null;
            }
            var position = instance.position();
            return new double[] {position.x, position.y, position.z};
        }
    }

    private final class Log implements GameLog {
        @Override
        public void info(String message) {
            engine.logInfo(message);
        }

        @Override
        public void warn(String message) {
            engine.logWarn(message);
        }
    }
}
