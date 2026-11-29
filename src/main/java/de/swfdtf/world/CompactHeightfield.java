package de.swfdtf.world;

import java.util.Arrays;

/**
 * Kompaktes Heightfield der Recast-Pipeline ({@code #4424}): nur die begehbaren Oberflächen (offene Spans) mit
 * 4-Nachbarschaftsverbindungen, Erosion um den Agentenradius, Distanzfeld zur Kante und Watershed-Regionen.
 */
public final class CompactHeightfield {

    /** Kennung „nicht verbunden“ einer Richtung. */
    public static final int NOT_CONNECTED = 0x3F;
    private static final int MAX_LAYERS = NOT_CONNECTED - 1;
    private static final int[] DX = {-1, 0, 1, 0};
    private static final int[] DZ = {0, 1, 0, -1};

    private final int width;
    private final int height;
    private final int spanCount;
    private final int walkableHeight;
    private final int walkableClimb;
    private final int[] cellIndex;
    private final int[] cellCount;
    private final int[] y;
    private final int[] h;
    private final int[] con;
    private final int[] areas;
    private final int[] regions;
    private int[] dist;
    private int maxDistance;
    private int maxRegions;

    /**
     * Baut das kompakte Heightfield aus allen begehbaren Spans.
     *
     * @param hf             gefiltertes Heightfield
     * @param walkableHeight Durchgangshöhe in Zellen
     * @param walkableClimb  Stufenhöhe in Zellen
     */
    public CompactHeightfield(Heightfield hf, int walkableHeight, int walkableClimb) {
        this.width = hf.width();
        this.height = hf.height();
        this.walkableHeight = walkableHeight;
        this.walkableClimb = walkableClimb;
        int columns = width * height;
        int count = 0;
        for (int c = 0; c < columns; c++) {
            for (int s = hf.head(c); s >= 0; s = hf.next(s)) {
                if (hf.area(s) != Heightfield.NULL_AREA) {
                    count++;
                }
            }
        }
        this.spanCount = count;
        cellIndex = new int[columns];
        cellCount = new int[columns];
        y = new int[count];
        h = new int[count];
        con = new int[count];
        areas = new int[count];
        regions = new int[count];
        int idx = 0;
        for (int c = 0; c < columns; c++) {
            cellIndex[c] = idx;
            for (int s = hf.head(c); s >= 0; s = hf.next(s)) {
                if (hf.area(s) == Heightfield.NULL_AREA) {
                    continue;
                }
                int bot = hf.smax(s);
                int top = hf.next(s) >= 0 ? hf.smin(hf.next(s)) : Heightfield.MAX_HEIGHT;
                y[idx] = Math.max(0, Math.min(0xFFFF, bot));
                h[idx] = Math.max(0, Math.min(0xFF, top - bot));
                areas[idx] = hf.area(s);
                idx++;
                cellCount[c]++;
            }
        }
        for (int z = 0; z < height; z++) {
            for (int x = 0; x < width; x++) {
                int c = x + z * width;
                for (int i = cellIndex[c], e = i + cellCount[c]; i < e; i++) {
                    int connections = 0;
                    for (int dir = 0; dir < 4; dir++) {
                        int link = NOT_CONNECTED;
                        int nx = x + DX[dir];
                        int nz = z + DZ[dir];
                        if (nx >= 0 && nz >= 0 && nx < width && nz < height) {
                            int nc = nx + nz * width;
                            for (int k = cellIndex[nc], ke = k + cellCount[nc]; k < ke; k++) {
                                int bot = Math.max(y[i], y[k]);
                                int top = Math.min(y[i] + h[i], y[k] + h[k]);
                                if (top - bot >= walkableHeight && Math.abs(y[k] - y[i]) <= walkableClimb) {
                                    int layer = k - cellIndex[nc];
                                    if (layer < MAX_LAYERS) {
                                        link = layer;
                                    }
                                    break;
                                }
                            }
                        }
                        connections |= link << (dir * 6);
                    }
                    con[i] = connections;
                }
            }
        }
    }

    /**
     * Anzahl der offenen Spans.
     *
     * @return Spananzahl
     */
    public int spanCount() {
        return spanCount;
    }

    /**
     * Größter Wert des Distanzfelds.
     *
     * @return maximale Distanz
     */
    public int maxDistance() {
        return maxDistance;
    }

    /**
     * Anzahl vergebener Regionen (IDs {@code 1..maxRegions}).
     *
     * @return Regionsanzahl
     */
    public int regionCount() {
        return maxRegions;
    }

    int width() {
        return width;
    }

    int height() {
        return height;
    }

    int cellIndex(int column) {
        return cellIndex[column];
    }

