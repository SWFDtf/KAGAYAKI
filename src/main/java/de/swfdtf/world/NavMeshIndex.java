package de.swfdtf.world;

import de.swfdtf.math.Vec3;

/**
 * Räumlicher Index über ein NavMesh für schnelle Punkt- und Strahlabfragen ({@code #4465}). Ein gleichmäßiges Raster
 * in der x/z-Ebene; Abfragen allokieren nichts (außer dem Ergebnis eines Strahls). Gilt für den Stand des Meshes beim
 * Erzeugen.
 */
public final class NavMeshIndex {

    private static final double EPS = 1e-9;

    /**
     * Ergebnis eines Strahls auf dem NavMesh.
     *
     * @param hit     {@code true}, wenn der Strahl an einem Rand oder gesperrten Polygon endet
     * @param t       Anteil der Strecke bis zum Ende, {@code 0..1}
     * @param point   Endpunkt in der Ebene (Höhe linear zwischen Start und Ziel)
     * @param polygon letztes erreichtes Polygon, {@code -1} wenn der Start nicht auf dem Mesh liegt
     */
    public record RayHit(boolean hit, double t, Vec3 point, int polygon) {
    }

    private final NavMeshQuery mesh;
    private final float[] verts;
    private final int[][] polys;
    private final float[] heights;
    private final double minX;
    private final double minZ;
    private final double cell;
    private final int width;
    private final int depth;
    private final int[] start;
    private final int[] items;

    /**
     * Baut den Index.
     *
     * @param mesh NavMesh mit mindestens einem Polygon
     */
    public NavMeshIndex(NavMeshQuery mesh) {
        this.mesh = mesh;
        this.verts = mesh.rawVerts();
        this.polys = mesh.rawPolys();
        if (polys.length == 0) {
            throw new IllegalArgumentException("empty navmesh");
        }
        double loX = Double.MAX_VALUE;
        double loZ = Double.MAX_VALUE;
        double hiX = -Double.MAX_VALUE;
        double hiZ = -Double.MAX_VALUE;
        double[][] box = new double[polys.length][];
        heights = new float[polys.length];
        for (int p = 0; p < polys.length; p++) {
            double[] b = {Double.MAX_VALUE, Double.MAX_VALUE, -Double.MAX_VALUE, -Double.MAX_VALUE};
            for (int v : polys[p]) {
                b[0] = Math.min(b[0], verts[v * 3]);
                b[1] = Math.min(b[1], verts[v * 3 + 2]);
                b[2] = Math.max(b[2], verts[v * 3]);
                b[3] = Math.max(b[3], verts[v * 3 + 2]);
                heights[p] += verts[v * 3 + 1] / polys[p].length;
            }
            box[p] = b;
            loX = Math.min(loX, b[0]);
            loZ = Math.min(loZ, b[1]);
            hiX = Math.max(hiX, b[2]);
            hiZ = Math.max(hiZ, b[3]);
        }
        minX = loX;
        minZ = loZ;
        cell = Math.max(1e-6, Math.sqrt(Math.max(1e-9, (hiX - loX) * (hiZ - loZ)) / polys.length));
        width = 1 + (int) ((hiX - loX) / cell);
        depth = 1 + (int) ((hiZ - loZ) / cell);
        start = new int[width * depth + 1];
        for (double[] b : box) {
            for (int z = cellZ(b[1]); z <= cellZ(b[3]); z++) {
                for (int x = cellX(b[0]); x <= cellX(b[2]); x++) {
                    start[z * width + x + 1]++;
                }
            }
        }
        for (int i = 1; i < start.length; i++) {
            start[i] += start[i - 1];
        }
        items = new int[start[start.length - 1]];
        int[] next = start.clone();
        for (int p = 0; p < polys.length; p++) {
            double[] b = box[p];
            for (int z = cellZ(b[1]); z <= cellZ(b[3]); z++) {
                for (int x = cellX(b[0]); x <= cellX(b[2]); x++) {
                    items[next[z * width + x]++] = p;
                }
            }
        }
    }

    private int cellX(double x) {
        return Math.clamp((int) ((x - minX) / cell), 0, width - 1);
    }

    private int cellZ(double z) {
        return Math.clamp((int) ((z - minZ) / cell), 0, depth - 1);
    }

    /**
     * Polygon unter dem Punkt (bei Stockwerken das höhennächste), sonst das waagrecht nächste.
     *
     * @param px x
     * @param py y
     * @param pz z
     * @return Polygonindex
     */
    public int findNearestPoly(double px, double py, double pz) {
        int cx = cellX(px);
        int cz = cellZ(pz);
        int best = -1;
        double bestDy = Double.MAX_VALUE;
        int c = cz * width + cx;
        for (int i = start[c]; i < start[c + 1]; i++) {
            int p = items[i];
            double dy = Math.abs(heights[p] - py);
            if (dy < bestDy && contains(p, px, pz)) {
                bestDy = dy;
                best = p;
            }
        }
        if (best >= 0) {
            return best;
        }
        double bestSq = Double.MAX_VALUE;
        int rings = Math.max(width, depth);
        for (int r = 0; r <= rings; r++) {
            for (int z = Math.max(0, cz - r); z <= Math.min(depth - 1, cz + r); z++) {
                int step = Math.abs(z - cz) == r ? 1 : Math.max(1, 2 * r);
                for (int x = cx - r; x <= cx + r; x += step) {
                    if (x < 0 || x >= width) {
                        continue;
                    }
                    int at = z * width + x;
                    for (int i = start[at]; i < start[at + 1]; i++) {
                        double d = distanceSquared(items[i], px, pz);
                        if (d < bestSq) {
                            bestSq = d;
                            best = items[i];
                        }
                    }
                }
            }
            // Alles in weiteren Ringen liegt mindestens r Zellen entfernt.
            double reach = r * cell;
            if (best >= 0 && bestSq <= reach * reach) {
                break;
            }
        }
        return best;
    }

