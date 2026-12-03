package de.swfdtf.world;

import de.swfdtf.math.SplitMix64;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * Stochastischer Wang-Tile-Solver für 2-Kanten- und 2-Ecken-Sets ({@code #3829}).
 *
 * <p>Ein Wang-Tile trägt an seinen vier Kanten ({@link Mode#EDGE}: Nord, Ost, Süd, West) oder an seinen vier Ecken
 * ({@link Mode#CORNER}: Nordost, Südost, Südwest, Nordwest) Farbwerte. Benachbarte Kacheln müssen an der gemeinsamen
 * Kante bzw. in den gemeinsamen Eckpunkten dieselbe Farbe tragen. Der Solver füllt das Feld zeilenweise; unter allen
 * passenden Kacheln wird gewichtet gezogen (ohne Zurücklegen). Läuft die Suche in eine Sackgasse, geht sie
 * chronologisch zurück und probiert die nächste Kachel. Alle Zufallsentscheidungen stammen aus einem
 * {@link SplitMix64}-Strom des Seeds – gleiche Eingaben liefern bitidentische Felder.</p>
 *
 * <p>Nicht thread-sicher während {@link #solve(int, int, long)}; die Kachelliste ist unveränderlich.</p>
 */
public final class WangTileSolver {

    /** Art der Randbedingung. */
    public enum Mode {
        /** Kanten-Farben in der Reihenfolge Nord, Ost, Süd, West. */
        EDGE,
        /** Ecken-Farben in der Reihenfolge Nordost, Südost, Südwest, Nordwest. */
        CORNER
    }

    /**
     * Eine Wang-Kachel.
     *
     * @param c0     Nord (EDGE) bzw. Nordost (CORNER)
     * @param c1     Ost (EDGE) bzw. Südost (CORNER)
     * @param c2     Süd (EDGE) bzw. Südwest (CORNER)
     * @param c3     West (EDGE) bzw. Nordwest (CORNER)
     * @param weight Auswahlgewicht (größer als 0)
     */
    public record Tile(int c0, int c1, int c2, int c3, double weight) {

        /**
         * Prüft das Gewicht.
         */
        public Tile {
            if (!(weight > 0.0) || Double.isInfinite(weight)) {
                throw new IllegalArgumentException("weight muss endlich und > 0 sein");
            }
        }
    }

    private static final long DEFAULT_STEPS_PER_CELL = 64;

    private final Mode mode;
    private final List<Tile> tiles;
    private long stepBudgetPerCell = DEFAULT_STEPS_PER_CELL;

    /**
     * Erzeugt einen Solver.
     *
     * @param mode  Kanten- oder Ecken-Modus
     * @param tiles Kachelsatz (mindestens eine Kachel)
     * @throws IllegalArgumentException bei leerem Satz
     */
    public WangTileSolver(Mode mode, List<Tile> tiles) {
        if (tiles.isEmpty()) {
            throw new IllegalArgumentException("Kachelsatz darf nicht leer sein");
        }
        this.mode = mode;
        this.tiles = List.copyOf(tiles);
    }

    /**
     * Erzeugt den vollständigen Satz aller {@code colors^4} Kachel-Kombinationen (z. B. 16 Kacheln bei 2 Farben).
     *
     * @param colors Anzahl der Farben (1..8)
     * @param weight einheitliches Gewicht
     * @return alle Kacheln in lexikografischer Reihenfolge
     */
    public static List<Tile> completeSet(int colors, double weight) {
        if (colors < 1 || colors > 8) {
            throw new IllegalArgumentException("colors muss in 1..8 liegen");
        }
        List<Tile> all = new ArrayList<>();
        for (int a = 0; a < colors; a++) {
            for (int b = 0; b < colors; b++) {
                for (int c = 0; c < colors; c++) {
                    for (int d = 0; d < colors; d++) {
                        all.add(new Tile(a, b, c, d, weight));
                    }
                }
            }
        }
        return all;
    }

    /**
     * Modus des Solvers.
     *
     * @return Kanten- oder Ecken-Modus
     */
    public Mode mode() {
        return mode;
    }

    /**
     * Kachelsatz.
     *
     * @return unveränderliche Liste
     */
    public List<Tile> tiles() {
        return tiles;
    }

    /**
     * Setzt das Rückverfolgungs-Budget (Schritte je Zelle); danach scheitert die Suche.
     *
     * @param stepsPerCell Budget je Zelle (mindestens 1)
     */
    public void setStepBudgetPerCell(long stepsPerCell) {
        if (stepsPerCell < 1) {
            throw new IllegalArgumentException("stepsPerCell muss >= 1 sein");
        }
        this.stepBudgetPerCell = stepsPerCell;
    }

    /**
     * Erzeugt ein Feld.
     *
     * @param width  Breite in Kacheln
     * @param height Höhe in Kacheln
     * @param seed   deterministischer Seed
     * @return Kachelindizes (Zeile für Zeile) in {@link #tiles()}
     * @throws IllegalStateException wenn der Satz das Feld nicht innerhalb des Budgets lückenlos füllen kann
     */
    public int[] solve(int width, int height, long seed) {
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("Feldgröße muss positiv sein");
        }
        int cells = width * height;
        int[] result = new int[cells];
        int[][] candidates = new int[cells][];
        int[] remaining = new int[cells];
        SplitMix64 rng = new SplitMix64(seed);
        long budget = stepBudgetPerCell * cells;
        long steps = 0;
        int cell = 0;
        boolean entering = true;
        while (cell < cells) {
            if (++steps > budget) {
                throw new IllegalStateException("Wang-Satz nicht lösbar innerhalb des Schrittbudgets");
            }
            if (entering) {
                candidates[cell] = matching(result, width, cell);
                remaining[cell] = candidates[cell].length;
            }
            if (remaining[cell] == 0) {
                candidates[cell] = null;
                if (cell == 0) {
                    throw new IllegalStateException("Wang-Satz nicht lösbar (keine passende Startkachel)");
                }
                cell--;
                entering = false;
                continue;
            }
            result[cell] = draw(candidates[cell], remaining[cell]--, rng);
            cell++;
            entering = true;
        }
        return result;
    }

    /**
     * Zählt Kanten- bzw. Eck-Verletzungen eines Feldes (Referenzprüfung, 0 bei gültigem Ergebnis).
     *
     * @param field  Kachelindizes (Zeile für Zeile)
     * @param width  Breite
     * @param height Höhe
     * @return Anzahl der nicht passenden Nachbarschaften
     */
    public int countViolations(int[] field, int width, int height) {
        int violations = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                Tile t = tiles.get(field[y * width + x]);
                if (x > 0 && !fitsLeft(t, tiles.get(field[y * width + x - 1]))) {
                    violations++;
                }
                if (y > 0 && !fitsTop(t, tiles.get(field[(y - 1) * width + x]))) {
                    violations++;
                }
            }
        }
        return violations;
    }

    private int[] matching(int[] result, int width, int cell) {
        int x = cell % width;
        Tile left = x > 0 ? tiles.get(result[cell - 1]) : null;
        Tile top = cell >= width ? tiles.get(result[cell - width]) : null;
        int[] buffer = new int[tiles.size()];
        int n = 0;
        for (int i = 0; i < buffer.length; i++) {
            Tile t = tiles.get(i);
            if ((left == null || fitsLeft(t, left)) && (top == null || fitsTop(t, top))) {
                buffer[n++] = i;
            }
        }
        return Arrays.copyOf(buffer, n);
    }

    private boolean fitsLeft(Tile t, Tile left) {
        return mode == Mode.EDGE
                ? t.c3() == left.c1()
                : t.c3() == left.c0() && t.c2() == left.c1();
    }

    private boolean fitsTop(Tile t, Tile top) {
        return mode == Mode.EDGE
                ? t.c0() == top.c2()
                : t.c3() == top.c2() && t.c0() == top.c1();
    }

    /** Zieht gewichtet aus den ersten {@code count} Einträgen und verschiebt den Treffer ans Ende des Fensters. */
    private int draw(int[] candidates, int count, SplitMix64 rng) {
        double total = 0.0;
        for (int i = 0; i < count; i++) {
            total += tiles.get(candidates[i]).weight();
        }
        double r = (rng.nextLong() >>> 11) * 0x1.0p-53 * total;
        int pick = count - 1;
        double acc = 0.0;
        for (int i = 0; i < count; i++) {
            acc += tiles.get(candidates[i]).weight();
            if (r < acc) {
                pick = i;
                break;
            }
        }
        int chosen = candidates[pick];
        candidates[pick] = candidates[count - 1];
        candidates[count - 1] = chosen;
        return chosen;
    }
}