    int cellCount(int column) {
        return cellCount[column];
    }

    int spanY(int span) {
        return y[span];
    }

    int area(int span) {
        return areas[span];
    }

    int region(int span) {
        return regions[span];
    }

    int con(int span, int dir) {
        return (con[span] >>> (dir * 6)) & 0x3F;
    }

    int neighbor(int x, int z, int span, int dir) {
        return cellIndex[(x + DX[dir]) + (z + DZ[dir]) * width] + con(span, dir);
    }

    static int dx(int dir) {
        return DX[dir];
    }

    static int dz(int dir) {
        return DZ[dir];
    }

    /**
     * Entfernt begehbare Fläche näher als {@code radius} Zellen an Kanten (Chamfer-Distanz 2/3).
     *
     * @param radius Agentenradius in Zellen
     */
    public void erodeWalkableArea(int radius) {
        int[] d = new int[spanCount];
        Arrays.fill(d, 0xFF);
        for (int z = 0; z < height; z++) {
            for (int x = 0; x < width; x++) {
                int c = x + z * width;
                for (int i = cellIndex[c], e = i + cellCount[c]; i < e; i++) {
                    if (areas[i] == Heightfield.NULL_AREA) {
                        d[i] = 0;
                        continue;
                    }
                    int nc = 0;
                    for (int dir = 0; dir < 4; dir++) {
                        if (con(i, dir) != NOT_CONNECTED
                                && areas[neighbor(x, z, i, dir)] != Heightfield.NULL_AREA) {
                            nc++;
                        }
                    }
                    if (nc != 4) {
                        d[i] = 0;
                    }
                }
            }
        }
        chamfer(d, 0xFF);
        int thr = radius * 2;
        for (int i = 0; i < spanCount; i++) {
            if (d[i] < thr) {
                areas[i] = Heightfield.NULL_AREA;
            }
        }
    }

    private void chamfer(int[] d, int cap) {
        for (int z = 0; z < height; z++) {
            for (int x = 0; x < width; x++) {
                int c = x + z * width;
                for (int i = cellIndex[c], e = i + cellCount[c]; i < e; i++) {
                    if (con(i, 0) != NOT_CONNECTED) {
                        int ai = neighbor(x, z, i, 0);
                        d[i] = Math.min(d[i], Math.min(d[ai] + 2, cap));
                        if (con(ai, 3) != NOT_CONNECTED) {
                            int aai = neighbor(x - 1, z, ai, 3);
                            d[i] = Math.min(d[i], Math.min(d[aai] + 3, cap));
                        }
                    }
                    if (con(i, 3) != NOT_CONNECTED) {
                        int ai = neighbor(x, z, i, 3);
                        d[i] = Math.min(d[i], Math.min(d[ai] + 2, cap));
                        if (con(ai, 2) != NOT_CONNECTED) {
                            int aai = neighbor(x, z - 1, ai, 2);
                            d[i] = Math.min(d[i], Math.min(d[aai] + 3, cap));
                        }
                    }
                }
            }
        }
        for (int z = height - 1; z >= 0; z--) {
            for (int x = width - 1; x >= 0; x--) {
                int c = x + z * width;
                for (int i = cellIndex[c], e = i + cellCount[c]; i < e; i++) {
                    if (con(i, 2) != NOT_CONNECTED) {
                        int ai = neighbor(x, z, i, 2);
                        d[i] = Math.min(d[i], Math.min(d[ai] + 2, cap));
                        if (con(ai, 1) != NOT_CONNECTED) {
                            int aai = neighbor(x + 1, z, ai, 1);
                            d[i] = Math.min(d[i], Math.min(d[aai] + 3, cap));
                        }
                    }
                    if (con(i, 1) != NOT_CONNECTED) {
                        int ai = neighbor(x, z, i, 1);
                        d[i] = Math.min(d[i], Math.min(d[ai] + 2, cap));
                        if (con(ai, 0) != NOT_CONNECTED) {
                            int aai = neighbor(x, z + 1, ai, 0);
                            d[i] = Math.min(d[i], Math.min(d[aai] + 3, cap));
                        }
                    }
                }
            }
        }
    }

