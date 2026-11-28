package de.swfdtf.state;

import java.util.Arrays;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.BiConsumer;

/**
 * Persistenter, unveränderlicher State-Graph als 32-Wege-Hash-Array-Mapped-Trie (HAMT) mit
 * Copy-on-Write und Structural-Sharing ({@code #2223}).
 *
 * <p>Jeder innere Knoten trägt eine 32-Bit-Bitmap und ein dicht gepacktes Kind-Array (Popcount-Indizierung).
 * Eine Mutation kopiert nur den Pfad von der Wurzel zum geänderten Blatt (≤ 7 Knoten); alle übrigen Knoten
 * werden geteilt. {@link #fork()} ist O(1) und kopiert nichts. Instanzen sind unveränderlich und damit
 * thread-sicher. Schlüssel dürfen nicht {@code null} sein, Werte schon.</p>
 */
public final class PersistentStateTrie {

    private static final int BITS = 5;
    private static final int MASK = 0x1F;
    private static final PersistentStateTrie EMPTY = new PersistentStateTrie(BitmapNode.EMPTY, 0);

    private final Node root;
    private final int size;

    private PersistentStateTrie(Node root, int size) {
        this.root = root;
        this.size = size;
    }

    /**
     * Leerer Trie.
     *
     * @return leerer Trie
     */
    public static PersistentStateTrie empty() {
        return EMPTY;
    }

    /**
     * Baut einen Trie aus einer Map.
     *
     * @param values Ausgangswerte
     * @return Trie mit allen Einträgen
     */
    public static PersistentStateTrie of(Map<String, ?> values) {
        PersistentStateTrie trie = EMPTY;
        for (Map.Entry<String, ?> e : values.entrySet()) {
            trie = trie.put(e.getKey(), e.getValue());
        }
        return trie;
    }

    /**
     * Liefert eine neue Version mit gesetztem Wert (Pfad-Kopie, Rest geteilt).
     *
     * @param key   Schlüssel
     * @param value Wert (darf {@code null} sein)
     * @return neue Version, oder {@code this}, falls der Wert bereits identisch gesetzt ist
     */
    public PersistentStateTrie put(String key, Object value) {
        Objects.requireNonNull(key, "key");
        boolean[] added = new boolean[1];
        Node newRoot = root.put(0, hash(key), key, value, added);
        return newRoot == root ? this : new PersistentStateTrie(newRoot, size + (added[0] ? 1 : 0));
    }

    /**
     * Liefert eine neue Version ohne den Schlüssel.
     *
     * @param key Schlüssel
     * @return neue Version, oder {@code this}, falls der Schlüssel fehlt
     */
    public PersistentStateTrie remove(String key) {
        Objects.requireNonNull(key, "key");
        Node newRoot = root.remove(0, hash(key), key);
        if (newRoot == root) {
            return this;
        }
        return new PersistentStateTrie(newRoot == null ? BitmapNode.EMPTY : newRoot, size - 1);
    }

    /**
     * Liest einen Wert.
     *
     * @param key Schlüssel
     * @return Wert oder {@code null}
     */
    public Object get(String key) {
        Leaf leaf = root.find(0, hash(key), key);
        return leaf == null ? null : leaf.value;
    }

    /**
     * Prüft, ob ein Schlüssel vorhanden ist.
     *
     * @param key Schlüssel
     * @return {@code true}, falls vorhanden
     */
    public boolean containsKey(String key) {
        return root.find(0, hash(key), key) != null;
    }

    /**
     * Anzahl der Einträge.
     *
     * @return Eintragszahl
     */
    public int size() {
        return size;
    }

    /**
     * O(1)-Snapshot-Fork: eine neue Handle-Instanz, die dieselbe Wurzel teilt (keine Tiefenkopie).
     *
     * @return Fork mit identischer Wurzel
     */
    public PersistentStateTrie fork() {
        return new PersistentStateTrie(root, size);
    }

    /**
     * Prüft, ob zwei Versionen exakt dieselbe Wurzel teilen.
     *
     * @param other andere Version
     * @return {@code true} bei identischer Wurzel
     */
    public boolean sharesRootWith(PersistentStateTrie other) {
        return root == other.root;
    }

    /**
     * Iteriert alle Einträge (Reihenfolge durch die Hash-Struktur bestimmt, aber deterministisch).
     *
     * @param action Callback
     */
    public void forEach(BiConsumer<String, Object> action) {
        root.forEach(action);
    }

