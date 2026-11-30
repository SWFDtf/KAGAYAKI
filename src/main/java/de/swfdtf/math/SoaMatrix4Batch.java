package de.swfdtf.math;

import org.joml.Matrix4f;
import org.joml.Matrix4fc;

/**
 * SoA-Transform-Batch ({@code #3448}): {@code n} 4×4-Matrizen als 16 getrennte {@code float[]}-Spalten
 * ({@code m00[] … m33[]}, JOML-Benennung: erster Index = Spalte) mit einem vektorisierbaren Batch-Produkt ohne
 * temporäre {@link Matrix4f}-Heap-Objekte.
 *
 * <p>Der Kernel {@link #mul(SoaMatrix4Batch, SoaMatrix4Batch, SoaMatrix4Batch, int, int)} rechnet jedes Element in
 * exakt der Summationsreihenfolge von JOMLs allgemeinem {@code Matrix4f.mul()} ({@code m00·r00 + (m10·r01 +
 * (m20·r02 + m30·r03))}, ohne FMA), liefert daher bitgleiche bzw. bit-nahe Ergebnisse, und besteht ausschließlich
 * aus Lade-, Multiplikations-, Additions- und Speicheroperationen über gleich indizierte Arrays – die Form, die
 * HotSpot-C2 per SuperWord vektorisiert.</p>
 */
public final class SoaMatrix4Batch {

    private final int size;
    /** Spalten {@code [component][index]}, Komponente {@code c = column * 4 + row}. */
    private final float[][] data;

    /**
     * Erzeugt einen Batch aus {@code size} Nullmatrizen.
     *
     * @param size Anzahl Matrizen (&ge; 0)
     * @throws IllegalArgumentException bei negativer Größe
     */
    public SoaMatrix4Batch(int size) {
        if (size < 0) {
            throw new IllegalArgumentException("size must be >= 0: " + size);
        }
        this.size = size;
        this.data = new float[16][size];
    }

    /**
     * Anzahl Matrizen.
     *
     * @return Größe
     */
    public int size() {
        return size;
    }

    /**
     * Direkter Zugriff auf eine Komponentenspalte (für eigene SoA-Kernel oder Uploads).
     *
     * @param column Matrixspalte 0–3
     * @param row Matrixzeile 0–3
     * @return Array der Länge {@link #size()} mit {@code m[column][row]} aller Matrizen
     */
    public float[] component(int column, int row) {
        return data[column * 4 + row];
    }

    /**
     * Übernimmt eine JOML-Matrix an Index {@code i}.
     *
     * @param i Index
     * @param m Quellmatrix
     * @return dieser Batch
     */
    public SoaMatrix4Batch set(int i, Matrix4fc m) {
        float[][] d = data;
        d[0][i] = m.m00();
        d[1][i] = m.m01();
        d[2][i] = m.m02();
        d[3][i] = m.m03();
        d[4][i] = m.m10();
        d[5][i] = m.m11();
        d[6][i] = m.m12();
        d[7][i] = m.m13();
        d[8][i] = m.m20();
        d[9][i] = m.m21();
        d[10][i] = m.m22();
        d[11][i] = m.m23();
        d[12][i] = m.m30();
        d[13][i] = m.m31();
        d[14][i] = m.m32();
        d[15][i] = m.m33();
        return this;
    }

    /**
     * Schreibt die Matrix an Index {@code i} in eine JOML-Zielmatrix.
     *
     * @param i Index
     * @param dest Ziel
     * @return {@code dest}
     */
    public Matrix4f get(int i, Matrix4f dest) {
        float[][] d = data;
        return dest.set(d[0][i], d[1][i], d[2][i], d[3][i], d[4][i], d[5][i], d[6][i], d[7][i],
                d[8][i], d[9][i], d[10][i], d[11][i], d[12][i], d[13][i], d[14][i], d[15][i]);
    }

    /**
     * Batch-Produkt {@code dest[i] = left[i] · right[i]} für {@code i ∈ [from, to)} (JOML-Semantik
     * {@code left.mul(right, dest)}). {@code dest} darf nicht mit {@code left} oder {@code right} identisch sein.
     *
     * @param left linke Faktoren
     * @param right rechte Faktoren
     * @param dest Ergebnis
     * @param from erster Index
     * @param to Ende (exklusiv)
     * @throws IllegalArgumentException bei Aliasing von {@code dest}
     * @throws IndexOutOfBoundsException bei ungültigem Bereich
     */
    public static void mul(SoaMatrix4Batch left, SoaMatrix4Batch right, SoaMatrix4Batch dest, int from, int to) {
        if (dest == left || dest == right) {
            throw new IllegalArgumentException("dest must not alias an operand");
        }
        int limit = Math.min(left.size, Math.min(right.size, dest.size));
        if (from < 0 || to > limit || from > to) {
            throw new IndexOutOfBoundsException("range [" + from + ", " + to + ") outside " + limit);
        }
        float[][] l = left.data;
        float[][] r = right.data;
        float[][] d = dest.data;
        // Jede Ergebnisspalte j: dest[j][k] = Σ_c left[c][k] · right[j][c] (JOML-Reihenfolge c = 0 + (1 + (2 + 3))).
        for (int j = 0; j < 4; j++) {
            float[] r0 = r[j * 4];
            float[] r1 = r[j * 4 + 1];
            float[] r2 = r[j * 4 + 2];
            float[] r3 = r[j * 4 + 3];
            for (int k = 0; k < 4; k++) {
                mulColumn(l[k], l[4 + k], l[8 + k], l[12 + k], r0, r1, r2, r3, d[j * 4 + k], from, to);
            }
        }
    }

    private static void mulColumn(float[] a0, float[] a1, float[] a2, float[] a3, float[] r0, float[] r1,
                                  float[] r2, float[] r3, float[] out, int from, int to) {
        for (int i = from; i < to; i++) {
            out[i] = a0[i] * r0[i] + (a1[i] * r1[i] + (a2[i] * r2[i] + a3[i] * r3[i]));
        }
    }
}
