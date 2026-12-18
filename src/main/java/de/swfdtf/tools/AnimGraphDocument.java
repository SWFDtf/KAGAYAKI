package de.swfdtf.tools;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonParseException;
import de.swfdtf.graphics.AnimGraph;
import de.swfdtf.graphics.AnimGraphRuntime;
import de.swfdtf.graphics.PoseSource;
import de.swfdtf.graphics.SkeletonAsset;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;

/**
 * Dokument des Animations-Graph-Editors ({@code #4838}): Knoten für Clips, 1D-Blend-Spaces, Zwei-Gelenk-IK und
 * Zustandsautomaten mit Übergängen und Bedingungen, als JSON speicherbar ({@code .kaganim}) und in einen
 * {@link AnimGraph} samt Treiber ({@link Compiled}) übersetzbar.
 *
 * <p><b>Übersetzung.</b> Clips werden {@code AnimGraph}-Clipknoten; ein Blend-Space wird zu einer Kette aus
 * Blend-Knoten, deren Gewichte der Treiber aus dem Eingangsparameter berechnet; ein IK-Knoten kopiert seine drei
 * Zielparameter in aufeinanderfolgende Hilfsparameter; ein Zustandsautomat wird ein Zustandsknoten, dessen
 * Zustandsparameter der Treiber nach den Übergangsbedingungen setzt (Reihenfolge = Priorität). Die
 * Überblendzeit ist je Automat einheitlich ({@code crossfade}), nicht je Übergang.</p>
 *
 * <p>Die JSON-Datei ist nicht vertrauenswürdig: höchstens {@value #MAX_FILE_BYTES} Bytes, Gson in einfache
 * Datenklassen (keine Java-Serialisierung), danach {@link #validate(SkeletonAsset, Function)}.</p>
 */
public final class AnimGraphDocument {

    /** Größte lesbare Dokumentdatei in Bytes. */
    public static final int MAX_FILE_BYTES = 1 << 20;

    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    /** Knotenart. */
    public enum Kind {
        /** Clip. */
        CLIP,
        /** Eindimensionaler Blend-Space. */
        BLEND_SPACE,
        /** Zwei-Gelenk-IK auf eine Eingangspose. */
        IK,
        /** Zustandsautomat. */
        STATE_MACHINE
    }

    /** Vergleichsoperator einer Übergangsbedingung. */
    public enum Op {
        /** Größer. */
        GT(">"),
        /** Größer oder gleich. */
        GE(">="),
        /** Kleiner. */
        LT("<"),
        /** Kleiner oder gleich. */
        LE("<="),
        /** Gleich. */
        EQ("=="),
        /** Ungleich. */
        NE("!=");

        private final String symbol;

        Op(String symbol) {
            this.symbol = symbol;
        }

        /**
         * Liefert das Zeichen.
         *
         * @return Zeichen wie {@code >=}
         */
        public String symbol() {
            return symbol;
        }

        /**
         * Wertet den Vergleich aus.
         *
         * @param left linker Wert
         * @param right rechter Wert
         * @return Ergebnis
         */
        public boolean test(float left, float right) {
            return switch (this) {
                case GT -> left > right;
                case GE -> left >= right;
                case LT -> left < right;
                case LE -> left <= right;
                case EQ -> left == right;
                case NE -> left != right;
            };
        }
    }

    /** Stützpunkt eines Blend-Spaces. */
    public static final class BlendEntry {
        /** Knoten-ID des Eintrags. */
        public String node;
        /** Parameterwert, bei dem der Eintrag voll gilt. */
        public float threshold;

        /**
         * Erzeugt einen Eintrag.
         *
         * @param node Knoten-ID
         * @param threshold Schwellwert
         */
        public BlendEntry(String node, float threshold) {
            this.node = node;
            this.threshold = threshold;
        }
    }

    /** Zustand eines Automaten. */
    public static final class State {
        /** Zustandsname. */
        public String name;
        /** Knoten-ID der Pose des Zustands. */
        public String node;

        /**
         * Erzeugt einen Zustand.
         *
         * @param name Name
         * @param node Knoten-ID
         */
        public State(String name, String node) {
            this.name = name;
            this.node = node;
        }
    }

    /** Bedingung eines Übergangs. */
    public static final class Condition {
        /** Parametername. */
        public String parameter;
        /** Operator. */
        public Op op;
        /** Vergleichswert. */
        public float value;

