package de.swfdtf.physics;

import de.swfdtf.math.Vec3;

import java.util.Arrays;

/**
 * Inkrementeller Dynamic-AABB-Tree (BVH) für die Broadphase ({@code #3623}).
 *
 * <p>Blätter speichern „fette“ AABBs (enge Box + {@code margin} + Bewegungsvorhersage), sodass kleine Bewegungen
 * kein Umhängen erfordern. Beim Einfügen wählt eine Surface-Area-Heuristic (SAH) den kostengünstigsten Geschwister-
 * knoten; auf dem Rückweg zur Wurzel halten AVL-artige Baum-Rotationen die Höhe balanciert. Alle Knotendaten liegen
 * in primitiven Arrays (Struct-of-Arrays), Abfragen nutzen einen wiederverwendeten Stack und sind allokationsfrei.</p>
 *
 * <p>Nicht thread-sicher.</p>
 */
public final class DynamicAabbTree {

    /** Ungültiger Knoten-/Proxy-Index. */
    public static final int NULL_NODE = -1;

    /** Standard-Rand der fetten AABBs. */
    public static final double DEFAULT_MARGIN = 0.1;

    /** Faktor der Bewegungsvorhersage beim Umhängen. */
    private static final double DISPLACEMENT_MULTIPLIER = 4.0;

    /**
     * Callback für Baumabfragen.
     */
    @FunctionalInterface
    public interface ProxyCallback {
        /**
         * Wird für jedes überlappende Blatt aufgerufen.
         *
         * @param proxyId Proxy-ID des Blatts
         * @return {@code false}, um die Abfrage abzubrechen
         */
        boolean hit(int proxyId);
    }

    private final double margin;
    private double[] box;
    private int[] parent;
    private int[] child1;
    private int[] child2;
    private int[] height;
    private int[] userData;
    private int capacity;
    private int freeList;
    private int root = NULL_NODE;
    private int proxyCount;
    private int[] stack = new int[256];

    /**
     * Erzeugt einen leeren Baum mit {@link #DEFAULT_MARGIN}.
     */
    public DynamicAabbTree() {
        this(DEFAULT_MARGIN);
    }

    /**
     * Erzeugt einen leeren Baum.
     *
     * @param margin Rand der fetten AABBs (nicht negativ)
     */
    public DynamicAabbTree(double margin) {
        if (!(margin >= 0.0)) {
            throw new IllegalArgumentException("margin must be >= 0");
        }
        this.margin = margin;
        capacity = 16;
        box = new double[capacity * 6];
        parent = new int[capacity];
        child1 = new int[capacity];
        child2 = new int[capacity];
        height = new int[capacity];
        userData = new int[capacity];
        linkFree(0);
    }

    /**
     * Fügt ein Blatt ein.
     *
     * @param aabb     enge Box des Objekts
     * @param userData beliebiger Nutzerwert
     * @return Proxy-ID
     */
    public int createProxy(Aabb aabb, int userData) {
        int id = allocateNode();
        setBox(id, aabb.minX() - margin, aabb.minY() - margin, aabb.minZ() - margin,
                aabb.maxX() + margin, aabb.maxY() + margin, aabb.maxZ() + margin);
        this.userData[id] = userData;
        height[id] = 0;
        insertLeaf(id);
        proxyCount++;
        return id;
    }

    /**
     * Entfernt ein Blatt.
     *
     * @param proxyId Proxy-ID
     */
    public void destroyProxy(int proxyId) {
        checkLeaf(proxyId);
        removeLeaf(proxyId);
        freeNode(proxyId);
        proxyCount--;
    }

    /**
     * Aktualisiert ein Blatt. Liegt die neue enge Box noch innerhalb der fetten Box, passiert nichts.
     *
     * @param proxyId      Proxy-ID
     * @param aabb         neue enge Box
     * @param displacement Verschiebung seit dem letzten Update (zur Vorhersage-Erweiterung)
     * @return {@code true}, wenn das Blatt neu eingefügt wurde
     */
    public boolean moveProxy(int proxyId, Aabb aabb, Vec3 displacement) {
        checkLeaf(proxyId);
        int o = proxyId * 6;
        if (box[o] <= aabb.minX() && box[o + 1] <= aabb.minY() && box[o + 2] <= aabb.minZ()
                && box[o + 3] >= aabb.maxX() && box[o + 4] >= aabb.maxY() && box[o + 5] >= aabb.maxZ()) {
            return false;
        }
        removeLeaf(proxyId);
        double minX = aabb.minX() - margin;
        double minY = aabb.minY() - margin;
        double minZ = aabb.minZ() - margin;
        double maxX = aabb.maxX() + margin;
        double maxY = aabb.maxY() + margin;
        double maxZ = aabb.maxZ() + margin;
        double dx = displacement.x() * DISPLACEMENT_MULTIPLIER;
        double dy = displacement.y() * DISPLACEMENT_MULTIPLIER;
        double dz = displacement.z() * DISPLACEMENT_MULTIPLIER;
        if (dx < 0) {
            minX += dx;
        } else {
            maxX += dx;
        }
        if (dy < 0) {
            minY += dy;
        } else {
            maxY += dy;
        }
        if (dz < 0) {
            minZ += dz;
        } else {
            maxZ += dz;
        }
        setBox(proxyId, minX, minY, minZ, maxX, maxY, maxZ);
        insertLeaf(proxyId);
        return true;
    }

