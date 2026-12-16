package de.swfdtf.narrative;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4240}: Innerhalb des Cooldown-Fensters wird keine Bark-ID zweimal hintereinander
 * selektiert.
 */
class BarkCooldownFilterTest {

    private static final CharacterId DWARF = CharacterId.of("dwarf");
    private static final BarkContext CONTEXT = new BarkContext("mine", "rain", 600, Set.of(), Set.of());

    private static BarkQueryEngine engine(int rules) {
        BarkQueryEngine engine = new BarkQueryEngine();
        for (int i = 0; i < rules; i++) {
            engine.register(BarkRule.any("b" + i, "Zeile " + i, rules - i));
        }
        return engine;
    }

    private static String pick(BarkCooldownFilter filter, BarkQueryEngine engine, long now) {
        return filter.select(engine, CONTEXT, DWARF, "idle", now).map(m -> m.rule().id()).orElse(null);
    }

    @Test
    void noIdIsSelectedTwiceWithinTheCooldownWindow() {
        for (int capacity : new int[] {1, 2, 16}) {
            BarkCooldownFilter filter = new BarkCooldownFilter(1_000, 0, capacity);
            BarkQueryEngine engine = engine(3);
            Random random = new Random(7);
            Map<String, Long> playedAt = new HashMap<>();
            String previous = null;
            long now = 0;
            for (int i = 0; i < 2_000; i++) {
                now += random.nextInt(400);
                String id = pick(filter, engine, now);
                if (id == null) {
                    continue;
                }
                if (id.equals(previous)) {
                    assertTrue(now - playedAt.get(id) >= 1_000, "Wiederholung im Fenster bei Schritt " + i);
                }
                if (capacity >= 3 && playedAt.containsKey(id)) {
                    assertTrue(now - playedAt.get(id) >= 1_000, "Sperre verletzt bei Schritt " + i);
                }
                playedAt.put(id, now);
                previous = id;
            }
            assertNotEquals(0, playedAt.size());
        }
    }

    @Test
    void locksByTimeAndSceneAndPerSpeakerAndCategory() {
        BarkCooldownFilter filter = new BarkCooldownFilter(100, 2, 8);
        BarkQueryEngine engine = engine(1);
        assertEquals("b0", pick(filter, engine, 0));
        assertEquals(null, pick(filter, engine, 50), "einzige Zeile gesperrt: keine Wiederholung");
        assertEquals(null, pick(filter, engine, 500), "Zeit abgelaufen, Szenensperre aktiv");
        filter.advanceScene();
        assertEquals(null, pick(filter, engine, 600));
        filter.advanceScene();
        assertEquals("b0", pick(filter, engine, 700));
        filter.advanceScene();
        filter.advanceScene();
        assertEquals(null, pick(filter, engine, 750), "Szenen abgelaufen, Zeitsperre aktiv");

        assertTrue(filter.select(engine, CONTEXT, CharacterId.of("hunter"), "idle", 750).isPresent());
        assertTrue(filter.select(engine, CONTEXT, DWARF, "combat", 750).isPresent());
    }
}