        /**
         * Erzeugt eine Bedingung.
         *
         * @param parameter Parameter
         * @param op Operator
         * @param value Wert
         */
        public Condition(String parameter, Op op, float value) {
            this.parameter = parameter;
            this.op = op;
            this.value = value;
        }
    }

    /** Übergang zwischen zwei Zuständen. */
    public static final class Transition {
        /** Quellzustand oder {@code *} für jeden Zustand. */
        public String from;
        /** Zielzustand. */
        public String to;
        /** Alle Bedingungen müssen zutreffen. */
        public List<Condition> conditions = new ArrayList<>();

        /**
         * Erzeugt einen Übergang.
         *
         * @param from Quelle oder {@code *}
         * @param to Ziel
         */
        public Transition(String from, String to) {
            this.from = from;
            this.to = to;
        }
    }

    /** Knoten des Graphen. */
    public static final class Node {
        /** Erzeugt einen leeren Knoten (Felder werden danach gesetzt). */
        public Node() {
        }

        /** Eindeutige ID. */
        public String id;
        /** Art. */
        public Kind kind;
        /** Position im Editor (X). */
        public double x;
        /** Position im Editor (Y). */
        public double y;
        /** Clip-Name (nur {@link Kind#CLIP}). */
        public String clip;
        /** Abspielgeschwindigkeit (Clip). */
        public float speed = 1.0f;
        /** Schleife (Clip). */
        public boolean loop = true;
        /** Eingangsparameter (Blend-Space). */
        public String parameter;
        /** Stützpunkte (Blend-Space). */
        public List<BlendEntry> entries = new ArrayList<>();
        /** Eingangspose als Knoten-ID (IK). */
        public String input;
        /** Erstes Gelenk (IK). */
        public String rootBone;
        /** Mittleres Gelenk (IK). */
        public String midBone;
        /** Endeffektor (IK). */
        public String endBone;
        /** Parameter für Ziel X (IK). */
        public String targetX;
        /** Parameter für Ziel Y (IK). */
        public String targetY;
        /** Parameter für Ziel Z (IK). */
        public String targetZ;
        /** Parameter mit dem IK-Gewicht. */
        public String weightParameter;
        /** Überblendzeit in Sekunden (Automat). */
        public float crossfade = 0.2f;
        /** Zustände (Automat). */
        public List<State> states = new ArrayList<>();
        /** Übergänge (Automat). */
        public List<Transition> transitions = new ArrayList<>();
        /** Startzustand (Automat). */
        public String defaultState;
    }

    /** Dokumentversion. */
    public int version = 1;
    /** Knoten-ID des Ausgangs. */
    public String output;
    /** Parameter mit Standardwerten. */
    public Map<String, Float> parameters = new LinkedHashMap<>();
    /** Alle Knoten. */
    public List<Node> nodes = new ArrayList<>();

    /** Erzeugt ein leeres Dokument. */
    public AnimGraphDocument() {
    }

    // ------------------------------------------------------------------------------------------------
    // Bearbeiten
    // ------------------------------------------------------------------------------------------------

    /**
     * Sucht einen Knoten.
     *
     * @param id ID
     * @return Knoten oder {@code null}
     */
    public Node node(String id) {
        for (Node n : nodes) {
            if (n.id.equals(id)) {
                return n;
            }
        }
        return null;
    }

    private Node add(String id, Kind kind, double x, double y) {
        if (id == null || id.isBlank() || node(id) != null) {
            throw new IllegalArgumentException("Knoten-ID leer oder doppelt: " + id);
        }
        Node n = new Node();
        n.id = id;
        n.kind = kind;
        n.x = x;
        n.y = y;
        nodes.add(n);
        return n;
    }

    /**
     * Deklariert einen Parameter.
     *
     * @param name Name
     * @param defaultValue Startwert
     * @return dieses Dokument
     */
    public AnimGraphDocument parameter(String name, float defaultValue) {
        parameters.put(Objects.requireNonNull(name, "name"), defaultValue);
        return this;
    }

