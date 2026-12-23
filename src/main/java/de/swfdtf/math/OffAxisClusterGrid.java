package de.swfdtf.math;

import java.util.ArrayList;
import java.util.List;

/**
 * Cluster-Gitter für Clustered-Lighting aus beliebigen, auch asymmetrischen Projektionsmatrizen ({@code #1788}).
 *
 * <p>Jede Zelle {@code (i, j, k)} ist die Menge der Sichtpunkte, deren NDC-Koordinaten im Kachelbereich
 * {@code (i, j)} liegen und deren Tiefe im logarithmischen Scheibenbereich {@code k} liegt. Die Eckpunkte entstehen
 * aus den Schnitten der NDC-Kantenstrahlen mit den Tiefenebenen. Die Projektion selbst bestimmt diese Strahlen,
 * deshalb funktioniert die Konstruktion für Off-Axis-Spiegel und schräge Projektionen ohne Sonderfall. Die
 * Zellbox ist die AABB der acht Ecken und damit eine Obermenge der Zelle; Punktlichter werden nie zu eng
 * zugewiesen.</p>
 *
 * <p>Die Matrix ist row-major {@code P[r·4 + c]} mit letzter Zeile {@code (0, 0, -1, 0)} (Perspektive).</p>
 */
public final class OffAxisClusterGrid {

    private final double[] p;
    private final int tilesX;
    private final int tilesY;
    private final int slices;
    private final double zNear;
    private final double zFar;
    private final double[] boxMin;
    private final double[] boxMax;

    /**
     * Baut das Gitter.
     *
     * @param projection row-major 4×4-Projektionsmatrix (16 Werte) mit letzter Zeile {@code (0, 0, -1, 0)}
     * @param tilesX     Kachelzahl in x, positiv
     * @param tilesY     Kachelzahl in y, positiv
     * @param slices     Tiefenscheiben, positiv
     * @param zNear      nahe Tiefe, positiv
     * @param zFar       ferne Tiefe, größer als {@code zNear}
     * @throws IllegalArgumentException bei ungültigen Größen oder falscher Matrix
     */
    public OffAxisClusterGrid(double[] projection, int tilesX, int tilesY, int slices, double zNear, double zFar) {
        if (projection.length != 16 || projection[12] != 0.0 || projection[13] != 0.0 || projection[14] != -1.0
                || projection[15] != 0.0) {
            throw new IllegalArgumentException("Perspektivmatrix mit letzter Zeile (0,0,-1,0) erwartet");
        }
        if (tilesX <= 0 || tilesY <= 0 || slices <= 0 || !(zNear > 0.0) || !(zFar > zNear)) {
            throw new IllegalArgumentException("ungültige Gittergrößen");
        }
        this.p = projection.clone();
        this.tilesX = tilesX;
        this.tilesY = tilesY;
        this.slices = slices;
        this.zNear = zNear;
        this.zFar = zFar;
        int cells = tilesX * tilesY * slices;
        this.boxMin = new double[3 * cells];
        this.boxMax = new double[3 * cells];
        for (int k = 0; k < slices; k++) {
            double d0 = sliceDepth(k);
            double d1 = sliceDepth(k + 1);
            for (int j = 0; j < tilesY; j++) {
                for (int i = 0; i < tilesX; i++) {
                    double x0 = -1.0 + 2.0 * i / tilesX;
                    double x1 = -1.0 + 2.0 * (i + 1) / tilesX;
                    double y0 = -1.0 + 2.0 * j / tilesY;
                    double y1 = -1.0 + 2.0 * (j + 1) / tilesY;
                    double[] lo = {Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY, Double.POSITIVE_INFINITY};
                    double[] hi = {Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY, Double.NEGATIVE_INFINITY};
                    for (double x : new double[] {x0, x1}) {
                        for (double y : new double[] {y0, y1}) {
                            for (double d : new double[] {d0, d1}) {
                                double[] v = viewFromNdc(x, y, d);
                                for (int c = 0; c < 3; c++) {
                                    lo[c] = Math.min(lo[c], v[c]);
                                    hi[c] = Math.max(hi[c], v[c]);
                                }
                            }
                        }
                    }
                    int cell = cellIndex(i, j, k);
                    for (int c = 0; c < 3; c++) {
                        boxMin[3 * cell + c] = lo[c];
                        boxMax[3 * cell + c] = hi[c];
                    }
                }
            }
        }
    }

