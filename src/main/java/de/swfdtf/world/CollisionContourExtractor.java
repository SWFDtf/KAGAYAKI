package de.swfdtf.world;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.IntPredicate;

/**
 * Extrahiert geschlossene 2D-Kollisionskonturen aus soliden Tile-Chunks und vereinfacht sie ({@code #3832}).
 *
 * <p><b>Marching Squares:</b> Die Abtastung läuft über das Eckgitter der Kacheln – jede Gitterzelle sind die vier
 * Kacheln um einen Gitterpunkt. Je Zelle ergeben sich aus dem 4-Bit-Fall die gerichteten Randsegmente (Feststoff liegt
 * links der Laufrichtung); an Sattelzellen (zwei diagonale Feststoff-Kacheln) werden die Konturen so gepaart, dass
 * diagonal berührende Blöcke getrennte Polygone bleiben. Die Segmente verlaufen exakt entlang der Kachelkanten, die
 * Kontur weicht also nicht von der Kachelgrenze ab. Die Segmentketten werden zu geschlossenen Schleifen verbunden,
 * kollineare Punkte entfernt und anschließend per Douglas-Peucker mit Toleranz {@code epsilon} vereinfacht.</p>
 *
 * <p>Koordinaten sind in Tile-Einheiten: Die Kachel {@code (x, y)} belegt das Quadrat {@code [x, x+1] × [y, y+1]}.
 * Äußere Konturen haben positive, Löcher negative vorzeichenbehaftete Fläche (Feststoff links, Y-Achse beliebig).</p>
 *
 * <p>Die Klasse ist zustandslos und thread-sicher.</p>
 */
public final class CollisionContourExtractor {

    /**
     * Geschlossenes Kollisionspolygon.
     *
     * @param xy           Eckpunkte als {@code x0, y0, x1, y1, ...} (nicht wiederholt geschlossen)
     * @param hole         {@code true} bei einem Loch (negative Fläche)
     * @param maxDeviation größter Abstand der Rohkontur-Punkte von der vereinfachten Kontur (Tile-Einheiten)
     */
    public record Polygon(double[] xy, boolean hole, double maxDeviation) {

        /**
         * Anzahl der Eckpunkte.
         *
         * @return Eckpunkte
         */
        public int vertexCount() {
            return xy.length / 2;
        }

        /**
         * Vorzeichenbehaftete Fläche (Shoelace).
         *
         * @return Fläche in Tile-Einheiten²
         */
        public double signedArea() {
            double sum = 0.0;
            int n = vertexCount();
            for (int i = 0; i < n; i++) {
                int j = (i + 1) % n;
                sum += xy[2 * i] * xy[2 * j + 1] - xy[2 * j] * xy[2 * i + 1];
            }
            return sum * 0.5;
        }
    }

    private static final int[] DX = {1, 0, -1, 0};
    private static final int[] DY = {0, 1, 0, -1};

    private CollisionContourExtractor() {
    }