    /**
     * Fügt einen Clip-Knoten hinzu.
     *
     * @param id ID
     * @param clip Clip-Name (wird über die Clip-Quelle aufgelöst)
     * @param speed Geschwindigkeit
     * @param loop Schleife
     * @param x Editor-X
     * @param y Editor-Y
     * @return Knoten
     */
    public Node addClip(String id, String clip, float speed, boolean loop, double x, double y) {
        Node n = add(id, Kind.CLIP, x, y);
        n.clip = clip;
        n.speed = speed;
        n.loop = loop;
        return n;
    }

    /**
     * Fügt einen Blend-Space hinzu.
     *
     * @param id ID
     * @param parameter Eingangsparameter
     * @param x Editor-X
     * @param y Editor-Y
     * @return Knoten
     */
    public Node addBlendSpace(String id, String parameter, double x, double y) {
        Node n = add(id, Kind.BLEND_SPACE, x, y);
        n.parameter = parameter;
        return n;
    }

    /**
     * Fügt einen IK-Knoten hinzu.
     *
     * @param id ID
     * @param input Eingangsknoten
     * @param rootBone erstes Gelenk
     * @param midBone mittleres Gelenk
     * @param endBone Endeffektor
     * @param targetX Parameter Ziel X
     * @param targetY Parameter Ziel Y
     * @param targetZ Parameter Ziel Z
     * @param weightParameter Gewichtsparameter
     * @param x Editor-X
     * @param y Editor-Y
     * @return Knoten
     */
    public Node addIk(String id, String input, String rootBone, String midBone, String endBone, String targetX,
                      String targetY, String targetZ, String weightParameter, double x, double y) {
        Node n = add(id, Kind.IK, x, y);
        n.input = input;
        n.rootBone = rootBone;
        n.midBone = midBone;
        n.endBone = endBone;
        n.targetX = targetX;
        n.targetY = targetY;
        n.targetZ = targetZ;
        n.weightParameter = weightParameter;
        return n;
    }

    /**
     * Fügt einen Zustandsautomaten hinzu.
     *
     * @param id ID
     * @param crossfade Überblendzeit in Sekunden
     * @param x Editor-X
     * @param y Editor-Y
     * @return Knoten
     */
    public Node addStateMachine(String id, float crossfade, double x, double y) {
        Node n = add(id, Kind.STATE_MACHINE, x, y);
        n.crossfade = crossfade;
        return n;
    }

    /**
     * Entfernt einen Knoten; Verweise darauf (Zustände, Blend-Einträge, IK-Eingang, Ausgang) werden gelöscht.
     *
     * @param id ID
     * @return {@code true}, wenn er existierte
     */
    public boolean removeNode(String id) {
        boolean removed = nodes.removeIf(n -> n.id.equals(id));
        if (!removed) {
            return false;
        }
        for (Node n : nodes) {
            n.entries.removeIf(e -> id.equals(e.node));
            n.states.removeIf(s -> id.equals(s.node));
            if (id.equals(n.input)) {
                n.input = null;
            }
        }
        if (id.equals(output)) {
            output = null;
        }
        return true;
    }

    // ------------------------------------------------------------------------------------------------
    // JSON
    // ------------------------------------------------------------------------------------------------

    /**
     * Serialisiert das Dokument.
     *
     * @return JSON
     */
    public String toJson() {
        return GSON.toJson(this);
    }

    /**
     * Liest ein Dokument aus JSON.
     *
     * @param json Text
     * @return Dokument
     * @throws IllegalArgumentException bei ungültigem JSON
     */
    public static AnimGraphDocument fromJson(String json) {
        try {
            AnimGraphDocument doc = GSON.fromJson(json, AnimGraphDocument.class);
            if (doc == null) {
                throw new IllegalArgumentException("Leeres Dokument");
            }
            if (doc.nodes == null || doc.parameters == null) {
                throw new IllegalArgumentException("Dokument ohne Knoten oder Parameter");
            }
            for (Node n : doc.nodes) {
                if (n == null || n.id == null || n.kind == null) {
                    throw new IllegalArgumentException("Knoten ohne ID oder Art");
                }
                n.entries = n.entries == null ? new ArrayList<>() : n.entries;
                n.states = n.states == null ? new ArrayList<>() : n.states;
                n.transitions = n.transitions == null ? new ArrayList<>() : n.transitions;
                for (Transition t : n.transitions) {
                    t.conditions = t.conditions == null ? new ArrayList<>() : t.conditions;
                }
            }
            return doc;
        } catch (JsonParseException e) {
            throw new IllegalArgumentException("Ungültiges Animations-Graph-Dokument: " + e.getMessage(), e);
        }
    }

