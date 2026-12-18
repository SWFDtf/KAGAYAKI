package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;

/**
 * Spielkern des Starter-Templates {@code TURN_TACTICS} ({@code #3030}): rundenbasiertes Taktikgefecht auf einem
 * 12×12-Schlachtfeld mit drei Heldenklassen, Höhenstufen (Aufstieg höchstens eine Stufe), Aktionspunkten und
 * gegnerischer KI-Runde. Helden handeln in fester Reihenfolge, danach die Gegner; eine Runde ohne verbrauchte
 * Aktionspunkte gilt als Verklemmung.
 */
public final class TurnTacticsStarter {

    /** Kantenlänge des Schlachtfeldes. */
    public static final int SIZE = 12;
    /** Aktionspunkte je Einheit und Runde. */
    public static final int AP_PER_TURN = 3;
    /** Kosten eines Schritts. */
    public static final int MOVE_COST = 1;
    /** Kosten eines Angriffs. */
    public static final int ATTACK_COST = 2;
    /** Obergrenze der Runden; ein Sieg muss davor liegen. */
    public static final int MAX_ROUNDS = 11;

    /** Seite einer Einheit. */
    public enum Side {
        /** Spielerseite. */
        HERO,
        /** Gegnerseite. */
        ENEMY
    }

    /**
     * Heldenklasse mit Basiswerten.
     */
    public enum HeroClass {
        /** Nahkämpfer mit hoher Lebensenergie. */
        KNIGHT(14, 5, 1, 3),
        /** Fernkämpfer mit großer Reichweite. */
        ARCHER(9, 4, 3, 3),
        /** Magier mit hohem Schaden auf kurze Distanz. */
        MAGE(8, 6, 2, 2);

        private final int hp;
        private final int attack;
        private final int range;
        private final int move;

        HeroClass(int hp, int attack, int range, int move) {
            this.hp = hp;
            this.attack = attack;
            this.range = range;
            this.move = move;
        }

        /**
         * Liefert die Lebenspunkte.
         *
         * @return Lebenspunkte
         */
        public int hp() {
            return hp;
        }

        /**
         * Liefert den Angriffswert.
         *
         * @return Schaden je Angriff
         */
        public int attack() {
            return attack;
        }

        /**
         * Liefert die Angriffsreichweite in Feldern.
         *
         * @return Reichweite
         */
        public int range() {
            return range;
        }

        /**
         * Liefert die Schritte je Runde (Bewegung).
         *
         * @return Bewegungsweite
         */
        public int move() {
            return move;
        }
    }

    /**
     * Ergebnis eines Gefechts.
     *
     * @param rounds        gespielte Runden
     * @param winner        Siegerseite oder {@code null}, wenn kein Sieg erreicht wurde
     * @param heroesAlive   überlebende Helden
     * @param enemiesAlive  überlebende Gegner
     * @param deadlock      {@code true}, wenn eine Runde ohne verbrauchte Aktionspunkte verstrich
     */
    public record Battle(int rounds, Side winner, int heroesAlive, int enemiesAlive, boolean deadlock) {
    }

    /** Erzeugt den Spielkern. */
    public TurnTacticsStarter() {
    }

    /**
     * Liefert die Höhenstufe eines Feldes. Drei Bänder aus je vier Spalten, Stufen 0 bis 2.
     *
     * @param x Spalte ({@code 0..SIZE-1})
     * @return Höhenstufe
     */
    public static int height(int x) {
        return x / 4;
    }

