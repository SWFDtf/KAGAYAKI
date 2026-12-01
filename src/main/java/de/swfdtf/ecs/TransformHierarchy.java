package de.swfdtf.ecs;

import java.util.Arrays;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.RecursiveAction;

/**
 * Hierarchische Parent-Child-Beziehungen mit Breadth-First-Level-Sortierung ({@code #3441}).
 *
 * <p>Knoten tragen eine {@code Depth}-Komponente ({@link #depth(int)}: Wurzel = 0). {@link #rebuild()} sortiert
 * alle Knoten stabil nach Tiefe in ein zusammenhängendes Structure-of-Arrays-Layout (lokale und Welt-Matrizen als
 * {@code float[16 * n]}, spaltenweise 4×4). Alle Knoten einer Tiefe liegen dadurch in einem lückenlosen Bereich,
 * und ihre Eltern liegen vollständig im Bereich der vorherigen Tiefe. Die Propagation
 * {@code world[child] = world[parent] * local[child]} läuft Tiefe für Tiefe; innerhalb einer Tiefe schreibt jeder
 * Knoten nur seine eigene Matrix und liest nur bereits fertige Eltern-Matrizen — die Bereiche können daher ohne
 * Locks parallel bearbeitet werden ({@link #propagateParallel(ForkJoinPool)}).</p>
 *
 * <p>Strukturelle Änderungen ({@link #addRoot}, {@link #addChild}) erfordern ein erneutes {@link #rebuild()};
 * {@link #setLocal(int, float[])} wirkt auch nach dem Rebuild direkt.</p>
 */
public final class TransformHierarchy {

    /** Floats je 4×4-Matrix. */
    public static final int MATRIX_FLOATS = 16;

    /** Mindestanzahl Knoten je parallelem Teilauftrag. */
    public static final int PARALLEL_GRAIN = 1024;

    private final long[] entityOfNode;
    private final int[] parentOfNode;
    private final int[] depthOfNode;
    private final float[] localByNode;
    private int nodeCount;

    private int[] sortedOfNode = new int[0];
    private int[] nodeOfSorted = new int[0];
    private int[] parentSorted = new int[0];
    private float[] localSorted = new float[0];
    private float[] worldSorted = new float[0];
    private int[] levelStart = new int[] {0};
    private boolean built;

