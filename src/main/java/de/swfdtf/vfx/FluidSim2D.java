package de.swfdtf.vfx;

import java.nio.FloatBuffer;

/**
 * 2D-Euler-Fluid- und Rauch-Simulation auf einem geschlossenen, versetzten (MAC-)Gitter ({@code #1442}).
 *
 * <p>Ein {@link #step(float)} führt nacheinander aus: Wirbelverstärkung (Curl-Vorticity-Confinement),
 * semi-Lagrange-Advektion der Geschwindigkeit, Druckprojektion mit Jacobi-Iterationen und Advektion der Dichte.
 * Die Dichte wird in <em>Flussform</em> (Donor-Cell) transportiert: jeder Fluss verlässt eine Zelle und betritt
 * genau die Nachbarzelle, Wandflächen haben Fluss 0. Damit bleibt die Gesamtdichte bis auf Rundung erhalten,
 * ohne nachträgliches Umskalieren. Teilschritte halten die Courant-Zahl je Fläche unter {@value #MAX_COURANT},
 * dadurch wird die Dichte nie negativ. Längeneinheit ist eine Zelle. Nicht thread-sicher; {@code step} ist
 * allokationsfrei.</p>
 */
public final class FluidSim2D {

    /** Größte Courant-Zahl je Fläche im Dichtetransport. */
    public static final float MAX_COURANT = 0.2f;

    private static final int MAX_SUBSTEPS = 32;

    private final int width;
    private final int height;
    private final int iterations;
    private final float vorticity;
    private final float[] u;
    private final float[] v;
    private final float[] uNext;
    private final float[] vNext;
    private final float[] density;
    private final float[] densityNext;
    private float[] pressure;
    private float[] pressureNext;
    private final float[] divergence;
    private final float[] curl;

    /**
     * Erstellt das Gitter.
     *
     * @param width Zellen in X ({@code >= 4})
     * @param height Zellen in Y ({@code >= 4})
     * @param iterations Jacobi-Iterationen je Schritt
     * @param vorticity Stärke der Wirbelverstärkung ({@code 0} = aus)
     * @throws IllegalArgumentException bei ungültigen Werten
     */
    public FluidSim2D(int width, int height, int iterations, float vorticity) {
        if (width < 4 || height < 4 || iterations < 1 || !(vorticity >= 0f)) {
            throw new IllegalArgumentException("Ungültige Fluid-Parameter");
        }
        this.width = width;
        this.height = height;
        this.iterations = iterations;
        this.vorticity = vorticity;
        u = new float[(width + 1) * height];
        v = new float[width * (height + 1)];
        uNext = new float[u.length];
        vNext = new float[v.length];
        density = new float[width * height];
        densityNext = new float[width * height];
        pressure = new float[width * height];
        pressureNext = new float[width * height];
        divergence = new float[width * height];
        curl = new float[width * height];
    }

    /**
     * Fügt einer Zelle Dichte hinzu.
     *
     * @param x Spalte
     * @param y Zeile
     * @param amount Menge ({@code >= 0})
     */
    public void addDensity(int x, int y, float amount) {
        density[index(x, y)] += amount;
    }

    /**
     * Beschleunigt die vier Flächen einer Zelle (Wandflächen bleiben 0).
     *
     * @param x Spalte
     * @param y Zeile
     * @param du Änderung in X (Zellen je Sekunde)
     * @param dv Änderung in Y (Zellen je Sekunde)
     */
    public void addVelocity(int x, int y, float du, float dv) {
        index(x, y);
        u[y * (width + 1) + x] += du;
        u[y * (width + 1) + x + 1] += du;
        v[y * width + x] += dv;
        v[(y + 1) * width + x] += dv;
        closeWalls();
    }

    /**
     * Rechnet einen Zeitschritt.
     *
     * @param dt Sekunden ({@code > 0})
     */
    public void step(float dt) {
        if (!(dt > 0f)) {
            throw new IllegalArgumentException("dt muss > 0 sein");
        }
        confineVorticity(dt);
        advectVelocity(dt);
        project();
        advectDensity(dt);
    }

