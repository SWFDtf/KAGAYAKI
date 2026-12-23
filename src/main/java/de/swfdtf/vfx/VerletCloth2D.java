package de.swfdtf.vfx;

/**
 * 2D-Verlet-Kette für Mäntel, Flaggen und Schleifen mit Windfeld-Kopplung ({@code #1480}).
 *
 * <p>Jeder Knoten speichert Position und vorherige Position. Die Integration erfolgt implizit über die Differenz
 * dieser beiden Werte. Eine Beschleunigung ergibt sich aus Schwerkraft und aus der Windkopplung
 * {@code coupling · (wind − v)}. Danach korrigieren Abstandsbedingungen jede Kette, bis die Segmentlängen
 * konvergieren. Der erste Knoten ist fixiert. Die Kettenlänge wird gegen die Ruhelänge geprüft. Die Klasse ist
 * nicht thread-sicher.</p>
 */
public final class VerletCloth2D {

    /** Anzahl der Constraint-Iterationen je Teilschritt. */
    private static final int ITERATIONS = 40;
    /** Teilschritte je Frame, damit die Kopplung stabil bleibt. */
    private static final int SUBSTEPS = 8;

    private final int nodes;
    private final float segmentLength;
    private final float[] x;
    private final float[] y;
    private final float[] prevX;
    private final float[] prevY;

    /**
     * Erstellt eine senkrecht hängende Kette.
     *
     * @param nodes Knotenzahl ({@code >= 2})
     * @param segmentLength Ruhelänge eines Segments ({@code > 0})
     * @param originX X-Position des fixierten ersten Knotens
     * @param originY Y-Position des fixierten ersten Knotens
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public VerletCloth2D(int nodes, float segmentLength, float originX, float originY) {
        if (nodes < 2 || !(segmentLength > 0f)) {
            throw new IllegalArgumentException("Ungültige Ketten-Parameter");
        }
        this.nodes = nodes;
        this.segmentLength = segmentLength;
        this.x = new float[nodes];
        this.y = new float[nodes];
        this.prevX = new float[nodes];
        this.prevY = new float[nodes];
        for (int i = 0; i < nodes; i++) {
            x[i] = originX;
            y[i] = originY - i * segmentLength;
            prevX[i] = x[i];
            prevY[i] = y[i];
        }
    }

    /**
     * Schreitet die Simulation um einen Frame voran.
     *
     * @param dt Frame-Zeit in Sekunden ({@code > 0})
     * @param windX Windgeschwindigkeit X
     * @param windY Windgeschwindigkeit Y
     * @param coupling Kopplung an den Wind ({@code >= 0})
     * @param gravity Schwerkraft in Y-Richtung (positiv nach unten)
     */
    public void step(float dt, float windX, float windY, float coupling, float gravity) {
        float h = dt / SUBSTEPS;
        for (int s = 0; s < SUBSTEPS; s++) {
            for (int i = 1; i < nodes; i++) {
                float vx = (x[i] - prevX[i]) / h;
                float vy = (y[i] - prevY[i]) / h;
                float ax = coupling * (windX - vx);
                float ay = gravity + coupling * (windY - vy);
                float nx = x[i] + (x[i] - prevX[i]) + ax * h * h;
                float ny = y[i] + (y[i] - prevY[i]) + ay * h * h;
                prevX[i] = x[i];
                prevY[i] = y[i];
                x[i] = nx;
                y[i] = ny;
            }
            for (int it = 0; it < ITERATIONS; it++) {
                for (int i = 0; i + 1 < nodes; i++) {
                    project(i, i + 1);
                }
            }
            x[0] = prevX[0];
            y[0] = prevY[0];
        }
    }

    private void project(int a, int b) {
        float dx = x[b] - x[a];
        float dy = y[b] - y[a];
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        if (len == 0f) {
            return;
        }
        float diff = (len - segmentLength) / len;
        if (a == 0) {
            x[b] -= dx * diff;
            y[b] -= dy * diff;
        } else {
            x[a] += 0.5f * dx * diff;
            y[a] += 0.5f * dy * diff;
            x[b] -= 0.5f * dx * diff;
            y[b] -= 0.5f * dy * diff;
        }
    }

    /**
     * Liefert die Gesamtlänge der Kette.
     *
     * @return Summe der aktuellen Segmentlängen
     */
    public double chainLength() {
        double sum = 0;
        for (int i = 0; i + 1 < nodes; i++) {
            double dx = x[i + 1] - x[i];
            double dy = y[i + 1] - y[i];
            sum += Math.sqrt(dx * dx + dy * dy);
        }
        return sum;
    }

    /**
     * Liefert die Ruhelänge der Kette.
     *
     * @return Anzahl der Segmente mal Segmentlänge
     */
    public double restLength() {
        return (double) (nodes - 1) * segmentLength;
    }

    /**
     * Liefert die X-Position eines Knotens.
     *
     * @param i Knotenindex
     * @return Position X
     */
    public float nodeX(int i) {
        return x[i];
    }

    /**
     * Liefert die Y-Position eines Knotens.
     *
     * @param i Knotenindex
     * @return Position Y
     */
    public float nodeY(int i) {
        return y[i];
    }
}
