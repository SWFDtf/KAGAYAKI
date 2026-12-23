package de.swfdtf.core;

import java.util.Arrays;

/**
 * ECS-kompatible Transform-Hierarchie mit Dirty-Flag-Propagierung ({@code #1704}).
 *
 * <p>Jeder Knoten trägt eine lokale Matrix (spaltenweise 4×4), eine Weltmatrix und eine Normalmatrix. Eine
 * Änderung über {@link #setLocal(int, float[])} markiert nur den Knoten und trägt ihn in eine Dirty-Liste ein;
 * es gibt keinen Vollscan über alle Knoten. {@link #update()} berechnet nur die obersten geänderten Knoten
 * ({@code Dirty-Wurzeln}) neu: Jeder Teilbaum wird genau einmal durchlaufen, auch wenn darin weitere Knoten
 * geändert wurden.</p>
 *
 * <p>Die Normalmatrix ist die Kofaktormatrix der oberen 3×3-Weltmatrix. Sie entspricht {@code det(M)·(M⁻¹)ᵀ} und
 * liefert nach Normalisierung dieselbe Richtung wie die Inverse-Transponierte, ist aber auch für singuläre
 * Matrizen definiert. Nicht thread-sicher; gedacht für den Simulations-Thread.</p>
 */
public final class DirtyTransformTree {

    /** Floats je 4×4-Matrix. */
    public static final int MATRIX_FLOATS = 16;

    /** Floats je Normalmatrix (3×3). */
    public static final int NORMAL_FLOATS = 9;

    private static final int NONE = -1;

    private final long[] entityOfNode;
    private final int[] parentOfNode;
    private final int[] firstChildOfNode;
    private final int[] nextSiblingOfNode;
    private final float[] localByNode;
    private final float[] worldByNode;
    private final float[] normalByNode;
    private final boolean[] dirtyOfNode;
    private final int[] dirtyList;
    private int dirtyCount;
    private int nodeCount;
    private int lastRootCount;
    private int lastNodeCount;
    private int[] stack = new int[16];

    /**
     * Erzeugt eine leere Hierarchie.
     *
     * @param capacity maximale Knotenanzahl
     * @throws IllegalArgumentException wenn {@code capacity < 1}
     */
    public DirtyTransformTree(int capacity) {
        if (capacity < 1) {
            throw new IllegalArgumentException("capacity must be >= 1");
        }
        entityOfNode = new long[capacity];
        parentOfNode = new int[capacity];
        firstChildOfNode = new int[capacity];
        nextSiblingOfNode = new int[capacity];
        localByNode = new float[capacity * MATRIX_FLOATS];
        worldByNode = new float[capacity * MATRIX_FLOATS];
        normalByNode = new float[capacity * NORMAL_FLOATS];
        dirtyOfNode = new boolean[capacity];
        dirtyList = new int[capacity];
    }

    /**
     * Legt einen Wurzelknoten mit Einheitsmatrix an.
     *
     * @param entity zugehörige Entity
     * @return Knoten-ID
     * @throws IllegalStateException wenn die Kapazität erschöpft ist
     */
    public int addRoot(long entity) {
        return addNode(entity, NONE);
    }

    /**
     * Legt einen Kindknoten mit Einheitsmatrix an.
     *
     * @param entity zugehörige Entity
     * @param parent Knoten-ID des Elternknotens
     * @return Knoten-ID
     * @throws IllegalArgumentException wenn {@code parent} nicht existiert
     * @throws IllegalStateException    wenn die Kapazität erschöpft ist
     */
    public int addChild(long entity, int parent) {
        checkNode(parent);
        return addNode(entity, parent);
    }

