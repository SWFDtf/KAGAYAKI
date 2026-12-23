package de.swfdtf.graphics;

/**
 * Weicher Blob aus einem geschlossenen Ring von Massepunkten mit Kantenfedern und idealem Gasdruck ({@code #1180}).
 *
 * <p>Der Innendruck folgt dem idealen Gasgesetz {@code P = P0 * (A0 / A - 1)} mit Ausgangsfläche {@code A0}: Ist die
 * Fläche durch Stauchung kleiner, drückt der Ring nach außen. Kantenfedern halten den Umfang, eine Dämpfung verhindert
 * Aufschaukeln. Der Ring ist gegen den Uhrzeigersinn angeordnet, damit die Außennormalen nach außen zeigen.
 */
public final class SoftBodyBlob2D {

    private final int count;
    private final double[] x;
    private final double[] y;
    private final double[] vx;
    private final double[] vy;
    private final double[] restEdge;
    private final double referenceArea;
    private final double pressureGain;
    private final double edgeStiffness;
    private final double damping;

    /**
     * Erzeugt einen kreisförmigen Blob im Ruhezustand.
     *
     * @param count Anzahl der Ringpunkte, mindestens drei
     * @param centerX Mittelpunkt X
     * @param centerY Mittelpunkt Y
     * @param radius Radius des Ausgangskreises, positiv
     * @param pressureGain Druckverstärkung {@code P0}, nicht negativ
     * @param edgeStiffness Federsteifigkeit der Kanten, positiv
     * @param damping Geschwindigkeitsdämpfung, nicht negativ
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public SoftBodyBlob2D(int count, double centerX, double centerY, double radius, double pressureGain,
                          double edgeStiffness, double damping) {
        if (count < 3 || radius <= 0.0 || pressureGain < 0.0 || edgeStiffness <= 0.0 || damping < 0.0) {
            throw new IllegalArgumentException("Ungültige Blob-Parameter");
        }
        this.count = count;
        this.x = new double[count];
        this.y = new double[count];
        this.vx = new double[count];
        this.vy = new double[count];
        for (int i = 0; i < count; i++) {
            double a = 2.0 * Math.PI * i / count;
            x[i] = centerX + radius * Math.cos(a);
            y[i] = centerY + radius * Math.sin(a);
        }
        this.restEdge = new double[count];
        for (int i = 0; i < count; i++) {
            int j = (i + 1) % count;
            restEdge[i] = Math.hypot(x[j] - x[i], y[j] - y[i]);
        }
        this.referenceArea = area();
        this.pressureGain = pressureGain;
        this.edgeStiffness = edgeStiffness;
        this.damping = damping;
    }

    /**
     * Staucht den Blob gleichmäßig um seinen Schwerpunkt, sodass die Fläche auf {@code areaFactor * A0} sinkt.
     *
     * @param areaFactor Zielanteil der Ausgangsfläche in {@code (0, 1]}
     * @throws IllegalArgumentException wenn {@code areaFactor} außerhalb von {@code (0, 1]} liegt
     */
    public void compress(double areaFactor) {
        if (areaFactor <= 0.0 || areaFactor > 1.0) {
            throw new IllegalArgumentException("areaFactor muss in (0, 1] liegen");
        }
        double cx = 0.0;
        double cy = 0.0;
        for (int i = 0; i < count; i++) {
            cx += x[i];
            cy += y[i];
        }
        cx /= count;
        cy /= count;
        double scale = Math.sqrt(areaFactor);
        for (int i = 0; i < count; i++) {
            x[i] = cx + (x[i] - cx) * scale;
            y[i] = cy + (y[i] - cy) * scale;
            vx[i] = 0.0;
            vy[i] = 0.0;
        }
    }

    /**
     * Berechnet einen Simulationsschritt mit semi-implizitem Euler.
     *
     * @param dt Schrittweite in Sekunden, positiv
     * @throws IllegalArgumentException wenn {@code dt} nicht positiv ist
     */
    public void step(double dt) {
        if (dt <= 0.0) {
            throw new IllegalArgumentException("dt muss positiv sein");
        }
        double a = area();
        double pressure = pressureGain * (referenceArea / Math.max(a, 1.0e-9) - 1.0);
        double[] fx = new double[count];
        double[] fy = new double[count];
        for (int i = 0; i < count; i++) {
            int j = (i + 1) % count;
            double dx = x[j] - x[i];
            double dy = y[j] - y[i];
            double len = Math.hypot(dx, dy);
            if (len < 1.0e-12) {
                continue;
            }
            double tension = edgeStiffness * (len - restEdge[i]);
            double ux = dx / len;
            double uy = dy / len;
            fx[i] += tension * ux;
            fy[i] += tension * uy;
            fx[j] -= tension * ux;
            fy[j] -= tension * uy;
            double nx = dy / len;
            double ny = -dx / len;
            fx[i] += 0.5 * pressure * len * nx;
            fy[i] += 0.5 * pressure * len * ny;
            fx[j] += 0.5 * pressure * len * nx;
            fy[j] += 0.5 * pressure * len * ny;
        }
        double keep = Math.max(0.0, 1.0 - damping * dt);
        for (int i = 0; i < count; i++) {
            vx[i] = (vx[i] + fx[i] * dt) * keep;
            vy[i] = (vy[i] + fy[i] * dt) * keep;
            x[i] += vx[i] * dt;
            y[i] += vy[i] * dt;
        }
    }

    /**
     * Liefert die aktuelle Fläche des geschlossenen Rings nach der Gaußschen Flächenformel.
     *
     * @return Fläche
     */
    public double area() {
        double sum = 0.0;
        for (int i = 0; i < count; i++) {
            int j = (i + 1) % count;
            sum += x[i] * y[j] - x[j] * y[i];
        }
        return Math.abs(sum) / 2.0;
    }

    /**
     * Liefert die Ausgangsfläche des Blobs.
     *
     * @return Ausgangsfläche
     */
    public double referenceArea() {
        return referenceArea;
    }

    /**
     * Liefert die X-Position eines Ringpunkts.
     *
     * @param index Ringindex
     * @return X-Koordinate
     */
    public double x(int index) {
        return x[index];
    }

    /**
     * Liefert die Y-Position eines Ringpunkts.
     *
     * @param index Ringindex
     * @return Y-Koordinate
     */
    public double y(int index) {
        return y[index];
    }
}
