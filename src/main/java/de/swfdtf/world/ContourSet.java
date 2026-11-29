package de.swfdtf.world;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Regionskonturen der Recast-Pipeline ({@code #4424}): je Region wird der Rand Zelle für Zelle abgelaufen, per
 * Douglas-Peucker vereinfacht, an zu langen Wandkanten unterteilt und Löcher werden über eine schnittfreie Diagonale
 * in die Außenkontur eingefügt. Alle Koordinaten sind ganzzahlige Zellkoordinaten {@code (x, y, z, flags)}.
 */
public final class ContourSet {

    /** Maske der Nachbarregions-ID in einem Konturpunkt. */
    static final int REG_MASK = 0xFFFF;
    /** Flag: Kante grenzt an eine andere Flächenkennung. */
    static final int AREA_BORDER = 0x20000;

    private final List<int[]> contours = new ArrayList<>();
    private final List<Integer> contourRegions = new ArrayList<>();

    /**
     * Baut die Konturen aller Regionen.
     *
     * @param chf             kompaktes Heightfield mit Regionen
     * @param maxError        maximale Abweichung der Vereinfachung in Zellen
     * @param maxEdgeLength   maximale Wandkantenlänge in Zellen (0 = unbegrenzt)
     */
    public ContourSet(CompactHeightfield chf, float maxError, int maxEdgeLength) {
        int w = chf.width();
        int hgt = chf.height();
        int[] flags = new int[chf.spanCount()];
        for (int z = 0; z < hgt; z++) {
            for (int x = 0; x < w; x++) {
                int c = x + z * w;
                for (int i = chf.cellIndex(c), e = i + chf.cellCount(c); i < e; i++) {
                    int reg = chf.region(i);
                    if (reg == 0) {
                        continue;
                    }
                    int res = 0;
                    for (int dir = 0; dir < 4; dir++) {
                        int r = 0;
                        if (chf.con(i, dir) != CompactHeightfield.NOT_CONNECTED) {
                            r = chf.region(chf.neighbor(x, z, i, dir));
                        }
                        if (r == reg) {
                            res |= 1 << dir;
                        }
                    }
                    flags[i] = res ^ 0xF;
                }
            }
        }
        List<List<int[]>> byRegion = new ArrayList<>();
        for (int r = 0; r <= chf.regionCount(); r++) {
            byRegion.add(new ArrayList<>());
        }
        IntList raw = new IntList();
        IntList simplified = new IntList();
        for (int z = 0; z < hgt; z++) {
            for (int x = 0; x < w; x++) {
                int c = x + z * w;
                for (int i = chf.cellIndex(c), e = i + chf.cellCount(c); i < e; i++) {
                    if (flags[i] == 0 || flags[i] == 0xF) {
                        flags[i] = 0;
                        continue;
                    }
                    int reg = chf.region(i);
                    if (reg == 0) {
                        continue;
                    }
                    raw.size = 0;
                    simplified.size = 0;
                    walkContour(chf, x, z, i, flags, raw);
                    simplifyContour(raw, simplified, maxError, maxEdgeLength);
                    removeDegenerateSegments(simplified);
                    if (simplified.size / 4 >= 3) {
                        byRegion.get(reg).add(Arrays.copyOf(simplified.data, simplified.size));
                    }
                }
            }
        }
        for (int r = 1; r < byRegion.size(); r++) {
            List<int[]> list = byRegion.get(r);
            if (list.isEmpty()) {
                continue;
            }
            int[] outline = null;
            List<int[]> holes = new ArrayList<>();
            for (int[] cont : list) {
                if (area2(cont) < 0) {
                    holes.add(cont);
                } else if (outline == null || area2(cont) > area2(outline)) {
                    if (outline != null) {
                        contours.add(outline);
                        contourRegions.add(r);
                    }
                    outline = cont;
                } else {
                    contours.add(cont);
                    contourRegions.add(r);
                }
            }
            if (outline == null) {
                continue;
            }
            outline = mergeHoles(outline, holes);
            contours.add(outline);
            contourRegions.add(r);
        }
    }

    /**
     * Anzahl der Konturen.
     *
     * @return Konturanzahl
     */
    public int size() {
        return contours.size();
    }

    /**
     * Kopie der Konturpunkte {@code (x, y, z, flags)}.
     *
     * @param index Konturindex
     * @return Punkte
     */
    public int[] contour(int index) {
        return contours.get(index).clone();
    }

    /**
     * Region einer Kontur.
     *
     * @param index Konturindex
     * @return Regions-ID
     */
    public int region(int index) {
        return contourRegions.get(index);
    }

    List<int[]> contours() {
        return Collections.unmodifiableList(contours);
    }

    private static void walkContour(CompactHeightfield chf, int x, int z, int i, int[] flags, IntList points) {
        int dir = 0;
        while ((flags[i] & (1 << dir)) == 0) {
            dir++;
        }
        int startDir = dir;
        int startI = i;
        int area = chf.area(i);
        int iter = 0;
        while (++iter < 400_000) {
            if ((flags[i] & (1 << dir)) != 0) {
                int px = x;
                int py = cornerHeight(chf, x, z, i, dir);
                int pz = z;
                switch (dir) {
                    case 0 -> pz++;
                    case 1 -> {
                        px++;
                        pz++;
                    }
                    case 2 -> px++;
                    default -> {
                    }
                }
                int r = 0;
                if (chf.con(i, dir) != CompactHeightfield.NOT_CONNECTED) {
                    int ai = chf.neighbor(x, z, i, dir);
                    r = chf.region(ai);
                    if (area != chf.area(ai)) {
                        r |= AREA_BORDER;
                    }
                }
                points.add4(px, py, pz, r);
                flags[i] &= ~(1 << dir);
                dir = (dir + 1) & 3;
            } else {
                if (chf.con(i, dir) == CompactHeightfield.NOT_CONNECTED) {
                    return;
                }
                int ni = chf.neighbor(x, z, i, dir);
                x += CompactHeightfield.dx(dir);
                z += CompactHeightfield.dz(dir);
                i = ni;
                dir = (dir + 3) & 3;
            }
            if (startI == i && startDir == dir) {
                break;
            }
        }
    }

    private static int cornerHeight(CompactHeightfield chf, int x, int z, int i, int dir) {
        int ch = chf.spanY(i);
        int dirp = (dir + 1) & 3;
        if (chf.con(i, dir) != CompactHeightfield.NOT_CONNECTED) {
            int ax = x + CompactHeightfield.dx(dir);
            int az = z + CompactHeightfield.dz(dir);
            int ai = chf.neighbor(x, z, i, dir);
            ch = Math.max(ch, chf.spanY(ai));
            if (chf.con(ai, dirp) != CompactHeightfield.NOT_CONNECTED) {
                ch = Math.max(ch, chf.spanY(chf.neighbor(ax, az, ai, dirp)));
            }
        }
        if (chf.con(i, dirp) != CompactHeightfield.NOT_CONNECTED) {
            int ax = x + CompactHeightfield.dx(dirp);
            int az = z + CompactHeightfield.dz(dirp);
            int ai = chf.neighbor(x, z, i, dirp);
            ch = Math.max(ch, chf.spanY(ai));
            if (chf.con(ai, dir) != CompactHeightfield.NOT_CONNECTED) {
                ch = Math.max(ch, chf.spanY(chf.neighbor(ax, az, ai, dir)));
            }
        }
        return ch;
    }

    private static void simplifyContour(IntList points, IntList simplified, float maxError, int maxEdgeLen) {
        int pn = points.size / 4;
        int[] p = points.data;
        boolean hasConnections = false;
        for (int i = 0; i < pn; i++) {
            if ((p[i * 4 + 3] & REG_MASK) != 0) {
                hasConnections = true;
                break;
            }
        }
        if (hasConnections) {
            for (int i = 0; i < pn; i++) {
                int ii = (i + 1) % pn;
                boolean differentRegs = (p[i * 4 + 3] & REG_MASK) != (p[ii * 4 + 3] & REG_MASK);
                boolean areaBorders = (p[i * 4 + 3] & AREA_BORDER) != (p[ii * 4 + 3] & AREA_BORDER);
                if (differentRegs || areaBorders) {
                    simplified.add4(p[i * 4], p[i * 4 + 1], p[i * 4 + 2], i);
                }
            }
        }
        if (simplified.size == 0) {
            int ll = 0;
            int ur = 0;
            for (int i = 1; i < pn; i++) {
                int x = p[i * 4];
                int z = p[i * 4 + 2];
                if (x < p[ll * 4] || (x == p[ll * 4] && z < p[ll * 4 + 2])) {
                    ll = i;
                }
                if (x > p[ur * 4] || (x == p[ur * 4] && z > p[ur * 4 + 2])) {
                    ur = i;
                }
            }
            simplified.add4(p[ll * 4], p[ll * 4 + 1], p[ll * 4 + 2], ll);
            simplified.add4(p[ur * 4], p[ur * 4 + 1], p[ur * 4 + 2], ur);
        }
        float maxErrSq = maxError * maxError;
        int i = 0;
        while (i < simplified.size / 4) {
            int ii = (i + 1) % (simplified.size / 4);
            int ax = simplified.data[i * 4];
            int az = simplified.data[i * 4 + 2];
            int ai = simplified.data[i * 4 + 3];
            int bx = simplified.data[ii * 4];
            int bz = simplified.data[ii * 4 + 2];
            int bi = simplified.data[ii * 4 + 3];
            float maxd = 0;
            int maxi = -1;
            int ci;
            int cinc;
            int endi;
            if (bx > ax || (bx == ax && bz > az)) {
                cinc = 1;
                ci = (ai + cinc) % pn;
                endi = bi;
            } else {
                cinc = pn - 1;
                ci = (bi + cinc) % pn;
                endi = ai;
                int t = ax;
                ax = bx;
                bx = t;
                t = az;
                az = bz;
                bz = t;
            }
            if ((p[ci * 4 + 3] & REG_MASK) == 0 || (p[ci * 4 + 3] & AREA_BORDER) != 0) {
                while (ci != endi) {
                    float d = distPtSegSq(p[ci * 4], p[ci * 4 + 2], ax, az, bx, bz);
                    if (d > maxd) {
                        maxd = d;
                        maxi = ci;
                    }
                    ci = (ci + cinc) % pn;
                }
            }
            if (maxi != -1 && maxd > maxErrSq) {
                simplified.insert4(i + 1, p[maxi * 4], p[maxi * 4 + 1], p[maxi * 4 + 2], maxi);
            } else {
                i++;
            }
        }
        if (maxEdgeLen > 0) {
            i = 0;
            while (i < simplified.size / 4) {
                int n = simplified.size / 4;
                int ii = (i + 1) % n;
                int ax = simplified.data[i * 4];
                int az = simplified.data[i * 4 + 2];
                int ai = simplified.data[i * 4 + 3];
                int bx = simplified.data[ii * 4];
                int bz = simplified.data[ii * 4 + 2];
                int bi = simplified.data[ii * 4 + 3];
                int maxi = -1;
                int ci = (ai + 1) % pn;
                boolean tess = (p[ci * 4 + 3] & REG_MASK) == 0;
                if (tess) {
                    int dx = bx - ax;
                    int dz = bz - az;
                    if (dx * dx + dz * dz > maxEdgeLen * maxEdgeLen) {
                        int segs = bi < ai ? bi + pn - ai : bi - ai;
                        if (segs > 1) {
                            maxi = (bx > ax || (bx == ax && bz > az)) ? (ai + segs / 2) % pn
                                    : (ai + (segs + 1) / 2) % pn;
                        }
                    }
                }
                if (maxi != -1) {
                    simplified.insert4(i + 1, p[maxi * 4], p[maxi * 4 + 1], p[maxi * 4 + 2], maxi);
                } else {
                    i++;
                }
            }
        }
        int n = simplified.size / 4;
        for (int k = 0; k < n; k++) {
            int ai = (simplified.data[k * 4 + 3] + 1) % pn;
            simplified.data[k * 4 + 3] = p[ai * 4 + 3] & (REG_MASK | AREA_BORDER);
        }
    }

    private static float distPtSegSq(int x, int z, int px, int pz, int qx, int qz) {
        float pqx = qx - px;
        float pqz = qz - pz;
        float dx = x - px;
        float dz = z - pz;
        float d = pqx * pqx + pqz * pqz;
        float t = pqx * dx + pqz * dz;
        if (d > 0) {
            t /= d;
        }
        t = Math.max(0f, Math.min(1f, t));
        dx = px + t * pqx - x;
        dz = pz + t * pqz - z;
        return dx * dx + dz * dz;
    }

    private static void removeDegenerateSegments(IntList s) {
        int i = 0;
        while (i < s.size / 4 && s.size / 4 > 0) {
            int ni = (i + 1) % (s.size / 4);
            if (ni != i && s.data[i * 4] == s.data[ni * 4] && s.data[i * 4 + 2] == s.data[ni * 4 + 2]) {
                s.remove4(ni);
            } else {
                i++;
            }
        }
    }

    static long area2(int[] c) {
        long area = 0;
        int n = c.length / 4;
        for (int i = 0, j = n - 1; i < n; j = i++) {
            area += (long) c[i * 4] * c[j * 4 + 2] - (long) c[j * 4] * c[i * 4 + 2];
        }
        return area;
    }

    private static int[] mergeHoles(int[] outline, List<int[]> holes) {
        List<int[]> pending = new ArrayList<>(holes);
        pending.sort((a, b) -> {
            int la = leftmost(a);
            int lb = leftmost(b);
            int cmp = Integer.compare(a[la * 4], b[lb * 4]);
            return cmp != 0 ? cmp : Integer.compare(a[la * 4 + 2], b[lb * 4 + 2]);
        });
        int[] result = outline;
        for (int h = 0; h < pending.size(); h++) {
            int[] hole = pending.get(h);
            int nh = hole.length / 4;
            int start = leftmost(hole);
            int bestA = -1;
            int bestB = -1;
            for (int k = 0; k < nh && bestA < 0; k++) {
                int hb = (start + k) % nh;
                int hx = hole[hb * 4];
                int hz = hole[hb * 4 + 2];
                int na = result.length / 4;
                long bestDist = Long.MAX_VALUE;
                for (int a = 0; a < na; a++) {
                    if (!inCone(result, a, hx, hz)) {
                        continue;
                    }
                    long dx = result[a * 4] - hx;
                    long dz = result[a * 4 + 2] - hz;
                    long d = dx * dx + dz * dz;
                    if (d >= bestDist) {
                        continue;
                    }
                    boolean clear = !intersectsContour(result, a, hx, hz, result[a * 4], result[a * 4 + 2]);
                    for (int o = h; o < pending.size() && clear; o++) {
                        clear = !intersectsContour(pending.get(o), o == h ? hb : -1, hx, hz,
                                result[a * 4], result[a * 4 + 2]);
                    }
                    if (clear) {
                        bestDist = d;
                        bestA = a;
                        bestB = hb;
                    }
                }
            }
            if (bestA < 0) {
                continue;
            }
            int na = result.length / 4;
            int[] merged = new int[(na + nh + 2) * 4];
            int o = 0;
            for (int i = 0; i <= na; i++) {
                System.arraycopy(result, ((bestA + i) % na) * 4, merged, o, 4);
                o += 4;
            }
            for (int i = 0; i <= nh; i++) {
                System.arraycopy(hole, ((bestB + i) % nh) * 4, merged, o, 4);
                o += 4;
            }
            result = merged;
        }
        return result;
    }

    private static int leftmost(int[] c) {
        int best = 0;
        for (int i = 1; i < c.length / 4; i++) {
            if (c[i * 4] < c[best * 4] || (c[i * 4] == c[best * 4] && c[i * 4 + 2] < c[best * 4 + 2])) {
                best = i;
            }
        }
        return best;
    }

    private static boolean inCone(int[] c, int i, int px, int pz) {
        int n = c.length / 4;
        int i1 = (i + 1) % n;
        int i0 = (i + n - 1) % n;
        int ax = c[i * 4];
        int az = c[i * 4 + 2];
        if (PolyMesh.leftOn(c[i0 * 4], c[i0 * 4 + 2], ax, az, c[i1 * 4], c[i1 * 4 + 2])) {
            return PolyMesh.left(ax, az, px, pz, c[i0 * 4], c[i0 * 4 + 2])
                    && PolyMesh.left(px, pz, ax, az, c[i1 * 4], c[i1 * 4 + 2]);
        }
        return !(PolyMesh.leftOn(ax, az, px, pz, c[i1 * 4], c[i1 * 4 + 2])
                && PolyMesh.leftOn(px, pz, ax, az, c[i0 * 4], c[i0 * 4 + 2]));
    }

    private static boolean intersectsContour(int[] c, int skip, int ax, int az, int bx, int bz) {
        int n = c.length / 4;
        for (int k = 0; k < n; k++) {
            int k1 = (k + 1) % n;
            if (k == skip || k1 == skip) {
                continue;
            }
            int px = c[k * 4];
            int pz = c[k * 4 + 2];
            int qx = c[k1 * 4];
            int qz = c[k1 * 4 + 2];
            if ((ax == px && az == pz) || (bx == px && bz == pz) || (ax == qx && az == qz)
                    || (bx == qx && bz == qz)) {
                continue;
            }
            if (PolyMesh.intersect(ax, az, bx, bz, px, pz, qx, qz)) {
                return true;
            }
        }
        return false;
    }

    /** Wachsende {@code int}-Liste mit Viererblöcken. */
    private static final class IntList {
        int[] data = new int[256];
        int size;

        void add4(int a, int b, int c, int d) {
            insert4(size / 4, a, b, c, d);
        }

        void insert4(int index, int a, int b, int c, int d) {
            if (size + 4 > data.length) {
                data = Arrays.copyOf(data, data.length * 2);
            }
            int pos = index * 4;
            System.arraycopy(data, pos, data, pos + 4, size - pos);
            data[pos] = a;
            data[pos + 1] = b;
            data[pos + 2] = c;
            data[pos + 3] = d;
            size += 4;
        }

        void remove4(int index) {
            int pos = index * 4;
            System.arraycopy(data, pos + 4, data, pos, size - pos - 4);
            size -= 4;
        }
    }
}
