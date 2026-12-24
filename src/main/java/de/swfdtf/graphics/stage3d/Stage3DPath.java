package de.swfdtf.graphics.stage3d;

import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.PriorityQueue;

/** Wegfindung auf einem Raster (A*) um feste Hindernisse, Stufen eingeschlossen. */
final class Stage3DPath {

    private static final float CELL = 0.25f;
    private static final float MARGIN = 6;
    private static final int MAX_CELLS = 200;
    /** Obergrenze untersuchter Felder: ein unerreichbares Ziel darf das Bild nicht anhalten. */
    private static final int MAX_EXPANDED = 6000;

    private final List<Stage3DColliders.Shape> statics;
    private final float radius;
    private final boolean groundless;

    Stage3DPath(List<Stage3DColliders.Shape> statics, float radius) {
        this.statics = statics;
        this.radius = radius;
        this.groundless = statics.stream().noneMatch(s -> s.solid);
    }

    /** Standhoehe bei x/z, von {@code from} aus erreichbar, oder {@code NaN}. */
    private float height(float x, float z, float from) {
        float y = groundless ? 0
                : Stage3DColliders.ground(statics, x, z, radius * 0.7f, from + Stage3DSimulation.STEP_HEIGHT);
        if (y == Float.NEGATIVE_INFINITY) {
            return Float.NaN;
        }
        Vector3f probe = new Vector3f(x, y, z);
        Stage3DColliders.pushOut(statics, probe, radius, y + Stage3DSimulation.STEP_HEIGHT,
                y + Stage3DSimulation.HEIGHT);
        return Math.abs(probe.x - x) + Math.abs(probe.z - z) > 1e-3f ? Float.NaN : y;
    }

    private boolean clear(Vector3f a, float bx, float bz) {
        float length = (float) Math.hypot(bx - a.x, bz - a.z);
        float y = a.y;
        for (float s = CELL / 2; s < length; s += CELL / 2) {
            float t = s / length;
            y = height(a.x + (bx - a.x) * t, a.z + (bz - a.z) * t, y);
            if (Float.isNaN(y)) {
                return false;
            }
        }
        return true;
    }

    /**
     * Wegpunkte vom Start zum Ziel; ist es nicht erreichbar, zum naechstgelegenen erreichbaren Punkt.
     *
     * @return abwechselnd x und z, leer ohne Weg
     */
    List<Float> find(Vector3f start, float goalX, float goalZ) {
        float originX = Math.min(start.x, goalX) - MARGIN;
        float originZ = Math.min(start.z, goalZ) - MARGIN;
        int width = Math.min(MAX_CELLS, (int) ((Math.abs(start.x - goalX) + 2 * MARGIN) / CELL) + 1);
        int depth = Math.min(MAX_CELLS, (int) ((Math.abs(start.z - goalZ) + 2 * MARGIN) / CELL) + 1);
        int sx = Math.round((start.x - originX) / CELL);
        int sz = Math.round((start.z - originZ) / CELL);
        if (sx < 0 || sz < 0 || sx >= width || sz >= depth) {
            return List.of();
        }
        float[] cost = new float[width * depth];
        float[] level = new float[width * depth];
        int[] parent = new int[width * depth];
        boolean[] closed = new boolean[width * depth];
        Arrays.fill(cost, Float.MAX_VALUE);
        int first = sz * width + sx;
        cost[first] = 0;
        level[first] = start.y;
        parent[first] = -1;
        PriorityQueue<float[]> open = new PriorityQueue<>((a, b) -> a[0] != b[0] ? Float.compare(a[0], b[0])
                : Float.compare(a[1], b[1]));
        open.add(new float[] {0, first});
        int best = first;
        float bestDistance = Float.MAX_VALUE;
        int expanded = 0;
        while (!open.isEmpty() && expanded < MAX_EXPANDED) {
            int cell = (int) open.poll()[1];
            if (closed[cell]) {
                continue;
            }
            closed[cell] = true;
            expanded++;
            int cx = cell % width;
            int cz = cell / width;
            float distance = (float) Math.hypot(originX + cx * CELL - goalX, originZ + cz * CELL - goalZ);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = cell;
            }
            if (distance < CELL) {
                break;
            }
            for (int dz = -1; dz <= 1; dz++) {
                for (int dx = -1; dx <= 1; dx++) {
                    int nx = cx + dx;
                    int nz = cz + dz;
                    if ((dx == 0 && dz == 0) || nx < 0 || nz < 0 || nx >= width || nz >= depth
                            || closed[nz * width + nx]) {
                        continue;
                    }
                    int next = nz * width + nx;
                    float total = cost[cell] + (dx != 0 && dz != 0 ? 1.4142f : 1) * CELL;
                    if (total >= cost[next]) {
                        continue;
                    }
                    float y = height(originX + nx * CELL, originZ + nz * CELL, level[cell]);
                    if (Float.isNaN(y) || dx != 0 && dz != 0
                            && (Float.isNaN(height(originX + nx * CELL, originZ + cz * CELL, level[cell]))
                            || Float.isNaN(height(originX + cx * CELL, originZ + nz * CELL, level[cell])))) {
                        continue;
                    }
                    cost[next] = total;
                    level[next] = y;
                    parent[next] = cell;
                    float rest = (float) Math.hypot(originX + nx * CELL - goalX, originZ + nz * CELL - goalZ);
                    open.add(new float[] {total + rest, next});
                }
            }
        }
        List<Vector3f> cells = new ArrayList<>();
        for (int cell = best; cell >= 0; cell = parent[cell]) {
            cells.add(0, new Vector3f(originX + cell % width * CELL, level[cell], originZ + cell / width * CELL));
        }
        if (bestDistance < CELL && !Float.isNaN(height(goalX, goalZ, level[best]))) {
            cells.add(new Vector3f(goalX, level[best], goalZ));
        }
        List<Float> path = new ArrayList<>();
        Vector3f from = new Vector3f(start);
        for (int i = 1; i < cells.size(); i++) {
            // Glaetten: nur dort knicken, wo die gerade Linie zum naechsten Punkt versperrt ist.
            if (i == cells.size() - 1 || !clear(from, cells.get(i + 1).x, cells.get(i + 1).z)) {
                from = cells.get(i);
                path.add(from.x);
                path.add(from.z);
            }
        }
        return path;
    }
}