    /**
     * Liefert die fette Box eines Blatts.
     *
     * @param proxyId Proxy-ID
     * @return fette AABB
     */
    public Aabb fatAabb(int proxyId) {
        checkLeaf(proxyId);
        int o = proxyId * 6;
        return new Aabb(box[o], box[o + 1], box[o + 2], box[o + 3], box[o + 4], box[o + 5]);
    }

    /**
     * Liefert den Nutzerwert eines Blatts.
     *
     * @param proxyId Proxy-ID
     * @return Nutzerwert
     */
    public int userData(int proxyId) {
        checkLeaf(proxyId);
        return userData[proxyId];
    }

    /**
     * Prüft, ob sich die fetten Boxen zweier Blätter überlappen.
     *
     * @param proxyA erstes Blatt
     * @param proxyB zweites Blatt
     * @return {@code true} bei Überlappung
     */
    public boolean fatOverlaps(int proxyA, int proxyB) {
        int a = proxyA * 6;
        int b = proxyB * 6;
        return box[a] <= box[b + 3] && box[a + 3] >= box[b]
                && box[a + 1] <= box[b + 4] && box[a + 4] >= box[b + 1]
                && box[a + 2] <= box[b + 5] && box[a + 5] >= box[b + 2];
    }

    /**
     * Meldet alle Blätter, deren fette Box {@code aabb} überlappt.
     *
     * @param aabb     Abfragebox
     * @param callback Empfänger
     */
    public void query(Aabb aabb, ProxyCallback callback) {
        query(aabb.minX(), aabb.minY(), aabb.minZ(), aabb.maxX(), aabb.maxY(), aabb.maxZ(), callback);
    }

    /**
     * Meldet alle Blätter, deren fette Box die fette Box von {@code proxyId} überlappt (inklusive des Blatts selbst).
     *
     * @param proxyId  Abfrage-Blatt
     * @param callback Empfänger
     */
    public void queryFat(int proxyId, ProxyCallback callback) {
        int o = proxyId * 6;
        query(box[o], box[o + 1], box[o + 2], box[o + 3], box[o + 4], box[o + 5], callback);
    }

    private void query(double minX, double minY, double minZ, double maxX, double maxY, double maxZ,
                       ProxyCallback callback) {
        if (root == NULL_NODE) {
            return;
        }
        int sp = 0;
        stack[sp++] = root;
        while (sp > 0) {
            int node = stack[--sp];
            int o = node * 6;
            if (box[o] > maxX || box[o + 3] < minX || box[o + 1] > maxY || box[o + 4] < minY
                    || box[o + 2] > maxZ || box[o + 5] < minZ) {
                continue;
            }
            if (child1[node] == NULL_NODE) {
                if (!callback.hit(node)) {
                    return;
                }
            } else {
                if (sp + 2 > stack.length) {
                    stack = Arrays.copyOf(stack, stack.length * 2);
                }
                stack[sp++] = child1[node];
                stack[sp++] = child2[node];
            }
        }
    }

    /**
     * Anzahl der Blätter.
     *
     * @return Proxy-Anzahl
     */
    public int proxyCount() {
        return proxyCount;
    }

    /**
     * Höhe des Baums (Blatt = 0, leerer Baum = 0).
     *
     * @return Baumhöhe
     */
    public int height() {
        return root == NULL_NODE ? 0 : height[root];
    }

    /**
     * Prüft alle Strukturinvarianten (Eltern-Verweise, Höhen, Blattanzahl, umschließende Boxen).
     *
     * @throws IllegalStateException bei verletzter Invariante
     */
    public void validate() {
        if (root != NULL_NODE && parent[root] != NULL_NODE) {
            throw new IllegalStateException("root has parent");
        }
        int leaves = validateNode(root);
        if (leaves != proxyCount) {
            throw new IllegalStateException("leaf count " + leaves + " != " + proxyCount);
        }
    }