    /**
     * Anzahl aller Knoten (innere Knoten und Blätter) dieser Version.
     *
     * @return Knotenzahl
     */
    public int nodeCount() {
        return nodes().size();
    }

    /**
     * Anteil der Knoten von {@code next}, die identisch (per Referenz) aus {@code previous} übernommen wurden.
     *
     * @param previous ältere Version
     * @param next     neuere Version
     * @return geteilter Anteil in {@code [0, 1]}
     */
    public static double sharedNodeRatio(PersistentStateTrie previous, PersistentStateTrie next) {
        Set<Object> before = previous.nodes();
        Set<Object> after = next.nodes();
        if (after.isEmpty()) {
            return 1.0;
        }
        int shared = 0;
        for (Object node : after) {
            if (before.contains(node)) {
                shared++;
            }
        }
        return shared / (double) after.size();
    }

    private Set<Object> nodes() {
        Set<Object> out = Collections.newSetFromMap(new IdentityHashMap<>());
        root.collect(out);
        return out;
    }

    private static int hash(String key) {
        int h = key.hashCode();
        return h ^ (h >>> 16) * 0x45D9F3B;
    }

    /** Gemeinsamer Knotenvertrag. */
    private interface Node {
        Node put(int shift, int hash, String key, Object value, boolean[] added);

        Node remove(int shift, int hash, String key);

        Leaf find(int shift, int hash, String key);

        void forEach(BiConsumer<String, Object> action);

        void collect(Set<Object> out);
    }

    /** Blatt mit genau einem Schlüssel-Wert-Paar. */
    private static final class Leaf implements Node {
        private final int hash;
        private final String key;
        private final Object value;

        Leaf(int hash, String key, Object value) {
            this.hash = hash;
            this.key = key;
            this.value = value;
        }

        @Override
        public Node put(int shift, int h, String k, Object v, boolean[] added) {
            if (h == hash && k.equals(key)) {
                return Objects.equals(v, value) ? this : new Leaf(h, k, v);
            }
            added[0] = true;
            Leaf other = new Leaf(h, k, v);
            if (h == hash) {
                return new CollisionNode(h, new Leaf[] {this, other});
            }
            return BitmapNode.pair(shift, this, other);
        }

        @Override
        public Node remove(int shift, int h, String k) {
            return h == hash && k.equals(key) ? null : this;
        }

        @Override
        public Leaf find(int shift, int h, String k) {
            return h == hash && k.equals(key) ? this : null;
        }

        @Override
        public void forEach(BiConsumer<String, Object> action) {
            action.accept(key, value);
        }

        @Override
        public void collect(Set<Object> out) {
            out.add(this);
        }
    }

    /** Innerer Knoten: 32-Bit-Bitmap plus dicht gepacktes Kind-Array. */
    private static final class BitmapNode implements Node {
        static final BitmapNode EMPTY = new BitmapNode(0, new Node[0]);

        private final int bitmap;
        private final Node[] children;

        BitmapNode(int bitmap, Node[] children) {
            this.bitmap = bitmap;
            this.children = children;
        }

        static Node pair(int shift, Leaf a, Leaf b) {
            int fragA = (a.hash >>> shift) & MASK;
            int fragB = (b.hash >>> shift) & MASK;
            if (fragA == fragB) {
                return new BitmapNode(1 << fragA, new Node[] {pair(shift + BITS, a, b)});
            }
            Node[] kids = fragA < fragB ? new Node[] {a, b} : new Node[] {b, a};
            return new BitmapNode((1 << fragA) | (1 << fragB), kids);
        }

        @Override
        public Node put(int shift, int h, String k, Object v, boolean[] added) {
            int bit = 1 << ((h >>> shift) & MASK);
            int idx = Integer.bitCount(bitmap & (bit - 1));
            if ((bitmap & bit) == 0) {
                added[0] = true;
                Node[] kids = new Node[children.length + 1];
                System.arraycopy(children, 0, kids, 0, idx);
                kids[idx] = new Leaf(h, k, v);
                System.arraycopy(children, idx, kids, idx + 1, children.length - idx);
                return new BitmapNode(bitmap | bit, kids);
            }
            Node child = children[idx];
            Node updated = child.put(shift + BITS, h, k, v, added);
            if (updated == child) {
                return this;
            }
            Node[] kids = children.clone();
            kids[idx] = updated;
            return new BitmapNode(bitmap, kids);
        }