    /**
     * Berechnet das Distanzfeld zur nächsten Flächengrenze und glättet es mit einem 3×3-Boxfilter.
     */
    public void buildDistanceField() {
        int[] src = new int[spanCount];
        Arrays.fill(src, 0xFFFF);
        for (int z = 0; z < height; z++) {
            for (int x = 0; x < width; x++) {
                int c = x + z * width;
                for (int i = cellIndex[c], e = i + cellCount[c]; i < e; i++) {
                    int nc = 0;
                    for (int dir = 0; dir < 4; dir++) {
                        if (con(i, dir) != NOT_CONNECTED && areas[neighbor(x, z, i, dir)] == areas[i]) {
                            nc++;
                        }
                    }
                    if (nc != 4) {
                        src[i] = 0;
                    }
                }
            }
        }
        chamfer(src, 0xFFFF);
        int max = 0;
        for (int v : src) {
            max = Math.max(max, v);
        }
        maxDistance = max;
        int[] dst = new int[spanCount];
        int thr = 2;
        for (int z = 0; z < height; z++) {
            for (int x = 0; x < width; x++) {
                int c = x + z * width;
                for (int i = cellIndex[c], e = i + cellCount[c]; i < e; i++) {
                    int cd = src[i];
                    if (cd <= thr) {
                        dst[i] = cd;
                        continue;
                    }
                    int sum = cd;
                    for (int dir = 0; dir < 4; dir++) {
                        if (con(i, dir) != NOT_CONNECTED) {
                            int ai = neighbor(x, z, i, dir);
                            sum += src[ai];
                            int dir2 = (dir + 1) & 3;
                            if (con(ai, dir2) != NOT_CONNECTED) {
                                sum += src[neighbor(x + DX[dir], z + DZ[dir], ai, dir2)];
                            } else {
                                sum += cd;
                            }
                        } else {
                            sum += cd * 2;
                        }
                    }
                    dst[i] = (sum + 5) / 9;
                }
            }
        }
        dist = dst;
    }

    /**
     * Partitioniert die begehbare Fläche per Watershed über das Distanzfeld in Regionen, entfernt Regionen kleiner
     * {@code minRegionArea} und nummeriert die übrigen lückenlos in Entstehungsreihenfolge.
     *
     * @param minRegionArea minimale Regionsgröße in Spans
     */
    public void buildRegions(int minRegionArea) {
        if (dist == null) {
            buildDistanceField();
        }
        int[] srcDist = new int[spanCount];
        int[] reg = regions;
        Arrays.fill(reg, 0);
        final int stacks = 8;
        IntStack[] lvlStacks = new IntStack[stacks];
        for (int i = 0; i < stacks; i++) {
            lvlStacks[i] = new IntStack();
        }
        IntStack stack = new IntStack();
        IntStack dirty = new IntStack();
        int regionId = 1;
        int level = (maxDistance + 1) & ~1;
        int sId = -1;
        while (level > 0) {
            level = level >= 2 ? level - 2 : 0;
            sId = (sId + 1) & (stacks - 1);
            if (sId == 0) {
                sortCellsByLevel(level, reg, lvlStacks);
            } else {
                IntStack src = lvlStacks[sId - 1];
                IntStack dst = lvlStacks[sId];
                for (int j = 0; j < src.size; j += 3) {
                    int i = src.data[j + 2];
                    if (i >= 0 && reg[i] == 0) {
                        dst.push3(src.data[j], src.data[j + 1], i);
                    }
                }
            }
            expandRegions(8, level, reg, srcDist, lvlStacks[sId], false, dirty);
            IntStack ls = lvlStacks[sId];
            for (int j = 0; j < ls.size; j += 3) {
                int i = ls.data[j + 2];
                if (i >= 0 && reg[i] == 0 && floodRegion(ls.data[j], ls.data[j + 1], i, level, regionId, reg,
                        srcDist, stack)) {
                    regionId++;
                }
            }
        }
        expandRegions(64, 0, reg, srcDist, stack, true, dirty);
        int[] area = new int[regionId];
        for (int i = 0; i < spanCount; i++) {
            area[reg[i]]++;
        }
        int[] remap = new int[regionId];
        int next = 0;
        for (int r = 1; r < regionId; r++) {
            remap[r] = area[r] >= minRegionArea ? ++next : 0;
        }
        for (int i = 0; i < spanCount; i++) {
            reg[i] = remap[reg[i]];
        }
        maxRegions = next;
    }

    private void sortCellsByLevel(int startLevel, int[] reg, IntStack[] lvlStacks) {
        int start = startLevel >> 1;
        for (IntStack s : lvlStacks) {
            s.size = 0;
        }
        for (int z = 0; z < height; z++) {
            for (int x = 0; x < width; x++) {
                int c = x + z * width;
                for (int i = cellIndex[c], e = i + cellCount[c]; i < e; i++) {
                    if (areas[i] == Heightfield.NULL_AREA || reg[i] != 0) {
                        continue;
                    }
                    int sid = start - (dist[i] >> 1);
                    if (sid >= lvlStacks.length) {
                        continue;
                    }
                    lvlStacks[Math.max(0, sid)].push3(x, z, i);
                }
            }
        }
    }

