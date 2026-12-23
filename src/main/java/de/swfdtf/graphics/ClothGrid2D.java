package de.swfdtf.graphics;

import java.util.Arrays;

/**
 * Stoffgitter als Gitter-Verlet mit Struktur-, Scher- und Biegefedern unter Windkräften ({@code #1179}).
 *
 * <p>Jeder Punkt speichert Position und vorherige Position; die Geschwindigkeit ist implizit. Die Federn werden als
 * Abstandsbedingungen (Position Based Dynamics) gelöst, daher bleiben sie auch bei starken Böen stabil. Angeheftete
 * Punkte bewegen sich nicht. Die Gitterpunkte sind zeilenweise abgelegt, Index {@code row * cols + col}.
 */
public final class ClothGrid2D {

    private static final int SOLVER_ITERATIONS = 4;

    private final int cols;
    private final int rows;
    private final double[] x;
    private final double[] y;
    private final double[] prevX;
    private final double[] prevY;
    private final boolean[] pinned;
    private final int[] springA;
    private final int[] springB;
    private final double[] restLength;
    private final double damping;

    /**
     * Erzeugt ein Stoffgitter im Ruhezustand.
     *
     * @param cols Spaltenanzahl, mindestens 2
     * @param rows Zeilenanzahl, mindestens 2
     * @param spacing Abstand benachbarter Punkte, positiv
     * @param originX linke obere Ecke X
     * @param originY linke obere Ecke Y
     * @param damping Dämpfung der Geschwindigkeit je Schritt in {@code [0, 1]}
     * @throws IllegalArgumentException bei zu kleinem Gitter oder ungültigen Parametern
     */
    public ClothGrid2D(int cols, int rows, double spacing, double originX, double originY, double damping) {
        if (cols < 2 || rows < 2 || spacing <= 0.0 || damping < 0.0 || damping > 1.0) {
            throw new IllegalArgumentException("Ungültige Gittergröße, Abstand oder Dämpfung");
        }
        this.cols = cols;
        this.rows = rows;
        this.damping = damping;
        int n = cols * rows;
        x = new double[n];
        y = new double[n];
        prevX = new double[n];
        prevY = new double[n];
        pinned = new boolean[n];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                int i = r * cols + c;
                x[i] = originX + c * spacing;
                y[i] = originY + r * spacing;
                prevX[i] = x[i];
                prevY[i] = y[i];
            }
        }
        int springCount = 0;
        int[][] offsets = {{0, 1}, {1, 0}, {1, 1}, {1, -1}, {0, 2}, {2, 0}};
        int[] a = new int[offsets.length * n];
        int[] b = new int[offsets.length * n];
        double[] rest = new double[offsets.length * n];
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                for (int[] off : offsets) {
                    int r2 = r + off[0];
                    int c2 = c + off[1];
                    if (r2 < 0 || r2 >= rows || c2 < 0 || c2 >= cols) {
                        continue;
                    }
                    int i = r * cols + c;
                    int j = r2 * cols + c2;
                    a[springCount] = i;
                    b[springCount] = j;
                    rest[springCount] = Math.hypot(x[j] - x[i], y[j] - y[i]);
                    springCount++;
                }
            }
        }
        springA = Arrays.copyOf(a, springCount);
        springB = Arrays.copyOf(b, springCount);
        restLength = Arrays.copyOf(rest, springCount);
    }

    /**
     * Heftet einen Punkt fest.
     *
     * @param row Zeile
     * @param col Spalte
     * @throws IndexOutOfBoundsException bei ungültigen Koordinaten
     */
    public void pin(int row, int col) {
        pinned[index(row, col)] = true;
    }

    /**
     * Berechnet einen Schritt mit konstanter Windbeschleunigung auf alle beweglichen Punkte.
     *
     * @param dt Schrittweite in Sekunden, positiv
     * @param windX Windbeschleunigung X
     * @param windY Windbeschleunigung Y
     * @throws IllegalArgumentException wenn {@code dt} nicht positiv ist
     */
    public void step(double dt, double windX, double windY) {
        if (dt <= 0.0) {
            throw new IllegalArgumentException("dt muss positiv sein");
        }
        int n = x.length;
        for (int i = 0; i < n; i++) {
            if (pinned[i]) {
                continue;
            }
            double vx = (x[i] - prevX[i]) * (1.0 - damping);
            double vy = (y[i] - prevY[i]) * (1.0 - damping);
            prevX[i] = x[i];
            prevY[i] = y[i];
            x[i] += vx + windX * dt * dt;
            y[i] += vy + windY * dt * dt;
        }
        for (int iter = 0; iter < SOLVER_ITERATIONS; iter++) {
            for (int s = 0; s < springA.length; s++) {
                solveSpring(springA[s], springB[s], restLength[s]);
            }
        }
    }

    /**
     * Liefert die X-Position eines Punkts.
     *
     * @param row Zeile
     * @param col Spalte
     * @return X-Koordinate
     */
    public double x(int row, int col) {
        return x[index(row, col)];
    }

    /**
     * Liefert die Y-Position eines Punkts.
     *
     * @param row Zeile
     * @param col Spalte
     * @return Y-Koordinate
     */
    public double y(int row, int col) {
        return y[index(row, col)];
    }

    /**
     * Liefert die Anzahl der Federn (Struktur, Scher und Biegung).
     *
     * @return Federanzahl
     */
    public int springCount() {
        return springA.length;
    }

    /**
     * Liefert die größte Abweichung eines Federabstands von seiner Ruhelänge.
     *
     * @return maximale absolute Dehnung
     */
    public double maxStretch() {
        double max = 0.0;
        for (int s = 0; s < springA.length; s++) {
            int i = springA[s];
            int j = springB[s];
            double len = Math.hypot(x[j] - x[i], y[j] - y[i]);
            max = Math.max(max, Math.abs(len - restLength[s]));
        }
        return max;
    }

    private void solveSpring(int i, int j, double rest) {
        double dx = x[j] - x[i];
        double dy = y[j] - y[i];
        double len = Math.hypot(dx, dy);
        if (len < 1.0e-12) {
            return;
        }
        double diff = (len - rest) / len;
        double wi = pinned[i] ? 0.0 : 0.5;
        double wj = pinned[j] ? 0.0 : 0.5;
        if (wi + wj == 0.0) {
            return;
        }
        double scale = 1.0 / (wi + wj);
        x[i] += dx * diff * wi * scale;
        y[i] += dy * diff * wi * scale;
        x[j] -= dx * diff * wj * scale;
        y[j] -= dy * diff * wj * scale;
    }

    private int index(int row, int col) {
        if (row < 0 || row >= rows || col < 0 || col >= cols) {
            throw new IndexOutOfBoundsException("Gitterposition außerhalb: " + row + "," + col);
        }
        return row * cols + col;
    }
}
