package de.swfdtf.graphics;

/**
 * Free-Form-Lattice-Deformation für Sprites ({@code #1436}).
 *
 * <p>Der Sprite wird von einem {@code N×M}-Kontrollpunktgitter ({@code N, M ≥ 4}) überspannt. Die Abbildung
 * {@code (u,v) ∈ [0,1]² → Position} ist eine bikubische B-Spline-Fläche mit geklemmtem, gleichmäßigem
 * Knotenvektor: sie ist über die Spannen hinweg C2-stetig, interpoliert die Eckpunkte und ist im Ruhezustand
 * (Kontrollpunkte auf den Greville-Abszissen) exakt die Identität. Das Netz besteht aus einem gemeinsamen
 * Vertex-Gitter ohne doppelte Eckpunkte, sodass beim Verformen keine Dreiecksrisse entstehen können.</p>
 *
 * <p>{@link #evaluate} ist die CPU-Referenz; {@link #VERTEX_GLSL} wertet dieselbe Fläche im Vertex-Shader aus
 * einer {@code RG32F}-Kontrollpunkttextur ({@link #controlTextureData}) aus.</p>
 */
public final class LatticeDeformMesh {

    /** Grad der B-Spline-Basis. */
    public static final int DEGREE = 3;

    /** Vertex-Shader (GLSL 3.30): wertet die Fläche für {@code aUv} aus und liefert {@code vPos}/{@code vUv}. */
    public static final String VERTEX_GLSL = """
            #version 330 core
            layout(location = 0) in vec2 aUv;
            uniform sampler2D uCtrl;
            uniform ivec2 uCount;
            out vec2 vPos;
            out vec2 vUv;
            float knot(int k, int n) {
                return float(clamp(k - 3, 0, n - 3));
            }
            void basis(int s, float t, int n, out float nb[4]) {
                float left[4];
                float right[4];
                nb[0] = 1.0;
                for (int j = 1; j <= 3; j++) {
                    left[j] = t - knot(s + 1 - j, n);
                    right[j] = knot(s + j, n) - t;
                    float saved = 0.0;
                    for (int r = 0; r < j; r++) {
                        float temp = nb[r] / (right[r + 1] + left[j - r]);
                        nb[r] = saved + right[r + 1] * temp;
                        saved = left[j - r] * temp;
                    }
                    nb[j] = saved;
                }
            }
            void main() {
                float tu = aUv.x * float(uCount.x - 3);
                float tv = aUv.y * float(uCount.y - 3);
                int su = min(int(floor(tu)), uCount.x - 4) + 3;
                int sv = min(int(floor(tv)), uCount.y - 4) + 3;
                float bu[4];
                float bv[4];
                basis(su, tu, uCount.x, bu);
                basis(sv, tv, uCount.y, bv);
                vec2 p = vec2(0.0);
                for (int j = 0; j < 4; j++) {
                    for (int i = 0; i < 4; i++) {
                        p += bu[i] * bv[j] * texelFetch(uCtrl, ivec2(su - 3 + i, sv - 3 + j), 0).rg;
                    }
                }
                vPos = p;
                vUv = aUv;
                gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
            }
            """;

    private final int nx;
    private final int ny;
    private final int subdivisions;
    private final double[] ctrl;
    private final float[] vertices;
    private final int[] indices;

    /**
     * Erzeugt ein Gitter im Ruhezustand.
     *
     * @param nx           Kontrollpunkte in X ({@code ≥ 4})
     * @param ny           Kontrollpunkte in Y ({@code ≥ 4})
     * @param subdivisions Netz-Unterteilungen je Spline-Spanne ({@code ≥ 1})
     * @throws IllegalArgumentException bei zu kleinem Gitter
     */
    public LatticeDeformMesh(int nx, int ny, int subdivisions) {
        if (nx < DEGREE + 1 || ny < DEGREE + 1 || subdivisions < 1) {
            throw new IllegalArgumentException("Gitter mindestens 4x4, Unterteilung mindestens 1");
        }
        this.nx = nx;
        this.ny = ny;
        this.subdivisions = subdivisions;
        this.ctrl = new double[nx * ny * 2];
        resetControlPoints();
        int cols = (nx - DEGREE) * subdivisions + 1;
        int rows = (ny - DEGREE) * subdivisions + 1;
        this.vertices = new float[cols * rows * 4];
        this.indices = new int[(cols - 1) * (rows - 1) * 6];
        int k = 0;
        for (int r = 0; r < rows - 1; r++) {
            for (int c = 0; c < cols - 1; c++) {
                int a = r * cols + c;
                int b = a + 1;
                int d = a + cols;
                int e = d + 1;
                indices[k++] = a;
                indices[k++] = b;
                indices[k++] = e;
                indices[k++] = a;
                indices[k++] = e;
                indices[k++] = d;
            }
        }
        refresh();
    }

    /**
     * Liefert die Anzahl der Kontrollpunkte in X.
     *
     * @return {@code N}
     */
    public int countX() {
        return nx;
    }

