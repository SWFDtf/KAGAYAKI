package de.swfdtf.graphics;

import java.util.Arrays;

/**
 * Echtzeit-2D-XPBD-Solver für Partikelfluide mit Substepping (Ziel {@code #1213}).
 *
 * <p>Jeder Partikel trägt eine unilaterale Dichte-Constraint {@code C = ρ/ρ₀ − 1 ≥ 0} mit dem Spiky-artigen
 * Kern {@code W(r) = (1 − r²/h²)³}. Die Lösung folgt XPBD: {@code Δλ = (−C − α̃·λ) / (Σ|∇C|² + α̃)} mit
 * {@code α̃ = α / Δt²} und sequenzieller Aktualisierung. Nachbarn kommen aus einem flachen Zellgitter ohne
 * Allokation pro Schritt. Die Ruhedichte {@code ρ₀} wird aus der Startanordnung bestimmt, so dass eine ruhende
 * Anordnung keine Dichtefehler hat. Das Feld ist ein Rechteck {@code [0, W] × [0, H]} mit Boden bei {@code y = 0}.
 */
public final class XpbdParticleSolver2D {

    private static final double CONTACT_EPS = 1e-9;

    private final int count;
    private final double[] x;
    private final double[] y;
    private final double[] vx;
    private final double[] vy;
    private final double[] px;
    private final double[] py;
    private final double[] lambda;
    private final int[] head;
    private final int[] next;
    private final double h;
    private final double restDensity;
    private final double compliance;
    private final double gravity;
    private final double width;
    private final double height;
    private final int substeps;
    private final int iterations;
    private final int gridW;
    private final int gridH;

    /**
     * Erzeugt den Solver aus Startpositionen; die Ruhedichte wird aus diesen Positionen bestimmt.
     *
     * @param positions Startpositionen als flaches Array {@code x0, y0, …}
     * @param width Feldbreite, größer als 0
     * @param height Feldhöhe, größer als 0
     * @param h Glättungsradius des Kerns, größer als 0
     * @param compliance XPBD-Nachgiebigkeit der Dichte-Constraint, nicht negativ
     * @param gravity Erdbeschleunigung nach unten, positiv
     * @param substeps Anzahl der Teilschritte je Frame, mindestens 1
     * @param iterations Constraint-Iterationen je Teilschritt, mindestens 1
     * @throws IllegalArgumentException bei ungültigen Argumenten
     */
    public XpbdParticleSolver2D(double[] positions, double width, double height, double h, double compliance,
                                double gravity, int substeps, int iterations) {
        if (positions == null || positions.length < 2 || positions.length % 2 != 0) {
            throw new IllegalArgumentException("positions braucht Paare aus x und y");
        }
        if (!(width > 0) || !(height > 0) || !(h > 0) || compliance < 0 || substeps < 1 || iterations < 1) {
            throw new IllegalArgumentException("Ungültige Feld-, Radius- oder Iterationsparameter");
        }
        this.count = positions.length / 2;
        this.width = width;
        this.height = height;
        this.h = h;
        this.compliance = compliance;
        this.gravity = gravity;
        this.substeps = substeps;
        this.iterations = iterations;
        this.x = new double[count];
        this.y = new double[count];
        this.vx = new double[count];
        this.vy = new double[count];
        this.px = new double[count];
        this.py = new double[count];
        this.lambda = new double[count];
        for (int i = 0; i < count; i++) {
            x[i] = positions[2 * i];
            y[i] = positions[2 * i + 1];
        }
        this.gridW = (int) Math.ceil(width / h) + 1;
        this.gridH = (int) Math.ceil(height / h) + 1;
        this.head = new int[gridW * gridH];
        this.next = new int[count];
        double sum = 0;
        for (int i = 0; i < count; i++) {
            sum += densityAt(x, y, count, h, i);
        }
        this.restDensity = sum / count;
    }

    /**
     * Schreitet die Simulation um {@code dt} Sekunden voran.
     *
     * @param dt Frame-Zeit in Sekunden, größer als 0
     * @throws IllegalArgumentException wenn {@code dt} nicht positiv ist
     */
    public void step(double dt) {
        if (!(dt > 0)) {
            throw new IllegalArgumentException("dt muss größer als 0 sein");
        }
        double ds = dt / substeps;
        double alpha = compliance / (ds * ds);
        for (int s = 0; s < substeps; s++) {
            for (int i = 0; i < count; i++) {
                vy[i] -= gravity * ds;
                px[i] = x[i] + ds * vx[i];
                py[i] = y[i] + ds * vy[i];
                lambda[i] = 0.0;
            }
            buildGrid();
            for (int it = 0; it < iterations; it++) {
                for (int i = 0; i < count; i++) {
                    solveDensity(i, alpha);
                }
            }
            for (int i = 0; i < count; i++) {
                clampToField(i);
                vx[i] = (px[i] - x[i]) / ds;
                vy[i] = (py[i] - y[i]) / ds;
                x[i] = px[i];
                y[i] = py[i];
            }
        }
    }

    /**
     * Liefert die Position eines Partikels.
     *
     * @param index Partikelindex
     * @param out Ziel mit mindestens zwei Elementen: x und y
     */
    public void position(int index, double[] out) {
        out[0] = x[index];
        out[1] = y[index];
    }

    /**
     * Liefert den mittleren absoluten Dichtefehler {@code |ρ/ρ₀ − 1|} über alle Partikel.
     *
     * @return mittlerer Dichtefehler
     */
    public double meanDensityError() {
        double sum = 0;
        for (int i = 0; i < count; i++) {
            sum += Math.abs(densityAt(x, y, count, h, i) / restDensity - 1.0);
        }
        return sum / count;
    }

