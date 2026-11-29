package de.swfdtf.world;

import java.util.Arrays;

/**
 * Voxel-Heightfield der Recast-Pipeline ({@code #4424}): je Spalte {@code (x, z)} eine nach Höhe sortierte,
 * verkettete Liste massiver Spans {@code [smin, smax)} mit Flächenkennung. Dreiecke werden per Polygon-Clipping
 * exakt in die Zellen rasterisiert; danach entfernen Filter niedrige Hindernisse, Kanten und zu niedrige Durchgänge.
 */
public final class Heightfield {

    /** Flächenkennung „nicht begehbar“. */
    public static final int NULL_AREA = 0;
    /** Flächenkennung „begehbar“. */
    public static final int WALKABLE_AREA = 63;
    /** Größte darstellbare Span-Höhe. */
    public static final int MAX_HEIGHT = 0xFFFF;

    private final int width;
    private final int height;
    private final float[] bmin;
    private final float[] bmax;
    private final float cs;
    private final float ch;
    private final int[] head;
    private int[] smin = new int[1024];
    private int[] smax = new int[1024];
    private int[] area = new int[1024];
    private int[] next = new int[1024];
    private int spanCount;
    private int freeList = -1;

    /**
     * Erzeugt ein leeres Heightfield.
     *
     * @param width  Zellen in x
     * @param height Zellen in z
     * @param bmin   minimale Weltkoordinate (x, y, z)
     * @param bmax   maximale Weltkoordinate (x, y, z)
     * @param cs     Zellgröße
     * @param ch     Zellhöhe
     */
    public Heightfield(int width, int height, float[] bmin, float[] bmax, float cs, float ch) {
        this.width = width;
        this.height = height;
        this.bmin = bmin.clone();
        this.bmax = bmax.clone();
        this.cs = cs;
        this.ch = ch;
        this.head = new int[width * height];
        Arrays.fill(head, -1);
    }

    /**
     * Zellen in x.
     *
     * @return Breite
     */
    public int width() {
        return width;
    }

    /**
     * Zellen in z.
     *
     * @return Tiefe
     */
    public int height() {
        return height;
    }

    /**
     * Anzahl belegter Spans.
     *
     * @return Spananzahl
     */
    public int spanCount() {
        int n = 0;
        for (int h : head) {
            for (int s = h; s >= 0; s = next[s]) {
                n++;
            }
        }
        return n;
    }

    int head(int column) {
        return head[column];
    }

    int next(int span) {
        return next[span];
    }

    int smin(int span) {
        return smin[span];
    }

    int smax(int span) {
        return smax[span];
    }

    int area(int span) {
        return area[span];
    }

    float[] bmin() {
        return bmin;
    }

    float cellSize() {
        return cs;
    }

    float cellHeight() {
        return ch;
    }

    /**
     * Fügt einen Span ein und verschmilzt überlappende Spans derselben Spalte.
     *
     * @param x            Spalte x
     * @param z            Spalte z
     * @param spanMin      Unterkante
     * @param spanMax      Oberkante
     * @param spanArea     Flächenkennung
     * @param flagMergeThr Toleranz, innerhalb derer die Flächenkennung der Oberkante übernommen wird
     */
    public void addSpan(int x, int z, int spanMin, int spanMax, int spanArea, int flagMergeThr) {
        int column = x + z * width;
        int newMin = spanMin;
        int newMax = spanMax;
        int newArea = spanArea;
        int prev = -1;
        int cur = head[column];
        while (cur >= 0) {
            if (smin[cur] > newMax) {
                break;
            } else if (smax[cur] < newMin) {
                prev = cur;
                cur = next[cur];
            } else {
                if (smin[cur] < newMin) {
                    newMin = smin[cur];
                }
                if (smax[cur] > newMax) {
                    newMax = smax[cur];
                }
                if (Math.abs(newMax - smax[cur]) <= flagMergeThr) {
                    newArea = Math.max(newArea, area[cur]);
                }
                int nxt = next[cur];
                free(cur);
                if (prev >= 0) {
                    next[prev] = nxt;
                } else {
                    head[column] = nxt;
                }
                cur = nxt;
            }
        }
        int s = allocate();
        smin[s] = newMin;
        smax[s] = newMax;
        area[s] = newArea;
        if (prev >= 0) {
            next[s] = next[prev];
            next[prev] = s;
        } else {
            next[s] = head[column];
            head[column] = s;
        }
    }

