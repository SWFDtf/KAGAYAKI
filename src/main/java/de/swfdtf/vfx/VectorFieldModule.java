package de.swfdtf.vfx;

/**
 * Kraft- und Vektorfeld-Modul für Partikel (Wirbel, Attraktor, Drag sowie 3D-Gitterfeld) ({@code #4889}).
 *
 * <p>Bietet analytische Felder und trilinear interpolierte 3D-Vektorfeld-Abtastung. Für Wirbelfelder steht ein
 * RK4-Integrator ({@link #advectVortexRk4}) bereit, der Partikel präzise auf der analytischen Kreisbahn führt.
 * Reines Java ohne interne oder GPU-Abhängigkeiten.</p>
 */
public final class VectorFieldModule {

    /**
     * Erzeugt ein Vektorfeld-Modul.
     */
    public VectorFieldModule() {
    }

    /**
     * Berechnet die Geschwindigkeit eines analytischen Wirbelfelds um die Achse {@code (axisX, axisY, axisZ)}.
     *
     * @param px Partikel-X
     * @param py Partikel-Y
     * @param pz Partikel-Z
     * @param cx Wirbelzentrum X
     * @param cy Wirbelzentrum Y
     * @param cz Wirbelzentrum Z
     * @param axisX normierte Wirbelachse X
     * @param axisY normierte Wirbelachse Y
     * @param axisZ normierte Wirbelachse Z
     * @param angularSpeed Winkelgeschwindigkeit in rad/s
     * @param out Zielarray (mindestens 3 Floats)
     */
    public void sampleVortex(float px, float py, float pz, float cx, float cy, float cz,
                             float axisX, float axisY, float axisZ, float angularSpeed, float[] out) {
        float rx = px - cx;
        float ry = py - cy;
        float rz = pz - cz;
        // v = omega * (axis × r)
        out[0] = angularSpeed * (axisY * rz - axisZ * ry);
        out[1] = angularSpeed * (axisZ * rx - axisX * rz);
        out[2] = angularSpeed * (axisX * ry - axisY * rx);
    }

    /**
     * Integriert einen Partikel im Wirbelfeld mit klassischer Runge-Kutta-4-Ordnung (kreisstabil).
     *
     * @param pos Position {@code [x, y, z]} (wird in-place aktualisiert)
     * @param cx Wirbelzentrum X
     * @param cy Wirbelzentrum Y
     * @param cz Wirbelzentrum Z
     * @param axisX normierte Achse X
     * @param axisY normierte Achse Y
     * @param axisZ normierte Achse Z
     * @param angularSpeed Winkelgeschwindigkeit in rad/s
     * @param dt Zeitschritt in Sekunden
     */
    public void advectVortexRk4(float[] pos, float cx, float cy, float cz,
                                float axisX, float axisY, float axisZ, float angularSpeed, float dt) {
        float x0 = pos[0];
        float y0 = pos[1];
        float z0 = pos[2];
        float[] k1 = new float[3];
        float[] k2 = new float[3];
        float[] k3 = new float[3];
        float[] k4 = new float[3];
        sampleVortex(x0, y0, z0, cx, cy, cz, axisX, axisY, axisZ, angularSpeed, k1);
        sampleVortex(x0 + 0.5f * dt * k1[0], y0 + 0.5f * dt * k1[1], z0 + 0.5f * dt * k1[2],
                cx, cy, cz, axisX, axisY, axisZ, angularSpeed, k2);
        sampleVortex(x0 + 0.5f * dt * k2[0], y0 + 0.5f * dt * k2[1], z0 + 0.5f * dt * k2[2],
                cx, cy, cz, axisX, axisY, axisZ, angularSpeed, k3);
        sampleVortex(x0 + dt * k3[0], y0 + dt * k3[1], z0 + dt * k3[2],
                cx, cy, cz, axisX, axisY, axisZ, angularSpeed, k4);
        float c = dt / 6f;
        pos[0] = x0 + c * (k1[0] + 2f * k2[0] + 2f * k3[0] + k4[0]);
        pos[1] = y0 + c * (k1[1] + 2f * k2[1] + 2f * k3[1] + k4[1]);
        pos[2] = z0 + c * (k1[2] + 2f * k2[2] + 2f * k3[2] + k4[2]);
    }

