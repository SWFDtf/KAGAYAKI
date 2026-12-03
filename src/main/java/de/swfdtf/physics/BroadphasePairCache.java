package de.swfdtf.physics;

import de.swfdtf.math.Vec3;

import java.util.Arrays;

/**
 * Broadphase aus {@link DynamicAabbTree} und persistentem Pair-Cache potenzieller Kollisionspaare ({@code #3623}).
 *
 * <p>Nur umgehängte Proxies (Move-Buffer) werden pro Update gegen den Baum abgefragt; neue Paare kommen in eine
 * primitive Open-Addressing-Hashmenge plus eine dichte Liste in Entstehungsreihenfolge (deterministisch). Paare,
 * deren fette AABBs sich nicht mehr überlappen, werden beim Update entfernt. Ein Paar ist als {@code long}
 * {@code (min(proxyA, proxyB) << 32) | max(proxyA, proxyB)} kodiert. Allokationsfrei im eingeschwungenen Zustand.</p>
 *
 * <p>Nicht thread-sicher.</p>
 */
public final class BroadphasePairCache {

    private final DynamicAabbTree tree;
    private int[] moveBuffer = new int[64];
    private int moveCount;
    private long[] pairs = new long[256];
    private int pairCount;
    private long[] setKeys = new long[512];
    private int setSize;
    private int queryProxy;
    private final DynamicAabbTree.ProxyCallback pairCollector = this::collectPair;
    private ProxyPairFilter pairFilter;

    /**
     * Filter über den Nutzerwerten zweier Proxies; verworfene Paare entstehen gar nicht erst im Pair-Cache
     * ({@code #3633}).
     */
    @FunctionalInterface
    public interface ProxyPairFilter {

        /**
         * Entscheidet über ein Paar.
         *
         * @param userDataA Nutzerwert des ersten Proxys
         * @param userDataB Nutzerwert des zweiten Proxys
         * @return {@code true} = Paar zulassen
         */
        boolean accept(int userDataA, int userDataB);
    }

    /**
     * Erzeugt eine Broadphase mit Standard-Rand.
     */
    public BroadphasePairCache() {
        this(new DynamicAabbTree());
    }

    /**
     * Erzeugt eine Broadphase über einem vorhandenen (leeren) Baum.
     *
     * @param tree zugrunde liegender Baum
     */
    public BroadphasePairCache(DynamicAabbTree tree) {
        this.tree = tree;
    }

    /**
     * Kodiert ein Paar ordnungsunabhängig.
     *
     * @param proxyA erste Proxy-ID
     * @param proxyB zweite Proxy-ID
     * @return Paarschlüssel
     */
    public static long pairKey(int proxyA, int proxyB) {
        int lo = Math.min(proxyA, proxyB);
        int hi = Math.max(proxyA, proxyB);
        return ((long) lo << 32) | (hi & 0xFFFF_FFFFL);
    }

    /**
     * Kleinere Proxy-ID eines Paarschlüssels.
     *
     * @param key Paarschlüssel
     * @return kleinere Proxy-ID
     */
    public static int proxyA(long key) {
        return (int) (key >>> 32);
    }

    /**
     * Größere Proxy-ID eines Paarschlüssels.
     *
     * @param key Paarschlüssel
     * @return größere Proxy-ID
     */
    public static int proxyB(long key) {
        return (int) key;
    }

    /**
     * Setzt den Paarfilter und bewertet vorhandene Paare neu: nicht mehr zugelassene Paare werden entfernt.
     * Neu zugelassene Paare entstehen, sobald die beteiligten Proxies über {@link #requeue(int)} erneut vorgemerkt
     * werden.
     *
     * @param filter Filter oder {@code null} (alles zulassen)
     */
    public void setPairFilter(ProxyPairFilter filter) {
        this.pairFilter = filter;
        int w = 0;
        for (int i = 0; i < pairCount; i++) {
            long p = pairs[i];
            if (filter == null || filter.accept(tree.userData(proxyA(p)), tree.userData(proxyB(p)))) {
                pairs[w++] = p;
            } else {
                setRemove(p);
            }
        }
        pairCount = w;
    }

    /**
     * Merkt einen Proxy für die Paarsuche des nächsten {@link #updatePairs()} vor.
     *
     * @param proxyId Proxy-ID
     */
    public void requeue(int proxyId) {
        bufferMove(proxyId);
    }

    /**
     * Zugrunde liegender Baum.
     *
     * @return Baum
     */
    public DynamicAabbTree tree() {
        return tree;
    }

    /**
     * Legt einen Proxy an und merkt ihn für das nächste Pair-Update vor.
     *
     * @param aabb     enge Box
     * @param userData Nutzerwert
     * @return Proxy-ID
     */
    public int createProxy(Aabb aabb, int userData) {
        int id = tree.createProxy(aabb, userData);
        bufferMove(id);
        return id;
    }

