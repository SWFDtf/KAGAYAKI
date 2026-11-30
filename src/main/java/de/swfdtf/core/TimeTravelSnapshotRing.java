package de.swfdtf.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;
import java.util.function.Consumer;

/**
 * Kagayaki-Time-Travel-Ringpuffer ({@code #1225}): zeichnet pro ausgeführtem AST-Statement ein strukturelles
 * Delta der Zustandsvariablen, des Callstacks und des Bühnen-Transformationszustands auf und erlaubt
 * deterministisches Rückwärts- und Vorwärtsschreiten.
 *
 * <p>Gespeichert wird nur der aktuelle Zustand plus ein Ring aus Deltas (Copy-on-Write: unveränderte Einträge
 * und unveränderliche Werte werden nie kopiert). Ein Delta enthält ausschließlich tatsächlich geänderte
 * Einträge (Schreibvorgänge mit gleichem Wert entfallen, Mehrfachschreibungen eines Schlüssels innerhalb eines
 * Statements werden auf alten/neuen Wert reduziert) sowie die gepoppten bzw. gepushten Callstack-Frames.
 * Rückwärts wird das inverse Delta angewendet, vorwärts das Delta selbst. Ist der Ring voll, fällt das älteste
 * Delta heraus; ein neues Statement nach Rückwärtsschritten verwirft die „Zukunft“.</p>
 *
 * <p>Variablenwerte müssen unveränderlich sein (Strings, Boxed-Primitive, Records …). Nicht thread-sicher.</p>
 */
public final class TimeTravelSnapshotRing {

    /**
     * Transformationszustand eines Bühnenknotens.
     *
     * @param x        Position X
     * @param y        Position Y
     * @param scaleX   Skalierung X
     * @param scaleY   Skalierung Y
     * @param rotation Rotation in Grad
     * @param alpha    Deckkraft
     */
    public record StageTransform(float x, float y, float scaleX, float scaleY, float rotation, float alpha) {
    }

    /**
     * Ein Callstack-Frame (z. B. {@code call}-Ziel und Rücksprung-Statement).
     *
     * @param label          Label bzw. Block
     * @param statementIndex Statement-Index innerhalb des Labels
     */
    public record CallFrame(String label, int statementIndex) {
    }

    /**
     * Unveränderlicher Vollzustand an einer Zeitposition.
     *
     * @param step      Schrittnummer
     * @param variables Variablen (sortiert)
     * @param callStack Callstack (unterstes Element zuerst)
     * @param stage     Bühnentransformationen (sortiert)
     */
    public record Snapshot(long step, Map<String, Object> variables, List<CallFrame> callStack,
                           Map<String, StageTransform> stage) {

        /**
         * Deterministischer 64-Bit-Hash des Zustands (ohne Schrittnummer).
         *
         * @return Hash
         */
        public long stateHash() {
            return hashOf(variables, callStack, stage);
        }
    }

    /** Schnittstelle, über die ein Statement den Zustand während {@link #recordStep} verändert. */
    public interface StepMutator {

        /**
         * Setzt eine Variable.
         *
         * @param name  Name
         * @param value unveränderlicher Wert ({@code null} entfernt)
         */
        void set(String name, Object value);

        /**
         * Liest eine Variable im aktuellen Zwischenzustand.
         *
         * @param name Name
         * @return Wert oder {@code null}
         */
        Object get(String name);

        /**
         * Legt einen Frame auf den Callstack.
         *
         * @param frame Frame
         */
        void pushFrame(CallFrame frame);

        /**
         * Entfernt den obersten Frame.
         *
         * @return entfernter Frame
         * @throws IllegalStateException bei leerem Callstack
         */
        CallFrame popFrame();

        /**
         * Setzt die Transformation eines Bühnenknotens.
         *
         * @param nodeId    Knoten-ID
         * @param transform Transformation ({@code null} entfernt den Knoten)
         */
        void setTransform(String nodeId, StageTransform transform);
    }

    /** Ein strukturelles Delta: geänderte Schlüssel mit alt/neu sowie Callstack-Operationen. */
    private record Delta(String statementId, String[] varKeys, Object[] varOld, Object[] varNew,
                         String[] stageKeys, StageTransform[] stageOld, StageTransform[] stageNew,
                         CallFrame[] popped, CallFrame[] pushed) {
    }

    private static final String[] NO_KEYS = new String[0];
    private static final Object[] NO_VALUES = new Object[0];
    private static final StageTransform[] NO_TRANSFORMS = new StageTransform[0];
    private static final CallFrame[] NO_FRAMES = new CallFrame[0];