    /**
     * Schreibt das Dokument atomar (temporäre Datei, dann Verschieben).
     *
     * @param file Zieldatei
     * @throws IOException bei Schreibfehlern
     */
    public void save(Path file) throws IOException {
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(tmp, toJson(), StandardCharsets.UTF_8);
        Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
    }

    /**
     * Lädt ein Dokument (Größenlimit {@value #MAX_FILE_BYTES} Bytes).
     *
     * @param file Datei
     * @return Dokument
     * @throws IOException bei Lesefehlern oder zu großer Datei
     */
    public static AnimGraphDocument load(Path file) throws IOException {
        if (Files.size(file) > MAX_FILE_BYTES) {
            throw new IOException("Animations-Graph-Datei größer als " + MAX_FILE_BYTES + " Bytes");
        }
        return fromJson(Files.readString(file, StandardCharsets.UTF_8));
    }

    // ------------------------------------------------------------------------------------------------
    // Prüfung
    // ------------------------------------------------------------------------------------------------

    /**
     * Prüft das Dokument.
     *
     * @param skeleton Skelett (für IK-Gelenke)
     * @param clips löst Clip-Namen auf; liefert {@code null} bei unbekanntem Clip
     * @return Fehlermeldungen, leer = gültig
     */
    public List<String> validate(SkeletonAsset skeleton, Function<String, PoseSource> clips) {
        List<String> errors = new ArrayList<>();
        Set<String> ids = new HashSet<>();
        for (Node n : nodes) {
            if (!ids.add(n.id)) {
                errors.add("Knoten-ID doppelt: " + n.id);
            }
        }
        if (output == null || node(output) == null) {
            errors.add("Ausgabeknoten fehlt oder unbekannt: " + output);
        }
        for (Node n : nodes) {
            switch (n.kind) {
                case CLIP -> {
                    if (clips.apply(String.valueOf(n.clip)) == null) {
                        errors.add(n.id + ": unbekannter Clip " + n.clip);
                    }
                }
                case BLEND_SPACE -> {
                    requireParameter(errors, n, n.parameter);
                    if (n.entries.isEmpty()) {
                        errors.add(n.id + ": Blend-Space ohne Einträge");
                    }
                    for (BlendEntry e : n.entries) {
                        requireNode(errors, n, e.node);
                    }
                }
                case IK -> {
                    requireNode(errors, n, n.input);
                    for (String p : new String[] {n.targetX, n.targetY, n.targetZ, n.weightParameter}) {
                        requireParameter(errors, n, p);
                    }
                    int root = skeleton.indexOf(String.valueOf(n.rootBone));
                    int mid = skeleton.indexOf(String.valueOf(n.midBone));
                    int end = skeleton.indexOf(String.valueOf(n.endBone));
                    if (root < 0 || mid < 0 || end < 0 || skeleton.parent(mid) != root
                            || skeleton.parent(end) != mid) {
                        errors.add(n.id + ": IK-Kette muss Eltern → Kind → Enkel aus dem Skelett sein");
                    }
                }
                case STATE_MACHINE -> validateMachine(errors, n);
                default -> throw new IllegalStateException();
            }
        }
        if (errors.isEmpty() && hasCycle()) {
            errors.add("Der Graph enthält einen Zyklus");
        }
        return errors;
    }

    private void validateMachine(List<String> errors, Node n) {
        if (n.states.isEmpty()) {
            errors.add(n.id + ": Automat ohne Zustände");
        }
        Set<String> names = new HashSet<>();
        for (State s : n.states) {
            if (!names.add(s.name)) {
                errors.add(n.id + ": Zustand doppelt " + s.name);
            }
            requireNode(errors, n, s.node);
        }
        if (n.defaultState != null && !names.contains(n.defaultState)) {
            errors.add(n.id + ": unbekannter Startzustand " + n.defaultState);
        }
        for (Transition t : n.transitions) {
            if (!"*".equals(t.from) && !names.contains(t.from)) {
                errors.add(n.id + ": Übergang von unbekanntem Zustand " + t.from);
            }
            if (!names.contains(t.to)) {
                errors.add(n.id + ": Übergang zu unbekanntem Zustand " + t.to);
            }
            for (Condition c : t.conditions) {
                requireParameter(errors, n, c.parameter);
                if (c.op == null) {
                    errors.add(n.id + ": Bedingung ohne Operator");
                }
            }
        }
    }

