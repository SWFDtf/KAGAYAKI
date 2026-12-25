package de.swfdtf.web;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.state.SaveValueCodec;
import de.swfdtf.state.SimplePersistentAccess;
import de.swfdtf.state.SimpleStateStore;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Laufzeit mit Rollback (Variablen, Skriptposition, 2D- und 3D-Buehne). Der Desktop-Weg
 * ({@code RevertableStateStore}) klont per Serialisierung und Reflexion, die TeaVM nicht bietet; hier werden Listen,
 * Mengen und Abbildungen kopiert, Objekte aus {@code .java}-Dateien ebenso.
 * Objekte aus Java-Blöcken bleiben geteilt.
 */
final class WebRollback {

    private static final int DEPTH = 200;

    private record Checkpoint(ScriptRuntime.ExecutionSnapshot execution, Map<String, Object> variables,
                              boolean barrier) {
    }

    private final Deque<Checkpoint> checkpoints = new ArrayDeque<>();
    private final SimpleStateStore store = new SimpleStateStore();
    private final ScriptRuntime runtime;

    WebRollback(VJavaAst.ProjectAst project, EngineAPI engine) {
        runtime = new ScriptRuntime(project, engine, store, new SimplePersistentAccess(),
                new SceneController(new SceneGraph()));
        runtime.setCheckpointListener(this::record);
    }

    ScriptRuntime runtime() {
        return runtime;
    }

    private void record() {
        checkpoints.addLast(new Checkpoint(runtime.snapshotExecution(), copy(store.snapshotMap()),
                store.isRollbackBlocked()));
        store.resetRollbackBlock();
        if (checkpoints.size() > DEPTH) {
            checkpoints.removeFirst();
        }
    }

    /** Ein Schritt zurueck; {@code false} am Anfang oder hinter {@code block_rollback}. */
    boolean back() {
        if (checkpoints.size() < 2 || store.isRollbackBlocked() || checkpoints.peekLast().barrier()) {
            return false;
        }
        checkpoints.removeLast();
        Checkpoint target = checkpoints.peekLast();
        store.restoreMap(copy(target.variables()));
        runtime.restoreExecution(target.execution());
        return true;
    }

    /** Nach dem Laden fuehrt nichts in den alten Verlauf zurueck; der geladene Stand ist der erste Punkt. */
    void restart() {
        checkpoints.clear();
        store.resetRollbackBlock();
        record();
    }

    private static Map<String, Object> copy(Map<String, Object> map) {
        Map<String, Object> out = new LinkedHashMap<>();
        map.forEach((key, value) -> out.put(key, value(value)));
        return out;
    }

    private static Object value(Object value) {
        if (value instanceof List<?> list) {
            List<Object> out = new ArrayList<>(list.size());
            list.forEach(item -> out.add(value(item)));
            return out;
        }
        if (value instanceof Set<?> set) {
            Set<Object> out = new LinkedHashSet<>();
            set.forEach(item -> out.add(value(item)));
            return out;
        }
        if (value instanceof Map<?, ?> map) {
            Map<Object, Object> out = new LinkedHashMap<>();
            map.forEach((key, item) -> out.put(key, value(item)));
            return out;
        }
        // Eigene Java-Objekte wie am Desktop kopieren, sonst aendert ein spaeterer Aufruf den alten Stand.
        if (WebGameClasses.code() != null && SaveValueCodec.isProjectValue(value)) {
            // Ueber den Web-Codec: GameCode#copy braucht Reflexion.
            return WebValueCodec.decode(WebGameClasses.code(), WebValueCodec.encode(WebGameClasses.code(), value));
        }
        return value;
    }
}
