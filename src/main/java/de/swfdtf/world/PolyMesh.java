package de.swfdtf.world;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Konvexes Polygon-Mesh als Endprodukt der Recast-Pipeline ({@code #4424}). Jede Kontur wird per Ear-Clipping
 * trianguliert, die Dreiecke werden gierig (längste gemeinsame Kante zuerst) zu konvexen Polygonen mit höchstens
 * {@code maxVertsPerPoly} Ecken verschmolzen, Vertices geschweißt und Nachbarschaften über gemeinsame Kanten
 * bestimmt. Sämtliche Rechnungen sind ganzzahlig; {@link #hash()} ist daher plattformunabhängig.
 */
public final class PolyMesh {

    /** Kennung „kein Vertex / kein Nachbar“. */
    public static final int NULL_INDEX = -1;

    private final int nvp;
    private final int[] verts;
    private final int[] polys;
    private final int[] regions;
    private final float[] bmin;
    private final float cs;
    private final float ch;

    /**
     * Baut das Polygon-Mesh.
     *
     * @param contours        Konturen
     * @param maxVertsPerPoly maximale Eckenzahl
     * @param bmin            Weltursprung der Zellkoordinaten
     * @param cs              Zellgröße
     * @param ch              Zellhöhe
     */
    public PolyMesh(ContourSet contours, int maxVertsPerPoly, float[] bmin, float cs, float ch) {
        this.nvp = maxVertsPerPoly;
        this.bmin = bmin.clone();
        this.cs = cs;
        this.ch = ch;
        IntBuffer vertBuf = new IntBuffer();
        Map<Long, int[]> vertexBuckets = new HashMap<>();
        List<int[]> polyList = new ArrayList<>();
        List<Integer> regionList = new ArrayList<>();
        for (int ci = 0; ci < contours.size(); ci++) {
            int[] cont = contours.contours().get(ci);
            int n = cont.length / 4;
            if (n < 3) {
                continue;
            }
            int[] indices = new int[n];
            for (int i = 0; i < n; i++) {
                indices[i] = i;
            }
            int[] tris = new int[(n - 2) * 3];
            int ntris = Math.abs(triangulate(n, cont, indices, tris));
            int[] remap = new int[n];
            for (int i = 0; i < n; i++) {
                remap[i] = addVertex(cont[i * 4], cont[i * 4 + 1], cont[i * 4 + 2], vertBuf, vertexBuckets);
            }
            List<int[]> local = new ArrayList<>();
            for (int t = 0; t < ntris; t++) {
                int a = remap[tris[t * 3]];
                int b = remap[tris[t * 3 + 1]];
                int c = remap[tris[t * 3 + 2]];
                if (a == b || b == c || a == c) {
                    continue;
                }
                int[] p = new int[nvp];
                Arrays.fill(p, NULL_INDEX);
                p[0] = a;
                p[1] = b;
                p[2] = c;
                local.add(p);
            }
            if (nvp > 3) {
                mergePolys(local, vertBuf.data);
            }
            for (int[] p : local) {
                polyList.add(p);
                regionList.add(contours.region(ci));
            }
        }
        this.verts = Arrays.copyOf(vertBuf.data, vertBuf.size);
        this.polys = new int[polyList.size() * nvp * 2];
        Arrays.fill(polys, NULL_INDEX);
        this.regions = new int[polyList.size()];
        for (int i = 0; i < polyList.size(); i++) {
            System.arraycopy(polyList.get(i), 0, polys, i * nvp * 2, nvp);
            regions[i] = regionList.get(i);
        }
        buildAdjacency();
    }

    /**
     * Anzahl der Vertices.
     *
     * @return Vertexanzahl
     */
    public int vertexCount() {
        return verts.length / 3;
    }

    /**
     * Anzahl der Polygone.
     *
     * @return Polygonanzahl
     */
    public int polygonCount() {
        return regions.length;
    }

    /**
     * Maximale Eckenzahl je Polygon.
     *
     * @return Eckenzahl
     */
    public int maxVertsPerPoly() {
        return nvp;
    }

    /**
     * Vertex-Indizes eines Polygons.
     *
     * @param poly Polygonindex
     * @return Indizes (ohne {@link #NULL_INDEX}-Auffüllung)
     */
    public int[] polygon(int poly) {
        int base = poly * nvp * 2;
        int n = countVerts(polys, base, nvp);
        return Arrays.copyOfRange(polys, base, base + n);
    }

    /**
     * Nachbarpolygone je Kante (Kante {@code k} verbindet Ecke {@code k} und {@code k + 1}).
     *
     * @param poly Polygonindex
     * @return Nachbarindizes oder {@link #NULL_INDEX}
     */
    public int[] neighbors(int poly) {
        int base = poly * nvp * 2;
        int n = countVerts(polys, base, nvp);
        return Arrays.copyOfRange(polys, base + nvp, base + nvp + n);
    }

    /**
     * Region eines Polygons.
     *
     * @param poly Polygonindex
     * @return Regions-ID
     */
    public int region(int poly) {
        return regions[poly];
    }

    /**
     * Ganzzahlige Zellkoordinaten eines Vertex.
     *
     * @param vertex Vertexindex
     * @return {@code (x, y, z)}
     */
    public int[] vertexCell(int vertex) {
        return Arrays.copyOfRange(verts, vertex * 3, vertex * 3 + 3);
    }

    /**
     * Weltkoordinaten eines Vertex.
     *
     * @param vertex Vertexindex
     * @return {@code (x, y, z)} in Metern
     */
    public float[] vertexWorld(int vertex) {
        return new float[] {
            bmin[0] + verts[vertex * 3] * cs,
            bmin[1] + verts[vertex * 3 + 1] * ch,
            bmin[2] + verts[vertex * 3 + 2] * cs
        };
    }

    /**
     * Prüft, ob alle Polygone strikt konvex und gegen den Uhrzeigersinn im Recast-Sinn orientiert sind.
     *
     * @return {@code true}, wenn alle Polygone konvex sind
     */
    public boolean allPolygonsConvex() {
        for (int p = 0; p < polygonCount(); p++) {
            int[] poly = polygon(p);
            int n = poly.length;
            for (int i = 0; i < n; i++) {
                int a = poly[i] * 3;
                int b = poly[(i + 1) % n] * 3;
                int c = poly[(i + 2) % n] * 3;
                if (!left(verts[a], verts[a + 2], verts[b], verts[b + 2], verts[c], verts[c + 2])) {
                    return false;
                }
            }
        }
        return true;
    }

    /**
     * Deterministischer 64-Bit-FNV-1a-Hash über Vertices, Polygone, Nachbarschaften und Regionen.
     *
     * @return Hash
     */
    public long hash() {
        long h = 0xCBF29CE484222325L;
        h = mix(h, nvp);
        h = mix(h, verts.length);
        for (int v : verts) {
            h = mix(h, v);
        }
        h = mix(h, polys.length);
        for (int v : polys) {
            h = mix(h, v);
        }
        for (int r : regions) {
            h = mix(h, r);
        }
        return h;
    }

    private static long mix(long h, int value) {
        for (int s = 0; s < 32; s += 8) {
            h ^= (value >>> s) & 0xFF;
            h *= 0x100000001B3L;
        }
        return h;
    }

    private static int addVertex(int x, int y, int z, IntBuffer buf, Map<Long, int[]> buckets) {
        long key = ((long) x << 32) | (z & 0xFFFFFFFFL);
        int[] bucket = buckets.get(key);
        if (bucket != null) {
            for (int idx : bucket) {
                if (Math.abs(buf.data[idx * 3 + 1] - y) <= 2) {
                    return idx;
                }
            }
        }
        int idx = buf.size / 3;
        buf.add(x);
        buf.add(y);
        buf.add(z);
        int[] grown = bucket == null ? new int[1] : Arrays.copyOf(bucket, bucket.length + 1);
        grown[grown.length - 1] = idx;
        buckets.put(key, grown);
        return idx;
    }

    private void mergePolys(List<int[]> list, int[] v) {
        while (true) {
            int bestValue = 0;
            int bestA = 0;
            int bestB = 0;
            int bestEa = 0;
            int bestEb = 0;
            int[] edges = new int[2];
            for (int j = 0; j < list.size() - 1; j++) {
                for (int k = j + 1; k < list.size(); k++) {
                    int value = mergeValue(list.get(j), list.get(k), v, edges);
                    if (value > bestValue) {
                        bestValue = value;
                        bestA = j;
                        bestB = k;
                        bestEa = edges[0];
                        bestEb = edges[1];
                    }
                }
            }
            if (bestValue <= 0) {
                return;
            }
            int[] pa = list.get(bestA);
            int[] pb = list.get(bestB);
            int na = countVerts(pa, 0, nvp);
            int nb = countVerts(pb, 0, nvp);
            int[] merged = new int[nvp];
            Arrays.fill(merged, NULL_INDEX);
            int n = 0;
            for (int i = 0; i < na - 1; i++) {
                merged[n++] = pa[(bestEa + 1 + i) % na];
            }
            for (int i = 0; i < nb - 1; i++) {
                merged[n++] = pb[(bestEb + 1 + i) % nb];
            }
            list.set(bestA, merged);
            int last = list.size() - 1;
            if (bestB != last) {
                list.set(bestB, list.get(last));
            }
            list.remove(last);
        }
    }

    private int mergeValue(int[] pa, int[] pb, int[] v, int[] edges) {
        int na = countVerts(pa, 0, nvp);
        int nb = countVerts(pb, 0, nvp);
        if (na + nb - 2 > nvp) {
            return -1;
        }
        int ea = -1;
        int eb = -1;
        for (int i = 0; i < na && ea < 0; i++) {
            int va0 = Math.min(pa[i], pa[(i + 1) % na]);
            int va1 = Math.max(pa[i], pa[(i + 1) % na]);
            for (int j = 0; j < nb; j++) {
                int vb0 = Math.min(pb[j], pb[(j + 1) % nb]);
                int vb1 = Math.max(pb[j], pb[(j + 1) % nb]);
                if (va0 == vb0 && va1 == vb1) {
                    ea = i;
                    eb = j;
                    break;
                }
            }
        }
        if (ea < 0) {
            return -1;
        }
        int a = pa[(ea + na - 1) % na];
        int b = pa[ea];
        int c = pb[(eb + 2) % nb];
        if (!uleft(v, a, b, c)) {
            return -1;
        }
        a = pb[(eb + nb - 1) % nb];
        b = pb[eb];
        c = pa[(ea + 2) % na];
        if (!uleft(v, a, b, c)) {
            return -1;
        }
        a = pa[ea];
        b = pa[(ea + 1) % na];
        int dx = v[a * 3] - v[b * 3];
        int dz = v[a * 3 + 2] - v[b * 3 + 2];
        edges[0] = ea;
        edges[1] = eb;
        return dx * dx + dz * dz;
    }

    private static boolean uleft(int[] v, int a, int b, int c) {
        return (long) (v[b * 3] - v[a * 3]) * (v[c * 3 + 2] - v[a * 3 + 2])
                - (long) (v[c * 3] - v[a * 3]) * (v[b * 3 + 2] - v[a * 3 + 2]) < 0;
    }

    private static int countVerts(int[] p, int base, int nvp) {
        for (int i = 0; i < nvp; i++) {
            if (p[base + i] == NULL_INDEX) {
                return i;
            }
        }
        return nvp;
    }

    private void buildAdjacency() {
        Map<Long, int[]> edges = new HashMap<>();
        int stride = nvp * 2;
        for (int p = 0; p < polygonCount(); p++) {
            int base = p * stride;
            int n = countVerts(polys, base, nvp);
            for (int j = 0; j < n; j++) {
                int v0 = polys[base + j];
                int v1 = polys[base + (j + 1) % n];
                long key = ((long) Math.min(v0, v1) << 32) | Math.max(v0, v1);
                int[] other = edges.get(key);
                if (other == null) {
                    edges.put(key, new int[] {p, j});
                } else if (other[0] != p && polys[other[0] * stride + nvp + other[1]] == NULL_INDEX) {
                    polys[base + nvp + j] = other[0];
                    polys[other[0] * stride + nvp + other[1]] = p;
                }
            }
        }
    }

    // ---- Ganzzahlige 2D-Geometrie (x/z-Ebene) ----

    static long area2(int ax, int az, int bx, int bz, int cx, int cz) {
        return (long) (bx - ax) * (cz - az) - (long) (cx - ax) * (bz - az);
    }

    static boolean left(int ax, int az, int bx, int bz, int cx, int cz) {
        return area2(ax, az, bx, bz, cx, cz) < 0;
    }

    static boolean leftOn(int ax, int az, int bx, int bz, int cx, int cz) {
        return area2(ax, az, bx, bz, cx, cz) <= 0;
    }

    private static boolean collinear(int ax, int az, int bx, int bz, int cx, int cz) {
        return area2(ax, az, bx, bz, cx, cz) == 0;
    }

    private static boolean intersectProp(int ax, int az, int bx, int bz, int cx, int cz, int dx, int dz) {
        if (collinear(ax, az, bx, bz, cx, cz) || collinear(ax, az, bx, bz, dx, dz)
                || collinear(cx, cz, dx, dz, ax, az) || collinear(cx, cz, dx, dz, bx, bz)) {
            return false;
        }
        return (left(ax, az, bx, bz, cx, cz) ^ left(ax, az, bx, bz, dx, dz))
                && (left(cx, cz, dx, dz, ax, az) ^ left(cx, cz, dx, dz, bx, bz));
    }

    private static boolean between(int ax, int az, int bx, int bz, int cx, int cz) {
        if (!collinear(ax, az, bx, bz, cx, cz)) {
            return false;
        }
        if (ax != bx) {
            return (ax <= cx && cx <= bx) || (ax >= cx && cx >= bx);
        }
        return (az <= cz && cz <= bz) || (az >= cz && cz >= bz);
    }

    static boolean intersect(int ax, int az, int bx, int bz, int cx, int cz, int dx, int dz) {
        return intersectProp(ax, az, bx, bz, cx, cz, dx, dz)
                || between(ax, az, bx, bz, cx, cz) || between(ax, az, bx, bz, dx, dz)
                || between(cx, cz, dx, dz, ax, az) || between(cx, cz, dx, dz, bx, bz);
    }

    private static final int MASK = 0x0FFFFFFF;
    private static final int FLAG = 0x80000000;

    private static int triangulate(int n, int[] v, int[] indices, int[] tris) {
        int ntris = 0;
        for (int i = 0; i < n; i++) {
            int i1 = next(i, n);
            int i2 = next(i1, n);
            if (diagonal(i, i2, n, v, indices, false)) {
                indices[i1] |= FLAG;
            }
        }
        while (n > 3) {
            int minLen = -1;
            int mini = -1;
            for (int i = 0; i < n; i++) {
                int i1 = next(i, n);
                if ((indices[i1] & FLAG) != 0) {
                    int p0 = (indices[i] & MASK) * 4;
                    int p2 = (indices[next(i1, n)] & MASK) * 4;
                    int dx = v[p2] - v[p0];
                    int dz = v[p2 + 2] - v[p0 + 2];
                    int len = dx * dx + dz * dz;
                    if (minLen < 0 || len < minLen) {
                        minLen = len;
                        mini = i;
                    }
                }
            }
            if (mini == -1) {
                for (int i = 0; i < n; i++) {
                    int i1 = next(i, n);
                    int i2 = next(i1, n);
                    if (diagonal(i, i2, n, v, indices, true)) {
                        int p0 = (indices[i] & MASK) * 4;
                        int p2 = (indices[i2] & MASK) * 4;
                        int dx = v[p2] - v[p0];
                        int dz = v[p2 + 2] - v[p0 + 2];
                        int len = dx * dx + dz * dz;
                        if (minLen < 0 || len < minLen) {
                            minLen = len;
                            mini = i;
                        }
                    }
                }
                if (mini == -1) {
                    return -ntris;
                }
            }
            int i = mini;
            int i1 = next(i, n);
            int i2 = next(i1, n);
            tris[ntris * 3] = indices[i] & MASK;
            tris[ntris * 3 + 1] = indices[i1] & MASK;
            tris[ntris * 3 + 2] = indices[i2] & MASK;
            ntris++;
            n--;
            for (int k = i1; k < n; k++) {
                indices[k] = indices[k + 1];
            }
            if (i1 >= n) {
                i1 = 0;
            }
            i = prev(i1, n);
            if (diagonal(prev(i, n), i1, n, v, indices, false)) {
                indices[i] |= FLAG;
            } else {
                indices[i] &= MASK;
            }
            if (diagonal(i, next(i1, n), n, v, indices, false)) {
                indices[i1] |= FLAG;
            } else {
                indices[i1] &= MASK;
            }
        }
        tris[ntris * 3] = indices[0] & MASK;
        tris[ntris * 3 + 1] = indices[1] & MASK;
        tris[ntris * 3 + 2] = indices[2] & MASK;
        return ntris + 1;
    }

    private static int next(int i, int n) {
        return i + 1 < n ? i + 1 : 0;
    }

    private static int prev(int i, int n) {
        return i - 1 >= 0 ? i - 1 : n - 1;
    }

    private static boolean diagonal(int i, int j, int n, int[] v, int[] idx, boolean loose) {
        return inCone(i, j, n, v, idx, loose) && diagonalie(i, j, n, v, idx, loose);
    }

    private static boolean inCone(int i, int j, int n, int[] v, int[] idx, boolean loose) {
        int pi = (idx[i] & MASK) * 4;
        int pj = (idx[j] & MASK) * 4;
        int pi1 = (idx[next(i, n)] & MASK) * 4;
        int pin1 = (idx[prev(i, n)] & MASK) * 4;
        if (leftOn(v[pin1], v[pin1 + 2], v[pi], v[pi + 2], v[pi1], v[pi1 + 2])) {
            if (loose) {
                return leftOn(v[pi], v[pi + 2], v[pj], v[pj + 2], v[pin1], v[pin1 + 2])
                        && leftOn(v[pj], v[pj + 2], v[pi], v[pi + 2], v[pi1], v[pi1 + 2]);
            }
            return left(v[pi], v[pi + 2], v[pj], v[pj + 2], v[pin1], v[pin1 + 2])
                    && left(v[pj], v[pj + 2], v[pi], v[pi + 2], v[pi1], v[pi1 + 2]);
        }
        return !(leftOn(v[pi], v[pi + 2], v[pj], v[pj + 2], v[pi1], v[pi1 + 2])
                && leftOn(v[pj], v[pj + 2], v[pi], v[pi + 2], v[pin1], v[pin1 + 2]));
    }

    private static boolean diagonalie(int i, int j, int n, int[] v, int[] idx, boolean loose) {
        int d0 = (idx[i] & MASK) * 4;
        int d1 = (idx[j] & MASK) * 4;
        for (int k = 0; k < n; k++) {
            int k1 = next(k, n);
            if (k == i || k1 == i || k == j || k1 == j) {
                continue;
            }
            int p0 = (idx[k] & MASK) * 4;
            int p1 = (idx[k1] & MASK) * 4;
            if (veq(v, d0, p0) || veq(v, d1, p0) || veq(v, d0, p1) || veq(v, d1, p1)) {
                continue;
            }
            boolean hit = loose
                    ? intersectProp(v[d0], v[d0 + 2], v[d1], v[d1 + 2], v[p0], v[p0 + 2], v[p1], v[p1 + 2])
                    : intersect(v[d0], v[d0 + 2], v[d1], v[d1 + 2], v[p0], v[p0 + 2], v[p1], v[p1 + 2]);
            if (hit) {
                return false;
            }
        }
        return true;
    }

    private static boolean veq(int[] v, int a, int b) {
        return v[a] == v[b] && v[a + 2] == v[b + 2];
    }

    /** Wachsender {@code int}-Puffer. */
    private static final class IntBuffer {
        int[] data = new int[3 * 1024];
        int size;

        void add(int value) {
            if (size == data.length) {
                data = Arrays.copyOf(data, data.length * 2);
            }
            data[size++] = value;
        }
    }
}
