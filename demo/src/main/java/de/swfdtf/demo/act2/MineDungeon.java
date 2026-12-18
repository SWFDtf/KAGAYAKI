package de.swfdtf.demo.act2;

import de.swfdtf.demo.act2.MineDungeonLevel.Ability;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

/**
 * Zwergenmine-Dungeon des Akts 2 ({@code #3042}, {@code snowwhite_mine_dungeon}): drei begehbare Stollen-Ebenen mit
 * Lore-Schienen, Kristalllicht-Rätseln und kooperativen Zwergen-Fähigkeiten sowie ein Breitensuche-Löser, der
 * beweist, dass jede Ebene vom Start bis zum Ausgang begehbar ist.
 *
 * <p>Die Ebenen sind das spielbare Modell; die erzählerische Fassung steht als Labels
 * {@code akt2_stollen_ebene_1..3} in {@code demo/akt2/kapitel/05_zwergenmine.vjava}.</p>
 */
public final class MineDungeon {

    /** Kennung der Dungeon-Erweiterung. */
    public static final String ID = "snowwhite_mine_dungeon";

    private static final int BIT_CRYSTAL = 3;
    private static final int BIT_BRIDGE = 4;
    private static final int[] DX = {1, -1, 0, 0};
    private static final int[] DY = {0, 0, 1, -1};

    private static final List<MineDungeonLevel> LEVELS = List.of(
            new MineDungeonLevel(1, "glitzerstollen", "akt2_stollen_ebene_1", "Der Glitzerstollen",
                    List.of(
                            "#############",
                            "#S..b...K..E#",
                            "#.=========.#",
                            "#...........#",
                            "#############"),
                    Set.of(),
                    CrystalLightPuzzle.parse(List.of(
                            ">.m..",
                            "...#.",
                            "..m.R"))),
            new MineDungeonLevel(2, "wasserstollen", "akt2_stollen_ebene_2", "Der Wasserstollen",
                    List.of(
                            "###############",
                            "#S.a.c#.......#",
                            "#.==..#.......#",
                            "#.....X..~~L..#",
                            "#.....#..#.#..#",
                            "#.b...#..#K#.E#",
                            "###############"),
                    Set.of(Ability.PICKAXE, Ability.WINCH),
                    CrystalLightPuzzle.parse(List.of(
                            ">..m.",
                            ".#...",
                            "...mR"))),
            new MineDungeonLevel(3, "spiegelschacht", "akt2_stollen_ebene_3", "Der Spiegelschacht",
                    List.of(
                            "#################",
                            "#S.a.c.#........#",
                            "#.===..#........#",
                            "#......X..~~~L..#",
                            "#...b..#..#.#...#",
                            "#......#..#K#.E.#",
                            "#################"),
                    Set.of(Ability.PICKAXE, Ability.LANTERN, Ability.WINCH),
                    CrystalLightPuzzle.parse(List.of(
                            ">.m.m.R",
                            ".#.....",
                            "..m.m.."))));

    private MineDungeon() {
    }

    /**
     * Ergebnis einer Begehbarkeitsprüfung.
     *
     * @param steps  Anzahl der Schritte vom Start zum Ausgang (kürzester Weg)
     * @param events Interaktionen in Reihenfolge, z. B. {@code RECRUIT:PICKAXE}, {@code CRYSTAL}, {@code BRIDGE},
     *               {@code EXIT}
     */
    public record Walkthrough(int steps, List<String> events) {

        /** Kapselt die Ereignisliste unveränderlich. */
        public Walkthrough {
            events = Collections.unmodifiableList(new ArrayList<>(events));
        }
    }

    /**
     * Liefert die drei Ebenen des Dungeons.
     *
     * @return unveränderliche Liste (Ebene 1 bis 3)
     */
    public static List<MineDungeonLevel> levels() {
        return LEVELS;
    }

