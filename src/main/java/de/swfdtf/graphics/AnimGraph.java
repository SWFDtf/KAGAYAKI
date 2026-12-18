package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;

/**
 * Kompilierter, unveränderlicher Animations-Graph (DAG) für {@link AnimGraphRuntime} ({@code #4823}).
 *
 * <p>Knotenarten: {@link NodeType#CLIP} (tastet eine {@link PoseSource} ab), {@link NodeType#BLEND} (zwei
 * Eingänge, Gewicht aus einem Parameter), {@link NodeType#TWO_BONE_IK} (analytische Zwei-Gelenk-IK auf eine
 * Zielposition im Modellraum) und {@link NodeType#STATE} (Zustandsknoten: wählt per Parameter einen Eingang und
 * blendet beim Wechsel über eine Crossfade-Zeit). Eingänge verweisen immer auf früher angelegte Knoten, der Graph
 * ist damit per Konstruktion azyklisch. {@link Builder#build(int)} prüft Indizes und Bones, entfernt nicht
 * erreichbare Knoten aus der Auswertung, markiert Knoten mit mehreren Verbrauchern (geteilte Teilgraphen) für den
 * Ergebnis-Cache je Charakter und berechnet die Anzahl benötigter Zwischen- und Cache-Posen
 * ({@link #scratchPoses()}) für den Pose-Pool.</p>
 */
public final class AnimGraph {

    /** Knotenarten. */
    public enum NodeType {
        /** Clip-Abtastung. */
        CLIP,
        /** Lineares Blending zweier Eingänge. */
        BLEND,
        /** Zwei-Gelenk-IK. */
        TWO_BONE_IK,
        /** Zustandsknoten mit Crossfade. */
        STATE
    }

    final SkeletonAsset skeleton;
    final NodeType[] types;
    final int[] inputA;
    final int[] inputB;
    final int[][] stateInputs;
    final PoseSource[] sources;
    final float[] speeds;
    final boolean[] loops;
    final int[] paramA;
    final int[] paramB;
    final int[][] ikBones;
    final float[] crossfades;
    final float[] parameterDefaults;
    final String[] parameterNames;
    final int output;
    final boolean[] reachable;
    final int scratchPoses;
    final int tempPoses;
    final int[] cacheSlot;
    final int cachedNodes;

    private AnimGraph(Builder b, int output) {
        int n = b.types.size();
        this.skeleton = b.skeleton;
        this.types = b.types.toArray(new NodeType[0]);
        this.inputA = b.inputA.stream().mapToInt(Integer::intValue).toArray();
        this.inputB = b.inputB.stream().mapToInt(Integer::intValue).toArray();
        this.stateInputs = b.stateInputs.toArray(new int[0][]);
        this.sources = b.sources.toArray(new PoseSource[0]);
        this.speeds = toFloatArray(b.speeds);
        this.loops = new boolean[n];
        for (int i = 0; i < n; i++) {
            loops[i] = b.loops.get(i);
        }
        this.paramA = b.paramA.stream().mapToInt(Integer::intValue).toArray();
        this.paramB = b.paramB.stream().mapToInt(Integer::intValue).toArray();
        this.ikBones = b.ikBones.toArray(new int[0][]);
        this.crossfades = toFloatArray(b.crossfades);
        this.parameterDefaults = toFloatArray(b.paramDefaults);
        this.parameterNames = b.paramNames.toArray(new String[0]);
        this.output = output;
        this.reachable = new boolean[n];
        markReachable(output);
        int[] consumers = new int[n];
        for (int node = 0; node < n; node++) {
            if (!reachable[node]) {
                continue;
            }
            switch (types[node]) {
                case BLEND -> {
                    consumers[inputA[node]]++;
                    consumers[inputB[node]]++;
                }
                case TWO_BONE_IK -> consumers[inputA[node]]++;
                case STATE -> {
                    for (int in : stateInputs[node]) {
                        consumers[in]++;
                    }
                }
                default -> {
                }
            }
        }
        this.cacheSlot = new int[n];
        int cached = 0;
        for (int node = 0; node < n; node++) {
            cacheSlot[node] = reachable[node] && consumers[node] > 1 ? cached++ : -1;
        }
        this.cachedNodes = cached;
        this.tempPoses = Math.max(1, need(output));
        this.scratchPoses = tempPoses + cached;
    }

    private static float[] toFloatArray(List<Float> list) {
        float[] out = new float[list.size()];
        for (int i = 0; i < out.length; i++) {
            out[i] = list.get(i);
        }
        return out;
    }

    private void markReachable(int node) {
        if (reachable[node]) {
            return;
        }
        reachable[node] = true;
        switch (types[node]) {
            case BLEND -> {
                markReachable(inputA[node]);
                markReachable(inputB[node]);
            }
            case TWO_BONE_IK -> markReachable(inputA[node]);
            case STATE -> {
                for (int in : stateInputs[node]) {
                    markReachable(in);
                }
            }
            default -> {
            }
        }
    }

