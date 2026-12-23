package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

/**
 * Raumzeit-Pfadplanung (A*-artige Suche über {@code (x, y, t)}) mit beweglichen Gefahrenzonen (Ziel {@code #1214}).
 *
 * <p>Jede Aktion dauert einen Tick: {@link Move#WAIT} bleibt stehen, {@link Move#WALK} geht eine Zelle weit,
 * {@link Move#SPRINT} zwei Zellen weit. Jede Bewegung wird entlang ihres gesamten kontinuierlichen Weges gegen
 * die {@link Hazard} geprüft (Stützproben innerhalb des Ticks), nicht nur an den Tick-Grenzen. Da alle Aktionen
 * gleich lang dauern, liefert die Breitensuche über die Zeitschichten die früheste Ankunft.
 */
public final class SpaceTimePlanner {

    /** Anzahl der Stützproben je Tick entlang einer Bewegung. */
    private static final int SAMPLES = 8;

    /** Art eines Schritts. */
    public enum Move {
        /** Stehen bleiben, eine Tick-Dauer. */
        WAIT,
        /** Eine Zelle in Richtung, eine Tick-Dauer. */
        WALK,
        /** Zwei Zellen in Richtung, eine Tick-Dauer. */
        SPRINT
    }

    /**
     * Ein Schritt des Plans.
     *
     * @param move Art des Schritts
     * @param x Zelle x nach dem Schritt
     * @param y Zelle y nach dem Schritt
     * @param t Tick, zu dem die Zelle erreicht ist
     */
    public record Step(Move move, int x, int y, int t) {
    }

    /** Gefahrenzone, abhängig von Weltposition und Zeit. */
    @FunctionalInterface
    public interface Hazard {

        /**
         * Liefert {@code true}, wenn der Agent an dieser Stelle zur Zeit {@code t} getroffen würde.
         *
         * @param px Weltposition x
         * @param py Weltposition y
         * @param t Zeit in Ticks, kontinuierlich
         * @return {@code true} bei Treffer
         */
        boolean blocks(double px, double py, double t);
    }

    private SpaceTimePlanner() {
    }

    /**
     * Sucht den frühesten Pfad vom Start zum Ziel innerhalb des Zeithorizonts.
     *
     * @param width Gitterbreite in Zellen
     * @param height Gitterhöhe in Zellen
     * @param startX Startzelle x
     * @param startY Startzelle y
     * @param goalX Zielzelle x
     * @param goalY Zielzelle y
     * @param horizon maximale Anzahl Ticks
     * @param hazard Gefahrenzonen
     * @return Schritte bis zum Ziel oder leer, wenn kein Pfad existiert
     * @throws IllegalArgumentException bei ungültigen Gittergrößen oder Positionen außerhalb des Gitters
     */
    public static Optional<List<Step>> plan(int width, int height, int startX, int startY, int goalX, int goalY,
                                            int horizon, Hazard hazard) {
        if (width <= 0 || height <= 0 || horizon < 0) {
            throw new IllegalArgumentException("Gittergröße und Horizont müssen gültig sein");
        }
        if (!inside(width, height, startX, startY) || !inside(width, height, goalX, goalY)) {
            throw new IllegalArgumentException("Start oder Ziel liegt außerhalb des Gitters");
        }
        int layer = width * height;
        int[] parent = new int[(horizon + 1) * layer];
        Arrays.fill(parent, -1);
        Move[] parentMove = new Move[(horizon + 1) * layer];
        int startIndex = startY * width + startX;
        if (hazard.blocks(startX + 0.5, startY + 0.5, 0.0)) {
            return Optional.empty();
        }
        parent[startIndex] = startIndex;
        int[] dirX = {1, -1, 0, 0};
        int[] dirY = {0, 0, 1, -1};
        for (int t = 0; t < horizon; t++) {
            for (int cell = 0; cell < layer; cell++) {
                int here = t * layer + cell;
                if (parent[here] < 0) {
                    continue;
                }
                int x = cell % width;
                int y = cell / width;
                for (Move move : Move.values()) {
                    int reach = move == Move.WAIT ? 0 : move == Move.WALK ? 1 : 2;
                    int directions = move == Move.WAIT ? 1 : 4;
                    for (int d = 0; d < directions; d++) {
                        int nx = x + dirX[d] * reach;
                        int ny = y + dirY[d] * reach;
                        if (!inside(width, height, nx, ny)) {
                            continue;
                        }
                        if (!pathFree(x, y, nx, ny, t, hazard)) {
                            continue;
                        }
                        int next = (t + 1) * layer + ny * width + nx;
                        if (parent[next] >= 0) {
                            continue;
                        }
                        parent[next] = here;
                        parentMove[next] = move;
                        if (nx == goalX && ny == goalY) {
                            return Optional.of(reconstruct(parent, parentMove, next, width, layer));
                        }
                    }
                }
            }
        }
        return Optional.empty();
    }

    /**
     * Prüft die kontinuierliche Strecke eines Schritts von Zelle {@code (x, y)} zu {@code (nx, ny)}.
     *
     * @param x Startzelle x
     * @param y Startzelle y
     * @param nx Zielzelle x
     * @param ny Zielzelle y
     * @param t Startzeit in Ticks
     * @param hazard Gefahrenzonen
     * @return {@code true}, wenn der gesamte Weg frei ist
     */
    private static boolean pathFree(int x, int y, int nx, int ny, int t, Hazard hazard) {
        for (int k = 0; k <= SAMPLES; k++) {
            double s = k / (double) SAMPLES;
            double px = x + 0.5 + (nx - x) * s;
            double py = y + 0.5 + (ny - y) * s;
            if (hazard.blocks(px, py, t + s)) {
                return false;
            }
        }
        return true;
    }

    private static boolean inside(int width, int height, int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height;
    }

    private static List<Step> reconstruct(int[] parent, Move[] parentMove, int goalIndex, int width, int layer) {
        List<Step> steps = new ArrayList<>();
        int index = goalIndex;
        while (parent[index] != index) {
            int t = index / layer;
            int cell = index % layer;
            steps.add(new Step(parentMove[index], cell % width, cell / width, t));
            index = parent[index];
        }
        Collections.reverse(steps);
        return steps;
    }
}
