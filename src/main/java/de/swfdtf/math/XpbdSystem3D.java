package de.swfdtf.math;

/**
 * Zeitschritt-unabhängiger XPBD-Löser für Abstandsbedingungen in 3D ({@code #1818}).
 *
 * <p>Seile, Haare, Stoffgitter und Brücken sind Mengen von Massepunkten mit Abstandsbedingungen. Jede Bedingung hat
 * eine Nachgiebigkeit {@code α} (Compliance, Einheit m/N); der Löser verwendet {@code α̃ = α / dt²} und akkumulierte
 * Lagrange-Multiplikatoren nach Macklin et al. (2016). Dadurch hängt das Ergebnis bei gleicher Steifigkeit nur wenig
 * von der Schrittweite ab. Eine zehnfach größere Steifigkeit entspricht einer zehnfach kleineren Compliance.</p>
 *
 * <p>Nicht enthalten: Biege- und Flächenbedingungen, Kollisionen und ein GPU-Pfad.</p>
 */
public final class XpbdSystem3D {

    private final int count;
    private final double[] x;
    private final double[] y;
    private final double[] z;
    private final double[] vx;
    private final double[] vy;
    private final double[] vz;
    private final double[] invMass;
    private final int[] ca;
    private final int[] cb;
    private final double[] rest;
    private final double[] alpha;
    private final double[] lambda;
    private int constraints;

    /**
     * Erzeugt ein leeres System mit {@code count} Punkten.
     *
     * @param count Anzahl Massepunkte, positiv
     * @param maxConstraints maximale Anzahl Abstandsbedingungen, nicht negativ
     * @throws IllegalArgumentException bei ungültigen Größen
     */
    public XpbdSystem3D(int count, int maxConstraints) {
        if (count <= 0 || maxConstraints < 0) {
            throw new IllegalArgumentException("ungültige Größen");
        }
        this.count = count;
        this.x = new double[count];
        this.y = new double[count];
        this.z = new double[count];
        this.vx = new double[count];
        this.vy = new double[count];
        this.vz = new double[count];
        this.invMass = new double[count];
        this.ca = new int[maxConstraints];
        this.cb = new int[maxConstraints];
        this.rest = new double[maxConstraints];
        this.alpha = new double[maxConstraints];
        this.lambda = new double[maxConstraints];
    }

    /**
     * Setzt Position und inverse Masse eines Punktes; inverse Masse {@code 0} fixiert ihn.
     *
     * @param i       Index
     * @param p       Position
     * @param inverse inverse Masse, nicht negativ
     */
    public void setParticle(int i, Vec3 p, double inverse) {
        x[i] = p.x();
        y[i] = p.y();
        z[i] = p.z();
        invMass[i] = inverse;
    }

    /**
     * Fügt eine Abstandsbedingung hinzu.
     *
     * @param a          erster Punkt
     * @param b          zweiter Punkt
     * @param restLength Ruhelänge, positiv
     * @param compliance Nachgiebigkeit {@code α ≥ 0}
     * @throws IllegalStateException wenn die Kapazität erschöpft ist
     */
    public void addDistance(int a, int b, double restLength, double compliance) {
        if (constraints >= ca.length) {
            throw new IllegalStateException("Bedingungskapazität erschöpft");
        }
        ca[constraints] = a;
        cb[constraints] = b;
        rest[constraints] = restLength;
        alpha[constraints] = compliance;
        constraints++;
    }

    /**
     * Ein Zeitschritt mit Gravitation.
     *
     * @param dt         Zeitschritt in Sekunden, positiv
     * @param iterations Anzahl Solver-Iterationen, mindestens 1
     * @param gravity    Beschleunigung
     */
    public void step(double dt, int iterations, Vec3 gravity) {
        double[] px = new double[count];
        double[] py = new double[count];
        double[] pz = new double[count];
        for (int i = 0; i < count; i++) {
            if (invMass[i] > 0.0) {
                vx[i] += gravity.x() * dt;
                vy[i] += gravity.y() * dt;
                vz[i] += gravity.z() * dt;
            }
            px[i] = x[i] + vx[i] * dt;
            py[i] = y[i] + vy[i] * dt;
            pz[i] = z[i] + vz[i] * dt;
        }
        java.util.Arrays.fill(lambda, 0, constraints, 0.0);
        double invDt2 = 1.0 / (dt * dt);
        for (int it = 0; it < iterations; it++) {
            for (int k = 0; k < constraints; k++) {
                solve(k, px, py, pz, invDt2);
            }
        }
        for (int i = 0; i < count; i++) {
            vx[i] = (px[i] - x[i]) / dt;
            vy[i] = (py[i] - y[i]) / dt;
            vz[i] = (pz[i] - z[i]) / dt;
            x[i] = px[i];
            y[i] = py[i];
            z[i] = pz[i];
        }
    }

    private void solve(int k, double[] px, double[] py, double[] pz, double invDt2) {
        int a = ca[k];
        int b = cb[k];
        double wa = invMass[a];
        double wb = invMass[b];
        double w = wa + wb;
        if (w <= 0.0) {
            return;
        }
        double dx = px[a] - px[b];
        double dy = py[a] - py[b];
        double dz = pz[a] - pz[b];
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len < 1e-12) {
            return;
        }
        double c = len - rest[k];
        double nx = dx / len;
        double ny = dy / len;
        double nz = dz / len;
        double alphaTilde = alpha[k] * invDt2;
        double dLambda = (-c - alphaTilde * lambda[k]) / (w + alphaTilde);
        lambda[k] += dLambda;
        px[a] += wa * dLambda * nx;
        py[a] += wa * dLambda * ny;
        pz[a] += wa * dLambda * nz;
        px[b] -= wb * dLambda * nx;
        py[b] -= wb * dLambda * ny;
        pz[b] -= wb * dLambda * nz;
    }

    /**
     * Position eines Punktes.
     *
     * @param i Index
     * @return Position
     */
    public Vec3 position(int i) {
        return new Vec3(x[i], y[i], z[i]);
    }

    /**
     * Größter Verhältniswert {@code |Länge| / Ruhelänge} über alle Bedingungen.
     *
     * @return Dehnung als Faktor, {@code 1} ist entspannt
     */
    public double maxStretch() {
        double worst = 0.0;
        for (int k = 0; k < constraints; k++) {
            int a = ca[k];
            int b = cb[k];
            double dx = x[a] - x[b];
            double dy = y[a] - y[b];
            double dz = z[a] - z[b];
            worst = Math.max(worst, Math.sqrt(dx * dx + dy * dy + dz * dz) / rest[k]);
        }
        return worst;
    }

    /**
     * Größte Geschwindigkeit eines beweglichen Punktes.
     *
     * @return Betrag in m/s
     */
    public double maxSpeed() {
        double worst = 0.0;
        for (int i = 0; i < count; i++) {
            worst = Math.max(worst, Math.sqrt(vx[i] * vx[i] + vy[i] * vy[i] + vz[i] * vz[i]));
        }
        return worst;
    }

    /**
     * Prüft, ob alle Positionen und Geschwindigkeiten endlich sind.
     *
     * @return {@code true}, wenn keine NaN oder Unendlich vorkommen
     */
    public boolean isFinite() {
        for (int i = 0; i < count; i++) {
            if (!Double.isFinite(x[i] + y[i] + z[i] + vx[i] + vy[i] + vz[i])) {
                return false;
            }
        }
        return true;
    }
}