    /**
     * Liefert die Anzahl der Partikel.
     *
     * @return Partikelanzahl
     */
    public int particleCount() {
        return count;
    }

    private void buildGrid() {
        Arrays.fill(head, -1);
        for (int i = 0; i < count; i++) {
            int cell = cellOf(px[i], py[i]);
            next[i] = head[cell];
            head[cell] = i;
        }
    }

    private int cellOf(double pX, double pY) {
        int cx = clamp((int) Math.floor(pX / h), 0, gridW - 1);
        int cy = clamp((int) Math.floor(pY / h), 0, gridH - 1);
        return cy * gridW + cx;
    }

    private static int clamp(int v, int lo, int hi) {
        return Math.max(lo, Math.min(hi, v));
    }

    private void solveDensity(int i, double alpha) {
        double dx = 0;
        double dy = 0;
        double density = kernel(0.0);
        double gradSquares = 0;
        int cell = cellOf(px[i], py[i]);
        int cx = cell % gridW;
        int cy = cell / gridW;
        for (int ny = Math.max(0, cy - 1); ny <= Math.min(gridH - 1, cy + 1); ny++) {
            for (int nx = Math.max(0, cx - 1); nx <= Math.min(gridW - 1, cx + 1); nx++) {
                for (int j = head[ny * gridW + nx]; j >= 0; j = next[j]) {
                    if (j == i) {
                        continue;
                    }
                    double rx = px[i] - px[j];
                    double ry = py[i] - py[j];
                    double r2 = rx * rx + ry * ry;
                    if (r2 >= h * h) {
                        continue;
                    }
                    density += kernel(r2);
                    double gx = gradientScale(r2) * rx / restDensity;
                    double gy = gradientScale(r2) * ry / restDensity;
                    dx += gx;
                    dy += gy;
                    gradSquares += gx * gx + gy * gy;
                }
            }
        }
        double constraint = density / restDensity - 1.0;
        if (constraint <= 0.0) {
            return;
        }
        double selfGrad2 = dx * dx + dy * dy;
        double denom = selfGrad2 + gradSquares + alpha;
        if (denom <= CONTACT_EPS) {
            return;
        }
        double deltaLambda = (-constraint - alpha * lambda[i]) / denom;
        double newLambda = lambda[i] + deltaLambda;
        // Unilaterale Druck-Constraint: λ bleibt <= 0 (Kompression wird nur abgestoßen, nie gezogen).
        if (newLambda > 0.0) {
            deltaLambda = -lambda[i];
            newLambda = 0.0;
        }
        lambda[i] = newLambda;
        // Erst die Nachbarn korrigieren (mit der noch unveränderten Position von i), dann i selbst.
        applyNeighbourCorrections(i, deltaLambda);
        px[i] += dx * deltaLambda;
        py[i] += dy * deltaLambda;
        clampToField(i);
    }

    private void applyNeighbourCorrections(int i, double deltaLambda) {
        int cell = cellOf(px[i], py[i]);
        int cx = cell % gridW;
        int cy = cell / gridW;
        for (int ny = Math.max(0, cy - 1); ny <= Math.min(gridH - 1, cy + 1); ny++) {
            for (int nx = Math.max(0, cx - 1); nx <= Math.min(gridW - 1, cx + 1); nx++) {
                for (int j = head[ny * gridW + nx]; j >= 0; j = next[j]) {
                    if (j == i) {
                        continue;
                    }
                    double rx = px[i] - px[j];
                    double ry = py[i] - py[j];
                    double r2 = rx * rx + ry * ry;
                    if (r2 >= h * h) {
                        continue;
                    }
                    double g = gradientScale(r2) / restDensity;
                    px[j] -= g * rx * deltaLambda;
                    py[j] -= g * ry * deltaLambda;
                    clampToField(j);
                }
            }
        }
    }

    private void clampToField(int i) {
        if (py[i] < 0.0) {
            py[i] = 0.0;
        }
        if (py[i] > height) {
            py[i] = height;
        }
        if (px[i] < 0.0) {
            px[i] = 0.0;
        }
        if (px[i] > width) {
            px[i] = width;
        }
    }

    private double kernel(double r2) {
        double q = 1.0 - r2 / (h * h);
        return q <= 0.0 ? 0.0 : q * q * q;
    }

    /**
     * Skalar, mit dem der Relativvektor multipliziert den Gradienten von {@code W} ergibt.
     *
     * @param r2 Abstand im Quadrat
     * @return {@code -6 (1 − r²/h²)² / h²}
     */
    private double gradientScale(double r2) {
        double q = 1.0 - r2 / (h * h);
        return q <= 0.0 ? 0.0 : -6.0 * q * q / (h * h);
    }

    /**
     * Berechnet die Dichte eines Partikels mit der Kernfunktion (inklusive Eigenbeitrag).
     *
     * @param xs x-Positionen
     * @param ys y-Positionen
     * @param n Partikelanzahl
     * @param radius Glättungsradius
     * @param index Partikelindex
     * @return Dichte des Partikels
     */
    private static double densityAt(double[] xs, double[] ys, int n, double radius, int index) {
        double density = 0;
        for (int j = 0; j < n; j++) {
            double rx = xs[index] - xs[j];
            double ry = ys[index] - ys[j];
            double r2 = rx * rx + ry * ry;
            if (r2 < radius * radius) {
                double q = 1.0 - r2 / (radius * radius);
                density += q * q * q;
            }
        }
        return density;
    }
}