    private void requireNode(List<String> errors, Node owner, String id) {
        if (id == null || node(id) == null) {
            errors.add(owner.id + ": verweist auf unbekannten Knoten " + id);
        }
    }

    private void requireParameter(List<String> errors, Node owner, String name) {
        if (name == null || !parameters.containsKey(name)) {
            errors.add(owner.id + ": unbekannter Parameter " + name);
        }
    }

    private List<String> children(Node n) {
        List<String> out = new ArrayList<>();
        switch (n.kind) {
            case BLEND_SPACE -> n.entries.forEach(e -> out.add(e.node));
            case IK -> out.add(n.input);
            case STATE_MACHINE -> n.states.forEach(s -> out.add(s.node));
            default -> {
            }
        }
        return out;
    }

    private boolean hasCycle() {
        Map<String, Integer> color = new HashMap<>();
        for (Node n : nodes) {
            if (visit(n.id, color)) {
                return true;
            }
        }
        return false;
    }

    private boolean visit(String id, Map<String, Integer> color) {
        Integer c = color.get(id);
        if (c != null) {
            return c == 1;
        }
        color.put(id, 1);
        Node n = node(id);
        if (n != null) {
            for (String child : children(n)) {
                if (visit(child, color)) {
                    return true;
                }
            }
        }
        color.put(id, 2);
        return false;
    }

    // ------------------------------------------------------------------------------------------------
    // Übersetzung
    // ------------------------------------------------------------------------------------------------

    /** Übergang nach der Übersetzung (Indizes statt Namen). */
    private record CompiledTransition(int from, int to, List<int[]> conditionParams, List<Condition> conditions) {
    }

    /** Treiber eines Zustandsautomaten. */
    private record Machine(String id, int graphNode, int stateParam, List<String> stateNames,
                           List<CompiledTransition> transitions, int defaultState) {
    }

    /** Treiber eines Blend-Spaces. */
    private record BlendSpace(String id, int parameter, float[] thresholds, int[] weightParams) {
    }

    /** Kopiert die drei IK-Zielparameter in aufeinanderfolgende Hilfsparameter. */
    private record IkCopy(int[] source, int destination) {
    }

    /**
     * Zustand eines Automaten zur Anzeige.
     *
     * @param machine Knoten-ID des Automaten
     * @param current aktueller Zustandsname
     * @param previous Vorgängerzustand während einer Überblendung, sonst {@code null}
     * @param progress Fortschritt der Überblendung {@code 0..1} ({@code 1}, wenn keine läuft)
     */
    public record MachineState(String machine, String current, String previous, float progress) {
    }

    /**
     * Übersetzter Graph: {@link AnimGraph} plus Treiber für Übergänge, Blend-Gewichte und IK-Ziele.
     */
    public static final class Compiled {
        private final AnimGraphDocument frozen;
        private final AnimGraph graph;
        private final Map<String, Integer> nodeIndex = new HashMap<>();
        private final Map<String, Integer> parameterIndex = new LinkedHashMap<>();
        private final List<Machine> machines = new ArrayList<>();
        private final List<BlendSpace> blendSpaces = new ArrayList<>();
        private final List<IkCopy> iks = new ArrayList<>();
        private final Map<String, BlendSpace> blendById = new HashMap<>();
        private final Map<String, Machine> machineById = new HashMap<>();

        private Compiled(AnimGraphDocument frozen, AnimGraph graph) {
            this.frozen = frozen;
            this.graph = graph;
        }

        /**
         * Liefert den übersetzten Graphen.
         *
         * @return Graph
         */
        public AnimGraph graph() {
            return graph;
        }

        /**
         * Liefert eine eingefrorene Kopie des Quelldokuments.
         *
         * @return Dokument
         */
        public AnimGraphDocument document() {
            return frozen;
        }

        /**
         * Liefert den Index eines Parameters (auch der Hilfsparameter).
         *
         * @param name Name
         * @return Index oder {@code -1}
         */
        public int parameter(String name) {
            Integer i = parameterIndex.get(name);
            return i == null ? -1 : i;
        }

