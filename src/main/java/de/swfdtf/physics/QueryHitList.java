package de.swfdtf.physics;

import java.util.Arrays;

/**
 * Wiederverwendbare Trefferliste für {@link SceneQuery#raycastAll} ({@code #3636}, {@code #3637}).
 *
 * <p>Die {@link QueryHit}-Objekte werden einmalig angelegt und bei {@link #clear()} nur zurückgesetzt; im
 * eingeschwungenen Zustand entstehen daher keine Allokationen. Nach der Abfrage ist die Liste nach Distanz (bei
 * Gleichstand nach Körper-ID) aufsteigend sortiert.</p>
 */
public final class QueryHitList {

    private QueryHit[] hits;
    private int size;

    /**
     * Erzeugt eine leere Liste.
     *
     * @param initialCapacity vorab angelegte Treffer-Objekte (mindestens 1)
     */
    public QueryHitList(int initialCapacity) {
        hits = new QueryHit[Math.max(1, initialCapacity)];
        for (int i = 0; i < hits.length; i++) {
            hits[i] = new QueryHit();
        }
    }

    /**
     * Anzahl der Treffer.
     *
     * @return Größe
     */
    public int size() {
        return size;
    }

    /**
     * Treffer {@code index}.
     *
     * @param index Index {@code 0..size-1}
     * @return Treffer (wiederverwendet!)
     */
    public QueryHit get(int index) {
        if (index < 0 || index >= size) {
            throw new IndexOutOfBoundsException(index);
        }
        return hits[index];
    }

    /** Leert die Liste, die Objekte bleiben erhalten. */
    public void clear() {
        size = 0;
    }

    /** Reserviert den nächsten Treffer (wächst bei Bedarf). */
    QueryHit next() {
        if (size == hits.length) {
            int old = hits.length;
            hits = Arrays.copyOf(hits, old * 2);
            for (int i = old; i < hits.length; i++) {
                hits[i] = new QueryHit();
            }
        }
        return hits[size++];
    }

    /** Sortiert per Insertion-Sort (allokationsfrei) nach Distanz, dann Körper-ID. */
    void sort() {
        for (int i = 1; i < size; i++) {
            QueryHit key = hits[i];
            int j = i - 1;
            while (j >= 0 && after(hits[j], key)) {
                hits[j + 1] = hits[j];
                j--;
            }
            hits[j + 1] = key;
        }
    }

    private static boolean after(QueryHit a, QueryHit b) {
        return a.distance() > b.distance()
                || (a.distance() == b.distance() && a.body().id() > b.body().id());
    }
}
