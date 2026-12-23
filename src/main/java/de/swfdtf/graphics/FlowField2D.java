package de.swfdtf.graphics;

import java.util.Arrays;

/**
 * Flow-Field-Navigation ({@code #1084}): eine Breitensuche vom Ziel aus liefert eine Dijkstra-Map und je Zelle die
 * Richtung zum Nachbarn mit kleinstem Zielabstand. Agenten fragen ihre Richtung in O(1) ab. Diagonalen sind nur
 * erlaubt, wenn beide angrenzenden Zellen frei sind.
 */
public final class FlowField2D {

    private static final int[] DX = {0, 1, 0, -1, 1, 1, -1, -1};
    private static final int[] DY = {-1, 0, 1, 0, -1, 1, 1, -1};

    private final int width;
    private final int height;
    private final int[] distance;
    private final byte[] direction;

    private FlowField2D(int width, int height) {
        this.width = width;
        this.height = height;
        distance = new int[width * height];
        direction = new byte[width * height];
        Arrays.fill(distance, -1);
        Arrays.fill(direction, (byte) -1);
    }

    /**
     * Erzeugt das Feld für ein Ziel. Ein blockiertes Ziel ergibt ein leeres Feld.
     *
     * @param map   Begehbarkeitskarte
     * @param goalX Ziel-X
     * @param goalY Ziel-Y
     * @return Flow-Field
     */
    public static FlowField2D generate(GridPathfinder2D.GridMap map, int goalX, int goalY) {
        FlowField2D field = new FlowField2D(map.getWidth(), map.getHeight());
        if (!map.isWalkable(goalX, goalY)) {
            return field;
        }
        int w = field.width;
        int[] queue = new int[w * field.height];
        int tail = 0;
        queue[tail++] = goalY * w + goalX;
        field.distance[queue[0]] = 0;
        for (int head = 0; head < tail; head++) {
            int cell = queue[head];
            for (int d = 0; d < 4; d++) {
                int x = cell % w + DX[d];
                int y = cell / w + DY[d];
                if (map.isWalkable(x, y) && field.distance[y * w + x] < 0) {
                    field.distance[y * w + x] = field.distance[cell] + 1;
                    queue[tail++] = y * w + x;
                }
            }
        }
        for (int i = 1; i < tail; i++) {
            field.direction[queue[i]] = field.best(map, queue[i] % w, queue[i] / w);
        }
        return field;
    }

    private byte best(GridPathfinder2D.GridMap map, int x, int y) {
        byte result = -1;
        int min = distance[y * width + x];
        for (byte d = 0; d < 8; d++) {
            int nx = x + DX[d];
            int ny = y + DY[d];
            if (!map.isWalkable(nx, ny) || d >= 4 && (!map.isWalkable(nx, y) || !map.isWalkable(x, ny))) {
                continue;
            }
            int value = distance[ny * width + nx];
            if (value >= 0 && value < min) {
                min = value;
                result = d;
            }
        }
        return result;
    }

    /**
     * Schrittzahl bis zum Ziel.
     *
     * @param x Zelle X
     * @param y Zelle Y
     * @return Anzahl orthogonaler Schritte oder {@code -1}, wenn unerreichbar
     */
    public int distance(int x, int y) {
        return distance[y * width + x];
    }

    /**
     * Schrittrichtung in X.
     *
     * @param x Zelle X
     * @param y Zelle Y
     * @return {@code -1}, {@code 0} oder {@code 1} (am Ziel und in unerreichbaren Zellen {@code 0})
     */
    public int stepX(int x, int y) {
        int d = direction[y * width + x];
        return d < 0 ? 0 : DX[d];
    }

    /**
     * Schrittrichtung in Y.
     *
     * @param x Zelle X
     * @param y Zelle Y
     * @return {@code -1}, {@code 0} oder {@code 1} (am Ziel und in unerreichbaren Zellen {@code 0})
     */
    public int stepY(int x, int y) {
        int d = direction[y * width + x];
        return d < 0 ? 0 : DY[d];
    }
}
