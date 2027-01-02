package de.swfdtf.state;

import java.util.Objects;
import java.util.function.BiConsumer;

/**
 * Immutable sorted map as left-leaning red-black tree with path copying ({@code #2313}). Reads allocate nothing.
 *
 * @param <K> key type
 * @param <V> value type
 */
public final class PersistentRedBlackTree<K extends Comparable<? super K>, V> {

    private record Node<K, V>(K key, V value, Node<K, V> left, Node<K, V> right, boolean red, int size) {

        static <K, V> Node<K, V> of(K key, V value, Node<K, V> left, Node<K, V> right, boolean red) {
            return new Node<>(key, value, left, right, red, 1 + count(left) + count(right));
        }

        Node<K, V> withLeft(Node<K, V> next) {
            return of(key, value, next, right, red);
        }

        Node<K, V> withRight(Node<K, V> next) {
            return of(key, value, left, next, red);
        }

        Node<K, V> withRed(boolean next) {
            return next == red ? this : of(key, value, left, right, next);
        }
    }

    private static final PersistentRedBlackTree<?, ?> EMPTY = new PersistentRedBlackTree<>(null);

    private final Node<K, V> root;

    private PersistentRedBlackTree(Node<K, V> root) {
        this.root = root;
    }

    /**
     * The empty map.
     *
     * @param <K> key type
     * @param <V> value type
     * @return empty map
     */
    @SuppressWarnings("unchecked")
    public static <K extends Comparable<? super K>, V> PersistentRedBlackTree<K, V> empty() {
        return (PersistentRedBlackTree<K, V>) EMPTY;
    }

    /**
     * Number of entries.
     *
     * @return size
     */
    public int size() {
        return count(root);
    }

    /**
     * Looks a key up.
     *
     * @param key key
     * @return value or {@code null}
     */
    public V get(K key) {
        Node<K, V> node = root;
        while (node != null) {
            int cmp = key.compareTo(node.key());
            if (cmp == 0) {
                return node.value();
            }
            node = cmp < 0 ? node.left() : node.right();
        }
        return null;
    }

    /**
     * Adds or replaces an entry.
     *
     * @param key   key
     * @param value value
     * @return new map
     */
    public PersistentRedBlackTree<K, V> put(K key, V value) {
        Objects.requireNonNull(key, "key");
        return new PersistentRedBlackTree<>(put(root, key, value).withRed(false));
    }

    /**
     * Removes a key.
     *
     * @param key key
     * @return new map, or this one if the key is absent
     */
    public PersistentRedBlackTree<K, V> remove(K key) {
        if (!containsKey(key)) {
            return this;
        }
        Node<K, V> start = !isRed(root.left()) && !isRed(root.right()) ? root.withRed(true) : root;
        Node<K, V> next = remove(start, key);
        return new PersistentRedBlackTree<>(next == null ? null : next.withRed(false));
    }

    /**
     * Visits the entries from {@code from} (inclusive) to {@code to} (exclusive) in order.
     *
     * @param from   lower bound
     * @param to     upper bound
     * @param action receiver
     */
    public void forRange(K from, K to, BiConsumer<? super K, ? super V> action) {
        visit(root, from, to, action);
    }

    private boolean containsKey(K key) {
        Node<K, V> node = root;
        while (node != null && key.compareTo(node.key()) != 0) {
            node = key.compareTo(node.key()) < 0 ? node.left() : node.right();
        }
        return node != null;
    }

    private static <K extends Comparable<? super K>, V> void visit(Node<K, V> node, K from, K to,
                                                                   BiConsumer<? super K, ? super V> action) {
        if (node == null) {
            return;
        }
        int low = node.key().compareTo(from);
        int high = node.key().compareTo(to);
        if (low > 0) {
            visit(node.left(), from, to, action);
        }
        if (low >= 0 && high < 0) {
            action.accept(node.key(), node.value());
        }
        if (high < 0) {
            visit(node.right(), from, to, action);
        }
    }

    private static <K extends Comparable<? super K>, V> Node<K, V> put(Node<K, V> node, K key, V value) {
        if (node == null) {
            return Node.of(key, value, null, null, true);
        }
        int cmp = key.compareTo(node.key());
        if (cmp < 0) {
            return balance(node.withLeft(put(node.left(), key, value)));
        }
        if (cmp > 0) {
            return balance(node.withRight(put(node.right(), key, value)));
        }
        return Node.of(key, value, node.left(), node.right(), node.red());
    }

    private static <K extends Comparable<? super K>, V> Node<K, V> remove(Node<K, V> start, K key) {
        Node<K, V> node = start;
        if (key.compareTo(node.key()) < 0) {
            if (!isRed(node.left()) && !isRed(node.left().left())) {
                node = moveRedLeft(node);
            }
            return balance(node.withLeft(remove(node.left(), key)));
        }
        if (isRed(node.left())) {
            node = rotateRight(node);
        }
        if (key.compareTo(node.key()) == 0 && node.right() == null) {
            return null;
        }
        if (!isRed(node.right()) && !isRed(node.right().left())) {
            node = moveRedRight(node);
        }
        if (key.compareTo(node.key()) != 0) {
            return balance(node.withRight(remove(node.right(), key)));
        }
        Node<K, V> smallest = node.right();
        while (smallest.left() != null) {
            smallest = smallest.left();
        }
        return balance(Node.of(smallest.key(), smallest.value(), node.left(), removeMin(node.right()), node.red()));
    }

    private static <K, V> Node<K, V> removeMin(Node<K, V> start) {
        if (start.left() == null) {
            return null;
        }
        Node<K, V> node = !isRed(start.left()) && !isRed(start.left().left()) ? moveRedLeft(start) : start;
        return balance(node.withLeft(removeMin(node.left())));
    }

    private static <K, V> Node<K, V> moveRedLeft(Node<K, V> start) {
        Node<K, V> node = flip(start);
        if (isRed(node.right().left())) {
            node = flip(rotateLeft(node.withRight(rotateRight(node.right()))));
        }
        return node;
    }

    private static <K, V> Node<K, V> moveRedRight(Node<K, V> start) {
        Node<K, V> node = flip(start);
        if (isRed(node.left().left())) {
            node = flip(rotateRight(node));
        }
        return node;
    }

    private static <K, V> Node<K, V> balance(Node<K, V> start) {
        Node<K, V> node = start;
        if (isRed(node.right()) && !isRed(node.left())) {
            node = rotateLeft(node);
        }
        if (isRed(node.left()) && isRed(node.left().left())) {
            node = rotateRight(node);
        }
        if (isRed(node.left()) && isRed(node.right())) {
            node = flip(node);
        }
        return node;
    }

    private static <K, V> Node<K, V> rotateLeft(Node<K, V> node) {
        Node<K, V> up = node.right();
        return Node.of(up.key(), up.value(),
                Node.of(node.key(), node.value(), node.left(), up.left(), true), up.right(), node.red());
    }

    private static <K, V> Node<K, V> rotateRight(Node<K, V> node) {
        Node<K, V> up = node.left();
        return Node.of(up.key(), up.value(), up.left(),
                Node.of(node.key(), node.value(), up.right(), node.right(), true), node.red());
    }

    private static <K, V> Node<K, V> flip(Node<K, V> node) {
        return Node.of(node.key(), node.value(), node.left().withRed(!node.left().red()),
                node.right().withRed(!node.right().red()), !node.red());
    }

    private static boolean isRed(Node<?, ?> node) {
        return node != null && node.red();
    }

    private static int count(Node<?, ?> node) {
        return node == null ? 0 : node.size();
    }
}