    private int validateNode(int node) {
        if (node == NULL_NODE) {
            return 0;
        }
        int c1 = child1[node];
        int c2 = child2[node];
        if (c1 == NULL_NODE) {
            if (height[node] != 0) {
                throw new IllegalStateException("leaf height");
            }
            return 1;
        }
        if (parent[c1] != node || parent[c2] != node) {
            throw new IllegalStateException("parent link");
        }
        if (height[node] != 1 + Math.max(height[c1], height[c2])) {
            throw new IllegalStateException("height");
        }
        int o = node * 6;
        for (int k = 0; k < 3; k++) {
            if (box[o + k] > Math.min(box[c1 * 6 + k], box[c2 * 6 + k])
                    || box[o + 3 + k] < Math.max(box[c1 * 6 + 3 + k], box[c2 * 6 + 3 + k])) {
                throw new IllegalStateException("bounds");
            }
        }
        return validateNode(c1) + validateNode(c2);
    }

    // ------------------------------------------------------------------ interne Baumoperationen

    private void checkLeaf(int proxyId) {
        if (proxyId < 0 || proxyId >= capacity || height[proxyId] != 0 || child1[proxyId] != NULL_NODE) {
            throw new IllegalArgumentException("invalid proxy " + proxyId);
        }
    }

    private void linkFree(int from) {
        for (int i = from; i < capacity - 1; i++) {
            parent[i] = i + 1;
            height[i] = -1;
            child1[i] = NULL_NODE;
            child2[i] = NULL_NODE;
        }
        parent[capacity - 1] = NULL_NODE;
        height[capacity - 1] = -1;
        child1[capacity - 1] = NULL_NODE;
        child2[capacity - 1] = NULL_NODE;
        freeList = from;
    }

    private int allocateNode() {
        if (freeList == NULL_NODE) {
            int old = capacity;
            capacity *= 2;
            box = Arrays.copyOf(box, capacity * 6);
            parent = Arrays.copyOf(parent, capacity);
            child1 = Arrays.copyOf(child1, capacity);
            child2 = Arrays.copyOf(child2, capacity);
            height = Arrays.copyOf(height, capacity);
            userData = Arrays.copyOf(userData, capacity);
            linkFree(old);
        }
        int id = freeList;
        freeList = parent[id];
        parent[id] = NULL_NODE;
        child1[id] = NULL_NODE;
        child2[id] = NULL_NODE;
        height[id] = 0;
        return id;
    }

    private void freeNode(int id) {
        parent[id] = freeList;
        height[id] = -1;
        child1[id] = NULL_NODE;
        child2[id] = NULL_NODE;
        freeList = id;
    }

    private void setBox(int id, double minX, double minY, double minZ, double maxX, double maxY, double maxZ) {
        int o = id * 6;
        box[o] = minX;
        box[o + 1] = minY;
        box[o + 2] = minZ;
        box[o + 3] = maxX;
        box[o + 4] = maxY;
        box[o + 5] = maxZ;
    }

    private void setUnion(int target, int a, int b) {
        int t = target * 6;
        int oa = a * 6;
        int ob = b * 6;
        for (int k = 0; k < 3; k++) {
            box[t + k] = Math.min(box[oa + k], box[ob + k]);
            box[t + 3 + k] = Math.max(box[oa + 3 + k], box[ob + 3 + k]);
        }
    }

    private double area(int node) {
        int o = node * 6;
        double dx = box[o + 3] - box[o];
        double dy = box[o + 4] - box[o + 1];
        double dz = box[o + 5] - box[o + 2];
        return 2.0 * (dx * dy + dy * dz + dz * dx);
    }

    private double unionArea(int a, int b) {
        int oa = a * 6;
        int ob = b * 6;
        double dx = Math.max(box[oa + 3], box[ob + 3]) - Math.min(box[oa], box[ob]);
        double dy = Math.max(box[oa + 4], box[ob + 4]) - Math.min(box[oa + 1], box[ob + 1]);
        double dz = Math.max(box[oa + 5], box[ob + 5]) - Math.min(box[oa + 2], box[ob + 2]);
        return 2.0 * (dx * dy + dy * dz + dz * dx);
    }

    private double childCost(int child, int leaf, double inheritance) {
        double cost = unionArea(child, leaf) + inheritance;
        if (child1[child] != NULL_NODE) {
            cost -= area(child);
        }
        return cost;
    }