    /**
     * Erzeugt eine leere Hierarchie.
     *
     * @param capacity maximale Knotenanzahl
     * @throws IllegalArgumentException wenn {@code capacity < 1}
     */
    public TransformHierarchy(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be >= 1");
        }
        entityOfNode = new long[capacity];
        parentOfNode = new int[capacity];
        depthOfNode = new int[capacity];
        localByNode = new float[capacity * MATRIX_FLOATS];
    }

    /**
     * Legt einen Wurzelknoten (Tiefe 0) mit Einheitsmatrix an.
     *
     * @param entity zugehörige Entity
     * @return Knoten-ID
     */
    public int addRoot(long entity) {
        return addNode(entity, -1, 0);
    }

    /**
     * Legt einen Kindknoten (Tiefe = Elterntiefe + 1) mit Einheitsmatrix an.
     *
     * @param entity zugehörige Entity
     * @param parent Knoten-ID des Elternknotens
     * @return Knoten-ID
     * @throws IllegalArgumentException wenn {@code parent} nicht existiert
     */
    public int addChild(long entity, int parent) {
        if (parent < 0 || parent >= nodeCount) {
            throw new IllegalArgumentException("unknown parent node " + parent);
        }
        return addNode(entity, parent, depthOfNode[parent] + 1);
    }

    private int addNode(long entity, int parent, int depth) {
        if (nodeCount == entityOfNode.length) {
            throw new IllegalStateException("hierarchy capacity exhausted");
        }
        int node = nodeCount++;
        entityOfNode[node] = entity;
        parentOfNode[node] = parent;
        depthOfNode[node] = depth;
        identity(localByNode, node * MATRIX_FLOATS);
        built = false;
        return node;
    }

    /**
     * Liefert die Anzahl Knoten.
     *
     * @return Knotenanzahl
     */
    public int nodeCount() {
        return nodeCount;
    }

    /**
     * Liefert die {@code Depth}-Komponente eines Knotens.
     *
     * @param node Knoten-ID
     * @return Tiefe (Wurzel = 0)
     */
    public int depth(int node) {
        return depthOfNode[checkNode(node)];
    }

    /**
     * Liefert den Elternknoten.
     *
     * @param node Knoten-ID
     * @return Eltern-ID oder {@code -1} für Wurzeln
     */
    public int parent(int node) {
        return parentOfNode[checkNode(node)];
    }

    /**
     * Liefert die Entity eines Knotens.
     *
     * @param node Knoten-ID
     * @return Entity-Handle
     */
    public long entity(int node) {
        return entityOfNode[checkNode(node)];
    }

    /**
     * Setzt die lokale Matrix (spaltenweise 4×4).
     *
     * @param node   Knoten-ID
     * @param matrix 16 Floats
     */
    public void setLocal(int node, float[] matrix) {
        checkNode(node);
        System.arraycopy(matrix, 0, localByNode, node * MATRIX_FLOATS, MATRIX_FLOATS);
        if (built) {
            System.arraycopy(matrix, 0, localSorted, sortedOfNode[node] * MATRIX_FLOATS, MATRIX_FLOATS);
        }
    }

    /**
     * Sortiert alle Knoten stabil nach Tiefe (Breadth-First-Level-Ordnung) in das SoA-Layout.
     */
    public void rebuild() {
        int n = nodeCount;
        int maxDepth = 0;
        for (int i = 0; i < n; i++) {
            maxDepth = Math.max(maxDepth, depthOfNode[i]);
        }
        int levels = n == 0 ? 0 : maxDepth + 1;
        int[] starts = new int[levels + 1];
        for (int i = 0; i < n; i++) {
            starts[depthOfNode[i] + 1]++;
        }
        for (int l = 0; l < levels; l++) {
            starts[l + 1] += starts[l];
        }
        int[] cursor = Arrays.copyOf(starts, levels + 1);
        sortedOfNode = new int[n];
        nodeOfSorted = new int[n];
        for (int i = 0; i < n; i++) {
            int position = cursor[depthOfNode[i]]++;
            sortedOfNode[i] = position;
            nodeOfSorted[position] = i;
        }
        parentSorted = new int[n];
        localSorted = new float[n * MATRIX_FLOATS];
        worldSorted = new float[n * MATRIX_FLOATS];
        for (int s = 0; s < n; s++) {
            int node = nodeOfSorted[s];
            int parent = parentOfNode[node];
            parentSorted[s] = parent < 0 ? -1 : sortedOfNode[parent];
            System.arraycopy(localByNode, node * MATRIX_FLOATS, localSorted, s * MATRIX_FLOATS, MATRIX_FLOATS);
        }
        levelStart = starts;
        built = true;
    }

    /**
     * Liefert die Anzahl Tiefenstufen (nach {@link #rebuild()}).
     *
     * @return Stufenanzahl
     */
    public int levelCount() {
        requireBuilt();
        return levelStart.length - 1;
    }

    /**
     * Liefert die Anzahl Knoten einer Tiefenstufe (nach {@link #rebuild()}).
     *
     * @param level Tiefe
     * @return Knotenanzahl
     */
    public int levelSize(int level) {
        requireBuilt();
        return levelStart[level + 1] - levelStart[level];
    }

    /**
     * Liefert die Position eines Knotens im tiefensortierten Layout.
     *
     * @param node Knoten-ID
     * @return sortierter Index
     */
    public int sortedIndex(int node) {
        requireBuilt();
        return sortedOfNode[checkNode(node)];
    }

    /**
     * Propagiert alle Weltmatrizen sequentiell Tiefe für Tiefe.
     */
    public void propagate() {
        requireBuilt();
        for (int level = 0; level < levelStart.length - 1; level++) {
            propagateRange(levelStart[level], levelStart[level + 1]);
        }
    }

    /**
     * Propagiert eine einzelne Tiefenstufe sequentiell (alle flacheren Stufen müssen bereits propagiert sein).
     *
     * @param level Tiefe
     */
    public void propagateLevel(int level) {
        requireBuilt();
        propagateRange(levelStart[level], levelStart[level + 1]);
    }

    /**
     * Propagiert alle Weltmatrizen parallel: Tiefe für Tiefe, innerhalb einer Tiefe in Bereichen von mindestens
     * {@link #PARALLEL_GRAIN} Knoten per Work-Stealing. Ergebnis ist bitgleich zu {@link #propagate()}.
     *
     * @param pool Fork-Join-Pool
     */
    public void propagateParallel(ForkJoinPool pool) {
        requireBuilt();
        pool.invoke(new LevelsTask());
    }

    /**
     * Kopiert die Weltmatrix eines Knotens.
     *
     * @param node Knoten-ID
     * @param out  Ziel (16 Floats)
     */
    public void worldMatrix(int node, float[] out) {
        requireBuilt();
        System.arraycopy(worldSorted, sortedOfNode[checkNode(node)] * MATRIX_FLOATS, out, 0, MATRIX_FLOATS);
    }

    /**
     * Liefert die Weltmatrizen im tiefensortierten Layout (die Speicherung selbst).
     *
     * @return {@code float[16 * nodeCount]}
     */
    public float[] worldMatrices() {
        requireBuilt();
        return worldSorted;
    }

    /**
     * Multipliziert zwei spaltenweise 4×4-Matrizen: {@code out = a * b}.
     *
     * @param a   linke Matrix
     * @param ao  Offset in {@code a}
     * @param b   rechte Matrix
     * @param bo  Offset in {@code b}
     * @param out Ziel
     * @param oo  Offset in {@code out}
     */
    public static void multiply(float[] a, int ao, float[] b, int bo, float[] out, int oo) {
        float a00 = a[ao];
        float a10 = a[ao + 1];
        float a20 = a[ao + 2];
        float a30 = a[ao + 3];
        float a01 = a[ao + 4];
        float a11 = a[ao + 5];
        float a21 = a[ao + 6];
        float a31 = a[ao + 7];
        float a02 = a[ao + 8];
        float a12 = a[ao + 9];
        float a22 = a[ao + 10];
        float a32 = a[ao + 11];
        float a03 = a[ao + 12];
        float a13 = a[ao + 13];
        float a23 = a[ao + 14];
        float a33 = a[ao + 15];
        for (int c = 0; c < 4; c++) {
            float b0 = b[bo + c * 4];
            float b1 = b[bo + c * 4 + 1];
            float b2 = b[bo + c * 4 + 2];
            float b3 = b[bo + c * 4 + 3];
            out[oo + c * 4] = a00 * b0 + a01 * b1 + a02 * b2 + a03 * b3;
            out[oo + c * 4 + 1] = a10 * b0 + a11 * b1 + a12 * b2 + a13 * b3;
            out[oo + c * 4 + 2] = a20 * b0 + a21 * b1 + a22 * b2 + a23 * b3;
            out[oo + c * 4 + 3] = a30 * b0 + a31 * b1 + a32 * b2 + a33 * b3;
        }
    }

    private void propagateRange(int from, int to) {
        float[] local = localSorted;
        float[] world = worldSorted;
        int[] parents = parentSorted;
        for (int s = from; s < to; s++) {
            int parent = parents[s];
            if (parent < 0) {
                System.arraycopy(local, s * MATRIX_FLOATS, world, s * MATRIX_FLOATS, MATRIX_FLOATS);
            } else {
                multiply(world, parent * MATRIX_FLOATS, local, s * MATRIX_FLOATS, world, s * MATRIX_FLOATS);
            }
        }
    }

    private void requireBuilt() {
        if (!built) {
            throw new IllegalStateException("hierarchy changed: call rebuild() first");
        }
    }

    private int checkNode(int node) {
        if (node < 0 || node >= nodeCount) {
            throw new IndexOutOfBoundsException("node " + node + " outside [0, " + nodeCount + ")");
        }
        return node;
    }

    private static void identity(float[] target, int offset) {
        Arrays.fill(target, offset, offset + MATRIX_FLOATS, 0.0f);
        target[offset] = 1.0f;
        target[offset + 5] = 1.0f;
        target[offset + 10] = 1.0f;
        target[offset + 15] = 1.0f;
    }

    /** Wurzel-Task: Tiefen nacheinander, je Tiefe Fork/Join der Bereiche (Barriere zwischen den Tiefen). */
    private final class LevelsTask extends RecursiveAction {
        private static final long serialVersionUID = 1L;

        @Override
        protected void compute() {
            for (int level = 0; level < levelStart.length - 1; level++) {
                int from = levelStart[level];
                int to = levelStart[level + 1];
                if (to - from <= PARALLEL_GRAIN) {
                    propagateRange(from, to);
                } else {
                    new RangeTask(from, to).invoke();
                }
            }
        }
    }

    /** Teilbereich einer Tiefe; teilt sich rekursiv bis {@link #PARALLEL_GRAIN}. */
    private final class RangeTask extends RecursiveAction {
        private static final long serialVersionUID = 1L;
        private final int from;
        private final int to;

        RangeTask(int from, int to) {
            this.from = from;
            this.to = to;
        }

        @Override
        protected void compute() {
            if (to - from <= PARALLEL_GRAIN) {
                propagateRange(from, to);
                return;
            }
            int mid = (from + to) >>> 1;
            invokeAll(new RangeTask(from, mid), new RangeTask(mid, to));
        }
    }
}
