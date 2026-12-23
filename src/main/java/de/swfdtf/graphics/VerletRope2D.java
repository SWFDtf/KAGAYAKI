package de.swfdtf.graphics;

/**
 * Verlet-Seil bzw. -Kette ({@code #1082}) mit Distanz- und Biege-Constraints, gepinnten Ankern und mehreren
 * Gauss-Seidel-Relaxationen je Teilschritt.
 */
public final class VerletRope2D {

    private static final int SUBSTEPS = 4;

    private final int count;
    private final double[] x;
    private final double[] y;
    private final double[] oldX;
    private final double[] oldY;
    private final boolean[] pinned;
    private final double segment;
    private double gravity = 980.0;
    private double damping = 0.005;
    private double bendStiffness = 0.1;
    private int iterations = 30;

    /**
     * Erzeugt ein gerades, ruhendes Seil.
     *
     * @param x0    Anfang X
     * @param y0    Anfang Y
     * @param x1    Ende X
     * @param y1    Ende Y
     * @param nodes Anzahl der Knoten (mindestens 2)
     * @throws IllegalArgumentException bei weniger als zwei Knoten oder Länge 0
     */
    public VerletRope2D(double x0, double y0, double x1, double y1, int nodes) {
        double total = Math.hypot(x1 - x0, y1 - y0);
        if (nodes < 2 || !(total > 0.0)) {
            throw new IllegalArgumentException("Mindestens zwei Knoten und eine positive Länge erforderlich");
        }
        count = nodes;
        segment = total / (nodes - 1);
        x = new double[nodes];
        y = new double[nodes];
        for (int i = 0; i < nodes; i++) {
            x[i] = x0 + (x1 - x0) * i / (nodes - 1);
            y[i] = y0 + (y1 - y0) * i / (nodes - 1);
        }
        oldX = x.clone();
        oldY = y.clone();
        pinned = new boolean[nodes];
    }

    /**
     * Setzt die Simulationsparameter.
     *
     * @param newGravity       Schwerkraft in px/s² (positiv = abwärts)
     * @param newDamping       Geschwindigkeitsverlust je Teilschritt in {@code [0, 1]}
     * @param newBendStiffness Biegesteifigkeit in {@code [0, 1]}
     * @param newIterations    Relaxationen je Teilschritt (mindestens 1)
     */
    public void configure(double newGravity, double newDamping, double newBendStiffness, int newIterations) {
        gravity = newGravity;
        damping = newDamping;
        bendStiffness = newBendStiffness;
        iterations = Math.max(1, newIterations);
    }

    /**
     * Fixiert einen Knoten an einer Position (auch zum Bewegen eines Ankers).
     *
     * @param node Knotenindex
     * @param px   X
     * @param py   Y
     */
    public void pin(int node, double px, double py) {
        pinned[node] = true;
        x[node] = px;
        y[node] = py;
        oldX[node] = px;
        oldY[node] = py;
    }

    /**
     * Löst einen Anker.
     *
     * @param node Knotenindex
     */
    public void unpin(int node) {
        pinned[node] = false;
    }

    /**
     * X eines Knotens.
     *
     * @param node Knotenindex
     * @return X
     */
    public double x(int node) {
        return x[node];
    }

    /**
     * Y eines Knotens.
     *
     * @param node Knotenindex
     * @return Y
     */
    public double y(int node) {
        return y[node];
    }

    /**
     * Ruhelänge des gesamten Seils.
     *
     * @return Länge
     */
    public double restLength() {
        return segment * (count - 1);
    }

    /**
     * Aktuelle Länge des gesamten Seils.
     *
     * @return Summe der Segmentlängen
     */
    public double totalLength() {
        double sum = 0.0;
        for (int i = 1; i < count; i++) {
            sum += Math.hypot(x[i] - x[i - 1], y[i] - y[i - 1]);
        }
        return sum;
    }

    /**
     * Simuliert einen Zeitschritt.
     *
     * @param dt Schrittweite in Sekunden
     */
    public void step(double dt) {
        double h = dt / SUBSTEPS;
        for (int s = 0; s < SUBSTEPS; s++) {
            integrate(h);
            for (int k = 0; k < iterations; k++) {
                for (int i = 0; i + 2 < count; i++) {
                    relax(i, i + 2, 2.0 * segment, bendStiffness, true);
                }
                for (int i = 0; i + 1 < count; i++) {
                    relax(i, i + 1, segment, 1.0, false);
                }
            }
        }
    }

    private void integrate(double h) {
        for (int i = 0; i < count; i++) {
            if (pinned[i]) {
                continue;
            }
            double nx = x[i] + (x[i] - oldX[i]) * (1.0 - damping);
            double ny = y[i] + (y[i] - oldY[i]) * (1.0 - damping) + gravity * h * h;
            oldX[i] = x[i];
            oldY[i] = y[i];
            x[i] = nx;
            y[i] = ny;
        }
    }

    private void relax(int a, int b, double target, double stiffness, boolean onlyPush) {
        double dx = x[b] - x[a];
        double dy = y[b] - y[a];
        double distance = Math.hypot(dx, dy);
        double wa = pinned[a] ? 0.0 : 1.0;
        double wb = pinned[b] ? 0.0 : 1.0;
        if (distance < 1.0e-12 || wa + wb == 0.0 || onlyPush && distance >= target) {
            return;
        }
        double f = stiffness * (distance - target) / distance / (wa + wb);
        x[a] += dx * f * wa;
        y[a] += dy * f * wa;
        x[b] -= dx * f * wb;
        y[b] -= dy * f * wb;
    }
}