    /**
     * Liefert die Anzahl der Kontrollpunkte in Y.
     *
     * @return {@code M}
     */
    public int countY() {
        return ny;
    }

    private static double knot(int k, int n) {
        return Math.clamp(k - DEGREE, 0, n - DEGREE);
    }

    private static double greville(int i, int n) {
        return (knot(i + 1, n) + knot(i + 2, n) + knot(i + 3, n)) / 3.0;
    }

    /** Setzt alle Kontrollpunkte auf die Ruhelage (Identitätsabbildung). */
    public void resetControlPoints() {
        for (int j = 0; j < ny; j++) {
            for (int i = 0; i < nx; i++) {
                ctrl[(j * nx + i) * 2] = greville(i, nx) / (nx - DEGREE);
                ctrl[(j * nx + i) * 2 + 1] = greville(j, ny) / (ny - DEGREE);
            }
        }
    }

    /**
     * Verschiebt einen Kontrollpunkt relativ zu seiner aktuellen Lage und aktualisiert das Netz.
     *
     * @param i  Spalte
     * @param j  Zeile
     * @param dx Versatz X (in Sprite-Einheiten, 1 = Spritebreite)
     * @param dy Versatz Y
     */
    public void moveControlPoint(int i, int j, double dx, double dy) {
        ctrl[(j * nx + i) * 2] += dx;
        ctrl[(j * nx + i) * 2 + 1] += dy;
        refresh();
    }

    /**
     * Setzt einen Kontrollpunkt absolut und aktualisiert das Netz.
     *
     * @param i Spalte
     * @param j Zeile
     * @param x Position X
     * @param y Position Y
     */
    public void setControlPoint(int i, int j, double x, double y) {
        ctrl[(j * nx + i) * 2] = x;
        ctrl[(j * nx + i) * 2 + 1] = y;
        refresh();
    }

    /**
     * Liefert einen Kontrollpunkt.
     *
     * @param i Spalte
     * @param j Zeile
     * @return {@code {x, y}}
     */
    public double[] controlPoint(int i, int j) {
        return new double[]{ctrl[(j * nx + i) * 2], ctrl[(j * nx + i) * 2 + 1]};
    }

    /**
     * Liefert die Kontrollpunkte als {@code RG32F}-Texturdaten ({@code nx × ny}, zeilenweise).
     *
     * @return Float-Paare {@code x,y}
     */
    public float[] controlTextureData() {
        float[] out = new float[ctrl.length];
        for (int i = 0; i < ctrl.length; i++) {
            out[i] = (float) ctrl[i];
        }
        return out;
    }

    private static int span(double t, int n) {
        return Math.min((int) Math.floor(t), n - DEGREE - 1) + DEGREE;
    }

    /** Basiswerte nach Piegl/Tiller (A2.2); Index {@code r} gehört zum Kontrollpunkt {@code s − 3 + r}. */
    private static double[] basis(int s, double t, int n) {
        double[] nb = new double[DEGREE + 1];
        double[] left = new double[DEGREE + 1];
        double[] right = new double[DEGREE + 1];
        nb[0] = 1.0;
        for (int j = 1; j <= DEGREE; j++) {
            left[j] = t - knot(s + 1 - j, n);
            right[j] = knot(s + j, n) - t;
            double saved = 0.0;
            for (int r = 0; r < j; r++) {
                double temp = nb[r] / (right[r + 1] + left[j - r]);
                nb[r] = saved + right[r + 1] * temp;
                saved = left[j - r] * temp;
            }
            nb[j] = saved;
        }
        return nb;
    }

    /**
     * Wertet die Fläche aus.
     *
     * @param u Sprite-U {@code [0,1]}
     * @param v Sprite-V {@code [0,1]}
     * @return {@code {x, y}}
     */
    public double[] evaluate(double u, double v) {
        double tu = Math.clamp(u, 0.0, 1.0) * (nx - DEGREE);
        double tv = Math.clamp(v, 0.0, 1.0) * (ny - DEGREE);
        int su = span(tu, nx);
        int sv = span(tv, ny);
        double[] bu = basis(su, tu, nx);
        double[] bv = basis(sv, tv, ny);
        double x = 0;
        double y = 0;
        for (int j = 0; j <= DEGREE; j++) {
            for (int i = 0; i <= DEGREE; i++) {
                double w = bu[i] * bv[j];
                int idx = ((sv - DEGREE + j) * nx + (su - DEGREE + i)) * 2;
                x += w * ctrl[idx];
                y += w * ctrl[idx + 1];
            }
        }
        return new double[]{x, y};
    }