    private int allocate() {
        if (freeList >= 0) {
            int s = freeList;
            freeList = next[s];
            return s;
        }
        if (spanCount == smin.length) {
            int n = spanCount * 2;
            smin = Arrays.copyOf(smin, n);
            smax = Arrays.copyOf(smax, n);
            area = Arrays.copyOf(area, n);
            next = Arrays.copyOf(next, n);
        }
        return spanCount++;
    }

    private void free(int s) {
        next[s] = freeList;
        freeList = s;
    }

    /**
     * Rasterisiert Dreiecke; Dreiecke mit Normalen-y über {@code cos(walkableSlope)} werden begehbar markiert.
     *
     * @param verts            Vertices (x, y, z)
     * @param tris             Dreiecksindizes
     * @param walkableSlopeDeg maximale Neigung in Grad
     * @param flagMergeThr     Stufenhöhe in Zellen (Flächenübernahme beim Verschmelzen)
     */
    public void rasterizeTriangles(float[] verts, int[] tris, float walkableSlopeDeg, int flagMergeThr) {
        float walkableThr = (float) StrictMath.cos(StrictMath.toRadians(walkableSlopeDeg));
        float[][] bufs = new float[4][7 * 3];
        float[] d = new float[12];
        for (int t = 0; t + 2 < tris.length; t += 3) {
            int a = tris[t] * 3;
            int b = tris[t + 1] * 3;
            int c = tris[t + 2] * 3;
            float e0x = verts[b] - verts[a];
            float e0y = verts[b + 1] - verts[a + 1];
            float e0z = verts[b + 2] - verts[a + 2];
            float e1x = verts[c] - verts[a];
            float e1y = verts[c + 1] - verts[a + 1];
            float e1z = verts[c + 2] - verts[a + 2];
            float nx = e0y * e1z - e0z * e1y;
            float ny = e0z * e1x - e0x * e1z;
            float nz = e0x * e1y - e0y * e1x;
            float len = (float) Math.sqrt(nx * nx + ny * ny + nz * nz);
            int triArea = len > 0 && ny / len > walkableThr ? WALKABLE_AREA : NULL_AREA;
            rasterizeTriangle(verts, a, b, c, triArea, flagMergeThr, bufs, d);
        }
    }