    /**
     * Nächster Punkt auf dem NavMesh.
     *
     * @param px x
     * @param py y
     * @param pz z
     * @return Punkt auf dem nächsten Polygon
     */
    public Vec3 closestPoint(double px, double py, double pz) {
        int p = findNearestPoly(px, py, pz);
        if (contains(p, px, pz)) {
            return new Vec3(px, heights[p], pz);
        }
        int[] poly = polys[p];
        double best = Double.MAX_VALUE;
        double bx = 0;
        double bz = 0;
        for (int k = 0; k < poly.length; k++) {
            int a = poly[k] * 3;
            int b = poly[(k + 1) % poly.length] * 3;
            double ex = verts[b] - verts[a];
            double ez = verts[b + 2] - verts[a + 2];
            double len = ex * ex + ez * ez;
            double t = len == 0 ? 0 : Math.clamp(((px - verts[a]) * ex + (pz - verts[a + 2]) * ez) / len, 0, 1);
            double x = verts[a] + t * ex;
            double z = verts[a + 2] + t * ez;
            double d = (x - px) * (x - px) + (z - pz) * (z - pz);
            if (d < best) {
                best = d;
                bx = x;
                bz = z;
            }
        }
        return new Vec3(bx, heights[p], bz);
    }

    /**
     * Geradlinige Sicht auf dem NavMesh: läuft von Polygon zu Polygon, bis das Ziel oder ein Rand erreicht ist.
     *
     * @param from   Start auf dem Mesh
     * @param to     Ziel
     * @param filter gesperrte Flächen zählen als Wand
     * @return Ergebnis
     */
    public RayHit raycast(Vec3 from, Vec3 to, NavQueryFilter filter) {
        int p = findNearestPoly(from.x(), from.y(), from.z());
        if (!contains(p, from.x(), from.z()) || filter.excludes(mesh.area(p))) {
            return new RayHit(true, 0, from, -1);
        }
        int[][] neighbors = mesh.rawNeighbors();
        double dx = to.x() - from.x();
        double dz = to.z() - from.z();
        int previous = -1;
        for (int steps = 0; steps <= polys.length; steps++) {
            if (contains(p, to.x(), to.z())) {
                return new RayHit(false, 1, to, p);
            }
            int[] poly = polys[p];
            double orientation = Math.signum(signedArea(poly));
            double exit = Double.MAX_VALUE;
            int edge = -1;
            for (int k = 0; k < poly.length; k++) {
                int a = poly[k] * 3;
                int b = poly[(k + 1) % poly.length] * 3;
                double ex = verts[b] - verts[a];
                double ez = verts[b + 2] - verts[a + 2];
                double rate = orientation * (ex * dz - ez * dx);
                if (rate >= -EPS || neighbors[p][k] == previous && previous >= 0) {
                    continue;
                }
                double inside = orientation * (ex * (from.z() - verts[a + 2]) - ez * (from.x() - verts[a]));
                double t = inside / -rate;
                if (t < exit) {
                    exit = t;
                    edge = k;
                }
            }
            double t = Math.clamp(exit, 0, 1);
            int next = edge < 0 ? -1 : neighbors[p][edge];
            if (next < 0 || filter.excludes(mesh.area(next))) {
                return new RayHit(true, t, from.lerp(to, t), p);
            }
            previous = p;
            p = next;
        }
        return new RayHit(true, 0, from, p);
    }

    private double signedArea(int[] poly) {
        double sum = 0;
        for (int k = 0; k < poly.length; k++) {
            int a = poly[k] * 3;
            int b = poly[(k + 1) % poly.length] * 3;
            sum += (double) verts[a] * verts[b + 2] - (double) verts[b] * verts[a + 2];
        }
        return sum;
    }

    private boolean contains(int p, double px, double pz) {
        int[] poly = polys[p];
        boolean pos = false;
        boolean neg = false;
        for (int k = 0; k < poly.length; k++) {
            int a = poly[k] * 3;
            int b = poly[(k + 1) % poly.length] * 3;
            double c = (double) (verts[b] - verts[a]) * (pz - verts[a + 2])
                    - (double) (verts[b + 2] - verts[a + 2]) * (px - verts[a]);
            pos |= c > EPS;
            neg |= c < -EPS;
        }
        return !(pos && neg);
    }

    private double distanceSquared(int p, double px, double pz) {
        if (contains(p, px, pz)) {
            return 0;
        }
        int[] poly = polys[p];
        double best = Double.MAX_VALUE;
        for (int k = 0; k < poly.length; k++) {
            int a = poly[k] * 3;
            int b = poly[(k + 1) % poly.length] * 3;
            double ex = verts[b] - verts[a];
            double ez = verts[b + 2] - verts[a + 2];
            double len = ex * ex + ez * ez;
            double t = len == 0 ? 0 : Math.clamp(((px - verts[a]) * ex + (pz - verts[a + 2]) * ez) / len, 0, 1);
            double x = verts[a] + t * ex - px;
            double z = verts[a + 2] + t * ez - pz;
            best = Math.min(best, x * x + z * z);
        }
        return best;
    }
}
