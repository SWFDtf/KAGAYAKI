package de.swfdtf.physics;

import de.swfdtf.math.Vec3;

import java.util.Arrays;

/**
 * Deterministische Spatial-Hash-Grid-Broadphase mit fester Zellgröße ({@code #3653}).
 *
 * <p>Einheitliche Proxies (Ausdehnung auf jeder Achse &le; {@code cellSize}) werden über ihren Mittelpunkt genau
 * einmal in das Hash-Gitter eingetragen; die Halb-Nachbarschaft (5 Zellen in 2D, 14 in 3D) liefert jedes überlappende
 * Paar exakt einmal ohne Deduplizierungs-Hashmenge. Jede Kette speichert die exakten ganzzahligen Zellkoordinaten
 * {@code (cx, cy, cz)}, sodass Hash-Kollisionen niemals Objekte oder Paare verlieren. Übergroße Proxies (z. B.
 * große Böden/Wände) werden separat gegen alle aktiven Proxies geprüft.</p>
 *
 * <p>Deterministisch und allokationsfrei im eingeschwungenen Zustand. Nicht thread-sicher.</p>
 */
public final class SpatialHashBroadphase {

    private static final int[] DX_2D = {0, 1, -1, 0, 1};
    private static final int[] DY_2D = {0, 0, 1, 1, 1};
    private static final int[] DX_3D = {0, 1, -1, 0, 1, -1, 0, 1, -1, 0, 1, -1, 0, 1};
    private static final int[] DY_3D = {0, 0, 1, 1, 1, -1, -1, -1, 0, 0, 0, 1, 1, 1};
    private static final int[] DZ_3D = {0, 0, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1};

    private final double cellSize;
    private final double invCellSize;
    private int capacity;
    private int maxProxyId;
    private int freeList = DynamicAabbTree.NULL_NODE;
    private int[] nextFree;
    private boolean[] alive;
    private int[] userData;
    private double[] minX;
    private double[] minY;
    private double[] minZ;
    private double[] maxX;
    private double[] maxY;
    private double[] maxZ;

    // Dichte Liste aktiver Proxies für cache-freundliche Traversierung.
    private int[] dense;
    private int[] densePos;
    private int denseCount;

    // Hash-Gitter (Chaining über next[], exakte Zellkoordinaten zur Kollisionsauflösung).
    private int[] head = new int[64];
    private int[] next;
    private int[] cellX;
    private int[] cellY;
    private int[] cellZ;
    private int[] normals;
    private int[] oversized;
    private int forcedTableSize;

    // Ergebnispaare des letzten updatePairs().
    private long[] pairs = new long[256];
    private int pairCount;
    private BroadphasePairCache.ProxyPairFilter pairFilter;

    /**
     * Erzeugt eine Spatial-Hash-Broadphase mit fester Zellgröße {@code 1.0}.
     */
    public SpatialHashBroadphase() {
        this(1.0);
    }

    /**
     * Erzeugt eine Spatial-Hash-Broadphase mit der angegebenen Zellgröße.
     *
     * @param cellSize feste Zellgröße in Metern (positiv)
     */
    public SpatialHashBroadphase(double cellSize) {
        if (!(cellSize > 0.0) || !Double.isFinite(cellSize)) {
            throw new IllegalArgumentException("cellSize must be finite and > 0");
        }
        this.cellSize = cellSize;
        this.invCellSize = 1.0 / cellSize;
        this.capacity = 64;
        nextFree = new int[capacity];
        alive = new boolean[capacity];
        userData = new int[capacity];
        minX = new double[capacity];
        minY = new double[capacity];
        minZ = new double[capacity];
        maxX = new double[capacity];
        maxY = new double[capacity];
        maxZ = new double[capacity];
        dense = new int[capacity];
        densePos = new int[capacity];
        next = new int[capacity];
        cellX = new int[capacity];
        cellY = new int[capacity];
        cellZ = new int[capacity];
        normals = new int[capacity];
        oversized = new int[16];
    }

    /** Erzwingt eine Zweierpotenz-Tabellengröße (paketintern für Hash-Kollisions-Tests). */
    void forceTableSize(int powerOfTwo) {
        if (powerOfTwo < 1 || (powerOfTwo & (powerOfTwo - 1)) != 0) {
            throw new IllegalArgumentException("tableSize must be a positive power of two");
        }
        this.forcedTableSize = powerOfTwo;
    }

    private void ensureCapacity() {
        if (maxProxyId < capacity) {
            return;
        }
        int newCap = capacity * 2;
        nextFree = Arrays.copyOf(nextFree, newCap);
        alive = Arrays.copyOf(alive, newCap);
        userData = Arrays.copyOf(userData, newCap);
        minX = Arrays.copyOf(minX, newCap);
        minY = Arrays.copyOf(minY, newCap);
        minZ = Arrays.copyOf(minZ, newCap);
        maxX = Arrays.copyOf(maxX, newCap);
        maxY = Arrays.copyOf(maxY, newCap);
        maxZ = Arrays.copyOf(maxZ, newCap);
        dense = Arrays.copyOf(dense, newCap);
        densePos = Arrays.copyOf(densePos, newCap);
        next = Arrays.copyOf(next, newCap);
        cellX = Arrays.copyOf(cellX, newCap);
        cellY = Arrays.copyOf(cellY, newCap);
        cellZ = Arrays.copyOf(cellZ, newCap);
        normals = Arrays.copyOf(normals, newCap);
        capacity = newCap;
    }

