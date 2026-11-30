package de.swfdtf.gameplay;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.SortedMap;
import java.util.TreeMap;

/**
 * Grid-Taktik-Modul ({@code #3024}, DSL-Modul {@code grid}): rundenbasierte Einheiten auf einem 8×8-Raster mit
 * Spieler- und Gegnerzug. Befehle: {@code move <einheit> <x> <y>} (Manhattan-Reichweite 3, Feld frei),
 * {@code attack <einheit> <ziel>} (benachbart, 3–5 Schaden), {@code end_turn},
 * {@code reset}. Im Gegnerzug rückt in jedem Tick
 * eine Gegnereinheit auf die nächste Spielereinheit zu bzw. greift an; danach beginnt der nächste Spielerzug.
 */
public final class GridTacticsSubsystem extends AbstractGenreSubsystem {

    /** Kantenlänge des Rasters. */
    public static final int SIZE = 8;
    private static final int MOVE_RANGE = 3;

    /** Zugphase. */
    public enum Phase {
        /** Spieler ist am Zug. */
        PLAYER_TURN,
        /** Gegner ist am Zug (wird in Ticks abgearbeitet). */
        ENEMY_TURN,
        /** Eine Seite ist besiegt. */
        FINISHED
    }

    private static final class Unit {
        private final String team;
        private int x;
        private int y;
        private int hp;
        private boolean acted;

        private Unit(String team, int x, int y, int hp) {
            this.team = team;
            this.x = x;
            this.y = y;
            this.hp = hp;
        }
    }

    private final Map<String, Unit> units = new TreeMap<>();
    private Phase phase = Phase.PLAYER_TURN;
    private int round;
    private int enemyCursor;

    /** Erzeugt das Modul. */
    public GridTacticsSubsystem() {
        super("grid_tactics", "grid");
    }

    @Override
    protected void onInitialize() {
        units.clear();
        units.put("p1", new Unit("player", 0, 3, 12));
        units.put("p2", new Unit("player", 0, 4, 12));
        units.put("e1", new Unit("enemy", 7, 3, 10));
        units.put("e2", new Unit("enemy", 7, 4, 10));
        phase = Phase.PLAYER_TURN;
        round = 1;
        enemyCursor = 0;
    }

    /**
     * Liefert die aktuelle Zugphase.
     *
     * @return Phase
     */
    public Phase phase() {
        return phase;
    }

    @Override
    protected void onTick() {
        if (phase != Phase.ENEMY_TURN) {
            return;
        }
        List<String> enemies = alive("enemy");
        if (enemyCursor >= enemies.size()) {
            enemyCursor = 0;
            units.values().forEach(u -> u.acted = false);
            round++;
            phase = Phase.PLAYER_TURN;
            return;
        }
        Unit enemy = units.get(enemies.get(enemyCursor++));
        String target = nearest(enemy, "player");
        if (target == null) {
            return;
        }
        Unit t = units.get(target);
        if (distance(enemy, t) == 1) {
            damage(t, 3 + random().nextInt(3));
            return;
        }
        int nx = enemy.x + Integer.signum(t.x - enemy.x);
        int ny = enemy.y;
        if (nx == enemy.x || occupied(nx, ny)) {
            nx = enemy.x;
            ny = enemy.y + Integer.signum(t.y - enemy.y);
        }
        if (!occupied(nx, ny)) {
            enemy.x = nx;
            enemy.y = ny;
        }
    }

    @Override
    protected String onExecute(String command, List<String> args) {
        switch (command) {
            case "move" -> {
                Unit u = playerUnit(stringArg(args, 0));
                int x = intArg(args, 1);
                int y = intArg(args, 2);
                if (phase != Phase.PLAYER_TURN || u == null || u.acted) {
                    return "rejected:not_ready";
                }
                if (x < 0 || y < 0 || x >= SIZE || y >= SIZE || occupied(x, y)
                        || Math.abs(u.x - x) + Math.abs(u.y - y) > MOVE_RANGE) {
                    return "rejected:invalid_tile";
                }
                u.x = x;
                u.y = y;
                return "ok";
            }
            case "attack" -> {
                Unit u = playerUnit(stringArg(args, 0));
                Unit t = units.get(stringArg(args, 1));
                if (phase != Phase.PLAYER_TURN || u == null || u.acted || t == null || t.hp <= 0
                        || !"enemy".equals(t.team) || distance(u, t) != 1) {
                    return "rejected:invalid_target";
                }
                damage(t, 3 + random().nextInt(3));
                u.acted = true;
                return "ok";
            }
            case "end_turn" -> {
                if (phase != Phase.PLAYER_TURN) {
                    return "rejected:not_player_turn";
                }
                phase = Phase.ENEMY_TURN;
                enemyCursor = 0;
                return "ok";
            }
            case "reset" -> {
                onInitialize();
                return "ok";
            }
            default -> throw new IllegalArgumentException("Unbekannter grid-Befehl: " + command);
        }
    }

    @Override
    protected List<List<String>> onSuggest() {
        List<List<String>> out = new ArrayList<>();
        if (phase == Phase.FINISHED) {
            out.add(List.of("reset"));
            return out;
        }
        if (phase != Phase.PLAYER_TURN) {
            return out;
        }
        for (String id : alive("player")) {
            Unit u = units.get(id);
            if (u.acted) {
                continue;
            }
            String target = nearest(u, "enemy");
            if (target != null && distance(u, units.get(target)) == 1) {
                out.add(List.of("attack", id, target));
            } else if (target != null) {
                Unit t = units.get(target);
                int step = Math.min(MOVE_RANGE, Math.max(0, Math.abs(t.x - u.x) - 1));
                out.add(List.of("move", id, Integer.toString(u.x + Integer.signum(t.x - u.x) * step),
                        Integer.toString(u.y)));
            }
        }
        out.add(List.of("end_turn"));
        return out;
    }

    @Override
    protected void writeSnapshot(SortedMap<String, String> out) {
        out.put("phase", phase.name());
        out.put("round", Integer.toString(round));
        units.forEach((id, u) -> out.put("unit." + id, u.team + "@" + u.x + "," + u.y + " hp=" + u.hp));
    }

    private Unit playerUnit(String id) {
        Unit u = units.get(id);
        return u != null && u.hp > 0 && "player".equals(u.team) ? u : null;
    }

    private List<String> alive(String team) {
        List<String> out = new ArrayList<>();
        units.forEach((id, u) -> {
            if (u.hp > 0 && team.equals(u.team)) {
                out.add(id);
            }
        });
        return out;
    }

    private String nearest(Unit from, String team) {
        String best = null;
        int bestDistance = Integer.MAX_VALUE;
        for (String id : alive(team)) {
            int d = distance(from, units.get(id));
            if (d < bestDistance) {
                bestDistance = d;
                best = id;
            }
        }
        return best;
    }

    private boolean occupied(int x, int y) {
        return units.values().stream().anyMatch(u -> u.hp > 0 && u.x == x && u.y == y);
    }

    private void damage(Unit target, int amount) {
        target.hp = Math.max(0, target.hp - amount);
        if (alive("enemy").isEmpty() || alive("player").isEmpty()) {
            phase = Phase.FINISHED;
        }
    }

    private static int distance(Unit a, Unit b) {
        return Math.abs(a.x - b.x) + Math.abs(a.y - b.y);
    }
}
