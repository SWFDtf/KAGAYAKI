package de.swfdtf.graphics;

/**
 * Poolbasierter Bewegungs-Trail und Ghost-Afterimage-Generator ({@code #1182}).
 *
 * <p>Alle Trail-Punkte liegen in einem fest vorab angelegten Pool. Ein Punkt wird nach Ablauf seiner Lebensdauer wieder
 * frei; ist der Pool voll, wird der älteste Punkt wiederverwendet. Dadurch entstehen während der Nutzung keine
 * Speicherzuweisungen, und nach dem Ausblenden sind alle Punkte wieder frei. Der Alpha-Wert fällt linear über die
 * Lebensdauer ab. Erzeugt wird nur oberhalb einer Geschwindigkeitsschwelle.
 */
public final class AfterimageTrail2D {

    private final double[] x;
    private final double[] y;
    private final double[] age;
    private final boolean[] alive;
    private final double lifetime;
    private final double speedThreshold;
    private int activeCount;

    /**
     * Erzeugt einen Trail mit festem Pool.
     *
     * @param capacity maximale Punktanzahl im Pool, positiv
     * @param lifetime Lebensdauer eines Punkts in Sekunden, positiv
     * @param speedThreshold Geschwindigkeitsschwelle, ab der Punkte erzeugt werden, nicht negativ
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public AfterimageTrail2D(int capacity, double lifetime, double speedThreshold) {
        if (capacity <= 0 || lifetime <= 0.0 || speedThreshold < 0.0) {
            throw new IllegalArgumentException("Ungültige Trail-Parameter");
        }
        this.x = new double[capacity];
        this.y = new double[capacity];
        this.age = new double[capacity];
        this.alive = new boolean[capacity];
        this.lifetime = lifetime;
        this.speedThreshold = speedThreshold;
    }

    /**
     * Erzeugt einen Punkt, wenn die Geschwindigkeit die Schwelle erreicht.
     *
     * @param px aktuelle X-Position
     * @param py aktuelle Y-Position
     * @param speed aktuelle Geschwindigkeit
     * @return {@code true}, wenn ein Punkt erzeugt wurde
     */
    public boolean emitIfFast(double px, double py, double speed) {
        if (speed < speedThreshold) {
            return false;
        }
        emit(px, py);
        return true;
    }

    /**
     * Erzeugt unabhängig von der Geschwindigkeit einen Punkt; ist der Pool voll, wird der älteste Punkt ersetzt.
     *
     * @param px X-Position
     * @param py Y-Position
     */
    public void emit(double px, double py) {
        int slot = -1;
        for (int i = 0; i < alive.length; i++) {
            if (!alive[i]) {
                slot = i;
                break;
            }
        }
        if (slot < 0) {
            double oldest = -1.0;
            for (int i = 0; i < alive.length; i++) {
                if (age[i] > oldest) {
                    oldest = age[i];
                    slot = i;
                }
            }
        } else {
            activeCount++;
        }
        x[slot] = px;
        y[slot] = py;
        age[slot] = 0.0;
        alive[slot] = true;
    }

    /**
     * Altert alle lebenden Punkte und gibt abgelaufene Punkte in den Pool zurück.
     *
     * @param dt vergangene Zeit in Sekunden, nicht negativ
     * @throws IllegalArgumentException wenn {@code dt} negativ ist
     */
    public void update(double dt) {
        if (dt < 0.0) {
            throw new IllegalArgumentException("dt darf nicht negativ sein");
        }
        for (int i = 0; i < alive.length; i++) {
            if (!alive[i]) {
                continue;
            }
            age[i] += dt;
            if (age[i] >= lifetime) {
                alive[i] = false;
                activeCount--;
            }
        }
    }

    /**
     * Liefert den Alpha-Wert eines Punkts von {@code 1} (frisch) bis {@code 0} (abgelaufen).
     *
     * @param index Poolindex
     * @return Alpha in {@code [0, 1]}, {@code 0} für freie Punkte
     */
    public double alpha(int index) {
        if (!alive[index]) {
            return 0.0;
        }
        return Math.max(0.0, 1.0 - age[index] / lifetime);
    }

    /**
     * Liefert die Anzahl lebender Punkte.
     *
     * @return aktive Punktanzahl
     */
    public int activeCount() {
        return activeCount;
    }

    /**
     * Liefert die feste Poolgröße.
     *
     * @return Pool-Kapazität
     */
    public int capacity() {
        return alive.length;
    }

    /**
     * Liefert die X-Position eines Pool-Eintrags.
     *
     * @param index Poolindex
     * @return X-Koordinate
     */
    public double x(int index) {
        return x[index];
    }

    /**
     * Liefert die Y-Position eines Pool-Eintrags.
     *
     * @param index Poolindex
     * @return Y-Koordinate
     */
    public double y(int index) {
        return y[index];
    }

    /**
     * Prüft, ob ein Pool-Eintrag lebt.
     *
     * @param index Poolindex
     * @return {@code true}, wenn der Punkt aktiv ist
     */
    public boolean isAlive(int index) {
        return alive[index];
    }
}