    /** {@code k}-te Ableitung der Basisfunktion {@code N_{i,p}} (Rekursion; {@code 0/0 := 0}). */
    private static double basisDerivative(int i, int p, int k, double t, int n) {
        if (p == 0) {
            if (k > 0) {
                return 0.0;
            }
            double a = knot(i, n);
            double b = knot(i + 1, n);
            return t >= a && t < b ? 1.0 : 0.0;
        }
        if (k == 0) {
            double d1 = knot(i + p, n) - knot(i, n);
            double d2 = knot(i + p + 1, n) - knot(i + 1, n);
            double r = 0;
            if (d1 > 0) {
                r += (t - knot(i, n)) / d1 * basisDerivative(i, p - 1, 0, t, n);
            }
            if (d2 > 0) {
                r += (knot(i + p + 1, n) - t) / d2 * basisDerivative(i + 1, p - 1, 0, t, n);
            }
            return r;
        }
        double d1 = knot(i + p, n) - knot(i, n);
        double d2 = knot(i + p + 1, n) - knot(i + 1, n);
        double r = 0;
        if (d1 > 0) {
            r += basisDerivative(i, p - 1, k - 1, t, n) / d1;
        }
        if (d2 > 0) {
            r -= basisDerivative(i + 1, p - 1, k - 1, t, n) / d2;
        }
        return p * r;
    }

    /**
     * Berechnet eine partielle Ableitung der Fläche nach den Parametern {@code t_u = u·(N−3)}, {@code t_v}.
     * Unabhängige Rekursionsformel, dient als Gegenprobe zu {@link #evaluate} und für Stetigkeitsprüfungen.
     *
     * @param u       Sprite-U {@code [0,1]}
     * @param v       Sprite-V {@code [0,1]}
     * @param orderU  Ableitungsordnung nach {@code t_u} ({@code 0..3})
     * @param orderV  Ableitungsordnung nach {@code t_v} ({@code 0..3})
     * @param fromRight bei Knotenwerten: {@code true} = rechtsseitiger, {@code false} = linksseitiger Grenzwert
     * @return {@code {dx, dy}}
     */
    public double[] derivative(double u, double v, int orderU, int orderV, boolean fromRight) {
        double tu = Math.clamp(u, 0.0, 1.0) * (nx - DEGREE);
        double tv = Math.clamp(v, 0.0, 1.0) * (ny - DEGREE);
        int su = span(tu, nx);
        int sv = span(tv, ny);
        if (!fromRight) {
            if (tu == Math.floor(tu) && tu > 0) {
                su = (int) tu - 1 + DEGREE;
            }
            if (tv == Math.floor(tv) && tv > 0) {
                sv = (int) tv - 1 + DEGREE;
            }
        }
        double x = 0;
        double y = 0;
        for (int j = 0; j <= DEGREE; j++) {
            double wv = spanDerivative(sv - DEGREE + j, orderV, tv, ny, sv);
            for (int i = 0; i <= DEGREE; i++) {
                double w = spanDerivative(su - DEGREE + i, orderU, tu, nx, su) * wv;
                int idx = ((sv - DEGREE + j) * nx + (su - DEGREE + i)) * 2;
                x += w * ctrl[idx];
                y += w * ctrl[idx + 1];
            }
        }
        return new double[]{x, y};
    }

    /** Ableitung der Basis {@code i} innerhalb der Spanne {@code s} (Parameter in die Spanne projiziert). */
    private static double spanDerivative(int i, int order, double t, int n, int s) {
        double lo = knot(s, n);
        double hi = knot(s + 1, n);
        double tt = Math.clamp(t, lo, hi);
        // Die Rekursion ist nur im Spanneninneren eindeutig; das Polynomstück wird daher am Spannenmittelpunkt
        // ausgewertet und per Taylor-Reihe (Grad 3, exakt) zum gewünschten Randwert fortgesetzt.
        double mid = 0.5 * (lo + hi);
        double h = tt - mid;
        double value = 0;
        double fact = 1;
        for (int q = 0; q + order <= DEGREE; q++) {
            if (q > 0) {
                fact *= q;
            }
            value += basisDerivative(i, DEGREE, q + order, mid, n) * Math.pow(h, q) / fact;
        }
        return value;
    }

    /** Berechnet alle Vertexpositionen neu (Layout je Vertex: {@code x, y, u, v}). */
    public void refresh() {
        int cols = (nx - DEGREE) * subdivisions + 1;
        int rows = (ny - DEGREE) * subdivisions + 1;
        for (int r = 0; r < rows; r++) {
            for (int c = 0; c < cols; c++) {
                double u = (double) c / (cols - 1);
                double v = (double) r / (rows - 1);
                double[] p = evaluate(u, v);
                int o = (r * cols + c) * 4;
                vertices[o] = (float) p[0];
                vertices[o + 1] = (float) p[1];
                vertices[o + 2] = (float) u;
                vertices[o + 3] = (float) v;
            }
        }
    }

    /**
     * Liefert die Vertices ({@code x, y, u, v} je Vertex).
     *
     * @return Kopie des Vertex-Arrays
     */
    public float[] vertices() {
        return vertices.clone();
    }

    /**
     * Liefert die Dreiecksindizes (zwei Dreiecke je Gitterzelle, gemeinsame Vertices).
     *
     * @return Kopie des Index-Arrays
     */
    public int[] indices() {
        return indices.clone();
    }

    /**
     * Liefert die Vertexanzahl.
     *
     * @return Vertices
     */
    public int vertexCount() {
        return vertices.length / 4;
    }
}
