package de.swfdtf.tools;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Random;
import java.util.Set;

/**
 * Playtest-Bot mit Neugier-Exploration per Novelty-Search ({@code #1412}).
 *
 * <p>Der Bot wählt in jedem Schritt die Aktion, deren Folgezustand am seltensten besucht wurde; Gleichstände
 * entscheidet der Zufall. Nach jedem Ende startet er neu am Anfangszustand. Zum Vergleich dient
 * {@link #randomWalk(Game, long, int, int)}, das gleichverteilt zufällige Aktionen wählt. Die Klasse prüft nur
 * Zustandsmodelle; eine Anbindung an vJava-Projekte und Java-Minispiele folgt separat.</p>
 */
public final class NoveltyPlaytestBot {

    private NoveltyPlaytestBot() {
    }

    /** Zustandsmodell eines Spiels; Zustände sind als {@code long} kodiert. */
    public interface Game {

        /**
         * Anfangszustand jedes Durchlaufs.
         *
         * @return kodierter Anfangszustand
         */
        long initialState();

        /**
         * Anzahl der Aktionen in jedem Zustand.
         *
         * @return Anzahl Aktionen, größer als 0
         */
        int actionCount();

        /**
         * Folgezustand nach einer Aktion.
         *
         * @param state  aktueller Zustand
         * @param action Aktion im Bereich {@code [0, actionCount())}
         * @return Folgezustand
         */
        long apply(long state, int action);

        /**
         * Prüft, ob ein Zustand ein Ende darstellt.
         *
         * @param state Zustand
         * @return {@code true} bei einem Ende
         */
        boolean isEnding(long state);
    }

    /**
     * Ergebnis eines Testlaufs.
     *
     * @param steps          Anzahl ausgeführter Schritte bis zum Abbruch
     * @param endingsFound   Anzahl verschiedener gefundener Enden
     */
    public record Result(int steps, int endingsFound) {
    }

    /**
     * Sucht Enden per Novelty-Search.
     *
     * @param game         Spielmodell
     * @param seed         Startwert des Zufalls für Gleichstände
     * @param totalEndings Anzahl der Enden, bei deren Fund der Lauf endet
     * @param maxSteps     Obergrenze der Schritte
     * @return Ergebnis des Laufs
     */
    public static Result noveltySearch(Game game, long seed, int totalEndings, int maxSteps) {
        return run(game, seed, totalEndings, maxSteps, true);
    }

    /**
     * Sucht Enden mit gleichverteilten Zufallsaktionen, zum Vergleich mit {@link #noveltySearch}.
     *
     * @param game         Spielmodell
     * @param seed         Startwert des Zufalls
     * @param totalEndings Anzahl der Enden, bei deren Fund der Lauf endet
     * @param maxSteps     Obergrenze der Schritte
     * @return Ergebnis des Laufs
     */
    public static Result randomWalk(Game game, long seed, int totalEndings, int maxSteps) {
        return run(game, seed, totalEndings, maxSteps, false);
    }

    private static Result run(Game game, long seed, int totalEndings, int maxSteps, boolean novelty) {
        Random random = new Random(seed);
        Map<Long, Integer> visits = new HashMap<>();
        Set<Long> endings = new HashSet<>();
        long state = game.initialState();
        visits.put(state, 1);
        for (int step = 1; step <= maxSteps; step++) {
            int action = novelty ? leastVisitedAction(game, state, visits, random)
                    : random.nextInt(game.actionCount());
            state = game.apply(state, action);
            visits.merge(state, 1, Integer::sum);
            if (game.isEnding(state)) {
                endings.add(state);
                if (endings.size() >= totalEndings) {
                    return new Result(step, endings.size());
                }
                state = game.initialState();
                visits.merge(state, 1, Integer::sum);
            }
        }
        return new Result(maxSteps, endings.size());
    }

    private static int leastVisitedAction(Game game, long state, Map<Long, Integer> visits, Random random) {
        int bestAction = 0;
        int bestCount = Integer.MAX_VALUE;
        int ties = 0;
        for (int action = 0; action < game.actionCount(); action++) {
            int count = visits.getOrDefault(game.apply(state, action), 0);
            if (count < bestCount) {
                bestCount = count;
                bestAction = action;
                ties = 1;
            } else if (count == bestCount) {
                ties++;
                if (random.nextInt(ties) == 0) {
                    bestAction = action;
                }
            }
        }
        return bestAction;
    }
}
