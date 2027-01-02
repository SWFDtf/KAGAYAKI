package de.swfdtf.physics;

import de.swfdtf.math.Vec3;

import java.util.Arrays;

/**
 * Zeitkohärente Sweep-and-Prune-Broadphase in 1D- und 3D-Variante ({@code #3652}).
 *
 * <p>Jeder Proxy trägt zwei Endpunkte pro Achse ({@code min}, {@code max}); Gleichstände werden so aufgelöst, dass
 * {@code min} vor {@code max} liegt, sodass Berührungen wie in {@link Aabb#overlaps(Aabb)} als Überlappung zählen.
 * Im Modus {@link Mode#SAP_3D} sortiert ein Insertion-Sort alle drei Achsen inkrementell und pflegt die Paarliste
 * direkt beim Überkreuzen zweier Endpunkte (O(1)-Entfernen per Swap-Remove). Im Modus {@link Mode#SAP_1D} wird nur
 * die X-Achse sortiert und anschließend per Sweep über aktive Intervalle auf Y/Z-Überlappung geprüft.</p>
 *
 * <p>Deterministisch (stabile Reihenfolge bei Sortierung und Paarprüfung), allokationsfrei im eingeschwungenen
 * Zustand. Nicht thread-sicher.</p>
 */
public final class SweepAndPruneBroadphase {

    /** Betriebsmodus der Endpunkt-Sortierung. */
    public enum Mode {
        /** 1D-Sortierung entlang X mit anschließendem Sweep und Y/Z-Prüfung. */
        SAP_1D,
        /** Inkrementelle 3-Achsen-Sortierung (X, Y, Z) mit persistenter Paarmenge. */
        SAP_3D
    }

    private final Mode mode;
    private final double margin;
    private int capacity;
    private int maxProxyId;
    private int proxyCount;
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

    // Sortierte Endpunkte pro Achse: ep = (proxyId << 1) | isMax.
    private int endpointCount;
    private final double[][] axisVal = new double[3][];
    private final int[][] axisEp = new int[3][];
    private final int[][] axisPos = new int[3][];
    private boolean dirty;
    private boolean needsFullFilterRefresh;

    // Dichte Paarliste plus offene Hashmenge (key -> Index in pairs) für O(1)-Add/Remove.
    private long[] pairs = new long[256];
    private int pairCount;
    private long[] mapKeys = new long[512];
    private int[] mapIdx = new int[512];
    private int mapSize;
    private BroadphasePairCache.ProxyPairFilter pairFilter;

    /**
     * Erzeugt eine 3D-SAP-Broadphase ohne zusätzlichen Rand (exakte AABBs).
     */
    public SweepAndPruneBroadphase() {
        this(Mode.SAP_3D, 0.0);
    }

    /**
     * Erzeugt eine SAP-Broadphase im gewählten Modus ohne zusätzlichen Rand.
     *
     * @param mode {@link Mode#SAP_1D} oder {@link Mode#SAP_3D}
     */
    public SweepAndPruneBroadphase(Mode mode) {
        this(mode, 0.0);
    }

    /**
     * Erzeugt eine SAP-Broadphase.
     *
     * @param mode   {@link Mode#SAP_1D} oder {@link Mode#SAP_3D}
     * @param margin zusätzlicher Rand für fette AABBs (nicht negativ)
     */
    public SweepAndPruneBroadphase(Mode mode, double margin) {
        if (mode == null) {
            throw new IllegalArgumentException("mode must not be null");
        }
        if (!(margin >= 0.0)) {
            throw new IllegalArgumentException("margin must be >= 0");
        }
        this.mode = mode;
        this.margin = margin;
        this.capacity = 64;
        allocateArrays(capacity);
    }

