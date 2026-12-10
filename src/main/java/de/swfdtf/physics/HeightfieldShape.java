package de.swfdtf.physics;

import de.swfdtf.math.Vec3;

/**
 * Speichereffizienter Höhenfeld-Kollider über einem regulären 2D-Raster ({@code #3645}).
 *
 * <p>Gespeichert wird je Rasterpunkt nur ein {@code float} (4 Byte); X/Z ergeben sich aus dem Index und
 * {@link #cellSize()}. Jede Zelle wird in zwei Dreiecke geteilt (Diagonale {@code (x, z) → (x+1, z+1)}):
 * Dreieck {@code 2·Zelle} = {@code (v00, v01, v11)}, Dreieck {@code 2·Zelle+1} = {@code (v00, v11, v10)}. Nachbarn
 * entstehen rein arithmetisch, die AABB-Abfrage berechnet den Zellbereich direkt und verwirft Zellen anhand ihrer
 * Höhenspanne. Der lokale Ursprung liegt an der Minimalecke des Rasters; die Höhe steht in der Y-Achse.</p>
 *
 * <p>Optional werden Kontaktnormalen geglättet: Die Normalen der Rasterpunkte (zentrale Differenzen, ohne
 * Speicherbedarf) werden baryzentrisch über das Dreieck interpoliert; dadurch ändert sich die Normale beim Überrollen
 * von Kanten stetig.</p>
 */
public final class HeightfieldShape extends TerrainShape {

    private final int columns;
    private final int rows;
    private final double cellSize;
    private final float[] heights;
    private final boolean smoothNormals;
    private final Aabb bounds;
    private HoleCells holes;

    /**
     * Zellmaske für Löcher ({@code #3839}): Zellen, in denen das Gelände nicht existiert (Höhleneingänge, Tunnel).
     */
    @FunctionalInterface
    public interface HoleCells {

        /**
         * Ob eine Zelle ein Loch ist.
         *
         * @param cellX Zellspalte ({@code 0 .. columns - 2})
         * @param cellZ Zellzeile ({@code 0 .. rows - 2})
         * @return {@code true}, wenn die Zelle kollisionsfrei ist
         */
        boolean isHole(int cellX, int cellZ);
    }

    /**
     * Erzeugt ein Höhenfeld.
     *
     * @param columns       Rasterpunkte in X (mindestens 2)
     * @param rows          Rasterpunkte in Z (mindestens 2)
     * @param cellSize      Kantenlänge einer Zelle in Metern
     * @param heights       Höhen zeilenweise ({@code z * columns + x}), wird kopiert
     * @param smoothNormals {@code true} = geglättete Kontaktnormalen
     */
    public HeightfieldShape(int columns, int rows, double cellSize, float[] heights, boolean smoothNormals) {
        if (columns < 2 || rows < 2) {
            throw new IllegalArgumentException("a heightfield needs at least 2x2 samples");
        }
        if (!(cellSize > 0.0)) {
            throw new IllegalArgumentException("cellSize must be positive");
        }
        if (heights.length != columns * rows) {
            throw new IllegalArgumentException("heights.length must equal columns * rows");
        }
        this.columns = columns;
        this.rows = rows;
        this.cellSize = cellSize;
        this.heights = heights.clone();
        this.smoothNormals = smoothNormals;
        double min = Double.MAX_VALUE;
        double max = -Double.MAX_VALUE;
        for (float h : this.heights) {
            min = Math.min(min, h);
            max = Math.max(max, h);
        }
        this.bounds = new Aabb(0, min, 0, (columns - 1) * cellSize, max, (rows - 1) * cellSize);
    }

