package de.swfdtf.math;

import java.util.Arrays;

/**
 * Eigenzerlegung reeller symmetrischer Matrizen mit dem zyklischen Jacobi-Verfahren ({@code #1746}, {@code #1747}).
 *
 * <p>Die Eigenwerte werden absteigend sortiert; die Eigenvektoren sind die Spalten der Ergebnismatrix und bilden
 * eine Orthonormalbasis. Das Verfahren ist für die kleinen Matrizen der Starrkörper- und Hüllenmathematik (3×3, 4×4)
 * gedacht und allokiert nur das Ergebnis.</p>
 */
public final class SymmetricEigen {

    private static final int MAX_SWEEPS = 100;

    private SymmetricEigen() {
    }

    /**
     * Ergebnis einer Eigenzerlegung.
     *
     * @param values  Eigenwerte, absteigend sortiert
     * @param vectors Eigenvektoren als Spalten: {@code vectors[i][k]} ist die {@code i}-te Komponente des
     *                {@code k}-ten Eigenvektors
     */
    public record Result(double[] values, double[][] vectors) {
    }

    /**
     * Zerlegt eine symmetrische Matrix.
     *
     * @param matrix quadratische, symmetrische Matrix (wird nicht verändert)
     * @return Eigenwerte und Eigenvektoren
     * @throws IllegalArgumentException bei leerer oder nicht quadratischer Matrix
     */
    public static Result decompose(double[][] matrix) {
        int n = matrix.length;
        if (n == 0) {
            throw new IllegalArgumentException("Leere Matrix");
        }
        double[][] a = new double[n][];
        for (int i = 0; i < n; i++) {
            if (matrix[i].length != n) {
                throw new IllegalArgumentException("Matrix ist nicht quadratisch");
            }
            a[i] = matrix[i].clone();
        }
        double[][] v = new double[n][n];
        for (int i = 0; i < n; i++) {
            v[i][i] = 1.0;
        }
        for (int sweep = 0; sweep < MAX_SWEEPS && offDiagonalNorm(a) > 1e-30; sweep++) {
            for (int p = 0; p < n - 1; p++) {
                for (int q = p + 1; q < n; q++) {
                    rotate(a, v, p, q);
                }
            }
        }
        double[] values = new double[n];
        for (int i = 0; i < n; i++) {
            values[i] = a[i][i];
        }
        Integer[] order = new Integer[n];
        for (int i = 0; i < n; i++) {
            order[i] = i;
        }
        Arrays.sort(order, (x, y) -> Double.compare(values[y], values[x]));
        double[] sortedValues = new double[n];
        double[][] sortedVectors = new double[n][n];
        for (int k = 0; k < n; k++) {
            sortedValues[k] = values[order[k]];
            for (int i = 0; i < n; i++) {
                sortedVectors[i][k] = v[i][order[k]];
            }
        }
        return new Result(sortedValues, sortedVectors);
    }

    private static double offDiagonalNorm(double[][] a) {
        double sum = 0.0;
        for (int p = 0; p < a.length; p++) {
            for (int q = p + 1; q < a.length; q++) {
                sum += a[p][q] * a[p][q];
            }
        }
        return sum;
    }

    private static void rotate(double[][] a, double[][] v, int p, int q) {
        double apq = a[p][q];
        if (Math.abs(apq) < 1e-300) {
            return;
        }
        double theta = (a[q][q] - a[p][p]) / (2.0 * apq);
        double t = Math.signum(theta) / (Math.abs(theta) + Math.sqrt(theta * theta + 1.0));
        if (theta == 0.0) {
            t = 1.0;
        }
        double c = 1.0 / Math.sqrt(t * t + 1.0);
        double s = t * c;
        int n = a.length;
        for (int k = 0; k < n; k++) {
            double akp = a[k][p];
            double akq = a[k][q];
            a[k][p] = c * akp - s * akq;
            a[k][q] = s * akp + c * akq;
        }
        for (int k = 0; k < n; k++) {
            double apk = a[p][k];
            double aqk = a[q][k];
            a[p][k] = c * apk - s * aqk;
            a[q][k] = s * apk + c * aqk;
        }
        for (int k = 0; k < n; k++) {
            double vkp = v[k][p];
            double vkq = v[k][q];
            v[k][p] = c * vkp - s * vkq;
            v[k][q] = s * vkp + c * vkq;
        }
    }
}
