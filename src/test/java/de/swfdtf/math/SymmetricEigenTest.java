package de.swfdtf.math;

import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft die Eigenzerlegung des Jacobi-Verfahrens (Basis für {@code #1746} und {@code #1747}). */
class SymmetricEigenTest {

    @Test
    void eigenpairsSatisfyAvEqualsLambdaVWithOrthonormalVectors() {
        Random rnd = new Random(11L);
        int n = 4;
        double[][] a = new double[n][n];
        for (int i = 0; i < n; i++) {
            for (int j = 0; j <= i; j++) {
                double v = rnd.nextGaussian();
                a[i][j] = v;
                a[j][i] = v;
            }
        }
        SymmetricEigen.Result eig = SymmetricEigen.decompose(a);
        for (int k = 0; k < n; k++) {
            for (int i = 0; i < n; i++) {
                double av = 0.0;
                for (int j = 0; j < n; j++) {
                    av += a[i][j] * eig.vectors()[j][k];
                }
                double residual = Math.abs(av - eig.values()[k] * eig.vectors()[i][k]);
                assertTrue(residual < 1e-10, "Residuum " + residual);
            }
        }
        for (int p = 0; p < n; p++) {
            for (int q = 0; q < n; q++) {
                double dot = 0.0;
                for (int i = 0; i < n; i++) {
                    dot += eig.vectors()[i][p] * eig.vectors()[i][q];
                }
                assertTrue(Math.abs(dot - (p == q ? 1.0 : 0.0)) < 1e-10, "Orthonormalität");
            }
        }
        for (int k = 1; k < n; k++) {
            assertTrue(eig.values()[k - 1] >= eig.values()[k], "absteigend sortiert");
        }
    }
}