    /**
     * Sucht per Breitensuche den kürzesten Weg vom Start {@code S} zum Ausgang {@code E} einschließlich aller
     * nötigen Interaktionen (Zwerge anschließen, Rätsel lösen, Lore-Brücke legen, Tor öffnen).
     *
     * @param level Ebene
     * @return Begehung oder leer, wenn der Ausgang nicht erreichbar ist
     */
    public static Optional<Walkthrough> solve(MineDungeonLevel level) {
        Objects.requireNonNull(level, "level");
        int w = level.width();
        int h = level.height();
        int sx = -1;
        int sy = -1;
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                if (level.tile(x, y) == 'S') {
                    sx = x;
                    sy = y;
                }
            }
        }
        if (sx < 0) {
            return Optional.empty();
        }
        boolean puzzleSolvable = level.puzzle().solve().isPresent();
        int states = w * h * 32;
        int[] dist = new int[states];
        int[] parent = new int[states];
        Arrays.fill(dist, -1);
        ArrayDeque<Integer> queue = new ArrayDeque<>();
        int start = encode(sx, sy, 0, w, h);
        dist[start] = 0;
        parent[start] = -1;
        queue.add(start);
        while (!queue.isEmpty()) {
            int cur = queue.poll();
            int mask = cur / (w * h);
            int cell = cur % (w * h);
            int cx = cell % w;
            int cy = cell / w;
            if (level.tile(cx, cy) == 'E') {
                return Optional.of(new Walkthrough(dist[cur], events(level, cur, parent, w, h)));
            }
            for (int d = 0; d < 4; d++) {
                int nx = cx + DX[d];
                int ny = cy + DY[d];
                char t = level.tile(nx, ny);
                if (!passable(level, t, mask)) {
                    continue;
                }
                int nmask = mask | effect(level, t, mask, puzzleSolvable);
                int next = encode(nx, ny, nmask, w, h);
                if (dist[next] < 0) {
                    dist[next] = dist[cur] + 1;
                    parent[next] = cur;
                    queue.add(next);
                }
            }
        }
        return Optional.empty();
    }

    private static int encode(int x, int y, int mask, int w, int h) {
        return mask * w * h + y * w + x;
    }

    private static boolean passable(MineDungeonLevel level, char tile, int mask) {
        return switch (tile) {
            case '#' -> false;
            case 'X' -> {
                Set<Ability> party = party(mask);
                yield !level.gateAbilities().isEmpty() && party.containsAll(level.gateAbilities());
            }
            case '~' -> (mask & (1 << BIT_BRIDGE)) != 0;
            case 'E' -> (mask & (1 << BIT_CRYSTAL)) != 0;
            default -> true;
        };
    }

    private static int effect(MineDungeonLevel level, char tile, int mask, boolean puzzleSolvable) {
        for (Ability ability : Ability.values()) {
            if (tile == ability.tile()) {
                return 1 << ability.ordinal();
            }
        }
        if (tile == 'K' && puzzleSolvable && party(mask).contains(Ability.LANTERN)) {
            return 1 << BIT_CRYSTAL;
        }
        if (tile == 'L' && party(mask).contains(Ability.WINCH)) {
            return 1 << BIT_BRIDGE;
        }
        return 0;
    }

    private static Set<Ability> party(int mask) {
        Set<Ability> party = EnumSet.noneOf(Ability.class);
        for (Ability ability : Ability.values()) {
            if ((mask & (1 << ability.ordinal())) != 0) {
                party.add(ability);
            }
        }
        return party;
    }

    private static List<String> events(MineDungeonLevel level, int last, int[] parent, int w, int h) {
        List<Integer> chain = new ArrayList<>();
        for (int s = last; s >= 0; s = parent[s]) {
            chain.add(s);
        }
        Collections.reverse(chain);
        List<String> events = new ArrayList<>();
        int previousMask = 0;
        for (int state : chain) {
            int mask = state / (w * h);
            int cell = state % (w * h);
            char tile = level.tile(cell % w, cell / w);
            int gained = mask & ~previousMask;
            for (Ability ability : Ability.values()) {
                if ((gained & (1 << ability.ordinal())) != 0) {
                    events.add("RECRUIT:" + ability.name());
                }
            }
            if ((gained & (1 << BIT_CRYSTAL)) != 0) {
                events.add("CRYSTAL");
            }
            if ((gained & (1 << BIT_BRIDGE)) != 0) {
                events.add("BRIDGE");
            }
            if (tile == 'X' && !events.contains("GATE")) {
                events.add("GATE");
            }
            if (tile == 'E') {
                events.add("EXIT");
            }
            previousMask = mask;
        }
        return events;
    }
}
