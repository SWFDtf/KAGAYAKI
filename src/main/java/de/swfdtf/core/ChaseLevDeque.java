package de.swfdtf.core;

import java.util.concurrent.atomic.AtomicLong;
import java.util.concurrent.atomic.AtomicReferenceArray;

/**
 * Lock-freie Work-Stealing-Deque nach Chase/Lev ({@code #3425}).
 *
 * <p>Genau ein Besitzer-Thread darf {@link #push(Object)} und {@link #pop()} am unteren Ende aufrufen;
 * beliebig viele Diebe-Threads entnehmen per {@link #steal()} am oberen Ende. Der Ringpuffer wächst
 * bei Bedarf (Zweierpotenzen), Konflikte um das letzte Element werden per CAS auf {@code top} aufgelöst.</p>
 *
 * @param <T> Elementtyp
 */
public final class ChaseLevDeque<T> {

    /** Minimale (und initiale) Kapazität des Ringpuffers. */
    public static final int INITIAL_CAPACITY = 64;

    private final AtomicLong top = new AtomicLong();
    private volatile long bottom;
    private volatile AtomicReferenceArray<T> array = new AtomicReferenceArray<>(INITIAL_CAPACITY);

    /**
     * Erzeugt eine leere Deque.
     */
    public ChaseLevDeque() {
        // Felder sind initialisiert.
    }

    /**
     * Legt ein Element am unteren Ende ab (nur Besitzer-Thread).
     *
     * @param item abzulegendes Element, nicht {@code null}
     * @throws NullPointerException wenn {@code item} {@code null} ist
     */
    public void push(T item) {
        if (item == null) {
            throw new NullPointerException("item must not be null");
        }
        long b = bottom;
        long t = top.get();
        AtomicReferenceArray<T> a = array;
        if (b - t >= a.length() - 1) {
            a = grow(a, b, t);
            array = a;
        }
        a.set((int) (b & (a.length() - 1)), item);
        bottom = b + 1;
    }

    /**
     * Entnimmt das zuletzt abgelegte Element am unteren Ende (nur Besitzer-Thread, LIFO).
     *
     * @return Element oder {@code null}, wenn die Deque leer ist oder ein Dieb das letzte Element gewann
     */
    public T pop() {
        long b = bottom - 1;
        AtomicReferenceArray<T> a = array;
        bottom = b;
        long t = top.get();
        if (t > b) {
            bottom = b + 1;
            return null;
        }
        T item = a.get((int) (b & (a.length() - 1)));
        if (t == b) {
            if (!top.compareAndSet(t, t + 1)) {
                item = null;
            }
            bottom = b + 1;
        }
        return item;
    }

    /**
     * Stiehlt das älteste Element am oberen Ende (beliebiger Thread, FIFO).
     *
     * @return gestohlenes Element oder {@code null}, wenn leer oder ein anderer Thread schneller war
     */
    public T steal() {
        long t = top.get();
        long b = bottom;
        if (t >= b) {
            return null;
        }
        AtomicReferenceArray<T> a = array;
        T item = a.get((int) (t & (a.length() - 1)));
        if (!top.compareAndSet(t, t + 1)) {
            return null;
        }
        return item;
    }

    /**
     * Liefert eine (unter Nebenläufigkeit nur näherungsweise) Elementanzahl.
     *
     * @return geschätzte Anzahl abgelegter Elemente, nie negativ
     */
    public int sizeEstimate() {
        long size = bottom - top.get();
        return size <= 0 ? 0 : (int) Math.min(Integer.MAX_VALUE, size);
    }

    /**
     * Prüft, ob die Deque (näherungsweise) leer ist.
     *
     * @return {@code true}, wenn keine Elemente sichtbar sind
     */
    public boolean isEmpty() {
        return sizeEstimate() == 0;
    }

    /**
     * Liefert die aktuelle Kapazität des Ringpuffers.
     *
     * @return Kapazität in Elementen
     */
    public int capacity() {
        return array.length();
    }

    private static <T> AtomicReferenceArray<T> grow(AtomicReferenceArray<T> old, long b, long t) {
        AtomicReferenceArray<T> bigger = new AtomicReferenceArray<>(old.length() * 2);
        for (long i = t; i < b; i++) {
            bigger.set((int) (i & (bigger.length() - 1)), old.get((int) (i & (old.length() - 1))));
        }
        return bigger;
    }
}
