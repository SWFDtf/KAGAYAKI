package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Pose-Space-Deformer mit Radial-Basis-Function-Interpolation (RBF) für Korrektur-Blendshapes ({@code #4864}).
 *
 * <p>Bestimmt aus Beispielposen (z. B. Gelenkwinkel in Grad oder Radiant) und zugehörigen Korrekturgewichten exakt
 * die RBF-Koeffizienten über Gaußsche Basisfunktionen {@code exp(-(ε·r)²)}. Dadurch werden alle Trainingsposen
 * exakt reproduziert (z. B. Ellbogen-Korrektur = {@code 1.0} bei {@code 120°} und {@code 0.0} bei {@code 0°}) und
 * Zwischenwinkel glatt interpoliert.</p>
 */
public final class PoseSpaceDeformer {

    private final int inputDim;
    private final int outputCount;
    private final int poseCount;
    private final float[][] poses;
    private final float[][] coefficients;
    private final float epsilon;

    /**
     * Erzeugt einen RBF-Deformer und löst das Interpolationssystem für alle Zielgewichte.
     *
     * @param samplePoses Trainingsposen ({@code poseCount × inputDim})
     * @param sampleWeights Ziel-Blendshape-Gewichte je Trainingspose ({@code poseCount × outputCount})
     * @param epsilon Formparameter des Gauß-Kernels (&gt; 0)
     * @throws IllegalArgumentException bei inkonsistenten Größen oder singulärer Pose-Matrix
     */
    public PoseSpaceDeformer(float[][] samplePoses, float[][] sampleWeights, float epsilon) {
        Objects.requireNonNull(samplePoses, "samplePoses");
        Objects.requireNonNull(sampleWeights, "sampleWeights");
        if (samplePoses.length == 0 || samplePoses.length != sampleWeights.length || !(epsilon > 0f)) {
            throw new IllegalArgumentException("Mindestens eine Trainingspose und epsilon > 0 erforderlich");
        }
        this.poseCount = samplePoses.length;
        this.inputDim = samplePoses[0].length;
        this.outputCount = sampleWeights[0].length;
        this.epsilon = epsilon;
        if (inputDim < 1 || outputCount < 1) {
            throw new IllegalArgumentException("Eingabe- und Ausgabedimension müssen >= 1 sein");
        }
        this.poses = new float[poseCount][inputDim];
        for (int i = 0; i < poseCount; i++) {
            if (samplePoses[i].length != inputDim || sampleWeights[i].length != outputCount) {
                throw new IllegalArgumentException("Alle Trainingsposen und Gewichte müssen gleiche Länge haben");
            }
            System.arraycopy(samplePoses[i], 0, this.poses[i], 0, inputDim);
        }

        double[][] matrix = new double[poseCount][poseCount];
        for (int i = 0; i < poseCount; i++) {
            for (int j = 0; j < poseCount; j++) {
                matrix[i][j] = kernel(distance(poses[i], poses[j]));
            }
        }

        this.coefficients = new float[outputCount][poseCount];
        for (int out = 0; out < outputCount; out++) {
            double[] rhs = new double[poseCount];
            for (int i = 0; i < poseCount; i++) {
                rhs[i] = sampleWeights[i][out];
            }
            double[] sol = solveLinear(matrix, rhs);
            for (int i = 0; i < poseCount; i++) {
                coefficients[out][i] = (float) sol[i];
            }
        }
    }

    /**
     * Wertet die interpolierten Blendshape-Gewichte für eine Pose aus (ungeklemmt).
     *
     * @param pose Eingangs-Posevektor (Länge {@link #inputDim()})
     * @param out Zielarray (Länge mindestens {@link #outputCount()})
     */
    public void evaluate(float[] pose, float[] out) {
        evaluate(pose, out, false);
    }

    /**
     * Wertet die interpolierten Blendshape-Gewichte für eine Pose aus.
     *
     * @param pose Eingangs-Posevektor (Länge {@link #inputDim()})
     * @param out Zielarray (Länge mindestens {@link #outputCount()})
     * @param clamp01 {@code true}, um die Ausgabe auf {@code [0, 1]} zu begrenzen
     */
    public void evaluate(float[] pose, float[] out, boolean clamp01) {
        if (pose.length != inputDim || out.length < outputCount) {
            throw new IllegalArgumentException("Pose- oder Ausgabe-Array hat falsche Länge");
        }
        double[] phi = new double[poseCount];
        for (int i = 0; i < poseCount; i++) {
            phi[i] = kernel(distance(pose, poses[i]));
        }
        for (int o = 0; o < outputCount; o++) {
            double sum = 0.0;
            for (int i = 0; i < poseCount; i++) {
                sum += coefficients[o][i] * phi[i];
            }
            float v = (float) sum;
            out[o] = clamp01 ? Math.max(0f, Math.min(1f, v)) : v;
        }
    }

    /**
     * Liefert die Eingangsdimension.
     *
     * @return Eingangsdimension
     */
    public int inputDim() {
        return inputDim;
    }

    /**
     * Liefert die Anzahl der Ausgabekanäle (Blendshape-Gewichte).
     *
     * @return Ausgabekanäle
     */
    public int outputCount() {
        return outputCount;
    }

    private double kernel(double dist) {
        double x = epsilon * dist;
        return Math.exp(-(x * x));
    }

    private static double distance(float[] a, float[] b) {
        double sum = 0.0;
        for (int i = 0; i < a.length; i++) {
            double d = a[i] - b[i];
            sum += d * d;
        }
        return Math.sqrt(sum);
    }

    /** Gauß-Elimination mit Spalten-Pivotwahl (nicht destruktiv bezüglich {@code source}). */
    private static double[] solveLinear(double[][] source, double[] rhs) {
        int n = rhs.length;
        double[][] a = new double[n][n];
        double[] b = rhs.clone();
        for (int i = 0; i < n; i++) {
            System.arraycopy(source[i], 0, a[i], 0, n);
        }
        for (int col = 0; col < n; col++) {
            int pivot = col;
            double maxAbs = Math.abs(a[col][col]);
            for (int row = col + 1; row < n; row++) {
                double v = Math.abs(a[row][col]);
                if (v > maxAbs) {
                    maxAbs = v;
                    pivot = row;
                }
            }
            if (maxAbs < 1e-12) {
                throw new IllegalArgumentException("RBF-Matrix ist singulär (doppelte Trainingsposen?)");
            }
            if (pivot != col) {
                double[] tmp = a[col];
                a[col] = a[pivot];
                a[pivot] = tmp;
                double tb = b[col];
                b[col] = b[pivot];
                b[pivot] = tb;
            }
            double diag = a[col][col];
            for (int row = col + 1; row < n; row++) {
                double factor = a[row][col] / diag;
                for (int k = col; k < n; k++) {
                    a[row][k] -= factor * a[col][k];
                }
                b[row] -= factor * b[col];
            }
        }
        double[] x = new double[n];
        for (int row = n - 1; row >= 0; row--) {
            double sum = b[row];
            for (int k = row + 1; k < n; k++) {
                sum -= a[row][k] * x[k];
            }
            x[row] = sum / a[row][row];
        }
        return x;
    }
}
