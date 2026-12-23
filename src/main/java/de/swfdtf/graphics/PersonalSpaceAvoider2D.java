package de.swfdtf.graphics;

/**
 * Passanten-Ausweichsteuerung mit weichen tangentialen Umgehungskräften im persönlichen Raum ({@code #1148}).
 *
 * <p>Jeder Akteur strebt mit konstanter Maximalgeschwindigkeit zu seinem Ziel. Befindet sich ein Nachbar innerhalb des
 * persönlichen Raums, wirkt eine radiale Abstoßung und eine tangentiale Umgehungskraft. Die Umgehungsrichtung hängt nur
 * vom Indexvergleich beider Partner ab und ist für beide Seiten identisch: Frontal begegnende Gruppen gleiten so
 * gemeinsam aneinander vorbei, statt sich gegenseitig zu blockieren. Der Korridor ist ein horizontales Band
 * {@code [minY, maxY]} mit reflektierenden Wänden.
 */
public final class PersonalSpaceAvoider2D {

    private static final double EPSILON = 1.0e-9;
    private static final double RADIAL_GAIN = 2.0;
    private static final double TANGENT_GAIN = 1.5;

    private final double[] x;
    private final double[] y;
    private final double[] goalX;
    private final double[] goalY;
    private final double radius;
    private final double personalSpace;
    private final double maxSpeed;
    private final double minY;
    private final double maxY;

    /**
     * Erzeugt eine Ausweichsimulation für beliebig viele Akteure; alle Eingabefelder werden kopiert.
     *
     * @param x Startpositionen X
     * @param y Startpositionen Y
     * @param goalX Zielpositionen X
     * @param goalY Zielpositionen Y
     * @param radius Körperradius, nicht negativ
     * @param personalSpace Radius des persönlichen Raums, größer als {@code 2 * radius}
     * @param maxSpeed Maximalgeschwindigkeit, positiv
     * @param minY untere Korridorwand
     * @param maxY obere Korridorwand, mindestens {@code 2 * radius} über {@code minY}
     * @throws IllegalArgumentException bei ungleichen Feldlängen oder ungültigen Parametern
     */
    public PersonalSpaceAvoider2D(double[] x, double[] y, double[] goalX, double[] goalY,
                                  double radius, double personalSpace, double maxSpeed,
                                  double minY, double maxY) {
        int n = x.length;
        if (y.length != n || goalX.length != n || goalY.length != n) {
            throw new IllegalArgumentException("Feldlängen müssen übereinstimmen");
        }
        if (radius < 0.0 || personalSpace <= 2.0 * radius || maxSpeed <= 0.0) {
            throw new IllegalArgumentException("Ungültige Radien oder Geschwindigkeit");
        }
        if (maxY - minY <= 2.0 * radius) {
            throw new IllegalArgumentException("Korridor zu schmal für den Körperradius");
        }
        this.x = x.clone();
        this.y = y.clone();
        this.goalX = goalX.clone();
        this.goalY = goalY.clone();
        this.radius = radius;
        this.personalSpace = personalSpace;
        this.maxSpeed = maxSpeed;
        this.minY = minY;
        this.maxY = maxY;
    }

    /**
     * Berechnet einen Simulationsschritt synchron aus den Positionen zu Beginn des Schritts.
     *
     * @param dt Schrittweite in Sekunden, positiv
     * @throws IllegalArgumentException wenn {@code dt} nicht positiv ist
     */
    public void step(double dt) {
        if (dt <= 0.0) {
            throw new IllegalArgumentException("dt muss positiv sein");
        }
        int n = x.length;
        double[] newVx = new double[n];
        double[] newVy = new double[n];
        for (int i = 0; i < n; i++) {
            double gx = goalX[i] - x[i];
            double gy = goalY[i] - y[i];
            double dist = Math.hypot(gx, gy);
            double dirX = dist > EPSILON ? gx / dist : 0.0;
            double dirY = dist > EPSILON ? gy / dist : 0.0;
            double steerX = dirX * maxSpeed;
            double steerY = dirY * maxSpeed;
            for (int j = 0; j < n; j++) {
                if (i == j) {
                    continue;
                }
                double px = x[i] - x[j];
                double py = y[i] - y[j];
                double d = Math.hypot(px, py);
                if (d >= personalSpace || d < EPSILON) {
                    continue;
                }
                double nx = px / d;
                double ny = py / d;
                double strength = 1.0 - d / personalSpace;
                steerX += nx * strength * RADIAL_GAIN * maxSpeed;
                steerY += ny * strength * RADIAL_GAIN * maxSpeed;
                double tx = -ny;
                double ty = nx;
                if (tx * dirY - ty * dirX < 0.0) {
                    tx = -tx;
                    ty = -ty;
                }
                steerX += tx * strength * TANGENT_GAIN * maxSpeed;
                steerY += ty * strength * TANGENT_GAIN * maxSpeed;
            }
            double speed = Math.hypot(steerX, steerY);
            if (speed > maxSpeed) {
                steerX *= maxSpeed / speed;
                steerY *= maxSpeed / speed;
            }
            newVx[i] = steerX;
            newVy[i] = steerY;
        }
        double lowY = minY + radius;
        double highY = maxY - radius;
        for (int i = 0; i < n; i++) {
            x[i] += newVx[i] * dt;
            y[i] = Math.min(highY, Math.max(lowY, y[i] + newVy[i] * dt));
        }
    }

    /**
     * Liefert die X-Position eines Akteurs.
     *
     * @param index Akteurindex
     * @return X-Koordinate
     */
    public double x(int index) {
        return x[index];
    }

    /**
     * Liefert die Y-Position eines Akteurs.
     *
     * @param index Akteurindex
     * @return Y-Koordinate
     */
    public double y(int index) {
        return y[index];
    }

    /**
     * Prüft, ob ein Akteur innerhalb der Toleranz an seinem Ziel steht.
     *
     * @param index Akteurindex
     * @param tolerance maximale Abweichung
     * @return {@code true}, wenn der Abstand zum Ziel höchstens {@code tolerance} beträgt
     */
    public boolean isAtGoal(int index, double tolerance) {
        return Math.hypot(goalX[index] - x[index], goalY[index] - y[index]) <= tolerance;
    }

    /**
     * Liefert die Anzahl der simulierten Akteure.
     *
     * @return Akteuranzahl
     */
    public int agentCount() {
        return x.length;
    }
}
