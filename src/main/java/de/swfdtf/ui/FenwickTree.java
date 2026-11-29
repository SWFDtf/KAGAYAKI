package de.swfdtf.ui;

import java.util.Arrays;

/**
 * Fenwick-Tree (Binary Indexed Tree) über {@code double}-Werte für dynamische Zeilenhöhen-Summen
 * ({@code #1825}): Punkt-Update, Präfixsumme und Offset → Index-Suche jeweils in {@code O(log n)}, Aufbau in
 * {@code O(n)}; alle Abfragen sind allokationsfrei.
 */
public final class FenwickTree {

    private final double[] tree;
    private final double[] values;
    private final int size;
    private final int highestPowerOfTwo;

    /**
     * Baut den Baum in {@code O(n)} aus Anfangswerten.
     *
     * @param initialValues Werte je Index (werden kopiert)
     */
    public FenwickTree(double[] initialValues) {
        this.size = initialValues.length;
        this.values = Arrays.copyOf(initialValues, size);
        this.tree = new double[size + 1];
        for (int i = 1; i <= size; i++) {
            tree[i] += values[i - 1];
            int parent = i + (i & -i);
            if (parent <= size) {
                tree[parent] += tree[i];
            }
        }
        int p = 1;
        while (p * 2 <= size) {
            p *= 2;
        }
        this.highestPowerOfTwo = size == 0 ? 0 : p;
    }

    /**
     * Liefert die Anzahl der Einträge.
     *
     * @return Größe
     */
    public int size() {
        return size;
    }

    /**
     * Liefert den Wert an einem Index.
     *
     * @param index Index
     * @return Wert
     */
    public double get(int index) {
        return values[index];
    }

    /**
     * Setzt den Wert an einem Index in {@code O(log n)}.
     *
     * @param index Index
     * @param value neuer Wert
     */
    public void set(int index, double value) {
        double delta = value - values[index];
        values[index] = value;
        for (int i = index + 1; i <= size; i += i & -i) {
            tree[i] += delta;
        }
    }

    /**
     * Summe der Werte {@code [0, count)}.
     *
     * @param count Anzahl führender Einträge
     * @return Präfixsumme
     */
    public double prefixSum(int count) {
        double sum = 0.0;
        for (int i = Math.min(count, size); i > 0; i -= i & -i) {
            sum += tree[i];
        }
        return sum;
    }

    /**
     * Summe aller Werte.
     *
     * @return Gesamtsumme
     */
    public double total() {
        return prefixSum(size);
    }

    /**
     * Findet den Index, dessen Intervall {@code [prefixSum(i), prefixSum(i + 1))} den Offset enthält
     * (Binary Lifting, {@code O(log n)}); setzt nicht-negative Werte voraus.
     *
     * @param offset Offset ≥ 0
     * @return Index in {@code [0, size - 1]} ({@code size - 1} für Offsets hinter dem Ende, {@code -1} bei leerem
     *         Baum)
     */
    public int indexOf(double offset) {
        if (size == 0) {
            return -1;
        }
        int pos = 0;
        double remaining = offset;
        for (int step = highestPowerOfTwo; step > 0; step >>= 1) {
            int next = pos + step;
            if (next <= size && tree[next] <= remaining) {
                pos = next;
                remaining -= tree[next];
            }
        }
        return Math.min(pos, size - 1);
    }
}