    /**
     * Berechnet eine radiale Attraktor-Beschleunigung hin zum Zielpunkt.
     *
     * @param px Partikel-X
     * @param py Partikel-Y
     * @param pz Partikel-Z
     * @param tx Ziel-X
     * @param ty Ziel-Y
     * @param tz Ziel-Z
     * @param strength Beschleunigungsstärke
     * @param out Zielarray (mindestens 3 Floats)
     */
    public void sampleAttractor(float px, float py, float pz, float tx, float ty, float tz,
                                float strength, float[] out) {
        float dx = tx - px;
        float dy = ty - py;
        float dz = tz - pz;
        float distSq = dx * dx + dy * dy + dz * dz + 1e-4f;
        float invDist = 1f / (float) Math.sqrt(distSq);
        float accel = strength / distSq;
        out[0] = dx * invDist * accel;
        out[1] = dy * invDist * accel;
        out[2] = dz * invDist * accel;
    }

    /**
     * Wendet exponentielle Drag-Dämpfung auf einen Geschwindigkeitsvektor an.
     *
     * @param vel Geschwindigkeit {@code [vx, vy, vz]} (in-place)
     * @param drag Drag-Koeffizient (&ge; 0)
     * @param dt Zeitschritt in Sekunden (&ge; 0)
     */
    public void applyDrag(float[] vel, float drag, float dt) {
        float factor = (float) Math.exp(-Math.max(0f, drag) * Math.max(0f, dt));
        vel[0] *= factor;
        vel[1] *= factor;
        vel[2] *= factor;
    }

    /**
     * Tastet ein regelmäßiges 3D-Vektorfeld (z. B. aus {@code .fga}) trilinear an normierten Koordinaten
     * {@code u, v, w ∈ [0, 1]} ab.
     *
     * @param grid Vektorfeld ({@code sizeX * sizeY * sizeZ * 3} Floats)
     * @param sizeX Gitterbreite
     * @param sizeY Gitterhöhe
     * @param sizeZ Gittertiefe
     * @param u Koordinate X in {@code [0, 1]}
     * @param v Koordinate Y in {@code [0, 1]}
     * @param w Koordinate Z in {@code [0, 1]}
     * @param out Zielarray (mindestens 3 Floats)
     */
    public static void sampleGridTrilinear(float[] grid, int sizeX, int sizeY, int sizeZ,
                                           float u, float v, float w, float[] out) {
        float fx = Math.max(0f, Math.min(1f, u)) * (sizeX - 1);
        float fy = Math.max(0f, Math.min(1f, v)) * (sizeY - 1);
        float fz = Math.max(0f, Math.min(1f, w)) * (sizeZ - 1);
        int x0 = Math.min((int) fx, sizeX - 1);
        int y0 = Math.min((int) fy, sizeY - 1);
        int z0 = Math.min((int) fz, sizeZ - 1);
        int x1 = Math.min(x0 + 1, sizeX - 1);
        int y1 = Math.min(y0 + 1, sizeY - 1);
        int z1 = Math.min(z0 + 1, sizeZ - 1);
        float tx = fx - x0;
        float ty = fy - y0;
        float tz = fz - z0;

        for (int c = 0; c < 3; c++) {
            float c000 = grid[idx(x0, y0, z0, sizeX, sizeY) + c];
            float c100 = grid[idx(x1, y0, z0, sizeX, sizeY) + c];
            float c010 = grid[idx(x0, y1, z0, sizeX, sizeY) + c];
            float c110 = grid[idx(x1, y1, z0, sizeX, sizeY) + c];
            float c001 = grid[idx(x0, y0, z1, sizeX, sizeY) + c];
            float c101 = grid[idx(x1, y0, z1, sizeX, sizeY) + c];
            float c011 = grid[idx(x0, y1, z1, sizeX, sizeY) + c];
            float c111 = grid[idx(x1, y1, z1, sizeX, sizeY) + c];
            float x00 = c000 + (c100 - c000) * tx;
            float x10 = c010 + (c110 - c010) * tx;
            float x01 = c001 + (c101 - c001) * tx;
            float x11 = c011 + (c111 - c011) * tx;
            float y0v = x00 + (x10 - x00) * ty;
            float y1v = x01 + (x11 - x01) * ty;
            out[c] = y0v + (y1v - y0v) * tz;
        }
    }

    private static int idx(int x, int y, int z, int sx, int sy) {
        return ((z * sy + y) * sx + x) * 3;
    }
}