    private int need(int node) {
        return switch (types[node]) {
            case CLIP -> 0;
            case BLEND -> Math.max(need(inputA[node]), 1 + need(inputB[node]));
            case TWO_BONE_IK -> need(inputA[node]);
            case STATE -> {
                int max = 0;
                for (int in : stateInputs[node]) {
                    max = Math.max(max, need(in));
                }
                yield max + 1;
            }
        };
    }

    /**
     * Liefert das Skelett.
     *
     * @return Skelett
     */
    public SkeletonAsset skeleton() {
        return skeleton;
    }

    /**
     * Liefert die Knotenanzahl.
     *
     * @return Knoten
     */
    public int nodeCount() {
        return types.length;
    }

    /**
     * Liefert die Art eines Knotens.
     *
     * @param node Knoten
     * @return Art
     */
    public NodeType nodeType(int node) {
        return types[node];
    }

    /**
     * Liefert die Überblendzeit eines Zustandsknotens.
     *
     * @param node Zustandsknoten
     * @return Crossfade in Sekunden ({@code 0} bei anderen Knotenarten)
     */
    public float crossfadeSeconds(int node) {
        return crossfades[node];
    }

    /**
     * Liefert den Namen eines Parameters.
     *
     * @param index Parameterindex
     * @return Name
     */
    public String parameterName(int index) {
        return parameterNames[index];
    }

    /**
     * Liefert den Startwert eines Parameters.
     *
     * @param index Parameterindex
     * @return Standardwert
     */
    public float parameterDefault(int index) {
        return parameterDefaults[index];
    }

    /**
     * Liefert den Ausgabeknoten.
     *
     * @return Knotenindex
     */
    public int outputNode() {
        return output;
    }

    /**
     * Prüft, ob ein Knoten vom Ausgabeknoten aus erreichbar ist.
     *
     * @param node Knoten
     * @return {@code true}, wenn er ausgewertet werden kann
     */
    public boolean isReachable(int node) {
        return reachable[node];
    }

    /**
     * Liefert die Parameteranzahl.
     *
     * @return Parameter
     */
    public int parameterCount() {
        return parameterDefaults.length;
    }

    /**
     * Sucht einen Parameter per Namen.
     *
     * @param name Name
     * @return Index oder {@code -1}
     */
    public int parameterIndex(String name) {
        return Arrays.asList(parameterNames).indexOf(name);
    }

    /**
     * Liefert die Anzahl geteilter Knoten (mehr als ein Verbraucher), deren Ergebnis je Charakter nur einmal
     * berechnet wird.
     *
     * @return geteilte Knoten
     */
    public int sharedNodeCount() {
        return cachedNodes;
    }

    /**
     * Liefert die Zahl benötigter Zwischen- und Cache-Posen je Auswertung (Größe eines Pool-Eintrags).
     *
     * @return Zwischenposen
     */
    public int scratchPoses() {
        return scratchPoses;
    }

    /**
     * Erstellt einen Builder.
     *
     * @param skeleton Skelett aller Posen
     * @return Builder
     */
    public static Builder builder(SkeletonAsset skeleton) {
        return new Builder(skeleton);
    }

    /** Baut einen {@link AnimGraph}; Knoten können nur auf bereits angelegte Knoten verweisen. */
    public static final class Builder {
        private final SkeletonAsset skeleton;
        private final List<NodeType> types = new ArrayList<>();
        private final List<Integer> inputA = new ArrayList<>();
        private final List<Integer> inputB = new ArrayList<>();
        private final List<int[]> stateInputs = new ArrayList<>();
        private final List<PoseSource> sources = new ArrayList<>();
        private final List<Float> speeds = new ArrayList<>();
        private final List<Boolean> loops = new ArrayList<>();
        private final List<Integer> paramA = new ArrayList<>();
        private final List<Integer> paramB = new ArrayList<>();
        private final List<int[]> ikBones = new ArrayList<>();
        private final List<Float> crossfades = new ArrayList<>();
        private final List<Float> paramDefaults = new ArrayList<>();
        private final List<String> paramNames = new ArrayList<>();

        private Builder(SkeletonAsset skeleton) {
            this.skeleton = Objects.requireNonNull(skeleton, "skeleton");
        }

        /**
         * Legt einen Parameter an.
         *
         * @param name eindeutiger Name
         * @param defaultValue Startwert je Charakter
         * @return Parameterindex
         */
        public int parameter(String name, float defaultValue) {
            if (paramNames.contains(Objects.requireNonNull(name, "name"))) {
                throw new IllegalArgumentException("Parameter doppelt: " + name);
            }
            paramNames.add(name);
            paramDefaults.add(defaultValue);
            return paramNames.size() - 1;
        }

