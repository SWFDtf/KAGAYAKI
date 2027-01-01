package de.swfdtf.state;

import java.util.AbstractList;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * List whose snapshots stay unchanged ({@code #2256}): {@link #takeSnapshot()} is constant time, the first mutation
 * afterwards copies the backing list. Not thread-safe.
 *
 * @param <E> element type; elements themselves should be immutable
 */
public final class CopyOnWriteListView<E> extends AbstractList<E> {

    private List<E> items = new ArrayList<>();
    private boolean shared;

    /** Creates an empty list. */
    public CopyOnWriteListView() {
    }

    /**
     * Freezes the current content.
     *
     * @return unmodifiable snapshot
     */
    public List<E> takeSnapshot() {
        shared = true;
        return Collections.unmodifiableList(items);
    }

    @Override
    public E get(int index) {
        return items.get(index);
    }

    @Override
    public int size() {
        return items.size();
    }

    @Override
    public E set(int index, E element) {
        Objects.checkIndex(index, items.size());
        return own().set(index, element);
    }

    @Override
    public void add(int index, E element) {
        own().add(index, element);
        modCount++;
    }

    @Override
    public E remove(int index) {
        Objects.checkIndex(index, items.size());
        modCount++;
        return own().remove(index);
    }

    private List<E> own() {
        if (shared) {
            items = new ArrayList<>(items);
            shared = false;
        }
        return items;
    }
}
