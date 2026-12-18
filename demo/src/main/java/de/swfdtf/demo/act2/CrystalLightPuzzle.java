package de.swfdtf.demo.act2;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Kristalllicht-Rätsel der Zwergenmine ({@code #3042}): Ein Lichtstrahl wird von einer Quelle ausgesendet, an festen
 * und drehbaren Kristallspiegeln umgelenkt und muss den Empfänger-Kristall treffen.
 *
 * <p>Gitterzeichen: {@code .} leer, {@code #} Fels (stoppt den Strahl), {@code >} {@code <} {@code ^} {@code v}
 * Lichtquelle mit Abstrahlrichtung, {@code /} und {@code \} feste Spiegel, {@code m} drehbarer Spiegel (Stellung
 * {@code /} oder {@code \}), {@code R} Empfänger. Die y-Achse zeigt nach unten.</p>
 */
public final class CrystalLightPuzzle {

    /** Obergrenze drehbarer Spiegel (Brute-Force-Suche über {@code 2^n} Stellungen). */
    public static final int MAX_ROTATABLE_MIRRORS = 14;

    private final char[][] grid;
    private final int width;
    private final int height;
    private final int[] mirrorX;
    private final int[] mirrorY;
    private int sourceX = -1;
    private int sourceY = -1;
    private int sourceDx;
    private int sourceDy;

    private CrystalLightPuzzle(List<String> rows) {
        this.height = rows.size();
        this.width = rows.get(0).length();
        this.grid = new char[height][width];
        List<int[]> mirrors = new ArrayList<>();
        for (int y = 0; y < height; y++) {
            String row = rows.get(y);
            if (row.length() != width) {
                throw new IllegalArgumentException("Rätselzeile " + y + " hat andere Breite als Zeile 0");
            }
            for (int x = 0; x < width; x++) {
                char c = row.charAt(x);
                grid[y][x] = c;
                switch (c) {
                    case '>' -> setSource(x, y, 1, 0);
                    case '<' -> setSource(x, y, -1, 0);
                    case '^' -> setSource(x, y, 0, -1);
                    case 'v' -> setSource(x, y, 0, 1);
                    case 'm' -> mirrors.add(new int[]{x, y});
                    case '.', '#', '/', '\\', 'R' -> { }
                    default -> throw new IllegalArgumentException("Unbekanntes Rätselzeichen '" + c + "'");
                }
            }
        }
        if (sourceX < 0) {
            throw new IllegalArgumentException("Rätsel ohne Lichtquelle");
        }
        if (mirrors.size() > MAX_ROTATABLE_MIRRORS) {
            throw new IllegalArgumentException("Zu viele drehbare Spiegel: " + mirrors.size());
        }
        this.mirrorX = new int[mirrors.size()];
        this.mirrorY = new int[mirrors.size()];
        for (int i = 0; i < mirrors.size(); i++) {
            mirrorX[i] = mirrors.get(i)[0];
            mirrorY[i] = mirrors.get(i)[1];
        }
    }

    private void setSource(int x, int y, int dx, int dy) {
        if (sourceX >= 0) {
            throw new IllegalArgumentException("Rätsel mit mehr als einer Lichtquelle");
        }
        sourceX = x;
        sourceY = y;
        sourceDx = dx;
        sourceDy = dy;
    }

    /**
     * Parst ein Rätsel aus Textzeilen.
     *
     * @param rows gleich lange Zeilen (nicht leer)
     * @return Rätsel
     * @throws IllegalArgumentException bei ungültigen Zeichen, fehlender Quelle oder ungleichen Zeilenlängen
     */
    public static CrystalLightPuzzle parse(List<String> rows) {
        Objects.requireNonNull(rows, "rows");
        if (rows.isEmpty()) {
            throw new IllegalArgumentException("Rätsel ohne Zeilen");
        }
        return new CrystalLightPuzzle(rows);
    }

    /**
     * Liefert die Anzahl drehbarer Spiegel.
     *
     * @return Anzahl
     */
    public int rotatableMirrorCount() {
        return mirrorX.length;
    }

    /**
     * Verfolgt den Strahl bei gegebener Spiegelstellung.
     *
     * @param orientations Stellung je drehbarem Spiegel in Zeilenreihenfolge ({@code false} = {@code /},
     *                     {@code true} = {@code \})
     * @return besuchte Zellen als {@code [x, y]} in Reihenfolge; die letzte Zelle ist der Endpunkt des Strahls
     */
    public List<int[]> trace(boolean[] orientations) {
        if (orientations.length != mirrorX.length) {
            throw new IllegalArgumentException("Erwartet " + mirrorX.length + " Spiegelstellungen");
        }
        List<int[]> path = new ArrayList<>();
        int x = sourceX;
        int y = sourceY;
        int dx = sourceDx;
        int dy = sourceDy;
        path.add(new int[]{x, y});
        int limit = width * height * 4;
        for (int step = 0; step < limit; step++) {
            x += dx;
            y += dy;
            if (x < 0 || y < 0 || x >= width || y >= height || grid[y][x] == '#') {
                return path;
            }
            path.add(new int[]{x, y});
            char c = grid[y][x];
            if (c == 'R') {
                return path;
            }
            if (c == 'm') {
                c = orientations[mirrorIndex(x, y)] ? '\\' : '/';
            }
            if (c == '/') {
                int ndx = -dy;
                dy = -dx;
                dx = ndx;
            } else if (c == '\\') {
                int ndx = dy;
                dy = dx;
                dx = ndx;
            }
        }
        return path;
    }

    private int mirrorIndex(int x, int y) {
        for (int i = 0; i < mirrorX.length; i++) {
            if (mirrorX[i] == x && mirrorY[i] == y) {
                return i;
            }
        }
        throw new IllegalStateException("Kein drehbarer Spiegel bei " + x + "," + y);
    }

    /**
     * Prüft, ob der Strahl bei der gegebenen Stellung den Empfänger trifft.
     *
     * @param orientations Spiegelstellungen, siehe {@link #trace(boolean[])}
     * @return {@code true}, wenn der Empfänger leuchtet
     */
    public boolean isLit(boolean[] orientations) {
        List<int[]> path = trace(orientations);
        int[] last = path.get(path.size() - 1);
        return grid[last[1]][last[0]] == 'R';
    }

    /**
     * Sucht per Brute-Force die erste lösende Stellung (kleinster Bitmuster-Wert).
     *
     * @return Lösung oder leer, wenn das Rätsel unlösbar ist
     */
    public Optional<boolean[]> solve() {
        int n = mirrorX.length;
        for (int mask = 0; mask < (1 << n); mask++) {
            boolean[] candidate = fromMask(mask, n);
            if (isLit(candidate)) {
                return Optional.of(candidate);
            }
        }
        return Optional.empty();
    }

    /**
     * Zählt alle lösenden Spiegelstellungen.
     *
     * @return Anzahl der Lösungen ({@code 0} = unlösbar)
     */
    public int solutionCount() {
        int n = mirrorX.length;
        int count = 0;
        for (int mask = 0; mask < (1 << n); mask++) {
            if (isLit(fromMask(mask, n))) {
                count++;
            }
        }
        return count;
    }

    private static boolean[] fromMask(int mask, int n) {
        boolean[] o = new boolean[n];
        for (int i = 0; i < n; i++) {
            o[i] = (mask & (1 << i)) != 0;
        }
        return o;
    }
}
