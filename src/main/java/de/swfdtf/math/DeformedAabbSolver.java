package de.swfdtf.math;

/**
 * Konservative Bounding-Boxen für gitter- und knochendeformierte 2D-Sprites ({@code #1601}).
 *
 * <p>Gitterdeformation: Bernstein-Gitter liegen in der konvexen Hülle ihrer Kontrollpunkte. Die AABB der
 * Kontrollpunkte umschließt daher jede Pose.</p>
 *
 * <p>Knochendeformation (lineares Blending mit Gewichten, die sich zu eins summieren): Jeder Vertex ist eine
 * Konvexkombination der Knochentransformationen seines Ruhepunktes. Die Vereinigung der AABBs der transformierten
 * Ruhebox umschließt jede Kombination.</p>
 */
public final class DeformedAabbSolver {

    private DeformedAabbSolver() {
    }

    /**
     * Schranke für ein Bernstein-Gitter aus {@code cols × rows} Kontrollpunkten.
     *
     * @param controlXY Kontrollpunkte zeilenweise {@code [x0, y0, x1, y1, …]}, Länge {@code 2·cols·rows}
     * @param cols      Spaltenzahl, mindestens zwei
     * @param rows      Zeilenzahl, mindestens zwei
     * @return {@code [minX, minY, maxX, maxY]}
     * @throws IllegalArgumentException bei ungültiger Gittergröße
     */
    public static double[] lattice(double[] controlXY, int cols, int rows) {
        if (cols < 2 || rows < 2 || controlXY.length != 2 * cols * rows) {
            throw new IllegalArgumentException("Gitter braucht mindestens 2x2 Kontrollpunkte passend zur Länge");
        }
        return aabb(controlXY, controlXY.length / 2);
    }

    /**
     * Schranke für knochendeformierte Sprites: Vereinigung der AABBs der transformierten Ruhebox je Knochen.
     *
     * @param restBox   Ruhebox {@code [minX, minY, maxX, maxY]}
     * @param bones     Knochen als {@code [cos, sin, tx, ty, …]} (Rotation und Translation je Knochen)
     * @return {@code [minX, minY, maxX, maxY]}
     * @throws IllegalArgumentException bei ungültigen Längen oder ohne Knochen
     */
    public static double[] skinned(double[] restBox, double[] bones) {
        if (restBox.length != 4 || bones.length == 0 || bones.length % 4 != 0) {
            throw new IllegalArgumentException("Ruhebox braucht vier Werte, Knochen je vier Werte");
        }
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        double[] corners = {
            restBox[0], restBox[1], restBox[2], restBox[1], restBox[2], restBox[3], restBox[0], restBox[3],
        };
        for (int b = 0; b < bones.length; b += 4) {
            double c = bones[b];
            double s = bones[b + 1];
            for (int k = 0; k < 8; k += 2) {
                double x = corners[k] * c - corners[k + 1] * s + bones[b + 2];
                double y = corners[k] * s + corners[k + 1] * c + bones[b + 3];
                minX = Math.min(minX, x);
                minY = Math.min(minY, y);
                maxX = Math.max(maxX, x);
                maxY = Math.max(maxY, y);
            }
        }
        return new double[] {minX, minY, maxX, maxY};
    }

    private static double[] aabb(double[] xy, int n) {
        double minX = Double.POSITIVE_INFINITY;
        double minY = Double.POSITIVE_INFINITY;
        double maxX = Double.NEGATIVE_INFINITY;
        double maxY = Double.NEGATIVE_INFINITY;
        for (int i = 0; i < n; i++) {
            minX = Math.min(minX, xy[2 * i]);
            minY = Math.min(minY, xy[2 * i + 1]);
            maxX = Math.max(maxX, xy[2 * i]);
            maxY = Math.max(maxY, xy[2 * i + 1]);
        }
        return new double[] {minX, minY, maxX, maxY};
    }
}