    /**
     * Setzt die Lochmaske: Dreiecke in Loch-Zellen werden von {@link #query}, {@link #heightAt} und der
     * Kantennachbarschaft ({@link #neighbor}) ausgelassen, sodass Strahlen, Kamera, Licht-Sichtlinien und
     * Charakter-Collider ungehindert hindurchgehen, die Nachbarzellen aber unverändert tragen.
     *
     * @param holes Maske oder {@code null} für ein geschlossenes Gelände
     */
    public void setHoleCells(HoleCells holes) {
        this.holes = holes;
    }

    private boolean hole(int cellX, int cellZ) {
        return holes != null && holes.isHole(cellX, cellZ);
    }

    /**
     * Rasterpunkte in X.
     *
     * @return Spaltenzahl
     */
    public int columns() {
        return columns;
    }

    /**
     * Rasterpunkte in Z.
     *
     * @return Zeilenzahl
     */
    public int rows() {
        return rows;
    }

    /**
     * Zellgröße.
     *
     * @return Kantenlänge in Metern
     */
    public double cellSize() {
        return cellSize;
    }

    /**
     * Speicher der Höhendaten je Rasterpunkt.
     *
     * @return Bytes pro Vertex (4)
     */
    public double bytesPerVertex() {
        return (double) heights.length * Float.BYTES / (columns * rows);
    }

    private float height(int x, int z) {
        return heights[z * columns + x];
    }

    @Override
    public Aabb localBounds() {
        return bounds;
    }

    @Override
    public int triangleCount() {
        return 2 * (columns - 1) * (rows - 1);
    }

    @Override
    public Vec3 vertex(int triangle, int corner) {
        int cell = triangle >> 1;
        int cx = cell % (columns - 1);
        int cz = cell / (columns - 1);
        int dx;
        int dz;
        if ((triangle & 1) == 0) {
            dx = corner == 2 ? 1 : 0;
            dz = corner == 0 ? 0 : 1;
        } else {
            dx = corner == 0 ? 0 : 1;
            dz = corner == 1 ? 1 : 0;
        }
        return new Vec3((cx + dx) * cellSize, height(cx + dx, cz + dz), (cz + dz) * cellSize);
    }

    @Override
    public int neighbor(int triangle, int edge) {
        int nb = rawNeighbor(triangle, edge);
        if (nb < 0 || holes == null) {
            return nb;
        }
        int w = columns - 1;
        int cell = nb >> 1;
        return hole(cell % w, cell / w) ? -1 : nb;
    }

    private int rawNeighbor(int triangle, int edge) {
        int cell = triangle >> 1;
        int w = columns - 1;
        int cx = cell % w;
        int cz = cell / w;
        if ((triangle & 1) == 0) {
            return switch (edge) {
                case 0 -> cx > 0 ? 2 * (cell - 1) + 1 : -1;
                case 1 -> cz < rows - 2 ? 2 * (cell + w) + 1 : -1;
                default -> 2 * cell + 1;
            };
        }
        return switch (edge) {
            case 0 -> 2 * cell;
            case 1 -> cx < w - 1 ? 2 * (cell + 1) : -1;
            default -> cz > 0 ? 2 * (cell - w) : -1;
        };
    }

    @Override
    public void query(Aabb box, TriangleVisitor visitor) {
        int w = columns - 1;
        int h = rows - 1;
        int x0 = (int) Math.max(0, Math.floor(box.minX() / cellSize));
        int x1 = (int) Math.min(w - 1, Math.floor(box.maxX() / cellSize));
        int z0 = (int) Math.max(0, Math.floor(box.minZ() / cellSize));
        int z1 = (int) Math.min(h - 1, Math.floor(box.maxZ() / cellSize));
        for (int cz = z0; cz <= z1; cz++) {
            for (int cx = x0; cx <= x1; cx++) {
                float h00 = height(cx, cz);
                float h10 = height(cx + 1, cz);
                float h01 = height(cx, cz + 1);
                float h11 = height(cx + 1, cz + 1);
                double lo = Math.min(Math.min(h00, h10), Math.min(h01, h11));
                double hi = Math.max(Math.max(h00, h10), Math.max(h01, h11));
                if (box.maxY() < lo || box.minY() > hi) {
                    continue;
                }
                if (hole(cx, cz)) {
                    continue;
                }
                int cell = cz * w + cx;
                visitor.accept(2 * cell);
                visitor.accept(2 * cell + 1);
            }
        }
    }