    private void insertLeaf(int leaf) {
        if (root == NULL_NODE) {
            root = leaf;
            parent[leaf] = NULL_NODE;
            return;
        }
        // SAH-Abstieg: Kosten eines neuen Elternknotens vs. Abstieg in eines der Kinder.
        int index = root;
        while (child1[index] != NULL_NODE) {
            double area = area(index);
            double combined = unionArea(index, leaf);
            double cost = 2.0 * combined;
            double inheritance = 2.0 * (combined - area);
            double cost1 = childCost(child1[index], leaf, inheritance);
            double cost2 = childCost(child2[index], leaf, inheritance);
            if (cost < cost1 && cost < cost2) {
                break;
            }
            index = cost1 < cost2 ? child1[index] : child2[index];
        }
        int sibling = index;
        int oldParent = parent[sibling];
        int newParent = allocateNode();
        parent[newParent] = oldParent;
        setUnion(newParent, leaf, sibling);
        height[newParent] = height[sibling] + 1;
        child1[newParent] = sibling;
        child2[newParent] = leaf;
        parent[sibling] = newParent;
        parent[leaf] = newParent;
        if (oldParent != NULL_NODE) {
            if (child1[oldParent] == sibling) {
                child1[oldParent] = newParent;
            } else {
                child2[oldParent] = newParent;
            }
        } else {
            root = newParent;
        }
        refit(parent[leaf]);
    }

    private void removeLeaf(int leaf) {
        if (leaf == root) {
            root = NULL_NODE;
            return;
        }
        int p = parent[leaf];
        int grand = parent[p];
        int sibling = child1[p] == leaf ? child2[p] : child1[p];
        if (grand != NULL_NODE) {
            if (child1[grand] == p) {
                child1[grand] = sibling;
            } else {
                child2[grand] = sibling;
            }
            parent[sibling] = grand;
            freeNode(p);
            refit(grand);
        } else {
            root = sibling;
            parent[sibling] = NULL_NODE;
            freeNode(p);
        }
        parent[leaf] = NULL_NODE;
    }

    private void refit(int start) {
        int index = start;
        while (index != NULL_NODE) {
            index = balance(index);
            int c1 = child1[index];
            int c2 = child2[index];
            height[index] = 1 + Math.max(height[c1], height[c2]);
            setUnion(index, c1, c2);
            index = parent[index];
        }
    }

    private void replaceChild(int oldParent, int oldChild, int newChild) {
        if (oldParent == NULL_NODE) {
            root = newChild;
        } else if (child1[oldParent] == oldChild) {
            child1[oldParent] = newChild;
        } else {
            child2[oldParent] = newChild;
        }
    }

    /** AVL-artige Rotation: hebt das höhere Kind an, wenn die Höhendifferenz größer als 1 ist. */
    private int balance(int a) {
        if (child1[a] == NULL_NODE || height[a] < 2) {
            return a;
        }
        int b = child1[a];
        int c = child2[a];
        int bal = height[c] - height[b];
        if (bal > 1) {
            int f = child1[c];
            int g = child2[c];
            child1[c] = a;
            parent[c] = parent[a];
            parent[a] = c;
            replaceChild(parent[c], a, c);
            if (height[f] > height[g]) {
                child2[c] = f;
                child2[a] = g;
                parent[g] = a;
                setUnion(a, b, g);
                setUnion(c, a, f);
                height[a] = 1 + Math.max(height[b], height[g]);
                height[c] = 1 + Math.max(height[a], height[f]);
            } else {
                child2[c] = g;
                child2[a] = f;
                parent[f] = a;
                setUnion(a, b, f);
                setUnion(c, a, g);
                height[a] = 1 + Math.max(height[b], height[f]);
                height[c] = 1 + Math.max(height[a], height[g]);
            }
            return c;
        }
        if (bal < -1) {
            int d = child1[b];
            int e = child2[b];
            child1[b] = a;
            parent[b] = parent[a];
            parent[a] = b;
            replaceChild(parent[b], a, b);
            if (height[d] > height[e]) {
                child2[b] = d;
                child1[a] = e;
                parent[e] = a;
                setUnion(a, c, e);
                setUnion(b, a, d);
                height[a] = 1 + Math.max(height[c], height[e]);
                height[b] = 1 + Math.max(height[a], height[d]);
            } else {
                child2[b] = e;
                child1[a] = d;
                parent[d] = a;
                setUnion(a, c, d);
                setUnion(b, a, e);
                height[a] = 1 + Math.max(height[c], height[d]);
                height[b] = 1 + Math.max(height[a], height[e]);
            }
            return b;
        }
        return a;
    }
}