        /**
         * Liefert den Graph-Knotenindex eines Dokumentknotens.
         *
         * @param id Knoten-ID
         * @return Index oder {@code -1}
         */
        public int graphNode(String id) {
            Integer i = nodeIndex.get(id);
            return i == null ? -1 : i;
        }

        /**
         * Berechnet je Charakter die gesteuerten Parameter: IK-Ziele, Blend-Space-Gewichte und
         * Zustandsübergänge. Vor {@code runtime.update(dt)} aufrufen.
         *
         * @param runtime Laufzeit
         * @param character Charakter
         */
        public void drive(AnimGraphRuntime runtime, int character) {
            for (IkCopy copy : iks) {
                for (int k = 0; k < 3; k++) {
                    runtime.setParameter(character, copy.destination() + k,
                            runtime.parameter(character, copy.source()[k]));
                }
            }
            for (BlendSpace bs : blendSpaces) {
                float v = runtime.parameter(character, bs.parameter());
                float[] w = blendWeights(bs.thresholds(), v);
                for (int i = 0; i < bs.weightParams().length; i++) {
                    runtime.setParameter(character, bs.weightParams()[i], w[i]);
                }
            }
            for (Machine m : machines) {
                int states = m.stateNames().size();
                int cur = Math.max(0, Math.min(states - 1, (int) runtime.parameter(character, m.stateParam())));
                for (CompiledTransition t : m.transitions()) {
                    if ((t.from() == -1 || t.from() == cur) && t.to() != cur && holds(runtime, character, t)) {
                        runtime.setParameter(character, m.stateParam(), t.to());
                        break;
                    }
                }
            }
        }

        private boolean holds(AnimGraphRuntime runtime, int character, CompiledTransition t) {
            for (int i = 0; i < t.conditions().size(); i++) {
                Condition c = t.conditions().get(i);
                if (!c.op.test(runtime.parameter(character, t.conditionParams().get(i)[0]), c.value)) {
                    return false;
                }
            }
            return true;
        }

        /**
         * Gewichte {@code w_i} der Blend-Kette {@code b_i = blend(b_(i-1), c_i, w_i)} für den Wert {@code v}
         * (Index {@code 0} entspricht Eintrag 1).
         */
        private static float[] blendWeights(float[] thresholds, float v) {
            int n = thresholds.length;
            float[] w = new float[Math.max(0, n - 1)];
            if (n < 2 || v <= thresholds[0]) {
                return w;
            }
            for (int i = 1; i < n; i++) {
                if (v >= thresholds[i]) {
                    w[i - 1] = 1f;
                } else {
                    float span = thresholds[i] - thresholds[i - 1];
                    w[i - 1] = span <= 0f ? 1f : (v - thresholds[i - 1]) / span;
                    break;
                }
            }
            return w;
        }

        /**
         * Liefert den Zustand eines Automaten eines Charakters.
         *
         * @param runtime Laufzeit
         * @param character Charakter
         * @param machineId Knoten-ID des Automaten
         * @return Zustand zur Anzeige
         */
        public MachineState machineState(AnimGraphRuntime runtime, int character, String machineId) {
            Machine m = machineById.get(machineId);
            if (m == null) {
                throw new IllegalArgumentException("Kein Automat " + machineId);
            }
            int cur = runtime.activeState(character, m.graphNode());
            int prev = runtime.previousState(character, m.graphNode());
            float fade = graph.crossfadeSeconds(m.graphNode());
            float elapsed = runtime.nodeTime(character, m.graphNode());
            boolean fading = prev >= 0 && prev != cur && fade > 0f && elapsed < fade;
            return new MachineState(machineId, m.stateNames().get(cur),
                    fading ? m.stateNames().get(prev) : null, fading ? elapsed / fade : 1f);
        }

        /**
         * Liefert die Knoten-IDs aller Automaten.
         *
         * @return IDs
         */
        public List<String> machineIds() {
            List<String> ids = new ArrayList<>();
            machines.forEach(m -> ids.add(m.id()));
            return ids;
        }

