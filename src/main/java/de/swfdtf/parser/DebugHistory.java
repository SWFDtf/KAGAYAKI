package de.swfdtf.parser;

import de.swfdtf.core.TimeTravelSnapshotRing;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.state.StateStore;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Zeichnet Variablen, Bühne und Ausführungsposition als Deltas im {@link TimeTravelSnapshotRing} auf und spielt
 * die inversen Deltas in den {@link ScriptRuntime} zurück ({@code #1242}).
 */
final class DebugHistory {

    private static final String VARIABLE = "v:";
    private static final String SPRITE = "s:";
    private static final String EXECUTION = "exec";
    private static final String BACKGROUND = "bg";
    private static final String ORDER = "order";
    private static final String LOOPS = "loops";
    private static final String DEBUGGER = "debugger";

    /** Hülle, damit auch Variablen mit Wert {@code null} erhalten bleiben. */
    private record Value(Object value) {
    }

    private record Background(String tag, String assetPath, Object transform, Object motion) {
    }

    private final ScriptRuntime runtime;
    private final TimeTravelSnapshotRing ring;

    DebugHistory(ScriptRuntime runtime, int capacity) {
        this.runtime = runtime;
        this.ring = new TimeTravelSnapshotRing(capacity);
    }

    /** Nimmt den aktuellen Zustand auf, sofern er sich vom zuletzt aufgezeichneten unterscheidet. */
    void capture(Object debuggerState) {
        Map<String, Object> current = currentState(debuggerState);
        Map<String, Object> recorded = ring.snapshot().variables();
        if (ring.stepsBackAvailable() > 0 && current.equals(recorded)) {
            return;
        }
        ring.recordStep(runtime.getCurrentLabel() + ":" + runtime.getStatementIndex(), m -> {
            recorded.keySet().stream().filter(k -> !current.containsKey(k)).forEach(k -> m.set(k, null));
            current.forEach((k, v) -> {
                if (!Objects.equals(recorded.get(k), v)) {
                    m.set(k, v);
                }
            });
        });
    }

    boolean canStepBack() {
        return ring.stepsBackAvailable() > 1;
    }

    /** Stellt den Zustand vor dem letzten aufgezeichneten Schritt her und liefert den Debugger-Anteil. */
    Object stepBack() {
        ring.stepBack();
        Map<String, Object> state = ring.snapshot().variables();
        StateStore store = runtime.getStateStore();
        Map<String, Object> variables = new LinkedHashMap<>();
        state.forEach((k, v) -> {
            if (k.startsWith(VARIABLE)) {
                variables.put(k.substring(VARIABLE.length()), copy(((Value) v).value()));
            }
        });
        store.restoreMap(variables);

        Background bg = (Background) state.get(BACKGROUND);
        Map<String, SceneController.StageEntry> sprites = new LinkedHashMap<>();
        for (Object tag : (List<?>) state.get(ORDER)) {
            sprites.put((String) tag, (SceneController.StageEntry) state.get(SPRITE + tag));
        }
        SceneController.StageSnapshot stage = new SceneController.StageSnapshot(bg.tag(), bg.assetPath(),
                (de.swfdtf.math.Transform2D) bg.transform(), sprites,
                (de.swfdtf.graphics.ObjectMotionController.MotionSnapshot) bg.motion());
        ScriptRuntime.ExecutionSnapshot e = (ScriptRuntime.ExecutionSnapshot) state.get(EXECUTION);
        runtime.restoreExecution(new ScriptRuntime.ExecutionSnapshot(e.currentLabel(), e.statementIndex(),
                e.callStack(), e.status(), e.activeDialogue(), e.activeMenu(), e.activeInput(), e.nvlMode(),
                e.nvlLines(), e.activeVoicePath(), stage, e.audioSnapshot(), e.loops(), e.stage3d()));
        runtime.restoreDebugState((ScriptRuntime.DebugState) state.get(LOOPS));
        return state.get(DEBUGGER);
    }

    private Map<String, Object> currentState(Object debuggerState) {
        Map<String, Object> state = new LinkedHashMap<>();
        StateStore store = runtime.getStateStore();
        for (String key : store.keys()) {
            state.put(VARIABLE + key, new Value(copy(store.get(key))));
        }
        ScriptRuntime.ExecutionSnapshot e = runtime.snapshotExecution();
        SceneController.StageSnapshot stage = e.stageSnapshot();
        stage.activeSprites().forEach((tag, entry) -> state.put(SPRITE + tag, entry));
        state.put(ORDER, List.copyOf(stage.activeSprites().keySet()));
        state.put(BACKGROUND, new Background(stage.backgroundTag(), stage.backgroundAssetPath(),
                stage.backgroundTransform(), stage.motionSnapshot()));
        state.put(EXECUTION, new ScriptRuntime.ExecutionSnapshot(e.currentLabel(), e.statementIndex(), e.callStack(),
                e.status(), e.activeDialogue(), e.activeMenu(), e.activeInput(), e.nvlMode(), e.nvlLines(),
                e.activeVoicePath(), null, e.audioSnapshot(), e.loops(), e.stage3d()));
        state.put(LOOPS, runtime.captureDebugState());
        state.put(DEBUGGER, debuggerState);
        return state;
    }

    /** Tiefe Kopie der veränderlichen Container, damit spätere In-Place-Änderungen die Historie nicht treffen. */
    private static Object copy(Object value) {
        if (value instanceof List<?> list) {
            List<Object> out = new ArrayList<>(list.size());
            list.forEach(v -> out.add(copy(v)));
            return out;
        }
        if (value instanceof Map<?, ?> map) {
            Map<Object, Object> out = new LinkedHashMap<>();
            map.forEach((k, v) -> out.put(k, copy(v)));
            return out;
        }
        if (value instanceof Set<?> set) {
            Set<Object> out = new LinkedHashSet<>();
            set.forEach(v -> out.add(copy(v)));
            return out;
        }
        return value;
    }
}