        @Override
        public Node remove(int shift, int h, String k) {
            int bit = 1 << ((h >>> shift) & MASK);
            if ((bitmap & bit) == 0) {
                return this;
            }
            int idx = Integer.bitCount(bitmap & (bit - 1));
            Node child = children[idx];
            Node updated = child.remove(shift + BITS, h, k);
            if (updated == child) {
                return this;
            }
            if (updated == null) {
                if (children.length == 1) {
                    return null;
                }
                Node[] kids = new Node[children.length - 1];
                System.arraycopy(children, 0, kids, 0, idx);
                System.arraycopy(children, idx + 1, kids, idx, children.length - idx - 1);
                if (kids.length == 1 && kids[0] instanceof Leaf && shift > 0) {
                    return kids[0];
                }
                return new BitmapNode(bitmap & ~bit, kids);
            }
            if (children.length == 1 && updated instanceof Leaf && shift > 0) {
                return updated;
            }
            Node[] kids = children.clone();
            kids[idx] = updated;
            return new BitmapNode(bitmap, kids);
        }

        @Override
        public Leaf find(int shift, int h, String k) {
            int bit = 1 << ((h >>> shift) & MASK);
            if ((bitmap & bit) == 0) {
                return null;
            }
            return children[Integer.bitCount(bitmap & (bit - 1))].find(shift + BITS, h, k);
        }

        @Override
        public void forEach(BiConsumer<String, Object> action) {
            for (Node child : children) {
                child.forEach(action);
            }
        }

        @Override
        public void collect(Set<Object> out) {
            out.add(this);
            for (Node child : children) {
                child.collect(out);
            }
        }
    }

    /** Knoten für Schlüssel mit vollständig identischem 32-Bit-Hash. */
    private static final class CollisionNode implements Node {
        private final int hash;
        private final Leaf[] leaves;

        CollisionNode(int hash, Leaf[] leaves) {
            this.hash = hash;
            this.leaves = leaves;
        }

        @Override
        public Node put(int shift, int h, String k, Object v, boolean[] added) {
            if (h != hash) {
                Leaf other = new Leaf(h, k, v);
                added[0] = true;
                int fragSelf = (hash >>> shift) & MASK;
                int fragOther = (h >>> shift) & MASK;
                if (fragSelf == fragOther) {
                    return new BitmapNode(1 << fragSelf, new Node[] {put(shift + BITS, h, k, v, new boolean[1])});
                }
                Node[] kids = fragSelf < fragOther ? new Node[] {this, other} : new Node[] {other, this};
                return new BitmapNode((1 << fragSelf) | (1 << fragOther), kids);
            }
            for (int i = 0; i < leaves.length; i++) {
                if (leaves[i].key.equals(k)) {
                    if (Objects.equals(leaves[i].value, v)) {
                        return this;
                    }
                    Leaf[] copy = leaves.clone();
                    copy[i] = new Leaf(h, k, v);
                    return new CollisionNode(hash, copy);
                }
            }
            added[0] = true;
            Leaf[] copy = Arrays.copyOf(leaves, leaves.length + 1);
            copy[leaves.length] = new Leaf(h, k, v);
            return new CollisionNode(hash, copy);
        }

        @Override
        public Node remove(int shift, int h, String k) {
            if (h != hash) {
                return this;
            }
            for (int i = 0; i < leaves.length; i++) {
                if (leaves[i].key.equals(k)) {
                    if (leaves.length == 2) {
                        return leaves[1 - i];
                    }
                    Leaf[] copy = new Leaf[leaves.length - 1];
                    System.arraycopy(leaves, 0, copy, 0, i);
                    System.arraycopy(leaves, i + 1, copy, i, leaves.length - i - 1);
                    return new CollisionNode(hash, copy);
                }
            }
            return this;
        }

        @Override
        public Leaf find(int shift, int h, String k) {
            if (h != hash) {
                return null;
            }
            for (Leaf leaf : leaves) {
                if (leaf.key.equals(k)) {
                    return leaf;
                }
            }
            return null;
        }

        @Override
        public void forEach(BiConsumer<String, Object> action) {
            for (Leaf leaf : leaves) {
                leaf.forEach(action);
            }
        }

        @Override
        public void collect(Set<Object> out) {
            out.add(this);
            for (Leaf leaf : leaves) {
                out.add(leaf);
            }
        }
    }
}
