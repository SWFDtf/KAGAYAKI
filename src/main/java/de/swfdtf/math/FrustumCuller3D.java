package de.swfdtf.math;

/**
 * Allokationsfreies Frustum-Culling von 3D-AABBs in SoA-Arrays ({@code #1697}).
 *
 * <p>Die sechs Frustumebenen werden als {@code (nx, ny, nz, d)} mit normierter Normale in einem 24er-Array
 * abgelegt; Boxen liegen als Mittelpunkte {@code (cx, cy, cz)} und halbe Ausdehnungen {@code (ex, ey, ez)} in
 * getrennten Arrays. Ein Test entscheidet exakt über den positiven Eckpunkt einer Box: Liegt er auf der
 * Außenseite einer Ebene, ist die gesamte Box außen. Die Schleife ist planweise über alle Boxen geschrieben,
 * damit der JIT sie vektorisieren kann; sie allokiert nichts.</p>
 */
public final class FrustumCuller3D {

    private FrustumCuller3D() {
    }

    /**
     * Extrahiert die sechs Frustumebenen aus einer View-Projection-Matrix (Gribb/Hartmann).
     *
     * @param m          column-major 4×4-Matrix mit 16 Werten (OpenGL-Konvention)
     * @param outPlanes  Ziel mit 24 Werten {@code (nx, ny, nz, d)} je Ebene: links, rechts, unten, oben, nah, fern
     * @throws IllegalArgumentException bei zu kurzen Arrays
     */
    public static void planesFromViewProjection(float[] m, float[] outPlanes) {
        if (m.length < 16 || outPlanes.length < 24) {
            throw new IllegalArgumentException("Matrix braucht 16 und Ebenen-Array 24 Werte");
        }
        int[][] combos = {{3, 0, 1}, {3, 0, -1}, {3, 1, 1}, {3, 1, -1}, {3, 2, 1}, {3, 2, -1}};
        for (int p = 0; p < 6; p++) {
            int r3 = combos[p][0];
            int ri = combos[p][1];
            float sign = combos[p][2];
            float a = m[4 * 0 + r3] + sign * m[4 * 0 + ri];
            float b = m[4 * 1 + r3] + sign * m[4 * 1 + ri];
            float c = m[4 * 2 + r3] + sign * m[4 * 2 + ri];
            float d = m[4 * 3 + r3] + sign * m[4 * 3 + ri];
            float len = (float) Math.sqrt(a * a + b * b + c * c);
            outPlanes[4 * p] = a / len;
            outPlanes[4 * p + 1] = b / len;
            outPlanes[4 * p + 2] = c / len;
            outPlanes[4 * p + 3] = d / len;
        }
    }

    /**
     * Culling aller Boxen gegen die Ebenen.
     *
     * @param planes  sechs Ebenen, 24 Werte
     * @param cx      Mittelpunkte x
     * @param cy      Mittelpunkte y
     * @param cz      Mittelpunkte z
     * @param ex      halbe Ausdehnungen x
     * @param ey      halbe Ausdehnungen y
     * @param ez      halbe Ausdehnungen z
     * @param n       Anzahl Boxen
     * @param outside Arbeitsfeld der Länge {@code ≥ n}; {@code 1} markiert eine verworfene Box
     * @return Anzahl sichtbarer Boxen
     * @throws IllegalArgumentException bei zu kurzen Arrays
     */
    public static int cull(float[] planes, float[] cx, float[] cy, float[] cz, float[] ex, float[] ey, float[] ez,
                           int n, int[] outside) {
        if (planes.length < 24 || outside.length < n || cx.length < n || cy.length < n || cz.length < n
                || ex.length < n || ey.length < n || ez.length < n) {
            throw new IllegalArgumentException("Arrays zu kurz für " + n + " Boxen");
        }
        java.util.Arrays.fill(outside, 0, n, 0);
        for (int p = 0; p < 6; p++) {
            float nx = planes[4 * p];
            float ny = planes[4 * p + 1];
            float nz = planes[4 * p + 2];
            float d = planes[4 * p + 3];
            float ax = Math.abs(nx);
            float ay = Math.abs(ny);
            float az = Math.abs(nz);
            for (int i = 0; i < n; i++) {
                float dist = nx * cx[i] + ny * cy[i] + nz * cz[i] + d;
                float reach = ax * ex[i] + ay * ey[i] + az * ez[i];
                outside[i] |= Float.floatToRawIntBits(dist + reach) >>> 31;
            }
        }
        int visible = 0;
        for (int i = 0; i < n; i++) {
            visible += 1 - outside[i];
        }
        return visible;
    }
}