    private void allocateArrays(int cap) {
        nextFree = new int[cap];
        alive = new boolean[cap];
        userData = new int[cap];
        minX = new double[cap];
        minY = new double[cap];
        minZ = new double[cap];
        maxX = new double[cap];
        maxY = new double[cap];
        maxZ = new double[cap];
        int epCap = cap * 2;
        for (int axis = 0; axis < 3; axis++) {
            axisVal[axis] = new double[epCap];
            axisEp[axis] = new int[epCap];
            axisPos[axis] = new int[epCap];
        }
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
        int epCap = newCap * 2;
        for (int axis = 0; axis < 3; axis++) {
            axisVal[axis] = Arrays.copyOf(axisVal[axis], epCap);
            axisEp[axis] = Arrays.copyOf(axisEp[axis], epCap);
            axisPos[axis] = Arrays.copyOf(axisPos[axis], epCap);
        }
        capacity = newCap;
    }

    /**
     * Aktiver Betriebsmodus.
     *
     * @return SAP-Modus
     */
    public Mode mode() {
        return mode;
    }

    /**
     * Anzahl aktiver Proxies.
     *
     * @return Proxy-Anzahl
     */
    public int proxyCount() {
        return proxyCount;
    }

    /**
     * Setzt den Paarfilter und entfernt nicht mehr zugelassene Paare. Neu zugelassene Paare werden beim nächsten
     * {@link #updatePairs()} nach {@link #requeue(int)} wieder aufgenommen.
     *
     * @param filter Filter oder {@code null} (alles zulassen)
     */
    public void setPairFilter(BroadphasePairCache.ProxyPairFilter filter) {
        this.pairFilter = filter;
        if (mode == Mode.SAP_3D) {
            for (int i = pairCount - 1; i >= 0; i--) {
                long key = pairs[i];
                int a = BroadphasePairCache.proxyA(key);
                int b = BroadphasePairCache.proxyB(key);
                if (filter != null && !filter.accept(userData[a], userData[b])) {
                    removePairByIndex(i);
                }
            }
        } else {
            dirty = true;
        }
    }

    /**
     * Merkt einen erneuten Filterabgleich für das nächste {@link #updatePairs()} vor.
     *
     * @param proxyId Proxy-ID
     */
    public void requeue(int proxyId) {
        needsFullFilterRefresh = true;
        dirty = true;
    }

    /**
     * Legt einen neuen Proxy an.
     *
     * @param aabb     enge Box
     * @param data     Nutzerwert (z. B. Körper-ID)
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
        minX[id] = aabb.minX() - margin;
        minY[id] = aabb.minY() - margin;
        minZ[id] = aabb.minZ() - margin;
        maxX[id] = aabb.maxX() + margin;
        maxY[id] = aabb.maxY() + margin;
        maxZ[id] = aabb.maxZ() + margin;
        int epMin = id << 1;
        int epMax = epMin | 1;
        int pos = endpointCount;
        int axes = mode == Mode.SAP_3D ? 3 : 1;
        for (int axis = 0; axis < axes; axis++) {
            double lo = minAxis(axis, id);
            double hi = maxAxis(axis, id);
            axisVal[axis][pos] = lo;
            axisEp[axis][pos] = epMin;
            axisPos[axis][epMin] = pos;
            axisVal[axis][pos + 1] = hi;
            axisEp[axis][pos + 1] = epMax;
            axisPos[axis][epMax] = pos + 1;
        }
        endpointCount += 2;
        proxyCount++;
        dirty = true;
        return id;
    }

    /**
     * Entfernt einen Proxy samt seiner Endpunkte und Paare.
     *
     * @param proxyId Proxy-ID
     */
    public void destroyProxy(int proxyId) {
        checkProxy(proxyId);
        if (mode == Mode.SAP_3D) {
            for (int i = pairCount - 1; i >= 0; i--) {
                long key = pairs[i];
                if (BroadphasePairCache.proxyA(key) == proxyId || BroadphasePairCache.proxyB(key) == proxyId) {
                    removePairByIndex(i);
                }
            }
        }
        int axes = mode == Mode.SAP_3D ? 3 : 1;
        for (int axis = 0; axis < axes; axis++) {
            double[] val = axisVal[axis];
            int[] ep = axisEp[axis];
            int[] pos = axisPos[axis];
            int write = 0;
            for (int read = 0; read < endpointCount; read++) {
                int e = ep[read];
                if ((e >>> 1) == proxyId) {
                    continue;
                }
                if (write != read) {
                    val[write] = val[read];
                    ep[write] = e;
                    pos[e] = write;
                }
                write++;
            }
        }
        endpointCount -= 2;
        alive[proxyId] = false;
        nextFree[proxyId] = freeList;
        freeList = proxyId;
        proxyCount--;
        dirty = true;
    }