    private final TreeMap<String, Object> variables = new TreeMap<>();
    private final ArrayList<CallFrame> callStack = new ArrayList<>();
    private final TreeMap<String, StageTransform> stage = new TreeMap<>();
    private final Delta[] ring;
    private int head;
    private int size;
    private int cursor;
    private long step;

    /**
     * Erzeugt einen leeren Ringpuffer.
     *
     * @param capacity maximale Zahl aufbewahrter Deltas ({@code >= 1})
     */
    public TimeTravelSnapshotRing(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity >= 1 erwartet");
        }
        ring = new Delta[capacity];
    }

    /**
     * Führt ein Statement aus und zeichnet dessen Delta auf. Liegt der Cursor nach Rückwärtsschritten nicht am
     * Ende, werden alle späteren Deltas verworfen.
     *
     * @param statementId Kennung des Statements (z. B. Datei:Zeile)
     * @param mutation    Zustandsänderung
     * @return neue Schrittnummer
     */
    public long recordStep(String statementId, Consumer<StepMutator> mutation) {
        Objects.requireNonNull(mutation, "mutation");
        size = cursor;
        Map<String, Object[]> varChanges = new LinkedHashMap<>();
        Map<String, StageTransform[]> stageChanges = new LinkedHashMap<>();
        List<CallFrame> popped = new ArrayList<>();
        List<CallFrame> pushed = new ArrayList<>();
        StepMutator mutator = new StepMutator() {
            @Override
            public void set(String name, Object value) {
                Object old = value == null ? variables.remove(name) : variables.put(name, value);
                varChanges.computeIfAbsent(name, k -> new Object[] {old, null})[1] = value;
            }

            @Override
            public Object get(String name) {
                return variables.get(name);
            }

            @Override
            public void pushFrame(CallFrame frame) {
                callStack.add(Objects.requireNonNull(frame, "frame"));
                pushed.add(frame);
            }

            @Override
            public CallFrame popFrame() {
                if (callStack.isEmpty()) {
                    throw new IllegalStateException("Callstack leer");
                }
                CallFrame f = callStack.remove(callStack.size() - 1);
                if (!pushed.isEmpty()) {
                    pushed.remove(pushed.size() - 1);
                } else {
                    popped.add(f);
                }
                return f;
            }

            @Override
            public void setTransform(String nodeId, StageTransform transform) {
                StageTransform old = transform == null ? stage.remove(nodeId) : stage.put(nodeId, transform);
                stageChanges.computeIfAbsent(nodeId, k -> new StageTransform[] {old, null})[1] = transform;
            }
        };
        mutation.accept(mutator);
        varChanges.values().removeIf(v -> Objects.equals(v[0], v[1]));
        stageChanges.values().removeIf(v -> Objects.equals(v[0], v[1]));
        String[] vk = varChanges.isEmpty() ? NO_KEYS : varChanges.keySet().toArray(String[]::new);
        Object[] vo = varChanges.isEmpty() ? NO_VALUES : new Object[vk.length];
        Object[] vn = varChanges.isEmpty() ? NO_VALUES : new Object[vk.length];
        int i = 0;
        for (Object[] v : varChanges.values()) {
            vo[i] = v[0];
            vn[i++] = v[1];
        }
        String[] sk = stageChanges.isEmpty() ? NO_KEYS : stageChanges.keySet().toArray(String[]::new);
        StageTransform[] so = stageChanges.isEmpty() ? NO_TRANSFORMS : new StageTransform[sk.length];
        StageTransform[] sn = stageChanges.isEmpty() ? NO_TRANSFORMS : new StageTransform[sk.length];
        i = 0;
        for (StageTransform[] v : stageChanges.values()) {
            so[i] = v[0];
            sn[i++] = v[1];
        }
        Delta delta = new Delta(statementId == null ? null : statementId.intern(), vk, vo, vn, sk, so, sn,
                popped.isEmpty() ? NO_FRAMES : popped.toArray(CallFrame[]::new),
                pushed.isEmpty() ? NO_FRAMES : pushed.toArray(CallFrame[]::new));
        if (size == ring.length) {
            ring[head] = null;
            head = (head + 1) % ring.length;
            size--;
        }
        ring[(head + size) % ring.length] = delta;
        size++;
        cursor = size;
        step++;
        return step;
    }

    /**
     * Schreitet einen Schritt zurück (inverses Delta).
     *
     * @return {@code false}, falls kein älteres Delta mehr im Ring liegt
     */
    public boolean stepBack() {
        if (cursor == 0) {
            return false;
        }
        cursor--;
        Delta d = ring[(head + cursor) % ring.length];
        for (int i = d.varKeys().length - 1; i >= 0; i--) {
            put(variables, d.varKeys()[i], d.varOld()[i]);
        }
        for (int i = d.stageKeys().length - 1; i >= 0; i--) {
            put(stage, d.stageKeys()[i], d.stageOld()[i]);
        }
        for (int i = 0; i < d.pushed().length; i++) {
            callStack.remove(callStack.size() - 1);
        }
        for (int i = d.popped().length - 1; i >= 0; i--) {
            callStack.add(d.popped()[i]);
        }
        step--;
        return true;
    }

    /**
     * Schreitet einen Schritt vorwärts (Delta erneut anwenden).
     *
     * @return {@code false}, falls der Cursor am Ende steht
     */
    public boolean stepForward() {
        if (cursor == size) {
            return false;
        }
        Delta d = ring[(head + cursor) % ring.length];
        cursor++;
        for (int i = 0; i < d.varKeys().length; i++) {
            put(variables, d.varKeys()[i], d.varNew()[i]);
        }
        for (int i = 0; i < d.stageKeys().length; i++) {
            put(stage, d.stageKeys()[i], d.stageNew()[i]);
        }
        for (int i = 0; i < d.popped().length; i++) {
            callStack.remove(callStack.size() - 1);
        }
        Collections.addAll(callStack, d.pushed());
        step++;
        return true;
    }

    /**
     * Liefert die aktuelle Schrittnummer.
     *
     * @return Schritt
     */
    public long position() {
        return step;
    }

    /**
     * Liefert die Zahl der aufbewahrten Deltas.
     *
     * @return Deltas im Ring
     */
    public int retainedSteps() {
        return size;
    }

    /**
     * Liefert die Zahl möglicher Rückwärtsschritte ab der aktuellen Position.
     *
     * @return Rückwärtsschritte
     */
    public int stepsBackAvailable() {
        return cursor;
    }

    /**
     * Liefert die Statement-Kennung des zuletzt angewendeten Deltas.
     *
     * @return Kennung oder {@code null} am Anfang des Rings
     */
    public String currentStatement() {
        return cursor == 0 ? null : ring[(head + cursor - 1) % ring.length].statementId();
    }

    /**
     * Erzeugt einen unveränderlichen Vollzustand der aktuellen Position.
     *
     * @return Snapshot
     */
    public Snapshot snapshot() {
        return new Snapshot(step, Collections.unmodifiableMap(new TreeMap<>(variables)), List.copyOf(callStack),
                Collections.unmodifiableMap(new TreeMap<>(stage)));
    }

    /**
     * Deterministischer Hash des aktuellen Zustands (ohne Kopie).
     *
     * @return Hash
     */
    public long stateHash() {
        return hashOf(variables, callStack, stage);
    }

    /**
     * Schätzt den vom Ring gehaltenen Heap (Deltas inkl. Arrays, ohne geteilte Werte) in Byte.
     *
     * @return geschätzte Bytes
     */
    public long estimatedRetainedBytes() {
        long bytes = 16L + 4L * ring.length;
        for (int i = 0; i < size; i++) {
            Delta d = ring[(head + i) % ring.length];
            bytes += 48;
            bytes += arrayBytes(d.varKeys().length) * 3 + arrayBytes(d.stageKeys().length) * 3;
            bytes += arrayBytes(d.popped().length) + arrayBytes(d.pushed().length);
        }
        return bytes;
    }

    private static long arrayBytes(int length) {
        return length == 0 ? 0 : 16L + 4L * length;
    }

    private static <V> void put(Map<String, V> map, String key, V value) {
        if (value == null) {
            map.remove(key);
        } else {
            map.put(key, value);
        }
    }

    private static long hashOf(Map<String, ?> vars, List<CallFrame> stack, Map<String, StageTransform> stageMap) {
        long h = 0xcbf29ce484222325L;
        for (Map.Entry<String, ?> e : new TreeMap<>(vars).entrySet()) {
            h = mix(h, e.getKey().hashCode());
            h = mix(h, Objects.hashCode(e.getValue()));
        }
        h = mix(h, 0x5f3759df);
        for (CallFrame f : stack) {
            h = mix(h, f.hashCode());
        }
        h = mix(h, 0x2545f491);
        for (Map.Entry<String, StageTransform> e : new TreeMap<>(stageMap).entrySet()) {
            h = mix(h, e.getKey().hashCode());
            h = mix(h, e.getValue().hashCode());
        }
        return h;
    }

    private static long mix(long h, int v) {
        long x = (h ^ v) * 0x100000001b3L;
        return x ^ (x >>> 29);
    }
}