    private int addNode(long entity, int parent) {
        if (nodeCount == entityOfNode.length) {
            throw new IllegalStateException("hierarchy capacity exhausted");
        }
        int node = nodeCount++;
        entityOfNode[node] = entity;
        parentOfNode[node] = parent;
        firstChildOfNode[node] = NONE;
        nextSiblingOfNode[node] = NONE;
        if (parent != NONE) {
            nextSiblingOfNode[node] = firstChildOfNode[parent];
            firstChildOfNode[parent] = node;
        }
        identity(localByNode, node * MATRIX_FLOATS);
        markDirty(node);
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
     * Liefert die Entity eines Knotens.
     *
     * @param node Knoten-ID
     * @return Entity-Handle
     */
    public long entity(int node) {
        return entityOfNode[checkNode(node)];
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
     * Setzt die lokale Matrix und markiert den Knoten als geändert.
     *
     * @param node   Knoten-ID
     * @param matrix 16 Floats (spaltenweise 4×4)
     * @throws NullPointerException     wenn {@code matrix} {@code null} ist
     * @throws IllegalArgumentException wenn {@code matrix} nicht 16 Floats enthält
     */
    public void setLocal(int node, float[] matrix) {
        checkNode(node);
        if (matrix.length != MATRIX_FLOATS) {
            throw new IllegalArgumentException("matrix needs " + MATRIX_FLOATS + " floats");
        }
        System.arraycopy(matrix, 0, localByNode, node * MATRIX_FLOATS, MATRIX_FLOATS);
        markDirty(node);
    }

    /**
     * Liefert die aktuell gespeicherte lokale Matrix.
     *
     * @param node Knoten-ID
     * @param out  Ziel (16 Floats)
     */
    public void local(int node, float[] out) {
        System.arraycopy(localByNode, checkNode(node) * MATRIX_FLOATS, out, 0, MATRIX_FLOATS);
    }

    /**
     * Liefert die Anzahl der Knoten, die seit dem letzten Aufruf von {@link #update()} in der Dirty-Liste stehen.
     *
     * @return Anzahl geänderter Knoten
     */
    public int dirtyCount() {
        return dirtyCount;
    }

    /**
     * Berechnet alle geänderten Teilbäume neu. Ohne Änderungen geschieht nichts.
     *
     * @return Anzahl der neu berechneten Teilbäume (oberste geänderte Knoten)
     */
    public int update() {
        lastRootCount = 0;
        lastNodeCount = 0;
        for (int i = 0; i < dirtyCount; i++) {
            int node = dirtyList[i];
            if (isTopmostDirty(node)) {
                lastRootCount++;
            }
        }
        for (int i = 0; i < dirtyCount; i++) {
            int node = dirtyList[i];
            if (dirtyOfNode[node] && isTopmostDirty(node)) {
                recomputeSubtree(node);
            }
        }
        for (int i = 0; i < dirtyCount; i++) {
            dirtyOfNode[dirtyList[i]] = false;
        }
        dirtyCount = 0;
        return lastRootCount;
    }

    /**
     * Liefert die Anzahl der Teilbäume des letzten {@link #update()}-Aufrufs.
     *
     * @return Teilbaumanzahl
     */
    public int lastRootCount() {
        return lastRootCount;
    }

    /**
     * Liefert die Anzahl der im letzten {@link #update()} neu berechneten Knoten.
     *
     * @return Knotenanzahl
     */
    public int lastNodeCount() {
        return lastNodeCount;
    }

    /**
     * Kopiert die Weltmatrix eines Knotens.
     *
     * @param node Knoten-ID
     * @param out  Ziel (16 Floats)
     */
    public void worldMatrix(int node, float[] out) {
        System.arraycopy(worldByNode, checkNode(node) * MATRIX_FLOATS, out, 0, MATRIX_FLOATS);
    }

    /**
     * Kopiert die Normalmatrix eines Knotens (Kofaktormatrix der oberen 3×3-Weltmatrix, spaltenweise).
     *
     * @param node Knoten-ID
     * @param out  Ziel (9 Floats)
     */
    public void normalMatrix(int node, float[] out) {
        System.arraycopy(normalByNode, checkNode(node) * NORMAL_FLOATS, out, 0, NORMAL_FLOATS);
    }

    /**
     * Multipliziert zwei spaltenweise 4×4-Matrizen: {@code out = a * b}. Die Bereiche von {@code out} und
     * {@code a}/{@code b} dürfen sich nicht überlappen.
     *
     * @param a   linke Matrix
     * @param ao  Offset in {@code a}
     * @param b   rechte Matrix
     * @param bo  Offset in {@code b}
     * @param out Ziel
     * @param oo  Offset in {@code out}
     */
    public static void multiply(float[] a, int ao, float[] b, int bo, float[] out, int oo) {
        for (int c = 0; c < 4; c++) {
            for (int r = 0; r < 4; r++) {
                float sum = 0.0f;
                for (int k = 0; k < 4; k++) {
                    sum += a[ao + k * 4 + r] * b[bo + c * 4 + k];
                }
                out[oo + c * 4 + r] = sum;
            }
        }
    }

    private boolean isTopmostDirty(int node) {
        for (int p = parentOfNode[node]; p != NONE; p = parentOfNode[p]) {
            if (dirtyOfNode[p]) {
                return false;
            }
        }
        return true;
    }

    private void markDirty(int node) {
        if (!dirtyOfNode[node]) {
            dirtyOfNode[node] = true;
            dirtyList[dirtyCount++] = node;
        }
    }

    private void recomputeSubtree(int root) {
        int top = 0;
        stack[top++] = root;
        while (top > 0) {
            int node = stack[--top];
            computeNode(node);
            dirtyOfNode[node] = false;
            lastNodeCount++;
            for (int child = firstChildOfNode[node]; child != NONE; child = nextSiblingOfNode[child]) {
                if (top == stack.length) {
                    stack = Arrays.copyOf(stack, stack.length * 2);
                }
                stack[top++] = child;
            }
        }
    }

    private void computeNode(int node) {
        int offset = node * MATRIX_FLOATS;
        int parent = parentOfNode[node];
        if (parent == NONE) {
            System.arraycopy(localByNode, offset, worldByNode, offset, MATRIX_FLOATS);
        } else {
            // Welt(Knoten) = Welt(Eltern) * Lokal(Knoten); Eltern-Welt ist bereits aktuell (Oberstes-zuerst-Reihenfolge).
            multiply(worldByNode, parent * MATRIX_FLOATS, localByNode, offset, worldByNode, offset);
        }
        cofactor3(worldByNode, offset, normalByNode, node * NORMAL_FLOATS);
    }

    /**
     * Berechnet die Kofaktormatrix der oberen 3×3-Teilmatrix einer spaltenweisen 4×4-Matrix.
     *
     * @param m   Quelle (4×4, spaltenweise)
     * @param mo  Offset in {@code m}
     * @param out Ziel (9 Floats, spaltenweise)
     * @param oo  Offset in {@code out}
     */
    private static void cofactor3(float[] m, int mo, float[] out, int oo) {
        float a = m[mo];
        float b = m[mo + 1];
        float c = m[mo + 2];
        float d = m[mo + 4];
        float e = m[mo + 5];
        float f = m[mo + 6];
        float g = m[mo + 8];
        float h = m[mo + 9];
        float i = m[mo + 10];
        out[oo] = e * i - f * h;
        out[oo + 1] = -(d * i - f * g);
        out[oo + 2] = d * h - e * g;
        out[oo + 3] = -(b * i - c * h);
        out[oo + 4] = a * i - c * g;
        out[oo + 5] = -(a * h - b * g);
        out[oo + 6] = b * f - c * e;
        out[oo + 7] = -(a * f - c * d);
        out[oo + 8] = a * e - b * d;
    }

    private static void identity(float[] target, int offset) {
        Arrays.fill(target, offset, offset + MATRIX_FLOATS, 0.0f);
        target[offset] = 1.0f;
        target[offset + 5] = 1.0f;
        target[offset + 10] = 1.0f;
        target[offset + 15] = 1.0f;
    }

    private int checkNode(int node) {
        if (node < 0 || node >= nodeCount) {
            throw new IndexOutOfBoundsException("node " + node + " outside [0, " + nodeCount + ")");
        }
        return node;
    }
}