    private void rasterizeTriangle(float[] v, int a, int b, int c, int triArea, int flagMergeThr, float[][] bufs,
                                   float[] d) {
        float minX = Math.min(v[a], Math.min(v[b], v[c]));
        float minY = Math.min(v[a + 1], Math.min(v[b + 1], v[c + 1]));
        float minZ = Math.min(v[a + 2], Math.min(v[b + 2], v[c + 2]));
        float maxX = Math.max(v[a], Math.max(v[b], v[c]));
        float maxY = Math.max(v[a + 1], Math.max(v[b + 1], v[c + 1]));
        float maxZ = Math.max(v[a + 2], Math.max(v[b + 2], v[c + 2]));
        if (minX > bmax[0] || maxX < bmin[0] || minY > bmax[1] || maxY < bmin[1]
                || minZ > bmax[2] || maxZ < bmin[2]) {
            return;
        }
        float ics = 1.0f / cs;
        float ich = 1.0f / ch;
        float by = bmax[1] - bmin[1];
        int z0 = Math.max(-1, Math.min(height - 1, (int) ((minZ - bmin[2]) * ics)));
        int z1 = Math.max(0, Math.min(height - 1, (int) ((maxZ - bmin[2]) * ics)));
        float[] in = bufs[0];
        float[] inRow = bufs[1];
        float[] p1 = bufs[2];
        float[] p2 = bufs[3];
        System.arraycopy(v, a, in, 0, 3);
        System.arraycopy(v, b, in, 3, 3);
        System.arraycopy(v, c, in, 6, 3);
        int nvIn = 3;
        for (int z = z0; z <= z1; z++) {
            float cz = bmin[2] + z * cs;
            long counts = dividePoly(in, nvIn, inRow, p1, cz + cs, 2, d);
            int nvRow = (int) (counts >>> 32);
            nvIn = (int) counts;
            float[] swap = in;
            in = p1;
            p1 = swap;
            if (nvRow < 3 || z < 0) {
                continue;
            }
            float rowMinX = inRow[0];
            float rowMaxX = inRow[0];
            for (int i = 1; i < nvRow; i++) {
                rowMinX = Math.min(rowMinX, inRow[i * 3]);
                rowMaxX = Math.max(rowMaxX, inRow[i * 3]);
            }
            int x0 = (int) ((rowMinX - bmin[0]) * ics);
            int x1 = (int) ((rowMaxX - bmin[0]) * ics);
            if (x1 < 0 || x0 >= width) {
                continue;
            }
            x0 = Math.max(-1, Math.min(width - 1, x0));
            x1 = Math.max(0, Math.min(width - 1, x1));
            int nv2 = nvRow;
            for (int x = x0; x <= x1; x++) {
                float cx = bmin[0] + x * cs;
                long cc = dividePoly(inRow, nv2, p1, p2, cx + cs, 0, d);
                int nv = (int) (cc >>> 32);
                nv2 = (int) cc;
                float[] sw = inRow;
                inRow = p2;
                p2 = sw;
                if (nv < 3 || x < 0) {
                    continue;
                }
                float spanMin = p1[1];
                float spanMax = p1[1];
                for (int i = 1; i < nv; i++) {
                    spanMin = Math.min(spanMin, p1[i * 3 + 1]);
                    spanMax = Math.max(spanMax, p1[i * 3 + 1]);
                }
                spanMin -= bmin[1];
                spanMax -= bmin[1];
                if (spanMax < 0.0f || spanMin > by) {
                    continue;
                }
                spanMin = Math.max(0.0f, spanMin);
                spanMax = Math.min(by, spanMax);
                int isMin = Math.max(0, Math.min(MAX_HEIGHT, (int) Math.floor(spanMin * ich)));
                int isMax = Math.max(isMin + 1, Math.min(MAX_HEIGHT, (int) Math.ceil(spanMax * ich)));
                addSpan(x, z, isMin, isMax, triArea, flagMergeThr);
            }
        }
        bufs[0] = in;
        bufs[1] = inRow;
        bufs[2] = p1;
        bufs[3] = p2;
    }

    /**
     * Teilt ein konvexes Polygon an der Ebene {@code coord = split}; liefert (Anzahl unten &lt;&lt; 32) | Anzahl oben.
     */
    private static long dividePoly(float[] in, int n, float[] out1, float[] out2, float split, int axis, float[] d) {
        for (int i = 0; i < n; i++) {
            d[i] = split - in[i * 3 + axis];
        }
        int m = 0;
        int k = 0;
        for (int i = 0, j = n - 1; i < n; j = i, i++) {
            boolean ina = d[j] >= 0;
            boolean inb = d[i] >= 0;
            if (ina != inb) {
                float s = d[j] / (d[j] - d[i]);
                for (int q = 0; q < 3; q++) {
                    float val = in[j * 3 + q] + (in[i * 3 + q] - in[j * 3 + q]) * s;
                    out1[m * 3 + q] = val;
                    out2[k * 3 + q] = val;
                }
                m++;
                k++;
                if (d[i] > 0) {
                    System.arraycopy(in, i * 3, out1, m * 3, 3);
                    m++;
                } else if (d[i] < 0) {
                    System.arraycopy(in, i * 3, out2, k * 3, 3);
                    k++;
                }
            } else {
                if (d[i] >= 0) {
                    System.arraycopy(in, i * 3, out1, m * 3, 3);
                    m++;
                    if (d[i] != 0) {
                        continue;
                    }
                }
                System.arraycopy(in, i * 3, out2, k * 3, 3);
                k++;
            }
        }
        return ((long) m << 32) | k;
    }