    /**
     * Entfernt einen Proxy samt aller zugehörigen Paare.
     *
     * @param proxyId Proxy-ID
     */
    public void destroyProxy(int proxyId) {
        for (int i = 0; i < moveCount; i++) {
            if (moveBuffer[i] == proxyId) {
                moveBuffer[i] = DynamicAabbTree.NULL_NODE;
            }
        }
        int w = 0;
        for (int i = 0; i < pairCount; i++) {
            long p = pairs[i];
            if (proxyA(p) == proxyId || proxyB(p) == proxyId) {
                setRemove(p);
            } else {
                pairs[w++] = p;
            }
        }
        pairCount = w;
        tree.destroyProxy(proxyId);
    }

    /**
     * Aktualisiert einen Proxy; wird er im Baum umgehängt, wird er für das Pair-Update vorgemerkt.
     *
     * @param proxyId      Proxy-ID
     * @param aabb         neue enge Box
     * @param displacement Verschiebung seit dem letzten Update
     * @return {@code true}, wenn der Proxy umgehängt wurde
     */
    public boolean moveProxy(int proxyId, Aabb aabb, Vec3 displacement) {
        boolean moved = tree.moveProxy(proxyId, aabb, displacement);
        if (moved) {
            bufferMove(proxyId);
        }
        return moved;
    }

    /**
     * Aktualisiert den Pair-Cache: entfernt Paare ohne Fat-AABB-Überlappung und fügt neue Paare der umgehängten
     * Proxies hinzu.
     *
     * @return Anzahl der Paare im Cache
     */
    public int updatePairs() {
        int w = 0;
        for (int i = 0; i < pairCount; i++) {
            long p = pairs[i];
            if (tree.fatOverlaps(proxyA(p), proxyB(p))) {
                pairs[w++] = p;
            } else {
                setRemove(p);
            }
        }
        pairCount = w;
        for (int i = 0; i < moveCount; i++) {
            int proxy = moveBuffer[i];
            if (proxy == DynamicAabbTree.NULL_NODE) {
                continue;
            }
            queryProxy = proxy;
            tree.queryFat(proxy, pairCollector);
        }
        moveCount = 0;
        return pairCount;
    }

    /**
     * Anzahl der Paare im Cache.
     *
     * @return Paaranzahl
     */
    public int pairCount() {
        return pairCount;
    }

    /**
     * Liefert ein Paar per Index (Reihenfolge: Entstehungsreihenfolge, deterministisch).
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
     * Prüft, ob ein Paar im Cache liegt.
     *
     * @param proxyA erste Proxy-ID
     * @param proxyB zweite Proxy-ID
     * @return {@code true}, wenn vorhanden
     */
    public boolean containsPair(int proxyA, int proxyB) {
        return setContains(pairKey(proxyA, proxyB));
    }

    private boolean collectPair(int other) {
        if (other != queryProxy
                && (pairFilter == null || pairFilter.accept(tree.userData(queryProxy), tree.userData(other)))) {
            long key = pairKey(queryProxy, other);
            if (setAdd(key)) {
                if (pairCount == pairs.length) {
                    pairs = Arrays.copyOf(pairs, pairCount * 2);
                }
                pairs[pairCount++] = key;
            }
        }
        return true;
    }

    private void bufferMove(int proxyId) {
        if (moveCount == moveBuffer.length) {
            moveBuffer = Arrays.copyOf(moveBuffer, moveCount * 2);
        }
        moveBuffer[moveCount++] = proxyId;
    }

    // ------------------------------------------------------------------ primitive Hashmenge (Schlüssel 0 = leer)

    private static int mix(long key) {
        long h = key * 0x9E37_79B9_7F4A_7C15L;
        h ^= h >>> 32;
        h *= 0xC2B2_AE3D_27D4_EB4FL;
        return (int) (h ^ (h >>> 29));
    }

    private boolean setContains(long key) {
        int mask = setKeys.length - 1;
        int i = mix(key) & mask;
        while (setKeys[i] != 0L) {
            if (setKeys[i] == key) {
                return true;
            }
            i = (i + 1) & mask;
        }
        return false;
    }

    private boolean setAdd(long key) {
        if ((setSize + 1) * 2 > setKeys.length) {
            long[] old = setKeys;
            setKeys = new long[old.length * 2];
            setSize = 0;
            for (long k : old) {
                if (k != 0L) {
                    setAdd(k);
                }
            }
        }
        int mask = setKeys.length - 1;
        int i = mix(key) & mask;
        while (setKeys[i] != 0L) {
            if (setKeys[i] == key) {
                return false;
            }
            i = (i + 1) & mask;
        }
        setKeys[i] = key;
        setSize++;
        return true;
    }

    private void setRemove(long key) {
        int mask = setKeys.length - 1;
        int i = mix(key) & mask;
        while (setKeys[i] != key) {
            if (setKeys[i] == 0L) {
                return;
            }
            i = (i + 1) & mask;
        }
        // Backward-Shift-Deletion: nachfolgende Einträge auf ihre ideale Position zurückschieben.
        int hole = i;
        int j = (i + 1) & mask;
        while (setKeys[j] != 0L) {
            int ideal = mix(setKeys[j]) & mask;
            boolean movable = hole <= j ? (ideal <= hole || ideal > j) : (ideal <= hole && ideal > j);
            if (movable) {
                setKeys[hole] = setKeys[j];
                hole = j;
            }
            j = (j + 1) & mask;
        }
        setKeys[hole] = 0L;
        setSize--;
    }
}