    /**
     * Summe aller Zelldichten.
     *
     * @return Gesamtdichte
     */
    public double totalDensity() {
        double sum = 0;
        for (float d : density) {
            sum += d;
        }
        return sum;
    }

    /**
     * Dichte einer Zelle.
     *
     * @param x Spalte
     * @param y Zeile
     * @return Dichte
     */
    public float density(int x, int y) {
        return density[index(x, y)];
    }

    /**
     * Geschwindigkeit an beliebiger Stelle, bilinear auf dem versetzten Gitter abgetastet ({@code #1546}).
     *
     * @param px Position in Zellen, X (außerhalb des Gitters geklemmt)
     * @param py Position in Zellen, Y (außerhalb des Gitters geklemmt)
     * @param out Ziel mit mindestens zwei Werten: {@code [0]} = u, {@code [1]} = v in Zellen je Sekunde
     */
    public void velocity(float px, float py, float[] out) {
        out[0] = sample(u, width + 1, height, px, py - 0.5f);
        out[1] = sample(v, width, height + 1, px - 0.5f, py);
    }

    /**
     * Größter Betrag der Divergenz über alle Zellen (Maß für die Inkompressibilität).
     *
     * @return maximale Divergenz je Sekunde
     */
    public float maxDivergence() {
        float max = 0f;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                max = Math.max(max, Math.abs(cellDivergence(x, y)));
            }
        }
        return max;
    }

    /**
     * Schreibt die Echtzeit-Textur: je Zelle {@code (u, v, dichte, curl)} als RGBA32F, zeilenweise.
     *
     * @param out Ziel mit mindestens {@code 4 · width · height} freien Werten (Position rückt weiter)
     */
    public void writeTexture(FloatBuffer out) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                out.put(0.5f * (u[y * (width + 1) + x] + u[y * (width + 1) + x + 1]));
                out.put(0.5f * (v[y * width + x] + v[(y + 1) * width + x]));
                out.put(density[y * width + x]);
                out.put(curl[y * width + x]);
            }
        }
    }

    private int index(int x, int y) {
        if (x < 0 || y < 0 || x >= width || y >= height) {
            throw new IndexOutOfBoundsException("Zelle außerhalb: " + x + "," + y);
        }
        return y * width + x;
    }

    private void closeWalls() {
        for (int y = 0; y < height; y++) {
            u[y * (width + 1)] = 0f;
            u[y * (width + 1) + width] = 0f;
        }
        for (int x = 0; x < width; x++) {
            v[x] = 0f;
            v[height * width + x] = 0f;
        }
    }

    private void confineVorticity(float dt) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                int w = width + 1;
                int xl = Math.max(x - 1, 0);
                int xr = Math.min(x + 1, width - 1);
                int yd = Math.max(y - 1, 0);
                int yu = Math.min(y + 1, height - 1);
                float dvdx = 0.25f * (v[y * width + xr] + v[(y + 1) * width + xr]
                        - v[y * width + xl] - v[(y + 1) * width + xl]);
                float dudy = 0.25f * (u[yu * w + x] + u[yu * w + x + 1] - u[yd * w + x] - u[yd * w + x + 1]);
                curl[y * width + x] = dvdx - dudy;
            }
        }
        if (vorticity == 0f) {
            return;
        }
        for (int y = 1; y < height - 1; y++) {
            for (int x = 1; x < width - 1; x++) {
                int c = y * width + x;
                float gx = 0.5f * (Math.abs(curl[c + 1]) - Math.abs(curl[c - 1]));
                float gy = 0.5f * (Math.abs(curl[c + width]) - Math.abs(curl[c - width]));
                float len = (float) Math.sqrt(gx * gx + gy * gy) + 1e-6f;
                float fx = 0.5f * dt * vorticity * curl[c] * gy / len;
                float fy = -0.5f * dt * vorticity * curl[c] * gx / len;
                u[y * (width + 1) + x] += fx;
                u[y * (width + 1) + x + 1] += fx;
                v[c] += fy;
                v[c + width] += fy;
            }
        }
        closeWalls();
    }

    private void advectVelocity(float dt) {
        int w = width + 1;
        for (int y = 0; y < height; y++) {
            for (int x = 1; x < width; x++) {
                float px = x;
                float py = y + 0.5f;
                float vel = sample(v, width, height + 1, px - 0.5f, py);
                uNext[y * w + x] = sample(u, w, height, px - dt * u[y * w + x], py - dt * vel - 0.5f);
            }
        }
        for (int y = 1; y < height; y++) {
            for (int x = 0; x < width; x++) {
                float px = x + 0.5f;
                float py = y;
                float vel = sample(u, w, height, px, py - 0.5f);
                vNext[y * width + x] = sample(v, width, height + 1, px - dt * vel - 0.5f, py - dt * v[y * width + x]);
            }
        }
        System.arraycopy(uNext, 0, u, 0, u.length);
        System.arraycopy(vNext, 0, v, 0, v.length);
        closeWalls();
    }

    private static float sample(float[] field, int w, int h, float x, float y) {
        float cx = Math.max(0f, Math.min(w - 1.001f, x));
        float cy = Math.max(0f, Math.min(h - 1.001f, y));
        int ix = (int) cx;
        int iy = (int) cy;
        float fx = cx - ix;
        float fy = cy - iy;
        int i = iy * w + ix;
        float low = field[i] + fx * (field[i + 1] - field[i]);
        float high = field[i + w] + fx * (field[i + w + 1] - field[i + w]);
        return low + fy * (high - low);
    }

    private float cellDivergence(int x, int y) {
        int w = width + 1;
        return u[y * w + x + 1] - u[y * w + x] + v[(y + 1) * width + x] - v[y * width + x];
    }

    private void project() {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                divergence[y * width + x] = cellDivergence(x, y);
            }
        }
        // Warmstart mit dem Druck des letzten Schritts; Neumann-Rand (nur vorhandene Nachbarn zählen).
        for (int k = 0; k < iterations; k++) {
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int c = y * width + x;
                    float sum = 0f;
                    int n = 0;
                    if (x > 0) {
                        sum += pressure[c - 1];
                        n++;
                    }
                    if (x < width - 1) {
                        sum += pressure[c + 1];
                        n++;
                    }
                    if (y > 0) {
                        sum += pressure[c - width];
                        n++;
                    }
                    if (y < height - 1) {
                        sum += pressure[c + width];
                        n++;
                    }
                    pressureNext[c] = (sum - divergence[c]) / n;
                }
            }
            float[] swap = pressure;
            pressure = pressureNext;
            pressureNext = swap;
        }
        for (int y = 0; y < height; y++) {
            for (int x = 1; x < width; x++) {
                u[y * (width + 1) + x] -= pressure[y * width + x] - pressure[y * width + x - 1];
            }
        }
        for (int y = 1; y < height; y++) {
            for (int x = 0; x < width; x++) {
                v[y * width + x] -= pressure[y * width + x] - pressure[(y - 1) * width + x];
            }
        }
    }

    private void advectDensity(float dt) {
        float max = 0f;
        for (float value : u) {
            max = Math.max(max, Math.abs(value));
        }
        for (float value : v) {
            max = Math.max(max, Math.abs(value));
        }
        int substeps = Math.max(1, Math.min(MAX_SUBSTEPS, (int) Math.ceil(max * dt / MAX_COURANT)));
        float h = dt / substeps;
        for (int s = 0; s < substeps; s++) {
            System.arraycopy(density, 0, densityNext, 0, density.length);
            for (int y = 0; y < height; y++) {
                for (int x = 1; x < width; x++) {
                    transfer(y * width + x - 1, y * width + x, courant(u[y * (width + 1) + x], h));
                }
            }
            for (int y = 1; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    transfer((y - 1) * width + x, y * width + x, courant(v[y * width + x], h));
                }
            }
            System.arraycopy(densityNext, 0, density, 0, density.length);
        }
    }

    private static float courant(float velocity, float h) {
        return Math.max(-MAX_COURANT, Math.min(MAX_COURANT, velocity * h));
    }

    private void transfer(int from, int to, float c) {
        float flux = c > 0f ? c * density[from] : c * density[to];
        densityNext[from] -= flux;
        densityNext[to] += flux;
    }
}
