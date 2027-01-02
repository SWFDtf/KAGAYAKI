package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Objects;

/**
 * Deckungs- und Flankenbonus-Berechnung für {@code TURN_TACTICS} ({@code #3056}): nutzt symmetrisches
 * Bresenham-Raycasting ohne Eck-Tunneling zur Bestimmung von Sichtlinie, voller/halber Deckung sowie
 * +25&nbsp;% Flankenschaden. Nicht thread-sicher.
 */
public final class TacticalLineOfSight {

    /** Schadensmultiplikator bei Flankenangriff (+25 %). */
    public static final double FLANK_MULTIPLIER = 1.25;
    /** Schadensmultiplikator bei halber Deckung (-25 %). */
    public static final double HALF_COVER_MULTIPLIER = 0.75;
    /** Schadensmultiplikator bei voller Deckung (-50 %). */
    public static final double FULL_COVER_MULTIPLIER = 0.50;

    /** Deckungstyp einer Rasterkachel. */
    public enum CoverType {
        /** Keine Deckung, freie Sicht. */
        NONE,
        /** Halbe Deckung (niedriges Hindernis, blockiert keine Sichtlinie). */
        HALF,
        /** Volle Deckung (hohes Hindernis, blockiert Sichtlinien). */
        FULL
    }

    /** Blickrichtung einer Einheit zur Flankenbestimmung. */
    public enum Facing {
        /** Blick nach Norden (abnehmendes y). */
        NORTH(0, -1),
        /** Blick nach Osten (zunehmendes x). */
        EAST(1, 0),
        /** Blick nach Süden (zunehmendes y). */
        SOUTH(0, 1),
        /** Blick nach Westen (abnehmendes x). */
        WEST(-1, 0);

        private final int dx;
        private final int dy;

        Facing(int dx, int dy) {
            this.dx = dx;
            this.dy = dy;
        }

        /**
         * Horizontale Richtungskomponente.
         *
         * @return {@code -1}, {@code 0} oder {@code 1}
         */
        public int dx() {
            return dx;
        }

        /**
         * Vertikale Richtungskomponente.
         *
         * @return {@code -1}, {@code 0} oder {@code 1}
         */
        public int dy() {
            return dy;
        }
    }

    /**
     * Ergebnis einer Schuss- oder Angriffsbewertung.
     *
     * @param lineOfSight      {@code true}, wenn freie Sichtlinie besteht
     * @param cover            Deckungsstufe des Ziels gegen den Angreifer
     * @param flanking         {@code true}, wenn ein Flankenangriff (+25 %) vorliegt
     * @param damageMultiplier angewendeter Multiplikator ({@code 0.0} ohne Sichtlinie)
     * @param finalDamage      resultierender Schaden
     */
    public record ShotEvaluation(
            boolean lineOfSight,
            CoverType cover,
            boolean flanking,
            double damageMultiplier,
            int finalDamage
    ) {
    }

    private final int width;
    private final int height;
    private final CoverType[] tiles;

