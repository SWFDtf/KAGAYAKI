package de.swfdtf.math;

/**
 * Position-Based-Dynamics-Solver nach XPBD (Macklin et al. 2016) für ein 2D-Stoffgitter ({@code #1617}).
 *
 * <p>Der Stoff ist ein Gitter aus Massepunkten mit Abstandsbedingungen in Horizontale, Vertikale und Diagonale.
 * Jede Bedingung hat eine Nachgiebigkeit {@code compliance}; die Iteration löst die Bedingungen über
 * Lagrange-Multiplikatoren, unabhängig vom Zeitschritt. Die Klasse ist der CPU-Pfad.</p>
 *
 * <p>Offen: Biege- und Flächenerhaltungs-Bedingungen fehlen; der Compute-Shader-Pfad ist nicht umgesetzt, weil
 * OpenGL 4.1 (Apple M3) keine Compute-Shader besitzt. Bedingungen werden nur als Abstände modelliert.</p>
 */
public final class XpbdSoftBody2D {

    private static final double GRAVITY = -9.81;

    private final int cols;
    private final int rows;
    private final double[] x;
    private final double[] y;
    private final double[] px;
    private final double[] py;
    private final double[] vx;
    private final double[] vy;
    private final double[] invMass;
    private final int[] ca;
    private final int[] cb;
    private final double[] restLen;
    private final double compliance;
    private final double[] lambda;

    /**
     * Erzeugt ein ruhendes Gitter mit {@code cols × rows} Punkten.
     *
     * @param cols       Spaltenzahl, mindestens zwei
     * @param rows       Zeilenzahl, mindestens zwei
     * @param spacing    Abstand benachbarter Punkte in Ruhelage, positiv
     * @param compliance Nachgiebigkeit der Abstandsbedingungen, nicht negativ
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public XpbdSoftBody2D(int cols, int rows, double spacing, double compliance) {
        if (cols < 2 || rows < 2 || !(spacing > 0) || compliance < 0) {
            throw new IllegalArgumentException("ungültige Gittergröße, Abstand oder Nachgiebigkeit");
        }
        this.cols = cols;
        this.rows = rows;
        this.compliance = compliance;
        int n = cols * rows;
        x = new double[n];
        y = new double[n];
        px = new double[n];
        py = new double[n];
        vx = new double[n];
        vy = new double[n];
        invMass = new double[n];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int i = r * cols + c;
                x[i] = c * spacing;
                y[i] = -r * spacing;
                px[i] = x[i];
                py[i] = y[i];
                invMass[i] = 1.0;
            }
        }
        int maxConstraints = 4 * n;
        int[] fromA = new int[maxConstraints];
        int[] fromB = new int[maxConstraints];
        int count = 0;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int i = r * cols + c;
                if (c + 1 < cols) {
                    fromA[count] = i;
                    fromB[count++] = i + 1;
                }
                if (r + 1 < rows) {
                    fromA[count] = i;
                    fromB[count++] = i + cols;
                }
                if (c + 1 < cols && r + 1 < rows) {
                    fromA[count] = i;
                    fromB[count++] = i + cols + 1;
                    fromA[count] = i + 1;
                    fromB[count++] = i + cols;
                }
            }
        }
        ca = java.util.Arrays.copyOf(fromA, count);
        cb = java.util.Arrays.copyOf(fromB, count);
        restLen = new double[count];
        for (int k = 0; k < count; k++) {
            restLen[k] = Math.hypot(x[ca[k]] - x[cb[k]], y[ca[k]] - y[cb[k]]);
        }
        lambda = new double[count];
    }

    /**
     * Fixiert einen Punkt (unendliche Masse).
     *
     * @param col Spalte
     * @param row Zeile
     * @throws IllegalArgumentException bei ungültigen Indizes
     */
    public void pin(int col, int row) {
        invMass[index(col, row)] = 0;
    }

    /**
     * Macht einen fixierten Punkt wieder beweglich.
     *
     * @param col Spalte
     * @param row Zeile
     * @throws IllegalArgumentException bei ungültigen Indizes
     */
    public void unpin(int col, int row) {
        invMass[index(col, row)] = 1.0;
    }

    /**
     * Führt einen Simulationsschritt aus.
     *
     * @param dt         Zeitschritt in Sekunden, positiv
     * @param iterations Anzahl der Solver-Iterationen, mindestens eins
     * @throws IllegalArgumentException bei ungültigem Zeitschritt oder Iterationszahl
     */
    public void step(double dt, int iterations) {
        if (!(dt > 0) || iterations < 1) {
            throw new IllegalArgumentException("Zeitschritt muss positiv und Iterationen mindestens 1 sein");
        }
        int n = cols * rows;
        for (int i = 0; i < n; i++) {
            px[i] = x[i];
            py[i] = y[i];
            if (invMass[i] > 0) {
                vy[i] += GRAVITY * dt;
                px[i] = x[i] + dt * vx[i];
                py[i] = y[i] + dt * vy[i];
            }
        }
        java.util.Arrays.fill(lambda, 0);
        double alpha = compliance / (dt * dt);
        for (int it = 0; it < iterations; it++) {
            for (int k = 0; k < lambda.length; k++) {
                solveConstraint(k, alpha);
            }
        }
        for (int i = 0; i < n; i++) {
            if (invMass[i] > 0) {
                vx[i] = (px[i] - x[i]) / dt;
                vy[i] = (py[i] - y[i]) / dt;
                x[i] = px[i];
                y[i] = py[i];
            }
        }
    }

    /**
     * Liefert die aktuelle Position eines Punkts.
     *
     * @param col Spalte
     * @param row Zeile
     * @return {@code [x, y]}
     * @throws IllegalArgumentException bei ungültigen Indizes
     */
    public double[] position(int col, int row) {
        int i = index(col, row);
        return new double[] {x[i], y[i]};
    }

    /**
     * Größte relative Dehnung über alle Abstandsbedingungen.
     *
     * @return {@code max |len/rest − 1|}
     */
    public double maxStretch() {
        double worst = 0;
        for (int k = 0; k < restLen.length; k++) {
            int a = ca[k];
            int b = cb[k];
            double len = Math.hypot(x[a] - x[b], y[a] - y[b]);
            worst = Math.max(worst, Math.abs(len / restLen[k] - 1));
        }
        return worst;
    }

    /**
     * Anzahl der Abstandsbedingungen.
     *
     * @return Anzahl
     */
    public int constraintCount() {
        return restLen.length;
    }

    private void solveConstraint(int k, double alpha) {
        int a = ca[k];
        int b = cb[k];
        double dx = px[a] - px[b];
        double dy = py[a] - py[b];
        double len = Math.hypot(dx, dy);
        if (len < 1e-12) {
            return;
        }
        double nx = dx / len;
        double ny = dy / len;
        double c = len - restLen[k];
        double wSum = invMass[a] + invMass[b];
        if (wSum <= 0) {
            return;
        }
        double dl = (-c - alpha * lambda[k]) / (wSum + alpha);
        lambda[k] += dl;
        px[a] += invMass[a] * dl * nx;
        py[a] += invMass[a] * dl * ny;
        px[b] -= invMass[b] * dl * nx;
        py[b] -= invMass[b] * dl * ny;
    }

    private int index(int col, int row) {
        if (col < 0 || col >= cols || row < 0 || row >= rows) {
            throw new IllegalArgumentException("Punkt außerhalb des Gitters: " + col + "," + row);
        }
        return row * cols + col;
    }
}
