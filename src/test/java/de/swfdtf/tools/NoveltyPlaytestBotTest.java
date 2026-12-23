package de.swfdtf.tools;

import de.swfdtf.tools.NoveltyPlaytestBot.Game;
import de.swfdtf.tools.NoveltyPlaytestBot.Result;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link NoveltyPlaytestBot} ({@code #1412}) auf einem Labyrinth-Minispiel. */
class NoveltyPlaytestBotTest {

    private static final int WIDTH = 6;
    private static final int HEIGHT = 6;
    private static final int ALL_KEYS = 0b111;
    private static final int SEEDS = 20;
    private static final int MAX_STEPS = 2_000_000;

    /** Labyrinth mit drei Schlüsseln; jedes Ende zählt nur mit allen Schlüsseln. */
    private static final class Labyrinth implements Game {
        private static final int[][] KEYS = {{1, 1}, {4, 1}, {2, 4}};
        private static final int[][] ENDINGS = {{5, 5}, {0, 5}, {5, 0}};
        private static final int[][] MOVES = {{0, -1}, {1, 0}, {0, 1}, {-1, 0}};

        @Override
        public long initialState() {
            return encode(0, 0, 0);
        }

        @Override
        public int actionCount() {
            return MOVES.length;
        }

        @Override
        public long apply(long state, int action) {
            int x = (int) (state & 0xFF) % WIDTH;
            int y = (int) (state & 0xFF) / WIDTH;
            int mask = (int) (state >>> 8);
            int nx = Math.min(WIDTH - 1, Math.max(0, x + MOVES[action][0]));
            int ny = Math.min(HEIGHT - 1, Math.max(0, y + MOVES[action][1]));
            for (int k = 0; k < KEYS.length; k++) {
                if (KEYS[k][0] == nx && KEYS[k][1] == ny) {
                    mask |= 1 << k;
                }
            }
            return encode(nx, ny, mask);
        }

        @Override
        public boolean isEnding(long state) {
            int cell = (int) (state & 0xFF);
            int x = cell % WIDTH;
            int y = cell / WIDTH;
            int mask = (int) (state >>> 8);
            if (mask != ALL_KEYS) {
                return false;
            }
            return Arrays.stream(ENDINGS).anyMatch(e -> e[0] == x && e[1] == y);
        }

        private static long encode(int x, int y, int mask) {
            return ((long) mask << 8) | (y * WIDTH + x);
        }
    }

    @Test
    void noveltySearchFindsAllHiddenEndingsOnLabyrinth() {
        Result result = NoveltyPlaytestBot.noveltySearch(new Labyrinth(), 1L, 3, MAX_STEPS);
        assertEquals(3, result.endingsFound());
        assertTrue(result.steps() < MAX_STEPS, "alle Enden müssen innerhalb des Limits gefunden werden");
    }

    @Test
    void noveltySearchFindsEndingsSignificantlyFasterThanRandomWalk() {
        List<Integer> novelty = new ArrayList<>();
        List<Integer> random = new ArrayList<>();
        for (long seed = 1; seed <= SEEDS; seed++) {
            Result noveltyResult = NoveltyPlaytestBot.noveltySearch(new Labyrinth(), seed, 3, MAX_STEPS);
            Result randomResult = NoveltyPlaytestBot.randomWalk(new Labyrinth(), seed, 3, MAX_STEPS);
            assertEquals(3, noveltyResult.endingsFound());
            assertEquals(3, randomResult.endingsFound());
            novelty.add(noveltyResult.steps());
            random.add(randomResult.steps());
        }
        double noveltyMean = novelty.stream().mapToInt(Integer::intValue).average().orElseThrow();
        double randomMean = random.stream().mapToInt(Integer::intValue).average().orElseThrow();
        assertTrue(noveltyMean * 2.0 <= randomMean,
                "Novelty-Mittel " + noveltyMean + " muss höchstens halb so groß sein wie Zufalls-Mittel " + randomMean);
    }
}