    /**
     * Erzeugt eine offene Deckungskarte.
     *
     * @param width  Breite ({@code >= 1})
     * @param height Höhe ({@code >= 1})
     */
    public TacticalLineOfSight(int width, int height) {
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("Rastergröße: " + width + "x" + height);
        }
        this.width = width;
        this.height = height;
        this.tiles = new CoverType[Math.multiplyExact(width, height)];
        Arrays.fill(this.tiles, CoverType.NONE);
    }

    /**
     * Liefert die Rasterbreite.
     *
     * @return Breite
     */
    public int width() {
        return width;
    }

    /**
     * Liefert die Rasterhöhe.
     *
     * @return Höhe
     */
    public int height() {
        return height;
    }

    /**
     * Setzt den Deckungstyp einer Kachel.
     *
     * @param x     Spalte
     * @param y     Zeile
     * @param cover Deckungstyp
     */
    public void setCover(int x, int y, CoverType cover) {
        tiles[index(x, y)] = Objects.requireNonNull(cover, "cover");
    }

    /**
     * Liefert den Deckungstyp einer Kachel.
     *
     * @param x Spalte
     * @param y Zeile
     * @return Deckungstyp
     */
    public CoverType coverAt(int x, int y) {
        return tiles[index(x, y)];
    }

    /**
     * Verfolgt den Bresenham-Strahl von {@code from} nach {@code to}. Durch kanonische Endpunktsortierung
     * liefert {@code traceRay(a, b)} stets exakt die umgekehrte Zellenfolge von {@code traceRay(b, a)}.
     *
     * @param from Startfeld
     * @param to   Zielfeld
     * @return Zellen von {@code from} bis {@code to} (beide inklusive)
     */
    public List<TacticalGridSolver.Cell> traceRay(TacticalGridSolver.Cell from, TacticalGridSolver.Cell to) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        index(from.x(), from.y());
        index(to.x(), to.y());
        boolean reversed = isCanonicalReverse(from, to);
        TacticalGridSolver.Cell start = reversed ? to : from;
        TacticalGridSolver.Cell end = reversed ? from : to;

        int cx = start.x();
        int cy = start.y();
        int x1 = end.x();
        int y1 = end.y();
        int dx = Math.abs(x1 - cx);
        int dy = Math.abs(y1 - cy);
        int sx = Integer.compare(x1, cx);
        int sy = Integer.compare(y1, cy);
        int err = dx - dy;

        List<TacticalGridSolver.Cell> cells = new ArrayList<>(Math.max(dx, dy) + 1);
        cells.add(new TacticalGridSolver.Cell(cx, cy));
        while (cx != x1 || cy != y1) {
            int e2 = 2 * err;
            if (e2 > -dy) {
                err -= dy;
                cx += sx;
            }
            if (e2 < dx) {
                err += dx;
                cy += sy;
            }
            cells.add(new TacticalGridSolver.Cell(cx, cy));
        }
        if (reversed) {
            Collections.reverse(cells);
        }
        return List.copyOf(cells);
    }

    /**
     * Prüft, ob zwischen {@code from} und {@code to} eine freie Sichtlinie besteht.
     *
     * <p>Die Prüfung ist streng symmetrisch ({@code hasLineOfSight(a, b) == hasLineOfSight(b, a)}) und
     * verhindert diagonales Eck-Tunneling: Bei jedem Diagonalschritt blockieren zwei volle Deckungskacheln
     * an den orthogonalen Ecknachbarn die Sichtlinie zuverlässig.</p>
     *
     * @param from Ausgangsfeld
     * @param to   Zielfeld
     * @return {@code true} bei freier Sichtlinie
     */
    public boolean hasLineOfSight(TacticalGridSolver.Cell from, TacticalGridSolver.Cell to) {
        Objects.requireNonNull(from, "from");
        Objects.requireNonNull(to, "to");
        index(from.x(), from.y());
        index(to.x(), to.y());
        if (from.equals(to)) {
            return true;
        }
        boolean reversed = isCanonicalReverse(from, to);
        TacticalGridSolver.Cell start = reversed ? to : from;
        TacticalGridSolver.Cell end = reversed ? from : to;

        int cx = start.x();
        int cy = start.y();
        int x1 = end.x();
        int y1 = end.y();
        int dx = Math.abs(x1 - cx);
        int dy = Math.abs(y1 - cy);
        int sx = Integer.compare(x1, cx);
        int sy = Integer.compare(y1, cy);
        int err = dx - dy;

        while (cx != x1 || cy != y1) {
            int prevX = cx;
            int prevY = cy;
            int e2 = 2 * err;
            if (e2 > -dy) {
                err -= dy;
                cx += sx;
            }
            if (e2 < dx) {
                err += dx;
                cy += sy;
            }
            // Diagonalschritt: kein Tunneling durch eine geschlossene Ecke aus zwei vollen Hindernissen.
            if (cx != prevX && cy != prevY
                    && coverAt(cx, prevY) == CoverType.FULL
                    && coverAt(prevX, cy) == CoverType.FULL) {
                return false;
            }
            boolean isEndpoint = cx == x1 && cy == y1;
            if (!isEndpoint && coverAt(cx, cy) == CoverType.FULL) {
                return false;
            }
        }
        return true;
    }

    /**
     * Ermittelt die wirksame Deckung des Ziels gegen einen Angreifer anhand der Einfallsrichtung des Schussstrahls:
     * Bei überwiegender Horizontal- oder Vertikalkomponente zählt die orthogonale Nachbarkachel des Ziels, durch
     * deren Kante der Strahl eintritt; bei exakt diagonalem Einfall ({@code |dx| == |dy|}) zählt nur Deckung,
     * die an beiden Ecknachbarn anliegt.
     *
     * @param attacker Position des Angreifers
     * @param target   Position des Ziels
     * @return wirksame Deckungsstufe ({@link CoverType#NONE}, {@link CoverType#HALF} oder {@link CoverType#FULL})
     */
    public CoverType coverAgainst(TacticalGridSolver.Cell attacker, TacticalGridSolver.Cell target) {
        Objects.requireNonNull(attacker, "attacker");
        Objects.requireNonNull(target, "target");
        index(attacker.x(), attacker.y());
        index(target.x(), target.y());
        int dx = attacker.x() - target.x();
        int dy = attacker.y() - target.y();
        int adx = Math.abs(dx);
        int ady = Math.abs(dy);
        if (adx == 0 && ady == 0) {
            return CoverType.NONE;
        }
        if (adx > ady) {
            return adjacentCover(attacker, target.x() + Integer.signum(dx), target.y());
        }
        if (ady > adx) {
            return adjacentCover(attacker, target.x(), target.y() + Integer.signum(dy));
        }
        CoverType horizontal = adjacentCover(attacker, target.x() + Integer.signum(dx), target.y());
        CoverType vertical = adjacentCover(attacker, target.x(), target.y() + Integer.signum(dy));
        return weaker(horizontal, vertical);
    }

    /**
     * Prüft, ob {@code attacker} das Ziel flankiert (+25 % Flankenschaden). Flankierung erfordert freie Sichtlinie
     * und fehlende Deckung gegen den Angreifer sowie entweder einen Seiten-/Rückenangriff bezüglich
     * {@code targetFacing} oder (bei {@code targetFacing == null}) das Umgehen einer benachbarten Deckung.
     *
     * @param attacker     Position des Angreifers
     * @param target       Position des Ziels
     * @param targetFacing Blickrichtung des Ziels (optional {@code null})
     * @return {@code true} bei Flankenangriff
     */
    public boolean isFlanking(
            TacticalGridSolver.Cell attacker,
            TacticalGridSolver.Cell target,
            Facing targetFacing
    ) {
        if (attacker.equals(target) || !hasLineOfSight(attacker, target)) {
            return false;
        }
        if (coverAgainst(attacker, target) != CoverType.NONE) {
            return false;
        }
        if (targetFacing != null) {
            int dx = attacker.x() - target.x();
            int dy = attacker.y() - target.y();
            int dot = dx * targetFacing.dx() + dy * targetFacing.dy();
            return dot <= 0;
        }
        return hasAnyAdjacentCover(target);
    }

    /**
     * Bewertet Sichtlinie, Deckung, Flankierung und Endschaden eines Angriffs.
     *
     * @param attacker     Angreiferfeld
     * @param target       Zielfeld
     * @param targetFacing Blickrichtung des Ziels (optional {@code null})
     * @param baseDamage   Basisschaden ({@code >= 1})
     * @return vollständige Schussbewertung
     */
    public ShotEvaluation evaluateShot(
            TacticalGridSolver.Cell attacker,
            TacticalGridSolver.Cell target,
            Facing targetFacing,
            int baseDamage
    ) {
        if (baseDamage < 1) {
            throw new IllegalArgumentException("baseDamage < 1: " + baseDamage);
        }
        boolean los = hasLineOfSight(attacker, target);
        CoverType cover = coverAgainst(attacker, target);
        if (!los) {
            return new ShotEvaluation(false, cover, false, 0.0, 0);
        }
        boolean flank = isFlanking(attacker, target, targetFacing);
        double multiplier;
        if (flank) {
            multiplier = FLANK_MULTIPLIER;
        } else if (cover == CoverType.FULL) {
            multiplier = FULL_COVER_MULTIPLIER;
        } else if (cover == CoverType.HALF) {
            multiplier = HALF_COVER_MULTIPLIER;
        } else {
            multiplier = 1.0;
        }
        int damage = Math.max(1, (int) Math.round(baseDamage * multiplier));
        return new ShotEvaluation(true, cover, flank, multiplier, damage);
    }

    private boolean hasAnyAdjacentCover(TacticalGridSolver.Cell cell) {
        int[][] dirs = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        for (int[] d : dirs) {
            int nx = cell.x() + d[0];
            int ny = cell.y() + d[1];
            if (inside(nx, ny) && coverAt(nx, ny) != CoverType.NONE) {
                return true;
            }
        }
        return false;
    }

    private CoverType adjacentCover(TacticalGridSolver.Cell attacker, int nx, int ny) {
        if (!inside(nx, ny) || (nx == attacker.x() && ny == attacker.y())) {
            return CoverType.NONE;
        }
        return coverAt(nx, ny);
    }

    private static CoverType weaker(CoverType a, CoverType b) {
        return b.ordinal() < a.ordinal() ? b : a;
    }

    private static boolean isCanonicalReverse(TacticalGridSolver.Cell from, TacticalGridSolver.Cell to) {
        return from.x() > to.x() || (from.x() == to.x() && from.y() > to.y());
    }

    private boolean inside(int x, int y) {
        return x >= 0 && y >= 0 && x < width && y < height;
    }

    private int index(int x, int y) {
        if (!inside(x, y)) {
            throw new IllegalArgumentException("Außerhalb des Rasters: " + x + "," + y);
        }
        return y * width + x;
    }
}