    /**
     * Extrahiert die Konturen eines Rasterbereichs; Kacheln außerhalb gelten als leer.
     *
     * @param originX Linke Kachelspalte des Bereichs
     * @param originY Obere Kachelzeile des Bereichs
     * @param width   Breite in Kacheln
     * @param height  Höhe in Kacheln
     * @param solid   Solidtest in absoluten Kachelkoordinaten
     * @param epsilon Douglas-Peucker-Toleranz in Tile-Einheiten (nicht negativ)
     * @return Polygone in Tile-Einheiten (absolute Koordinaten), deterministisch sortiert
     * @throws IllegalArgumentException bei negativer Größe oder Toleranz
     */
    public static List<Polygon> extract(int originX, int originY, int width, int height, SolidTest solid,
            double epsilon) {
        if (width < 0 || height < 0 || !(epsilon >= 0.0)) {
            throw new IllegalArgumentException("Größe und Toleranz dürfen nicht negativ sein");
        }
        boolean[] grid = new boolean[width * height];
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                grid[y * width + x] = solid.isSolid(originX + x, originY + y);
            }
        }
        return trace(grid, width, height, originX, originY, epsilon);
    }

    /**
     * Extrahiert die Konturen eines {@link TileChunk16x16}-Bereichs einer Ebene.
     *
     * @param layer   Tilemap-Ebene
     * @param chunkX  Chunk-Spalte
     * @param chunkY  Chunk-Zeile
     * @param solidId Prädikat auf Tile-IDs ({@code true} = solide)
     * @param epsilon Douglas-Peucker-Toleranz in Tile-Einheiten
     * @return Polygone in absoluten Kachelkoordinaten der Ebene
     */
    public static List<Polygon> extractChunk(TileLayer layer, int chunkX, int chunkY, IntPredicate solidId,
            double epsilon) {
        return extract(chunkX * TileChunk16x16.SIZE, chunkY * TileChunk16x16.SIZE, TileChunk16x16.SIZE,
                TileChunk16x16.SIZE,
                (x, y) -> x >= 0 && y >= 0 && x < layer.width() && y < layer.height()
                        && solidId.test(layer.tileId(x, y)),
                epsilon);
    }

    /** Solidtest einer Kachel. */
    @FunctionalInterface
    public interface SolidTest {
        /**
         * Prüft eine Kachel.
         *
         * @param x Kachelspalte
         * @param y Kachelzeile
         * @return {@code true}, wenn die Kachel solide ist
         */
        boolean isSolid(int x, int y);
    }

    private static boolean at(boolean[] grid, int w, int h, int x, int y) {
        return x >= 0 && y >= 0 && x < w && y < h && grid[y * w + x];
    }

    private static int vertexKey(int vx, int vy, int w) {
        return (vy + 1) * (w + 3) + (vx + 1);
    }

    /**
     * Marching Squares über alle Eckpunkte: Der 4-Bit-Fall der umliegenden Kacheln liefert die gerichteten
     * Einheitskanten, die am Eckpunkt beginnen; danach werden sie zu Schleifen verkettet.
     */
    private static List<Polygon> trace(boolean[] grid, int w, int h, int ox, int oy, double epsilon) {
        // Kante = (Startpunkt, Richtung 0..3 = +x, +y, -x, -y), Feststoff links der Laufrichtung (Cartesian).
        Map<Integer, int[]> outgoing = new HashMap<>();
        for (int vy = 0; vy <= h; vy++) {
            for (int vx = 0; vx <= w; vx++) {
                boolean tl = at(grid, w, h, vx - 1, vy - 1);
                boolean tr = at(grid, w, h, vx, vy - 1);
                boolean bl = at(grid, w, h, vx - 1, vy);
                boolean br = at(grid, w, h, vx, vy);
                int[] list = new int[4];
                int n = 0;
                if (br && !tr) {
                    list[n++] = 0;
                }
                if (bl && !br) {
                    list[n++] = 1;
                }
                if (tl && !bl) {
                    list[n++] = 2;
                }
                if (tr && !tl) {
                    list[n++] = 3;
                }
                if (n > 0) {
                    outgoing.put(vertexKey(vx, vy, w), Arrays.copyOf(list, n));
                }
            }
        }
        List<Polygon> result = new ArrayList<>();
        Set<Long> used = new HashSet<>();
        for (int vy = 0; vy <= h; vy++) {
            for (int vx = 0; vx <= w; vx++) {
                int[] list = outgoing.get(vertexKey(vx, vy, w));
                if (list == null) {
                    continue;
                }
                for (int d : list) {
                    if (!used.contains(edgeId(vx, vy, d))) {
                        result.add(simplify(followLoop(outgoing, used, vx, vy, d, w), ox, oy, epsilon));
                    }
                }
            }
        }
        return result;
    }

    private static long edgeId(int vx, int vy, int dir) {
        return (((long) vx << 32 | (vy & 0x3FFF_FFFFL)) << 2) | dir;
    }

    /** Folgt den Kanten bis zum Start; am Sattel wird die Linkskurve gewählt (trennt diagonale Blöcke). */
    private static List<int[]> followLoop(Map<Integer, int[]> outgoing, Set<Long> used, int startX, int startY,
            int startDir, int w) {
        List<int[]> points = new ArrayList<>();
        int x = startX;
        int y = startY;
        int dir = startDir;
        do {
            used.add(edgeId(x, y, dir));
            points.add(new int[] {x, y});
            x += DX[dir];
            y += DY[dir];
            int[] next = outgoing.get(vertexKey(x, y, w));
            int chosen = next[0];
            if (next.length > 1) {
                int left = (dir + 1) & 3;
                for (int candidate : next) {
                    if (candidate == left) {
                        chosen = left;
                    }
                }
            }
            dir = chosen;
        } while (x != startX || y != startY || dir != startDir);
        return points;
    }

    private static Polygon simplify(List<int[]> loop, int ox, int oy, double epsilon) {
        int n = loop.size();
        double[] px = new double[n];
        double[] py = new double[n];
        for (int i = 0; i < n; i++) {
            px[i] = loop.get(i)[0] + ox;
            py[i] = loop.get(i)[1] + oy;
        }
        // Kollineare Punkte entfernen, damit die Anker des Douglas-Peucker echte Ecken sind.
        List<double[]> corners = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            int prev = (i + n - 1) % n;
            int next = (i + 1) % n;
            double cross = (px[i] - px[prev]) * (py[next] - py[i]) - (py[i] - py[prev]) * (px[next] - px[i]);
            if (cross != 0.0) {
                corners.add(new double[] {px[i], py[i]});
            }
        }
        double[] cx = new double[corners.size()];
        double[] cy = new double[corners.size()];
        for (int i = 0; i < cx.length; i++) {
            cx[i] = corners.get(i)[0];
            cy[i] = corners.get(i)[1];
        }
        boolean[] keep = douglasPeuckerClosed(cx, cy, epsilon);
        int kept = 0;
        for (boolean k : keep) {
            kept += k ? 1 : 0;
        }
        double[] xy = new double[kept * 2];
        int o = 0;
        for (int i = 0; i < cx.length; i++) {
            if (keep[i]) {
                xy[o++] = cx[i];
                xy[o++] = cy[i];
            }
        }
        double deviation = 0.0;
        for (int i = 0; i < n; i++) {
            deviation = Math.max(deviation, distanceToPolygon(px[i], py[i], xy));
        }
        double area = 0.0;
        for (int i = 0; i < kept; i++) {
            int j = (i + 1) % kept;
            area += xy[2 * i] * xy[2 * j + 1] - xy[2 * j] * xy[2 * i + 1];
        }
        return new Polygon(xy, area < 0.0, deviation);
    }

    /** Douglas-Peucker auf einer geschlossenen Schleife: Anker sind Punkt 0 und der von ihm entfernteste Punkt. */
    private static boolean[] douglasPeuckerClosed(double[] x, double[] y, double epsilon) {
        int n = x.length;
        boolean[] keep = new boolean[n];
        if (n <= 3) {
            Arrays.fill(keep, true);
            return keep;
        }
        int far = 0;
        double best = -1.0;
        for (int i = 1; i < n; i++) {
            double d = (x[i] - x[0]) * (x[i] - x[0]) + (y[i] - y[0]) * (y[i] - y[0]);
            if (d > best) {
                best = d;
                far = i;
            }
        }
        keep[0] = true;
        keep[far] = true;
        simplifyRange(x, y, 0, far, epsilon, keep, n);
        simplifyRange(x, y, far, n, epsilon, keep, n);
        return keep;
    }

    private static void simplifyRange(double[] x, double[] y, int from, int to, double epsilon, boolean[] keep,
            int n) {
        int a = from % n;
        int b = to % n;
        double worst = -1.0;
        int index = -1;
        for (int i = from + 1; i < to; i++) {
            int k = i % n;
            double d = distanceToSegment(x[k], y[k], x[a], y[a], x[b], y[b]);
            if (d > worst) {
                worst = d;
                index = i;
            }
        }
        if (index >= 0 && worst > epsilon) {
            keep[index % n] = true;
            simplifyRange(x, y, from, index, epsilon, keep, n);
            simplifyRange(x, y, index, to, epsilon, keep, n);
        }
    }

    private static double distanceToPolygon(double px, double py, double[] xy) {
        int n = xy.length / 2;
        double best = Double.POSITIVE_INFINITY;
        for (int i = 0; i < n; i++) {
            int j = (i + 1) % n;
            best = Math.min(best, distanceToSegment(px, py, xy[2 * i], xy[2 * i + 1], xy[2 * j], xy[2 * j + 1]));
        }
        return best;
    }

    private static double distanceToSegment(double px, double py, double ax, double ay, double bx, double by) {
        double dx = bx - ax;
        double dy = by - ay;
        double len2 = dx * dx + dy * dy;
        double t = len2 == 0.0 ? 0.0 : Math.max(0.0, Math.min(1.0, ((px - ax) * dx + (py - ay) * dy) / len2));
        double ex = ax + t * dx - px;
        double ey = ay + t * dy - py;
        return Math.sqrt(ex * ex + ey * ey);
    }
}