    /**
     * Macht nicht begehbare Spans begehbar, wenn sie höchstens {@code walkableClimb} über einem begehbaren Span
     * darunter liegen (Bordsteine, Stufen).
     *
     * @param walkableClimb Stufenhöhe in Zellen
     */
    public void filterLowHangingWalkableObstacles(int walkableClimb) {
        for (int col = 0; col < head.length; col++) {
            boolean prevWalkable = false;
            int prevArea = NULL_AREA;
            int prevMax = 0;
            for (int s = head[col]; s >= 0; s = next[s]) {
                boolean walkable = area[s] != NULL_AREA;
                if (!walkable && prevWalkable && Math.abs(smax[s] - prevMax) <= walkableClimb) {
                    area[s] = prevArea;
                }
                prevWalkable = walkable;
                prevArea = area[s];
                prevMax = smax[s];
            }
        }
    }

    /**
     * Entfernt begehbare Spans an Abbruchkanten und an zu steilen Übergängen.
     *
     * @param walkableHeight Durchgangshöhe in Zellen
     * @param walkableClimb  Stufenhöhe in Zellen
     */
    public void filterLedgeSpans(int walkableHeight, int walkableClimb) {
        int[] dxs = {-1, 0, 1, 0};
        int[] dzs = {0, 1, 0, -1};
        for (int z = 0; z < height; z++) {
            for (int x = 0; x < width; x++) {
                for (int s = head[x + z * width]; s >= 0; s = next[s]) {
                    if (area[s] == NULL_AREA) {
                        continue;
                    }
                    int bot = smax[s];
                    int top = next[s] >= 0 ? smin[next[s]] : MAX_HEIGHT;
                    int minh = MAX_HEIGHT;
                    int asmin = smax[s];
                    int asmax = smax[s];
                    for (int dir = 0; dir < 4; dir++) {
                        int nx = x + dxs[dir];
                        int nz = z + dzs[dir];
                        if (nx < 0 || nz < 0 || nx >= width || nz >= height) {
                            minh = Math.min(minh, -walkableClimb - bot);
                            continue;
                        }
                        int ns = head[nx + nz * width];
                        int nbot = -walkableClimb;
                        int ntop = ns >= 0 ? smin[ns] : MAX_HEIGHT;
                        if (Math.min(top, ntop) - Math.max(bot, nbot) > walkableHeight) {
                            minh = Math.min(minh, nbot - bot);
                        }
                        for (; ns >= 0; ns = next[ns]) {
                            nbot = smax[ns];
                            ntop = next[ns] >= 0 ? smin[next[ns]] : MAX_HEIGHT;
                            if (Math.min(top, ntop) - Math.max(bot, nbot) > walkableHeight) {
                                minh = Math.min(minh, nbot - bot);
                                if (Math.abs(nbot - bot) <= walkableClimb) {
                                    asmin = Math.min(asmin, nbot);
                                    asmax = Math.max(asmax, nbot);
                                }
                            }
                        }
                    }
                    if (minh < -walkableClimb || asmax - asmin > walkableClimb) {
                        area[s] = NULL_AREA;
                    }
                }
            }
        }
    }

    /**
     * Entfernt begehbare Spans mit zu geringer Durchgangshöhe.
     *
     * @param walkableHeight Durchgangshöhe in Zellen
     */
    public void filterWalkableLowHeightSpans(int walkableHeight) {
        for (int col = 0; col < head.length; col++) {
            for (int s = head[col]; s >= 0; s = next[s]) {
                int bot = smax[s];
                int top = next[s] >= 0 ? smin[next[s]] : MAX_HEIGHT;
                if (top - bot <= walkableHeight) {
                    area[s] = NULL_AREA;
                }
            }
        }
    }
}