        /**
         * Berechnet das effektive Gewicht jedes Clip-Knotens an der Ausgabepose eines Charakters nach genau der
         * Auswertungsregel der Laufzeit ({@code AnimGraphRuntime}): Blend-Knoten bei Gewicht {@code <= 0} nur A,
         * {@code >= 1} nur B, Zustandsknoten überblenden vom Vorgänger zum aktuellen Zustand mit
         * {@code Zeit / Crossfade}.
         *
         * @param runtime Laufzeit nach {@code update}
         * @param character Charakter
         * @return Clip-Knoten-ID → Gewicht (Summe {@code 1})
         */
        public Map<String, Float> clipWeights(AnimGraphRuntime runtime, int character) {
            Map<String, Float> out = new LinkedHashMap<>();
            for (Node n : frozen.nodes) {
                if (n.kind == Kind.CLIP) {
                    out.put(n.id, 0f);
                }
            }
            accumulate(runtime, character, frozen.output, 1f, out);
            return out;
        }

        private void accumulate(AnimGraphRuntime runtime, int character, String id, float weight,
                                Map<String, Float> out) {
            if (weight <= 0f) {
                return;
            }
            Node n = frozen.node(id);
            switch (n.kind) {
                case CLIP -> out.merge(id, weight, Float::sum);
                case IK -> accumulate(runtime, character, n.input, weight, out);
                case BLEND_SPACE -> {
                    BlendSpace bs = blendById.get(id);
                    List<BlendEntry> sorted = sortedEntries(n);
                    float remaining = weight;
                    for (int i = sorted.size() - 1; i >= 1; i--) {
                        float w = runtime.parameter(character, bs.weightParams()[i - 1]);
                        float b = w <= 0f ? 0f : w >= 1f ? 1f : w;
                        accumulate(runtime, character, sorted.get(i).node, remaining * b, out);
                        remaining *= 1f - b;
                    }
                    accumulate(runtime, character, sorted.get(0).node, remaining, out);
                }
                case STATE_MACHINE -> {
                    MachineState s = machineState(runtime, character, id);
                    Machine m = machineById.get(id);
                    int cur = m.stateNames().indexOf(s.current());
                    if (s.previous() == null) {
                        accumulate(runtime, character, n.states.get(cur).node, weight, out);
                    } else {
                        int prev = m.stateNames().indexOf(s.previous());
                        accumulate(runtime, character, n.states.get(cur).node, weight * s.progress(), out);
                        accumulate(runtime, character, n.states.get(prev).node, weight * (1f - s.progress()), out);
                    }
                }
                default -> throw new IllegalStateException();
            }
        }
    }

    private static List<BlendEntry> sortedEntries(Node n) {
        List<BlendEntry> sorted = new ArrayList<>(n.entries);
        sorted.sort(Comparator.comparingDouble((BlendEntry e) -> e.threshold));
        return sorted;
    }

    /**
     * Übersetzt das Dokument.
     *
     * @param skeleton Skelett
     * @param clips löst Clip-Namen auf
     * @return Graph mit Treibern
     * @throws IllegalArgumentException wenn {@link #validate} Fehler meldet
     */
    public Compiled compile(SkeletonAsset skeleton, Function<String, PoseSource> clips) {
        List<String> errors = validate(skeleton, clips);
        if (!errors.isEmpty()) {
            throw new IllegalArgumentException(String.join("; ", errors));
        }
        AnimGraphDocument frozen = fromJson(toJson());
        AnimGraph.Builder builder = AnimGraph.builder(skeleton);
        Map<String, Integer> params = new LinkedHashMap<>();
        for (Map.Entry<String, Float> p : frozen.parameters.entrySet()) {
            params.put(p.getKey(), builder.parameter(p.getKey(), p.getValue()));
        }
        Map<String, Integer> built = new HashMap<>();
        List<Machine> machines = new ArrayList<>();
        List<BlendSpace> spaces = new ArrayList<>();
        List<IkCopy> iks = new ArrayList<>();
        int output = frozen.buildNode(frozen.output, builder, skeleton, clips, params, built, machines, spaces, iks);
        AnimGraph graph = builder.build(output);
        Compiled compiled = new Compiled(frozen, graph);
        compiled.nodeIndex.putAll(built);
        compiled.parameterIndex.putAll(params);
        compiled.machines.addAll(machines);
        compiled.blendSpaces.addAll(spaces);
        compiled.iks.addAll(iks);
        machines.forEach(m -> compiled.machineById.put(m.id(), m));
        spaces.forEach(b -> compiled.blendById.put(b.id(), b));
        return compiled;
    }