    /**
     * Feste Zellgröße.
     *
     * @return Zellgröße in Metern
     */
    public double cellSize() {
        return cellSize;
    }

    /**
     * Anzahl aktiver Proxies.
     *
     * @return Proxy-Anzahl
     */
    public int proxyCount() {
        return denseCount;
    }

    /**
     * Setzt den Paarfilter (wirkt ab dem nächsten {@link #updatePairs()}).
     *
     * @param filter Filter oder {@code null} (alles zulassen)
     */
    public void setPairFilter(BroadphasePairCache.ProxyPairFilter filter) {
        this.pairFilter = filter;
    }

    /**
     * Legt einen neuen Proxy an.
     *
     * @param aabb AABB des Objekts
     * @param data Nutzerwert (z. B. Körper-ID)
     * @return Proxy-ID
     */
    public int createProxy(Aabb aabb, int data) {
        int id;
        if (freeList != DynamicAabbTree.NULL_NODE) {
            id = freeList;
            freeList = nextFree[id];
        } else {
            ensureCapacity();
            id = maxProxyId++;
        }
        alive[id] = true;
        userData[id] = data;
        minX[id] = aabb.minX();
        minY[id] = aabb.minY();
        minZ[id] = aabb.minZ();
        maxX[id] = aabb.maxX();
        maxY[id] = aabb.maxY();
        maxZ[id] = aabb.maxZ();
        densePos[id] = denseCount;
        dense[denseCount++] = id;
        return id;
    }

    /**
     * Entfernt einen Proxy.
     *
     * @param proxyId Proxy-ID
     */
    public void destroyProxy(int proxyId) {
        checkProxy(proxyId);
        int pos = densePos[proxyId];
        int last = --denseCount;
        if (pos < last) {
            int moved = dense[last];
            dense[pos] = moved;
            densePos[moved] = pos;
        }
        alive[proxyId] = false;
        nextFree[proxyId] = freeList;
        freeList = proxyId;
    }

    /**
     * Aktualisiert die AABB eines Proxys.
     *
     * @param proxyId      Proxy-ID
     * @param aabb         neue AABB
     * @param displacement Verschiebung (ungenutzt)
     * @return {@code true}, wenn sich die Box geändert hat
     */
    public boolean moveProxy(int proxyId, Aabb aabb, Vec3 displacement) {
        checkProxy(proxyId);
        if (minX[proxyId] == aabb.minX() && minY[proxyId] == aabb.minY() && minZ[proxyId] == aabb.minZ()
                && maxX[proxyId] == aabb.maxX() && maxY[proxyId] == aabb.maxY() && maxZ[proxyId] == aabb.maxZ()) {
            return false;
        }
        minX[proxyId] = aabb.minX();
        minY[proxyId] = aabb.minY();
        minZ[proxyId] = aabb.minZ();
        maxX[proxyId] = aabb.maxX();
        maxY[proxyId] = aabb.maxY();
        maxZ[proxyId] = aabb.maxZ();
        return true;
    }

    /**
     * Liefert den Nutzerwert eines Proxys.
     *
     * @param proxyId Proxy-ID
     * @return Nutzerwert
     */
    public int userData(int proxyId) {
        checkProxy(proxyId);
        return userData[proxyId];
    }