    private void expandRegions(int maxIter, int level, int[] reg, int[] srcDist, IntStack stack, boolean fill,
                               IntStack dirty) {
        if (fill) {
            stack.size = 0;
            for (int z = 0; z < height; z++) {
                for (int x = 0; x < width; x++) {
                    int c = x + z * width;
                    for (int i = cellIndex[c], e = i + cellCount[c]; i < e; i++) {
                        if (dist[i] >= level && reg[i] == 0 && areas[i] != Heightfield.NULL_AREA) {
                            stack.push3(x, z, i);
                        }
                    }
                }
            }
        } else {
            for (int j = 0; j < stack.size; j += 3) {
                int i = stack.data[j + 2];
                if (i >= 0 && reg[i] != 0) {
                    stack.data[j + 2] = -1;
                }
            }
        }
        int iter = 0;
        while (stack.size > 0) {
            int failed = 0;
            dirty.size = 0;
            for (int j = 0; j < stack.size; j += 3) {
                int x = stack.data[j];
                int z = stack.data[j + 1];
                int i = stack.data[j + 2];
                if (i < 0) {
                    failed++;
                    continue;
                }
                int r = reg[i];
                int d2 = 0xFFFF;
                for (int dir = 0; dir < 4; dir++) {
                    if (con(i, dir) == NOT_CONNECTED) {
                        continue;
                    }
                    int ai = neighbor(x, z, i, dir);
                    if (areas[ai] != areas[i]) {
                        continue;
                    }
                    if (reg[ai] > 0 && srcDist[ai] + 2 < d2) {
                        r = reg[ai];
                        d2 = srcDist[ai] + 2;
                    }
                }
                if (r != 0) {
                    stack.data[j + 2] = -1;
                    dirty.push3(i, r, d2);
                } else {
                    failed++;
                }
            }
            for (int j = 0; j < dirty.size; j += 3) {
                reg[dirty.data[j]] = dirty.data[j + 1];
                srcDist[dirty.data[j]] = dirty.data[j + 2];
            }
            if (failed * 3 == stack.size) {
                break;
            }
            if (level > 0 && ++iter >= maxIter) {
                break;
            }
        }
    }

    private boolean floodRegion(int x, int z, int i, int level, int r, int[] reg, int[] srcDist, IntStack stack) {
        int area = areas[i];
        stack.size = 0;
        stack.push3(x, z, i);
        reg[i] = r;
        srcDist[i] = 0;
        int lev = level >= 2 ? level - 2 : 0;
        int count = 0;
        while (stack.size > 0) {
            stack.size -= 3;
            int cx = stack.data[stack.size];
            int cz = stack.data[stack.size + 1];
            int ci = stack.data[stack.size + 2];
            int ar = 0;
            for (int dir = 0; dir < 4 && ar == 0; dir++) {
                if (con(ci, dir) == NOT_CONNECTED) {
                    continue;
                }
                int ai = neighbor(cx, cz, ci, dir);
                if (areas[ai] != area) {
                    continue;
                }
                int nr = reg[ai];
                if (nr != 0 && nr != r) {
                    ar = nr;
                    break;
                }
                int dir2 = (dir + 1) & 3;
                if (con(ai, dir2) != NOT_CONNECTED) {
                    int ai2 = neighbor(cx + DX[dir], cz + DZ[dir], ai, dir2);
                    if (areas[ai2] != area) {
                        continue;
                    }
                    int nr2 = reg[ai2];
                    if (nr2 != 0 && nr2 != r) {
                        ar = nr2;
                    }
                }
            }
            if (ar != 0) {
                reg[ci] = 0;
                continue;
            }
            count++;
            for (int dir = 0; dir < 4; dir++) {
                if (con(ci, dir) == NOT_CONNECTED) {
                    continue;
                }
                int ai = neighbor(cx, cz, ci, dir);
                if (areas[ai] != area) {
                    continue;
                }
                if (dist[ai] >= lev && reg[ai] == 0) {
                    reg[ai] = r;
                    srcDist[ai] = 0;
                    stack.push3(cx + DX[dir], cz + DZ[dir], ai);
                }
            }
        }
        return count > 0;
    }

    /** Wachsender {@code int}-Stapel mit Tripel-Einträgen. */
    private static final class IntStack {
        int[] data = new int[192];
        int size;

        void push3(int a, int b, int c) {
            if (size + 3 > data.length) {
                data = Arrays.copyOf(data, data.length * 2);
            }
            data[size] = a;
            data[size + 1] = b;
            data[size + 2] = c;
            size += 3;
        }
    }
}