    /**
     * Zelle eines Sichtpunktes.
     *
     * @param q Punkt im View-Raum (Kamera blickt entlang {@code -z})
     * @return Zellindex oder {@code -1}, wenn der Punkt außerhalb des Frustums liegt
     */
    public int clusterOf(double[] q) {
        double depth = -q[2];
        if (depth < zNear || depth > zFar) {
            return -1;
        }
        double cw = depth;
        double cx = p[0] * q[0] + p[1] * q[1] + p[2] * q[2] + p[3];
        double cy = p[4] * q[0] + p[5] * q[1] + p[6] * q[2] + p[7];
        double x = cx / cw;
        double y = cy / cw;
        if (Math.abs(x) > 1.0 || Math.abs(y) > 1.0) {
            return -1;
        }
        int i = Math.min(tilesX - 1, (int) ((x + 1.0) * 0.5 * tilesX));
        int j = Math.min(tilesY - 1, (int) ((y + 1.0) * 0.5 * tilesY));
        int k = Math.min(slices - 1, (int) (slices * Math.log(depth / zNear) / Math.log(zFar / zNear)));
        return cellIndex(i, j, k);
    }

    /**
     * Alle Zellen, deren Box eine Kugel schneidet (Punktlicht-Abdeckung, konservativ).
     *
     * @param center Lichtmittelpunkt im View-Raum
     * @param radius Lichtradius, nicht negativ
     * @return Zellindizes in aufsteigender Reihenfolge
     */
    public List<Integer> coveredBy(double[] center, double radius) {
        List<Integer> out = new ArrayList<>();
        double r2 = radius * radius;
        for (int cell = 0; cell < tilesX * tilesY * slices; cell++) {
            double d2 = 0.0;
            for (int c = 0; c < 3; c++) {
                double v = center[c];
                double lo = boxMin[3 * cell + c];
                double hi = boxMax[3 * cell + c];
                if (v < lo) {
                    d2 += (lo - v) * (lo - v);
                } else if (v > hi) {
                    d2 += (v - hi) * (v - hi);
                }
            }
            if (d2 <= r2) {
                out.add(cell);
            }
        }
        return out;
    }

    /**
     * Liefert die Zellbox als {@code {minX, minY, minZ, maxX, maxY, maxZ}}.
     *
     * @param cell Zellindex
     * @return Grenzen der Box im View-Raum
     */
    public double[] box(int cell) {
        return new double[] {
            boxMin[3 * cell], boxMin[3 * cell + 1], boxMin[3 * cell + 2],
            boxMax[3 * cell], boxMax[3 * cell + 1], boxMax[3 * cell + 2],
        };
    }

    private int cellIndex(int i, int j, int k) {
        return (k * tilesY + j) * tilesX + i;
    }

    private double sliceDepth(int k) {
        return zNear * Math.pow(zFar / zNear, (double) k / slices);
    }

    /**
     * View-Punkt zu einer NDC-Position auf der Tiefenebene {@code depth}: Lösung des linearen 2×2-Systems für
     * {@code X, Y} mit {@code Z = -depth} und {@code c_w = depth}.
     */
    private double[] viewFromNdc(double x, double y, double depth) {
        double z = -depth;
        double a11 = p[0];
        double a12 = p[1];
        double a21 = p[4];
        double a22 = p[5];
        double b1 = x * depth - (p[2] * z + p[3]);
        double b2 = y * depth - (p[6] * z + p[7]);
        double det = a11 * a22 - a12 * a21;
        double px = (b1 * a22 - a12 * b2) / det;
        double py = (a11 * b2 - b1 * a21) / det;
        return new double[] {px, py, z};
    }
}
