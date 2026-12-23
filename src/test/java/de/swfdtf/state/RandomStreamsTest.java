package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests für isolierte deterministische Zufallsströme ({@code #1161}).
 */
class RandomStreamsTest {

    private static List<Integer> enemyDraws(RandomStreams streams, int count, boolean particlesInBetween) {
        List<Integer> draws = new ArrayList<>();
        Xoroshiro128PlusPlus particles = streams.stream("particles");
        for (int i = 0; i < count; i++) {
            if (particlesInBetween) {
                for (int p = 0; p < 1_000; p++) {
                    particles.nextLong();
                }
            }
            draws.add(streams.stream("enemy_ai").nextInt(1_000));
        }
        return draws;
    }

    @Test
    void addingParticleRandomnessDoesNotChangeEnemyAiSequence() {
        List<Integer> withoutParticles = enemyDraws(new RandomStreams(2024), 500, false);
        List<Integer> withParticles = enemyDraws(new RandomStreams(2024), 500, true);
        assertEquals(withoutParticles, withParticles);
    }

    @Test
    void sameSeedReproducesAndDistinctNamesDiverge() {
        RandomStreams a = new RandomStreams(99);
        RandomStreams b = new RandomStreams(99);
        assertEquals(a.stream("coroutine").nextLong(), b.stream("coroutine").nextLong());
        assertNotEquals(new RandomStreams(99).stream("coroutine").nextLong(),
                new RandomStreams(99).stream("steering").nextLong());
        assertSame(a.stream("coroutine"), a.stream("coroutine"));
    }

    @Test
    void generatorRejectsAllZeroState() {
        assertThrows(IllegalArgumentException.class, () -> new Xoroshiro128PlusPlus(0, 0));
        assertThrows(IllegalArgumentException.class, () -> new Xoroshiro128PlusPlus(1, 1).nextInt(0));
    }
}
