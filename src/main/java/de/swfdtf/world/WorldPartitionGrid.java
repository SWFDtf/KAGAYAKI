package de.swfdtf.world;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

/**
 * Räumliches 2D-/3D-Zellenraster der WorldPartition ({@code #3822}). Ein 2D-Raster hat genau eine Zellschicht in Y
 * ({@code cellsY == 1}) und ignoriert die Y-Koordinate bei Abstandsabfragen.
 */
public final class WorldPartitionGrid {

    private final int cellsX;
    private final int cellsY;
    private final int cellsZ;
    private final double cellSize;
    private final WorldGridCell[] cells;

    /**
     * Erzeugt ein Raster ab dem Weltursprung.
     *
     * @param cellsX   Zellen entlang X ({@code >= 1})
     * @param cellsY   Zellen entlang Y ({@code 1} = 2D-Raster)
     * @param cellsZ   Zellen entlang Z ({@code >= 1})
     * @param cellSize Kantenlänge einer Zelle ({@code > 0})
     * @throws IllegalArgumentException bei ungültigen Maßen
     */
    public WorldPartitionGrid(int cellsX, int cellsY, int cellsZ, double cellSize) {
        if (cellsX < 1 || cellsY < 1 || cellsZ < 1 || !(cellSize > 0.0)) {
            throw new IllegalArgumentException("ungültige Rastermaße");
        }
        long count = (long) cellsX * cellsY * cellsZ;
        if (count > Integer.MAX_VALUE) {
            throw new IllegalArgumentException("zu viele Zellen: " + count);
        }
        this.cellsX = cellsX;
        this.cellsY = cellsY;
        this.cellsZ = cellsZ;
        this.cellSize = cellSize;
        this.cells = new WorldGridCell[(int) count];
        for (int y = 0; y < cellsY; y++) {
            for (int z = 0; z < cellsZ; z++) {
                for (int x = 0; x < cellsX; x++) {
                    int index = indexOf(x, y, z);
                    cells[index] = new WorldGridCell(x, y, z, index, cellSize);
                }
            }
        }
    }

    /**
     * Erzeugt ein 2D-Raster in der XZ-Ebene.
     *
     * @param cellsX   Zellen entlang X
     * @param cellsZ   Zellen entlang Z
     * @param cellSize Kantenlänge einer Zelle
     * @return neues 2D-Raster
     */
    public static WorldPartitionGrid planar(int cellsX, int cellsZ, double cellSize) {
        return new WorldPartitionGrid(cellsX, 1, cellsZ, cellSize);
    }

    private int indexOf(int x, int y, int z) {
        return (y * cellsZ + z) * cellsX + x;
    }

    /**
     * Ob das Raster zweidimensional ist.
     *
     * @return {@code true} bei genau einer Y-Schicht
     */
    public boolean isPlanar() {
        return cellsY == 1;
    }

    /**
     * Anzahl aller Zellen.
     *
     * @return Zellanzahl
     */
    public int cellCount() {
        return cells.length;
    }

    /**
     * Kantenlänge einer Zelle.
     *
     * @return Zellgröße
     */
    public double cellSize() {
        return cellSize;
    }

    /**
     * Zelle an einer Rasterkoordinate.
     *
     * @param x Zellindex X
     * @param y Zellindex Y
     * @param z Zellindex Z
     * @return Zelle
     * @throws IndexOutOfBoundsException außerhalb des Rasters
     */
    public WorldGridCell cell(int x, int y, int z) {
        if (x < 0 || y < 0 || z < 0 || x >= cellsX || y >= cellsY || z >= cellsZ) {
            throw new IndexOutOfBoundsException("Zelle außerhalb: " + x + "," + y + "," + z);
        }
        return cells[indexOf(x, y, z)];
    }

    /**
     * Zelle über ihren linearen Index.
     *
     * @param index Index in {@code [0, cellCount)}
     * @return Zelle
     */
    public WorldGridCell cellAt(int index) {
        return cells[index];
    }

    /**
     * Alle Zellen in Indexreihenfolge.
     *
     * @return unveränderliche Liste
     */
    public List<WorldGridCell> cells() {
        return Collections.unmodifiableList(Arrays.asList(cells));
    }

    /**
     * Sammelt alle Zellen, deren Box höchstens {@code radius} vom Punkt entfernt ist, in Indexreihenfolge.
     * Es werden nur Zellen im Bereich der Radius-Box untersucht.
     *
     * @param px     Punkt X
     * @param py     Punkt Y
     * @param pz     Punkt Z
     * @param radius Radius ({@code >= 0})
     * @param out    Zielliste (wird nicht geleert)
     * @return {@code out}
     */
    public List<WorldGridCell> cellsWithin(double px, double py, double pz, double radius, List<WorldGridCell> out) {
        int x0 = clamp((int) Math.floor((px - radius) / cellSize), cellsX);
        int x1 = clamp((int) Math.floor((px + radius) / cellSize), cellsX);
        int z0 = clamp((int) Math.floor((pz - radius) / cellSize), cellsZ);
        int z1 = clamp((int) Math.floor((pz + radius) / cellSize), cellsZ);
        int y0 = 0;
        int y1 = 0;
        if (!isPlanar()) {
            y0 = clamp((int) Math.floor((py - radius) / cellSize), cellsY);
            y1 = clamp((int) Math.floor((py + radius) / cellSize), cellsY);
        }
        double r2 = radius * radius;
        for (int y = y0; y <= y1; y++) {
            for (int z = z0; z <= z1; z++) {
                for (int x = x0; x <= x1; x++) {
                    WorldGridCell c = cells[indexOf(x, y, z)];
                    if (c.distanceSquared(px, py, pz, isPlanar()) <= r2) {
                        out.add(c);
                    }
                }
            }
        }
        return out;
    }

    /**
     * Bequemlichkeitsvariante von {@link #cellsWithin(double, double, double, double, List)}.
     *
     * @param px     Punkt X
     * @param py     Punkt Y
     * @param pz     Punkt Z
     * @param radius Radius
     * @return neue Liste der Zellen
     */
    public List<WorldGridCell> cellsWithin(double px, double py, double pz, double radius) {
        return cellsWithin(px, py, pz, radius, new ArrayList<>());
    }

    private static int clamp(int v, int n) {
        return Math.max(0, Math.min(n - 1, v));
    }
}