    /**
     * Höhe an einer Stelle, baryzentrisch über das Dreieck interpoliert.
     *
     * @param x lokale X-Koordinate
     * @param z lokale Z-Koordinate
     * @return Höhe oder {@code NaN} außerhalb des Rasters bzw. in einer Loch-Zelle
     */
    public double heightAt(double x, double z) {
        double fx = x / cellSize;
        double fz = z / cellSize;
        if (!(fx >= 0 && fz >= 0 && fx <= columns - 1 && fz <= rows - 1)) {
            return Double.NaN;
        }
        int cx = (int) Math.min(columns - 2, Math.floor(fx));
        int cz = (int) Math.min(rows - 2, Math.floor(fz));
        if (hole(cx, cz)) {
            return Double.NaN;
        }
        double u = fx - cx;
        double v = fz - cz;
        double h00 = height(cx, cz);
        double h10 = height(cx + 1, cz);
        double h01 = height(cx, cz + 1);
        double h11 = height(cx + 1, cz + 1);
        // Diagonale v00-v11: u <= v → Dreieck (v00, v01, v11), sonst (v00, v11, v10).
        return u <= v ? h00 + (v - u) * (h01 - h00) + u * (h11 - h00)
                : h00 + v * (h11 - h00) + (u - v) * (h10 - h00);
    }

    /**
     * Geglättete Oberflächennormale an einer Stelle.
     *
     * @param x lokale X-Koordinate
     * @param z lokale Z-Koordinate
     * @return Einheitsnormale (nach oben) oder {@code null} außerhalb des Rasters
     */
    public Vec3 normalAt(double x, double z) {
        double fx = x / cellSize;
        double fz = z / cellSize;
        if (!(fx >= 0 && fz >= 0 && fx <= columns - 1 && fz <= rows - 1)) {
            return null;
        }
        int cx = (int) Math.min(columns - 2, Math.floor(fx));
        int cz = (int) Math.min(rows - 2, Math.floor(fz));
        double u = fx - cx;
        double v = fz - cz;
        Vec3 n00 = vertexNormal(cx, cz);
        Vec3 n10 = vertexNormal(cx + 1, cz);
        Vec3 n01 = vertexNormal(cx, cz + 1);
        Vec3 n11 = vertexNormal(cx + 1, cz + 1);
        Vec3 n = u <= v
                ? n00.scale(1 - v).add(n01.scale(v - u)).add(n11.scale(u))
                : n00.scale(1 - u).add(n10.scale(u - v)).add(n11.scale(v));
        return n.normalize();
    }

    private Vec3 vertexNormal(int x, int z) {
        int xl = Math.max(0, x - 1);
        int xr = Math.min(columns - 1, x + 1);
        int zl = Math.max(0, z - 1);
        int zr = Math.min(rows - 1, z + 1);
        double dhdx = (height(xr, z) - height(xl, z)) / ((xr - xl) * cellSize);
        double dhdz = (height(x, zr) - height(x, zl)) / ((zr - zl) * cellSize);
        return new Vec3(-dhdx, 1.0, -dhdz).normalize();
    }

    @Override
    Vec3 smoothedNormal(int triangle, Vec3 localPoint, Vec3 faceNormal) {
        if (!smoothNormals || faceNormal.y() <= 0.0) {
            return null;
        }
        Vec3 n = normalAt(Math.min(Math.max(localPoint.x(), 0.0), (columns - 1) * cellSize),
                Math.min(Math.max(localPoint.z(), 0.0), (rows - 1) * cellSize));
        return n == null || n.dot(faceNormal) < 0.7 ? null : n;
    }
}
