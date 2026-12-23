package de.swfdtf.vfx;

/**
 * Gray-Scott-Reaktions-Diffusions-Shader für Ausbreitung von Frost, Kristallen oder Gift ({@code #1520}).
 *
 * <p>Zwei Stoffe {@code u} und {@code v} reagieren nach {@code u + 2v → 3v} und werden über ein 9-Punkte-Laplace
 * diffundiert. Die Zuführungsrate {@code feed} und die Abbaurate {@code kill} steuern das Muster: Flecken, Labyrinthe
 * oder Korallen. Die Diffusionskonstanten sind fest {@code Du = 0.16} und {@code Dv = 0.08}, der Zeitschritt ist
 * {@code 1}. Die Werte werden nach jedem Schritt auf {@code [0, 1]} begrenzt. Die Felder sind toroidal begrenzt,
 * Ränder schließen sich also. Die Klasse ist nicht thread-sicher.</p>
 */
public final class GrayScottFxPass {

    private static final float DU = 0.16f;
    private static final float DV = 0.08f;

    private final int width;
    private final int height;
    private final float feed;
    private final float kill;
    private float[] u;
    private float[] v;
    private float[] uNext;
    private float[] vNext;

    /**
     * Erstellt die Reaktion mit gleichmäßigem Anfangszustand {@code u = 1, v = 0}.
     *
     * @param width Zellen in X ({@code >= 3})
     * @param height Zellen in Y ({@code >= 3})
     * @param feed Zuführungsrate ({@code 0..0.1})
     * @param kill Abbaurate ({@code 0..0.1})
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public GrayScottFxPass(int width, int height, float feed, float kill) {
        if (width < 3 || height < 3 || !(feed >= 0f && feed <= 0.1f) || !(kill >= 0f && kill <= 0.1f)) {
            throw new IllegalArgumentException("Ungültige Reaktions-Parameter");
        }
        this.width = width;
        this.height = height;
        this.feed = feed;
        this.kill = kill;
        this.u = new float[width * height];
        this.v = new float[width * height];
        this.uNext = new float[width * height];
        this.vNext = new float[width * height];
        java.util.Arrays.fill(u, 1f);
    }

    /**
     * Setzt einen Keim: in einer Scheibe wird {@code v} aktiviert.
     *
     * @param cx Zentrum X
     * @param cy Zentrum Y
     * @param radius Radius in Zellen ({@code >= 1})
     */
    public void seed(int cx, int cy, int radius) {
        if (radius < 1) {
            throw new IllegalArgumentException("Radius muss mindestens 1 sein");
        }
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int dx = x - cx;
                int dy = y - cy;
                if (dx * dx + dy * dy <= radius * radius) {
                    u[y * width + x] = 0.5f;
                    v[y * width + x] = 0.25f;
                }
            }
        }
    }

    /** Führt einen Simulationsschritt aus. */
    public void step() {
        for (int y = 0; y < height; y++) {
            int ym = (y - 1 + height) % height;
            int yp = (y + 1) % height;
            for (int x = 0; x < width; x++) {
                int xm = (x - 1 + width) % width;
                int xp = (x + 1) % width;
                int p = y * width + x;
                float lapU = laplacian(u, p, x, y, xm, xp, ym, yp);
                float lapV = laplacian(v, p, x, y, xm, xp, ym, yp);
                float uc = u[p];
                float vc = v[p];
                float reaction = uc * vc * vc;
                uNext[p] = clamp01(uc + DU * lapU - reaction + feed * (1f - uc));
                vNext[p] = clamp01(vc + DV * lapV + reaction - (kill + feed) * vc);
            }
        }
        float[] tu = u;
        u = uNext;
        uNext = tu;
        float[] tv = v;
        v = vNext;
        vNext = tv;
    }

    private float laplacian(float[] f, int p, int x, int y, int xm, int xp, int ym, int yp) {
        int w = width;
        float orth = f[y * w + xm] + f[y * w + xp] + f[ym * w + x] + f[yp * w + x];
        float diag = f[ym * w + xm] + f[ym * w + xp] + f[yp * w + xm] + f[yp * w + xp];
        return 0.2f * orth + 0.05f * diag - f[p];
    }

    /**
     * Liefert den Stoff {@code v} einer Zelle.
     *
     * @param x Zelle X
     * @param y Zelle Y
     * @return Konzentration im Bereich {@code [0, 1]}
     */
    public float v(int x, int y) {
        return v[y * width + x];
    }

    /**
     * Liefert den Stoff {@code u} einer Zelle.
     *
     * @param x Zelle X
     * @param y Zelle Y
     * @return Konzentration im Bereich {@code [0, 1]}
     */
    public float u(int x, int y) {
        return u[y * width + x];
    }

    /**
     * Berechnet die Varianz von {@code v} als Maß für die Strukturiertheit des Musters.
     *
     * @return Varianz über alle Zellen
     */
    public double varianceOfV() {
        double mean = 0;
        for (float value : v) {
            mean += value;
        }
        mean /= v.length;
        double var = 0;
        for (float value : v) {
            var += (value - mean) * (value - mean);
        }
        return var / v.length;
    }

    private static float clamp01(float value) {
        return Math.min(1f, Math.max(0f, value));
    }
}
