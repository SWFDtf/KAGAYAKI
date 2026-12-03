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

    /**
     * Callback für Strahlabfragen ({@link #raycast}).
     */
    @FunctionalInterface
    public interface RayCallback {
        /**
         * Wird für jedes vom Strahl getroffene Blatt aufgerufen, nahe Blätter zuerst (Heuristik).
         *
         * @param proxyId Proxy-ID des Blatts
         * @param maxT    aktuelle Obergrenze der Strahldistanz
         * @return neue Obergrenze (nicht größer als {@code maxT}); ein negativer Wert bricht die Abfrage ab
         */
        double hit(int proxyId, double maxT);
    }

    /** Veränderlicher Arbeitsspeicher einer Strahlabfrage (Strahlparameter und Traversierungs-Stack). */
    public static final class RayCursor {
        private double rayX;
        private double rayY;
        private double rayZ;
        private double rayInvX;
        private double rayInvY;
        private double rayInvZ;
        private double rayExtX;
        private double rayExtY;
        private double rayExtZ;
        private int rayNearX;
        private int rayNearY;
        private int rayNearZ;
        private double rayMax;
        private int[] stack = new int[256];
        private double[] stackEntry = new double[256];

        /** Erzeugt einen Cursor. */
        public RayCursor() {
        }
    }

    private final RayCursor defaultCursor = new RayCursor();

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

    void query(double minX, double minY, double minZ, double maxX, double maxY, double maxZ,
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
     * Strahlabfrage mit Early-Exit ({@code #3636}, {@code #3637}): traversiert den Baum entlang des Strahls, besucht
     * nahe Kinder zuerst und beschneidet Teilbäume jenseits der vom Callback gemeldeten Obergrenze. Mit einer
     * Aufweitung {@code (ex, ey, ez) > 0} werden die Knotenboxen um diese Halbausdehnung vergrößert (Sweep einer Form
     * mit dieser Ausdehnung um den Strahlursprung). Allokationsfrei.
     *
     * @param ox       Ursprung x
     * @param oy       Ursprung y
     * @param oz       Ursprung z
     * @param dx       Richtung x (nicht notwendig normiert; {@code maxT} gilt in Vielfachen davon)
     * @param dy       Richtung y
     * @param dz       Richtung z
     * @param maxT     maximale Strahlparameter-Obergrenze
     * @param ex       Aufweitung x
     * @param ey       Aufweitung y
     * @param ez       Aufweitung z
     * @param callback Empfänger, liefert die jeweils neue Obergrenze
     */
    public void raycast(double ox, double oy, double oz, double dx, double dy, double dz, double maxT,
                        double ex, double ey, double ez, RayCallback callback) {
        raycast(defaultCursor, ox, oy, oz, dx, dy, dz, maxT, ex, ey, ez, callback);
    }

    /**
     * Wie {@link #raycast(double, double, double, double, double, double, double, double, double, double,
     * RayCallback)}, aber mit eigenem {@link RayCursor}: Mehrere Threads dürfen den Baum gleichzeitig abfragen,
     * solange jeder seinen eigenen Cursor nutzt und der Baum währenddessen nicht verändert wird.
     *
     * @param c        Arbeitsspeicher des aufrufenden Threads
     * @param ox       Ursprung x
     * @param oy       Ursprung y
     * @param oz       Ursprung z
     * @param dx       Richtung x
     * @param dy       Richtung y
     * @param dz       Richtung z
     * @param maxT     maximale Strahlparameter-Obergrenze
     * @param ex       Aufweitung x
     * @param ey       Aufweitung y
     * @param ez       Aufweitung z
     * @param callback Empfänger, liefert die jeweils neue Obergrenze
     */
    public void raycast(RayCursor c, double ox, double oy, double oz, double dx, double dy, double dz, double maxT,
                        double ex, double ey, double ez, RayCallback callback) {
        if (root == NULL_NODE) {
            return;
        }
        c.rayX = ox;
        c.rayY = oy;
        c.rayZ = oz;
        // Richtungsabhängig vorberechnet: Nah-/Fern-Ebene je Achse. Eine Null-Komponente bekommt einen riesigen
        // positiven Kehrwert, sodass der Slab-Test ohne Sonderfall (verzweigungsfrei) korrekt bleibt.
        c.rayInvX = dx != 0.0 ? 1.0 / dx : 1e300;
        c.rayInvY = dy != 0.0 ? 1.0 / dy : 1e300;
        c.rayInvZ = dz != 0.0 ? 1.0 / dz : 1e300;
        c.rayNearX = c.rayInvX < 0.0 ? 3 : 0;
        c.rayNearY = c.rayInvY < 0.0 ? 4 : 1;
        c.rayNearZ = c.rayInvZ < 0.0 ? 5 : 2;
        c.rayExtX = c.rayInvX < 0.0 ? ex : -ex;
        c.rayExtY = c.rayInvY < 0.0 ? ey : -ey;
        c.rayExtZ = c.rayInvZ < 0.0 ? ez : -ez;
        c.rayMax = maxT;
        if (c.stackEntry.length < c.stack.length) {
            c.stackEntry = new double[c.stack.length];
        }
        double rootEntry = rayEntry(c, root);
        if (rootEntry == Double.POSITIVE_INFINITY) {
            return;
        }
        int sp = 0;
        c.stack[sp] = root;
        c.stackEntry[sp++] = rootEntry;
        while (sp > 0) {
            sp--;
            if (c.stackEntry[sp] > c.rayMax) {
                continue; // inzwischen durch eine nähere Obergrenze beschnitten
            }
            int node = c.stack[sp];
            int c1 = child1[node];
            if (c1 == NULL_NODE) {
                double next = callback.hit(node, c.rayMax);
                if (next < 0.0) {
                    return;
                }
                if (next < c.rayMax) {
                    c.rayMax = next;
                }
                continue;
            }
            int c2 = child2[node];
            double t1 = rayEntry(c, c1);
            double t2 = rayEntry(c, c2);
            if (sp + 2 > c.stack.length) {
                c.stack = Arrays.copyOf(c.stack, c.stack.length * 2);
                c.stackEntry = Arrays.copyOf(c.stackEntry, c.stack.length);
            }
            // Fernes Kind zuerst auf den Stack, damit das nahe zuerst abgearbeitet wird.
            if (t1 <= t2) {
                if (t2 != Double.POSITIVE_INFINITY) {
                    c.stack[sp] = c2;
                    c.stackEntry[sp++] = t2;
                }
                if (t1 != Double.POSITIVE_INFINITY) {
                    c.stack[sp] = c1;
                    c.stackEntry[sp++] = t1;
                }
            } else {
                if (t1 != Double.POSITIVE_INFINITY) {
                    c.stack[sp] = c1;
                    c.stackEntry[sp++] = t1;
                }
                c.stack[sp] = c2;
                c.stackEntry[sp++] = t2;
            }
        }
    }

    /** Eintrittsparameter des Strahls in die (aufgeweitete) Knotenbox oder {@code +∞}, wenn er sie verfehlt. */
    private double rayEntry(RayCursor c, int node) {
        int o = node * 6;
        double[] b = box;
        double nearX = (b[o + c.rayNearX] + c.rayExtX - c.rayX) * c.rayInvX;
        double nearY = (b[o + c.rayNearY] + c.rayExtY - c.rayY) * c.rayInvY;
        double nearZ = (b[o + c.rayNearZ] + c.rayExtZ - c.rayZ) * c.rayInvZ;
        double farX = (b[o + 3 - c.rayNearX] - c.rayExtX - c.rayX) * c.rayInvX;
        double farY = (b[o + 5 - c.rayNearY] - c.rayExtY - c.rayY) * c.rayInvY;
        double farZ = (b[o + 7 - c.rayNearZ] - c.rayExtZ - c.rayZ) * c.rayInvZ;
        double tmin = Math.max(Math.max(nearX, nearY), Math.max(nearZ, 0.0));
        double tmax = Math.min(Math.min(farX, farY), Math.min(farZ, c.rayMax));
        return tmin <= tmax ? tmin : Double.POSITIVE_INFINITY;
    }

    /**
     * Baut die inneren Knoten neu auf (Top-Down, Median-Teilung entlang der längsten Schwerpunktachse). Die Blätter
     * und damit alle Proxy-IDs bleiben unverändert. Sinnvoll nach dem Massenladen, z. B. nach dem Laden eines Levels:
     * ein ausbalancierter Baum mit wenig Überlappung beschleunigt Strahl- und Überlappungsabfragen deutlich.
     */
    public void rebuild() {
        if (root == NULL_NODE) {
            return;
        }
        int[] leaves = new int[proxyCount];
        int n = 0;
        for (int i = 0; i < capacity; i++) {
            if (height[i] < 0) {
                continue;
            }
            if (child1[i] == NULL_NODE) {
                leaves[n++] = i;
            } else {
                freeNode(i);
            }
        }
        root = n == 1 ? leaves[0] : buildRange(leaves, 0, n);
        parent[root] = NULL_NODE;
    }

    private int buildRange(int[] ids, int lo, int hi) {
        if (hi - lo == 1) {
            return ids[lo];
        }
        double minX = Double.MAX_VALUE;
        double minY = Double.MAX_VALUE;
        double minZ = Double.MAX_VALUE;
        double maxX = -Double.MAX_VALUE;
        double maxY = -Double.MAX_VALUE;
        double maxZ = -Double.MAX_VALUE;
        for (int i = lo; i < hi; i++) {
            int o = ids[i] * 6;
            double cx = box[o] + box[o + 3];
            double cy = box[o + 1] + box[o + 4];
            double cz = box[o + 2] + box[o + 5];
            minX = Math.min(minX, cx);
            maxX = Math.max(maxX, cx);
            minY = Math.min(minY, cy);
            maxY = Math.max(maxY, cy);
            minZ = Math.min(minZ, cz);
            maxZ = Math.max(maxZ, cz);
        }
        double ex = maxX - minX;
        double ey = maxY - minY;
        double ez = maxZ - minZ;
        int axis = ex >= ey && ex >= ez ? 0 : ey >= ez ? 1 : 2;
        int mid = (lo + hi) >>> 1;
        select(ids, lo, hi - 1, mid, axis);
        int left = buildRange(ids, lo, mid);
        int right = buildRange(ids, mid, hi);
        int node = allocateNode();
        child1[node] = left;
        child2[node] = right;
        parent[left] = node;
        parent[right] = node;
        height[node] = 1 + Math.max(height[left], height[right]);
        setUnion(node, left, right);
        return node;
    }

    /** Quickselect: platziert das k-te Element nach Schwerpunkt-Schlüssel an Position {@code k}. */
    private void select(int[] ids, int from, int to, int k, int axis) {
        int lo = from;
        int hi = to;
        while (lo < hi) {
            double pivot = key(ids[(lo + hi) >>> 1], axis);
            int i = lo;
            int j = hi;
            while (i <= j) {
                while (key(ids[i], axis) < pivot) {
                    i++;
                }
                while (key(ids[j], axis) > pivot) {
                    j--;
                }
                if (i <= j) {
                    int t = ids[i];
                    ids[i] = ids[j];
                    ids[j] = t;
                    i++;
                    j--;
                }
            }
            if (k <= j) {
                hi = j;
            } else if (k >= i) {
                lo = i;
            } else {
                return;
            }
        }
    }

    private double key(int node, int axis) {
        int o = node * 6;
        return box[o + axis] + box[o + 3 + axis];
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
