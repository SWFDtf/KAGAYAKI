package de.swfdtf.audio;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Baut einen modularen DSP-Graphen auf und kompiliert ihn per Kahn-Topologiesortierung in einen
 * allokationsfreien {@code float[][]}-Ausführungsplan ({@link CompiledAudioGraph}, {@code #2022}).
 *
 * <p>Der Compiler selbst darf allokieren (er läuft auf dem Steuer-Thread); nur der erzeugte Plan
 * ist für den Render-Thread bestimmt.</p>
 */
public final class AudioGraphCompiler {

    private final List<String> names = new ArrayList<>();
    private final List<DspNode> nodes = new ArrayList<>();
    private final List<int[]> edges = new ArrayList<>();
    private int outputNode = -1;

    /** Erzeugt einen leeren Graphen. */
    public AudioGraphCompiler() {
    }

    /**
     * Fügt einen Knoten hinzu.
     *
     * @param name eindeutiger Anzeigename
     * @param node DSP-Knoten
     * @return Knotenindex
     */
    public int addNode(String name, DspNode node) {
        Objects.requireNonNull(name, "name must not be null");
        Objects.requireNonNull(node, "node must not be null");
        if (names.contains(name)) {
            throw new IllegalArgumentException("Duplicate DSP node name: " + name);
        }
        names.add(name);
        nodes.add(node);
        return nodes.size() - 1;
    }

    /**
     * Verbindet den Ausgang von {@code from} mit dem (summierenden) Eingang von {@code to}.
     *
     * @param from Quellknoten
     * @param to   Zielknoten
     */
    public void connect(int from, int to) {
        checkIndex(from);
        checkIndex(to);
        if (from == to) {
            throw new IllegalArgumentException("Self-loop on DSP node " + names.get(from));
        }
        edges.add(new int[] {from, to});
    }

    /**
     * Legt den Knoten fest, dessen Ausgabe der Render-Block liefert.
     *
     * @param node Ausgabeknoten
     */
    public void setOutput(int node) {
        checkIndex(node);
        outputNode = node;
    }

    /**
     * Anzahl bisher registrierter Knoten.
     *
     * @return Knotenzahl
     */
    public int nodeCount() {
        return nodes.size();
    }

    /**
     * Kompiliert den Graphen per Kahn-Algorithmus (stabil nach Knotenindex).
     *
     * @param blockFrames Blockgröße in Frames
     * @return ausführbarer, allokationsfreier Plan
     * @throws IllegalStateException bei Zyklen oder fehlendem Ausgabeknoten
     */
    public CompiledAudioGraph compile(int blockFrames) {
        if (blockFrames <= 0) {
            throw new IllegalArgumentException("blockFrames must be > 0");
        }
        if (outputNode < 0) {
            throw new IllegalStateException("No output node set");
        }
        int n = nodes.size();
        int[] inDegree = new int[n];
        List<List<Integer>> successors = new ArrayList<>(n);
        List<List<Integer>> predecessors = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
            successors.add(new ArrayList<>());
            predecessors.add(new ArrayList<>());
        }
        for (int[] e : edges) {
            successors.get(e[0]).add(e[1]);
            predecessors.get(e[1]).add(e[0]);
            inDegree[e[1]]++;
        }
        int[] order = new int[n];
        int[] queue = new int[n];
        int head = 0;
        int tail = 0;
        for (int i = 0; i < n; i++) {
            if (inDegree[i] == 0) {
                queue[tail++] = i;
            }
        }
        int count = 0;
        while (head < tail) {
            int v = queue[head++];
            order[count++] = v;
            for (int s : successors.get(v)) {
                if (--inDegree[s] == 0) {
                    queue[tail++] = s;
                }
            }
        }
        if (count != n) {
            List<String> cyclic = new ArrayList<>();
            for (int i = 0; i < n; i++) {
                if (inDegree[i] > 0) {
                    cyclic.add(names.get(i));
                }
            }
            throw new IllegalStateException("DSP graph contains a cycle through " + cyclic);
        }
        int[][] inputs = new int[n][];
        for (int i = 0; i < n; i++) {
            List<Integer> preds = predecessors.get(i);
            inputs[i] = new int[preds.size()];
            for (int k = 0; k < preds.size(); k++) {
                inputs[i][k] = preds.get(k);
            }
        }
        return new CompiledAudioGraph(nodes.toArray(new DspNode[0]), names.toArray(new String[0]),
                order, inputs, outputNode, blockFrames);
    }

    private void checkIndex(int index) {
        if (index < 0 || index >= nodes.size()) {
            throw new IndexOutOfBoundsException("Unknown DSP node index " + index);
        }
    }
}