    /**
     * Baut das Hash-Gitter neu auf und erzeugt die Liste aller überlappenden Paare.
     *
     * @return Paaranzahl
     */
    public int updatePairs() {
        pairCount = 0;
        if (denseCount < 2) {
            return 0;
        }
        int tableSize = forcedTableSize > 0
                ? forcedTableSize
                : Integer.highestOneBit(Math.max(denseCount * 2, 16)) << 1;
        if (head.length != tableSize) {
            head = new int[tableSize];
        }
        Arrays.fill(head, -1);
        int mask = tableSize - 1;
        double inv = invCellSize;
        double limit = cellSize;
        int normalCount = 0;
        int oversizedCount = 0;
        boolean hasZ = false;
        int firstCz = 0;
        for (int i = 0; i < denseCount; i++) {
            int id = dense[i];
            double sx = maxX[id] - minX[id];
            double sy = maxY[id] - minY[id];
            double sz = maxZ[id] - minZ[id];
            if (sx > limit || sy > limit || sz > limit) {
                if (oversizedCount == oversized.length) {
                    oversized = Arrays.copyOf(oversized, oversizedCount * 2);
                }
                oversized[oversizedCount++] = id;
                continue;
            }
            int cx = floor((minX[id] + maxX[id]) * 0.5 * inv);
            int cy = floor((minY[id] + maxY[id]) * 0.5 * inv);
            int cz = floor((minZ[id] + maxZ[id]) * 0.5 * inv);
            if (normalCount == 0) {
                firstCz = cz;
            } else if (cz != firstCz) {
                hasZ = true;
            }
            cellX[id] = cx;
            cellY[id] = cy;
            cellZ[id] = cz;
            int slot = hash(cx, cy, cz, mask);
            next[id] = head[slot];
            head[slot] = id;
            normals[normalCount++] = id;
        }
        // Normal-Normal über Halb-Nachbarschaft (5 in 2D, 14 in 3D); jedes Paar exakt einmal.
        int[] dx = hasZ ? DX_3D : DX_2D;
        int[] dy = hasZ ? DY_3D : DY_2D;
        int[] dz = hasZ ? DZ_3D : null;
        int neighborCount = dx.length;
        for (int i = 0; i < normalCount; i++) {
            int a = normals[i];
            int cx = cellX[a];
            int cy = cellY[a];
            int cz = cellZ[a];
            double aMinX = minX[a];
            double aMinY = minY[a];
            double aMinZ = minZ[a];
            double aMaxX = maxX[a];
            double aMaxY = maxY[a];
            double aMaxZ = maxZ[a];
            for (int n = 0; n < neighborCount; n++) {
                int tx = cx + dx[n];
                int ty = cy + dy[n];
                int tz = hasZ ? cz + dz[n] : cz;
                for (int b = head[hash(tx, ty, tz, mask)]; b >= 0; b = next[b]) {
                    if (cellX[b] != tx || cellY[b] != ty || cellZ[b] != tz) {
                        continue; // Hash-Kollision einer anderen Zelle: überspringen, nichts verlieren
                    }
                    if (n == 0 && b <= a) {
                        continue;
                    }
                    if (aMinX <= maxX[b] && aMaxX >= minX[b]
                            && aMinY <= maxY[b] && aMaxY >= minY[b]
                            && aMinZ <= maxZ[b] && aMaxZ >= minZ[b]) {
                        emit(a, b);
                    }
                }
            }
        }
        // Übergroße Proxies separat gegen alle normalen und späteren übergroßen Proxies prüfen.
        for (int i = 0; i < oversizedCount; i++) {
            int a = oversized[i];
            double aMinX = minX[a];
            double aMinY = minY[a];
            double aMinZ = minZ[a];
            double aMaxX = maxX[a];
            double aMaxY = maxY[a];
            double aMaxZ = maxZ[a];
            for (int j = 0; j < normalCount; j++) {
                int b = normals[j];
                if (aMinX <= maxX[b] && aMaxX >= minX[b]
                        && aMinY <= maxY[b] && aMaxY >= minY[b]
                        && aMinZ <= maxZ[b] && aMaxZ >= minZ[b]) {
                    emit(a, b);
                }
            }
            for (int j = i + 1; j < oversizedCount; j++) {
                int b = oversized[j];
                if (aMinX <= maxX[b] && aMaxX >= minX[b]
                        && aMinY <= maxY[b] && aMaxY >= minY[b]
                        && aMinZ <= maxZ[b] && aMaxZ >= minZ[b]) {
                    emit(a, b);
                }
            }
        }
        return pairCount;
    }

    /**
     * Anzahl der Paare des letzten {@link #updatePairs()}.
     *
     * @return Paaranzahl
     */
    public int pairCount() {
        return pairCount;
    }

    /**
     * Liefert ein Paar per Index.
     *
     * @param index Index {@code 0..pairCount()-1}
     * @return Paarschlüssel
     */
    public long pairAt(int index) {
        if (index < 0 || index >= pairCount) {
            throw new IndexOutOfBoundsException(index);
        }
        return pairs[index];
    }

    /**
     * Prüft, ob ein Paar in der aktuellen Paarliste enthalten ist.
     *
     * @param proxyA erste Proxy-ID
     * @param proxyB zweite Proxy-ID
     * @return {@code true}, wenn vorhanden
     */
    public boolean containsPair(int proxyA, int proxyB) {
        long key = BroadphasePairCache.pairKey(proxyA, proxyB);
        for (int i = 0; i < pairCount; i++) {
            if (pairs[i] == key) {
                return true;
            }
        }
        return false;
    }

    private void emit(int a, int b) {
        if (pairFilter != null && !pairFilter.accept(userData[a], userData[b])) {
            return;
        }
        if (pairCount == pairs.length) {
            pairs = Arrays.copyOf(pairs, pairCount * 2);
        }
        pairs[pairCount++] = BroadphasePairCache.pairKey(a, b);
    }

    private static int floor(double v) {
        int i = (int) v;
        return v < i ? i - 1 : i;
    }

    private static int hash(int cx, int cy, int cz, int mask) {
        return (cx * 73856093 ^ cy * 19349663 ^ cz * 83492791) & mask;
    }

    private void checkProxy(int proxyId) {
        if (proxyId < 0 || proxyId >= maxProxyId || !alive[proxyId]) {
            throw new IllegalArgumentException("invalid proxy " + proxyId);
        }
    }
}