    /**
     * Aktualisiert einen Proxy. Liegt die neue Box innerhalb der fetten Box, passiert nichts.
     *
     * @param proxyId      Proxy-ID
     * @param aabb         neue enge Box
     * @param displacement Verschiebung (für Schnittstellenkompatibilität; ungenutzt)
     * @return {@code true}, wenn die gespeicherten Schranken geändert wurden
     */
    public boolean moveProxy(int proxyId, Aabb aabb, Vec3 displacement) {
        checkProxy(proxyId);
        if (margin > 0.0
                && minX[proxyId] <= aabb.minX() && minY[proxyId] <= aabb.minY() && minZ[proxyId] <= aabb.minZ()
                && maxX[proxyId] >= aabb.maxX() && maxY[proxyId] >= aabb.maxY() && maxZ[proxyId] >= aabb.maxZ()) {
            return false;
        }
        double nMinX = aabb.minX() - margin;
        double nMinY = aabb.minY() - margin;
        double nMinZ = aabb.minZ() - margin;
        double nMaxX = aabb.maxX() + margin;
        double nMaxY = aabb.maxY() + margin;
        double nMaxZ = aabb.maxZ() + margin;
        if (nMinX == minX[proxyId] && nMinY == minY[proxyId] && nMinZ == minZ[proxyId]
                && nMaxX == maxX[proxyId] && nMaxY == maxY[proxyId] && nMaxZ == maxZ[proxyId]) {
            return false;
        }
        minX[proxyId] = nMinX;
        minY[proxyId] = nMinY;
        minZ[proxyId] = nMinZ;
        maxX[proxyId] = nMaxX;
        maxY[proxyId] = nMaxY;
        maxZ[proxyId] = nMaxZ;
        int epMin = proxyId << 1;
        int epMax = epMin | 1;
        int axes = mode == Mode.SAP_3D ? 3 : 1;
        for (int axis = 0; axis < axes; axis++) {
            double[] val = axisVal[axis];
            int[] pos = axisPos[axis];
            val[pos[epMin]] = minAxis(axis, proxyId);
            val[pos[epMax]] = maxAxis(axis, proxyId);
        }
        dirty = true;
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
     * Sortiert die Endpunkte inkrementell nach und aktualisiert die Paarliste.
     *
     * @return Anzahl der überlappenden Paare
     */
    public int updatePairs() {
        if (!dirty && !needsFullFilterRefresh) {
            return pairCount;
        }
        if (mode == Mode.SAP_3D) {
            sortAxisIncremental(0);
            sortAxisIncremental(1);
            sortAxisIncremental(2);
            if (needsFullFilterRefresh) {
                needsFullFilterRefresh = false;
                sweepAxisX(false);
            }
        } else {
            sortAxisOnly(0);
            needsFullFilterRefresh = false;
            sweepAxisX(true);
        }
        dirty = false;
        return pairCount;
    }

    /**
     * Anzahl der aktuell gefundenen Paare.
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
     * @return Paarschlüssel ({@link BroadphasePairCache#pairKey(int, int)})
     */
    public long pairAt(int index) {
        if (index < 0 || index >= pairCount) {
            throw new IndexOutOfBoundsException(index);
        }
        return pairs[index];
    }

    /**
     * Prüft, ob ein Paar in der aktuellen Paarliste liegt.
     *
     * @param proxyA erste Proxy-ID
     * @param proxyB zweite Proxy-ID
     * @return {@code true}, wenn vorhanden
     */
    public boolean containsPair(int proxyA, int proxyB) {
        return mapGet(BroadphasePairCache.pairKey(proxyA, proxyB)) >= 0;
    }

    // ------------------------------------------------------------------ Endpunkt-Sortierung

    private void sortAxisIncremental(int axis) {
        double[] val = axisVal[axis];
        int[] ep = axisEp[axis];
        int[] pos = axisPos[axis];
        int len = endpointCount;
        for (int i = 1; i < len; i++) {
            double v = val[i];
            int e = ep[i];
            int eMax = e & 1;
            double prevV = val[i - 1];
            int prevE = ep[i - 1];
            if (v > prevV || (v == prevV && eMax >= (prevE & 1))) {
                continue;
            }
            int pB = e >>> 1;
            int j = i;
            while (j > 0) {
                double lv = val[j - 1];
                int le = ep[j - 1];
                int lMax = le & 1;
                if (v > lv || (v == lv && eMax >= lMax)) {
                    break;
                }
                val[j] = lv;
                ep[j] = le;
                pos[le] = j;
                if (lMax != eMax) {
                    int pA = le >>> 1;
                    if (pA != pB) {
                        if (lMax == 1) {
                            if (overlaps(pA, pB)) {
                                addPair(pA, pB);
                            }
                        } else {
                            removePair(pA, pB);
                        }
                    }
                }
                j--;
            }
            val[j] = v;
            ep[j] = e;
            pos[e] = j;
        }
    }

    private void sortAxisOnly(int axis) {
        double[] val = axisVal[axis];
        int[] ep = axisEp[axis];
        int[] pos = axisPos[axis];
        int len = endpointCount;
        for (int i = 1; i < len; i++) {
            double v = val[i];
            int e = ep[i];
            int eMax = e & 1;
            double prevV = val[i - 1];
            int prevE = ep[i - 1];
            if (v > prevV || (v == prevV && eMax >= (prevE & 1))) {
                continue;
            }
            int j = i;
            while (j > 0) {
                double lv = val[j - 1];
                int le = ep[j - 1];
                if (v > lv || (v == lv && eMax >= (le & 1))) {
                    break;
                }
                val[j] = lv;
                ep[j] = le;
                pos[le] = j;
                j--;
            }
            val[j] = v;
            ep[j] = e;
            pos[e] = j;
        }
    }

    /** Sweep über die sortierte X-Endpunktliste (für SAP_1D und Filter-Refresh). */
    private void sweepAxisX(boolean clearFirst) {
        if (clearFirst) {
            pairCount = 0;
            Arrays.fill(mapKeys, 0L);
            mapSize = 0;
        }
        double[] val = axisVal[0];
        int[] ep = axisEp[0];
        int len = endpointCount;
        for (int i = 0; i < len; i++) {
            int e = ep[i];
            if ((e & 1) != 0) {
                continue;
            }
            int a = e >>> 1;
            double aMaxX = maxX[a];
            double aMinY = minY[a];
            double aMaxY = maxY[a];
            double aMinZ = minZ[a];
            double aMaxZ = maxZ[a];
            for (int j = i + 1; j < len; j++) {
                int ej = ep[j];
                if (val[j] > aMaxX) {
                    break;
                }
                if ((ej & 1) != 0) {
                    continue;
                }
                int b = ej >>> 1;
                if (aMinY <= maxY[b] && aMaxY >= minY[b] && aMinZ <= maxZ[b] && aMaxZ >= minZ[b]) {
                    if (clearFirst) {
                        addPairUnchecked(a, b);
                    } else {
                        addPair(a, b);
                    }
                }
            }
        }
    }

    private boolean overlaps(int a, int b) {
        return minX[a] <= maxX[b] && maxX[a] >= minX[b]
                && minY[a] <= maxY[b] && maxY[a] >= minY[b]
                && minZ[a] <= maxZ[b] && maxZ[a] >= minZ[b];
    }

    private double minAxis(int axis, int id) {
        return axis == 0 ? minX[id] : axis == 1 ? minY[id] : minZ[id];
    }

    private double maxAxis(int axis, int id) {
        return axis == 0 ? maxX[id] : axis == 1 ? maxY[id] : maxZ[id];
    }

    private void checkProxy(int proxyId) {
        if (proxyId < 0 || proxyId >= maxProxyId || !alive[proxyId]) {
            throw new IllegalArgumentException("invalid proxy " + proxyId);
        }
    }

    // ------------------------------------------------------------------ primitive Paarmenge (long key -> int index)

    private void addPair(int a, int b) {
        if (pairFilter != null && !pairFilter.accept(userData[a], userData[b])) {
            return;
        }
        long key = BroadphasePairCache.pairKey(a, b);
        if (mapPutIfAbsent(key, pairCount)) {
            if (pairCount == pairs.length) {
                pairs = Arrays.copyOf(pairs, pairCount * 2);
            }
            pairs[pairCount++] = key;
        }
    }

    private void addPairUnchecked(int a, int b) {
        if (pairFilter != null && !pairFilter.accept(userData[a], userData[b])) {
            return;
        }
        long key = BroadphasePairCache.pairKey(a, b);
        if (pairCount == pairs.length) {
            pairs = Arrays.copyOf(pairs, pairCount * 2);
        }
        mapPutIfAbsent(key, pairCount);
        pairs[pairCount++] = key;
    }

    private void removePair(int a, int b) {
        int idx = mapRemove(BroadphasePairCache.pairKey(a, b));
        if (idx < 0) {
            return;
        }
        int last = --pairCount;
        if (idx < last) {
            long moved = pairs[last];
            pairs[idx] = moved;
            mapSetIndex(moved, idx);
        }
    }

    private void removePairByIndex(int idx) {
        long key = pairs[idx];
        mapRemove(key);
        int last = --pairCount;
        if (idx < last) {
            long moved = pairs[last];
            pairs[idx] = moved;
            mapSetIndex(moved, idx);
        }
    }

    private static int mix(long key) {
        long h = key * 0x9E37_79B9_7F4A_7C15L;
        h ^= h >>> 32;
        h *= 0xC2B2_AE3D_27D4_EB4FL;
        return (int) (h ^ (h >>> 29));
    }

    private int mapGet(long key) {
        int mask = mapKeys.length - 1;
        int i = mix(key) & mask;
        while (mapKeys[i] != 0L) {
            if (mapKeys[i] == key) {
                return mapIdx[i];
            }
            i = (i + 1) & mask;
        }
        return -1;
    }

    private boolean mapPutIfAbsent(long key, int idx) {
        if ((mapSize + 1) * 2 > mapKeys.length) {
            rehash(mapKeys.length * 2);
        }
        int mask = mapKeys.length - 1;
        int i = mix(key) & mask;
        while (mapKeys[i] != 0L) {
            if (mapKeys[i] == key) {
                return false;
            }
            i = (i + 1) & mask;
        }
        mapKeys[i] = key;
        mapIdx[i] = idx;
        mapSize++;
        return true;
    }

    private void mapSetIndex(long key, int idx) {
        int mask = mapKeys.length - 1;
        int i = mix(key) & mask;
        while (mapKeys[i] != 0L) {
            if (mapKeys[i] == key) {
                mapIdx[i] = idx;
                return;
            }
            i = (i + 1) & mask;
        }
    }

    private int mapRemove(long key) {
        int mask = mapKeys.length - 1;
        int i = mix(key) & mask;
        while (mapKeys[i] != key) {
            if (mapKeys[i] == 0L) {
                return -1;
            }
            i = (i + 1) & mask;
        }
        int removedIdx = mapIdx[i];
        int hole = i;
        int j = (i + 1) & mask;
        while (mapKeys[j] != 0L) {
            int ideal = mix(mapKeys[j]) & mask;
            boolean movable = hole <= j ? (ideal <= hole || ideal > j) : (ideal <= hole && ideal > j);
            if (movable) {
                mapKeys[hole] = mapKeys[j];
                mapIdx[hole] = mapIdx[j];
                hole = j;
            }
            j = (j + 1) & mask;
        }
        mapKeys[hole] = 0L;
        mapSize--;
        return removedIdx;
    }

    private void rehash(int newCap) {
        long[] oldKeys = mapKeys;
        int[] oldIdx = mapIdx;
        mapKeys = new long[newCap];
        mapIdx = new int[newCap];
        int mask = newCap - 1;
        for (int s = 0; s < oldKeys.length; s++) {
            long k = oldKeys[s];
            if (k == 0L) {
                continue;
            }
            int i = mix(k) & mask;
            while (mapKeys[i] != 0L) {
                i = (i + 1) & mask;
            }
            mapKeys[i] = k;
            mapIdx[i] = oldIdx[s];
        }
    }
}