        /**
         * Legt einen Clip-Knoten an.
         *
         * @param source Quelle (Bone-Anzahl muss zum Skelett passen)
         * @param speed Abspielgeschwindigkeit
         * @param loop Schleife statt Anhalten am Ende
         * @return Knotenindex
         */
        public int clip(PoseSource source, float speed, boolean loop) {
            if (source.boneCount() != skeleton.boneCount()) {
                throw new IllegalArgumentException("Clip passt nicht zum Skelett");
            }
            return add(NodeType.CLIP, -1, -1, null, source, speed, loop, -1, -1, null, 0f);
        }

        /**
         * Legt einen Blend-Knoten an.
         *
         * @param a Eingang A
         * @param b Eingang B
         * @param weightParam Parameter mit dem Gewicht von B ({@code 0..1})
         * @return Knotenindex
         */
        public int blend(int a, int b, int weightParam) {
            checkNode(a);
            checkNode(b);
            checkParam(weightParam);
            return add(NodeType.BLEND, a, b, null, null, 0f, false, weightParam, -1, null, 0f);
        }

        /**
         * Legt einen Zwei-Gelenk-IK-Knoten an.
         *
         * @param input Eingangspose
         * @param rootBone erstes Gelenk (z. B. Oberarm)
         * @param midBone mittleres Gelenk (Kind von {@code rootBone})
         * @param endBone Endeffektor (Kind von {@code midBone})
         * @param targetParam erster von drei aufeinanderfolgenden Parametern (Ziel x, y, z im Modellraum)
         * @param weightParam Parameter mit dem IK-Gewicht ({@code 0..1})
         * @return Knotenindex
         */
        public int twoBoneIk(int input, int rootBone, int midBone, int endBone, int targetParam, int weightParam) {
            checkNode(input);
            checkParam(targetParam);
            checkParam(targetParam + 2);
            checkParam(weightParam);
            int count = skeleton.boneCount();
            if (rootBone < 0 || midBone < 0 || midBone >= count || endBone < 0 || endBone >= count
                    || skeleton.parent(midBone) != rootBone
                    || skeleton.parent(endBone) != midBone) {
                throw new IllegalArgumentException("IK-Kette muss Eltern → Kind → Enkel sein");
            }
            int depth = 0;
            for (int p = skeleton.parent(rootBone); p >= 0; p = skeleton.parent(p)) {
                depth++;
            }
            int[] chain = new int[3 + depth];
            chain[0] = rootBone;
            chain[1] = midBone;
            chain[2] = endBone;
            int i = 3;
            for (int p = skeleton.parent(rootBone); p >= 0; p = skeleton.parent(p)) {
                chain[i++] = p;
            }
            return add(NodeType.TWO_BONE_IK, input, -1, null, null, 0f, false, targetParam, weightParam, chain, 0f);
        }

        /**
         * Legt einen Zustandsknoten an.
         *
         * @param stateParam Parameter mit dem aktiven Zustandsindex
         * @param crossfadeSeconds Überblendzeit bei Zustandswechsel
         * @param states Eingänge je Zustand
         * @return Knotenindex
         */
        public int state(int stateParam, float crossfadeSeconds, int... states) {
            checkParam(stateParam);
            if (states.length == 0 || crossfadeSeconds < 0f) {
                throw new IllegalArgumentException("Zustandsknoten braucht Eingänge und Crossfade >= 0");
            }
            for (int s : states) {
                checkNode(s);
            }
            return add(NodeType.STATE, -1, -1, states.clone(), null, 0f, false, stateParam, -1, null,
                    crossfadeSeconds);
        }

        /**
         * Kompiliert den Graphen.
         *
         * @param outputNode Ausgabeknoten
         * @return Graph
         */
        public AnimGraph build(int outputNode) {
            checkNode(outputNode);
            return new AnimGraph(this, outputNode);
        }

        private int add(NodeType type, int a, int b, int[] states, PoseSource source, float speed, boolean loop,
                        int pa, int pb, int[] chain, float crossfade) {
            types.add(type);
            inputA.add(a);
            inputB.add(b);
            stateInputs.add(states);
            sources.add(source);
            speeds.add(speed);
            loops.add(loop);
            paramA.add(pa);
            paramB.add(pb);
            ikBones.add(chain);
            crossfades.add(crossfade);
            return types.size() - 1;
        }

        private void checkNode(int node) {
            if (node < 0 || node >= types.size()) {
                throw new IllegalArgumentException("Unbekannter Knoten " + node);
            }
        }

        private void checkParam(int param) {
            if (param < 0 || param >= paramNames.size()) {
                throw new IllegalArgumentException("Unbekannter Parameter " + param);
            }
        }
    }
}