    private int buildNode(String id, AnimGraph.Builder b, SkeletonAsset skeleton, Function<String, PoseSource> clips,
                          Map<String, Integer> params, Map<String, Integer> built, List<Machine> machines,
                          List<BlendSpace> spaces, List<IkCopy> iks) {
        Integer known = built.get(id);
        if (known != null) {
            return known;
        }
        Node n = node(id);
        int index;
        switch (n.kind) {
            case CLIP -> index = b.clip(clips.apply(n.clip), n.speed, n.loop);
            case IK -> {
                int input = buildNode(n.input, b, skeleton, clips, params, built, machines, spaces, iks);
                int dst = b.parameter("ik:" + id + ":x", 0f);
                b.parameter("ik:" + id + ":y", 0f);
                b.parameter("ik:" + id + ":z", 0f);
                params.put("ik:" + id + ":x", dst);
                params.put("ik:" + id + ":y", dst + 1);
                params.put("ik:" + id + ":z", dst + 2);
                iks.add(new IkCopy(new int[] {params.get(n.targetX), params.get(n.targetY), params.get(n.targetZ)},
                        dst));
                index = b.twoBoneIk(input, skeleton.indexOf(n.rootBone), skeleton.indexOf(n.midBone),
                        skeleton.indexOf(n.endBone), dst, params.get(n.weightParameter));
            }
            case BLEND_SPACE -> {
                List<BlendEntry> sorted = sortedEntries(n);
                int current = buildNode(sorted.get(0).node, b, skeleton, clips, params, built, machines, spaces,
                        iks);
                int[] weightParams = new int[sorted.size() - 1];
                float[] thresholds = new float[sorted.size()];
                thresholds[0] = sorted.get(0).threshold;
                for (int i = 1; i < sorted.size(); i++) {
                    int next = buildNode(sorted.get(i).node, b, skeleton, clips, params, built, machines, spaces,
                            iks);
                    weightParams[i - 1] = b.parameter("bs:" + id + ":" + i, 0f);
                    params.put("bs:" + id + ":" + i, weightParams[i - 1]);
                    thresholds[i] = sorted.get(i).threshold;
                    current = b.blend(current, next, weightParams[i - 1]);
                }
                index = current;
                spaces.add(new BlendSpace(id, params.get(n.parameter), thresholds, weightParams));
            }
            case STATE_MACHINE -> {
                int[] inputs = new int[n.states.size()];
                List<String> names = new ArrayList<>();
                for (int i = 0; i < inputs.length; i++) {
                    inputs[i] = buildNode(n.states.get(i).node, b, skeleton, clips, params, built, machines, spaces,
                            iks);
                    names.add(n.states.get(i).name);
                }
                int def = n.defaultState == null ? 0 : names.indexOf(n.defaultState);
                int stateParam = b.parameter("sm:" + id, def);
                params.put("sm:" + id, stateParam);
                index = b.state(stateParam, n.crossfade, inputs);
                List<CompiledTransition> transitions = new ArrayList<>();
                for (Transition t : n.transitions) {
                    List<int[]> condParams = new ArrayList<>();
                    for (Condition c : t.conditions) {
                        condParams.add(new int[] {params.get(c.parameter)});
                    }
                    transitions.add(new CompiledTransition("*".equals(t.from) ? -1 : names.indexOf(t.from),
                            names.indexOf(t.to), condParams, List.copyOf(t.conditions)));
                }
                machines.add(new Machine(id, index, stateParam, List.copyOf(names), transitions, def));
            }
            default -> throw new IllegalStateException();
        }
        built.put(id, index);
        return index;
    }

    /**
     * Fasst die Knoten-IDs aller Knoten eines Kinds zusammen (für den Editor).
     *
     * @param kind Art
     * @return IDs in Dokumentreihenfolge
     */
    public List<String> idsOf(Kind kind) {
        List<String> ids = new ArrayList<>();
        for (Node n : nodes) {
            if (n.kind == kind) {
                ids.add(n.id);
            }
        }
        return ids;
    }

    @Override
    public String toString() {
        return "AnimGraphDocument" + Arrays.toString(nodes.stream().map(n -> n.id).toArray());
    }
}