    /**
     * Spielt das Tutorial-Gefecht mit dem Bot-Taktikmodell bis zum Sieg, zur Verklemmung oder zur Rundenobergrenze.
     *
     * @return Ergebnis des Gefechts
     */
    public Battle playTutorial() {
        List<Unit> units = new ArrayList<>();
        int row = 2;
        for (HeroClass heroClass : HeroClass.values()) {
            units.add(new Unit(Side.HERO, heroClass.hp(), heroClass.attack(), heroClass.range(), heroClass.move(),
                    0, row));
            row += 3;
        }
        for (int y : new int[] {2, 5, 8}) {
            units.add(new Unit(Side.ENEMY, 6, 3, 1, 3, SIZE - 1, y));
        }

        int round = 0;
        boolean deadlock = false;
        while (round < MAX_ROUNDS && !decided(units)) {
            round++;
            int spent = 0;
            for (Side side : new Side[] {Side.HERO, Side.ENEMY}) {
                for (Unit unit : List.copyOf(units)) {
                    if (unit.side == side && units.contains(unit)) {
                        spent += takeTurn(unit, units);
                    }
                }
            }
            if (spent == 0 && !decided(units)) {
                deadlock = true;
                break;
            }
        }
        int heroes = count(units, Side.HERO);
        int enemies = count(units, Side.ENEMY);
        Side winner = enemies == 0 && heroes > 0 ? Side.HERO : heroes == 0 && enemies > 0 ? Side.ENEMY : null;
        return new Battle(round, winner, heroes, enemies, deadlock);
    }

    /** Eine Einheit auf dem Schlachtfeld. */
    private static final class Unit {
        private final Side side;
        private final int attack;
        private final int range;
        private final int move;
        private int hp;
        private int x;
        private int y;

        Unit(Side side, int hp, int attack, int range, int move, int x, int y) {
            this.side = side;
            this.hp = hp;
            this.attack = attack;
            this.range = range;
            this.move = move;
            this.x = x;
            this.y = y;
        }

        int distance(Unit other) {
            return Math.abs(x - other.x) + Math.abs(y - other.y);
        }
    }

    private static boolean decided(List<Unit> units) {
        return count(units, Side.HERO) == 0 || count(units, Side.ENEMY) == 0;
    }

    private static int count(List<Unit> units, Side side) {
        int n = 0;
        for (Unit unit : units) {
            if (unit.side == side) {
                n++;
            }
        }
        return n;
    }

    /** Führt den Zug einer Einheit aus; liefert die verbrauchten Aktionspunkte. */
    private static int takeTurn(Unit unit, List<Unit> units) {
        int ap = AP_PER_TURN;
        int spent = 0;
        int moved = 0;
        while (ap > 0) {
            Unit target = nearestEnemy(unit, units);
            if (target == null) {
                break;
            }
            if (unit.distance(target) <= unit.range && ap >= ATTACK_COST) {
                target.hp -= unit.attack;
                if (target.hp <= 0) {
                    units.remove(target);
                }
                ap -= ATTACK_COST;
                spent += ATTACK_COST;
            } else if (ap >= MOVE_COST && moved < unit.move && step(unit, target, units)) {
                moved++;
                ap -= MOVE_COST;
                spent += MOVE_COST;
            } else {
                break;
            }
        }
        return spent;
    }

    private static Unit nearestEnemy(Unit unit, List<Unit> units) {
        Unit best = null;
        for (Unit other : units) {
            if (other.side != unit.side && (best == null || unit.distance(other) < unit.distance(best))) {
                best = other;
            }
        }
        return best;
    }

    /** Schritt auf das freie Nachbarfeld, das den Abstand zum Ziel verkleinert und die Höhenregel erfüllt. */
    private static boolean step(Unit unit, Unit target, List<Unit> units) {
        int[][] directions = {{1, 0}, {-1, 0}, {0, 1}, {0, -1}};
        int bestX = unit.x;
        int bestY = unit.y;
        int bestDistance = unit.distance(target);
        for (int[] d : directions) {
            int nx = unit.x + d[0];
            int ny = unit.y + d[1];
            if (nx < 0 || ny < 0 || nx >= SIZE || ny >= SIZE || occupied(units, nx, ny)) {
                continue;
            }
            if (Math.abs(height(nx) - height(unit.x)) > 1) {
                continue;
            }
            int distance = Math.abs(nx - target.x) + Math.abs(ny - target.y);
            if (distance < bestDistance) {
                bestDistance = distance;
                bestX = nx;
                bestY = ny;
            }
        }
        if (bestX == unit.x && bestY == unit.y) {
            return false;
        }
        unit.x = bestX;
        unit.y = bestY;
        return true;
    }

    private static boolean occupied(List<Unit> units, int x, int y) {
        for (Unit unit : units) {
            if (unit.x == x && unit.y == y) {
                return true;
            }
        }
        return false;
    }
}
