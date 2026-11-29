package de.swfdtf.narrative;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Optional;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4224}: Bark-Query-Engine liefert bei 10.000 registrierten Regeln den besten Treffer in
 * {@code < 0,3 ms} pro Abfrage (bester Messdurchlauf nach Warmup, Nanosekunden).
 */
class BarkQueryEngineTest {

    private static final String[] WEATHER = {"sonne", "regen", "nebel", "schnee", "gewitter"};
    private static final String[] CHARS = {"schneewittchen", "zwerg_1", "zwerg_2", "zwerg_3", "jaeger", "prinz",
        "koenigin", "spiegel"};

    @Test
    void picksBestMatchByPriorityThenSpecificity() {
        BarkQueryEngine engine = new BarkQueryEngine();
        engine.register(BarkRule.any("fallback", "Hm.", 0));
        engine.register(new BarkRule("wald", "Der Wald ist still.", 1, "wald", null, -1, -1,
                Set.of(), Set.of(), Set.of()));
        engine.register(new BarkRule("wald_regen", "Es tropft von den Tannen.", 1, "wald", "regen", -1, -1,
                Set.of(), Set.of(), Set.of()));
        engine.register(new BarkRule("nacht_zwerge", "Hei-ho, Feierabend!", 1, null, null, 1200, 300,
                Set.of("zwerg_1", "zwerg_2"), Set.of(), Set.of("apfel_gegessen")));
        engine.register(new BarkRule("story", "Der Spiegel lügt nicht.", 5, null, null, -1, -1,
                Set.of(), Set.of("spiegel_befragt"), Set.of()));

        assertEquals("wald_regen", id(engine.query(ctx("wald", "regen", 600, Set.of(), Set.of()))));
        assertEquals("wald", id(engine.query(ctx("wald", "sonne", 600, Set.of(), Set.of()))));
        assertEquals("nacht_zwerge", id(engine.query(ctx("wald", "sonne", 60,
                Set.of("zwerg_1", "zwerg_2", "prinz"), Set.of()))));
        assertEquals("wald", id(engine.query(ctx("wald", "sonne", 60,
                Set.of("zwerg_1", "zwerg_2"), Set.of("apfel_gegessen")))));
        assertEquals("story", id(engine.query(ctx("schloss", "nebel", 60, Set.of(), Set.of("spiegel_befragt")))));
        assertEquals("fallback", id(engine.query(ctx("schloss", "nebel", 700, Set.of(), Set.of()))));
    }

    @Test
    void tenThousandRulesQueryBelowPointThreeMillisecondsAndMatchLinearReference() {
        Random rnd = new Random(4224L);
        BarkQueryEngine engine = new BarkQueryEngine();
        for (int i = 0; i < 10_000; i++) {
            engine.register(randomRule(rnd, i));
        }
        assertEquals(10_000, engine.size());

        BarkContext[] queries = new BarkContext[512];
        for (int i = 0; i < queries.length; i++) {
            queries[i] = randomContext(rnd);
        }
        for (int i = 0; i < 200; i++) {
            BarkContext q = queries[i];
            assertEquals(engine.queryLinear(q), engine.query(q), "Abfrage " + i);
        }

        long sink = 0;
        for (int warm = 0; warm < 20; warm++) {
            for (BarkContext q : queries) {
                sink += engine.query(q).map(BarkQueryEngine.BarkMatch::score).orElse(0L);
            }
        }
        long best = Long.MAX_VALUE;
        for (int run = 0; run < 15; run++) {
            long start = System.nanoTime();
            for (BarkContext q : queries) {
                sink += engine.query(q).map(BarkQueryEngine.BarkMatch::score).orElse(0L);
            }
            best = Math.min(best, (System.nanoTime() - start) / queries.length);
        }
        assertTrue(sink != 42, "Ergebnis verwenden");
        System.out.printf("Bark-Query: bester Durchlauf %.4f ms pro Abfrage bei 10.000 Regeln%n", best / 1e6);
        assertTrue(best < 300_000L, "Abfrage dauerte " + best + " ns (Grenze 0,3 ms)");
    }

    private static BarkRule randomRule(Random rnd, int i) {
        String location = rnd.nextInt(10) == 0 ? null : "ort_" + rnd.nextInt(200);
        String weather = rnd.nextBoolean() ? null : WEATHER[rnd.nextInt(WEATHER.length)];
        int from = -1;
        int to = -1;
        if (rnd.nextInt(3) == 0) {
            from = rnd.nextInt(BarkRule.MINUTES_PER_DAY);
            to = (from + 60 + rnd.nextInt(600)) % BarkRule.MINUTES_PER_DAY;
        }
        Set<String> party = new HashSet<>();
        for (int k = rnd.nextInt(3); k > 0; k--) {
            party.add(CHARS[rnd.nextInt(CHARS.length)]);
        }
        Set<String> flags = new HashSet<>();
        for (int k = rnd.nextInt(3); k > 0; k--) {
            flags.add("flag_" + rnd.nextInt(300));
        }
        Set<String> forbidden = new HashSet<>();
        if (rnd.nextInt(4) == 0) {
            forbidden.add("flag_" + rnd.nextInt(300));
        }
        forbidden.removeAll(flags);
        return new BarkRule("r" + i, "Zeile " + i, rnd.nextInt(10), location, weather, from, to, party, flags,
                forbidden);
    }

    private static BarkContext randomContext(Random rnd) {
        Set<String> party = new HashSet<>();
        for (String c : CHARS) {
            if (rnd.nextInt(3) == 0) {
                party.add(c);
            }
        }
        Set<String> flags = new HashSet<>();
        for (int k = 0; k < 40; k++) {
            flags.add("flag_" + rnd.nextInt(300));
        }
        return ctx("ort_" + rnd.nextInt(200), WEATHER[rnd.nextInt(WEATHER.length)],
                rnd.nextInt(BarkRule.MINUTES_PER_DAY), party, flags);
    }

    private static BarkContext ctx(String loc, String weather, int minute, Set<String> party, Set<String> flags) {
        return new BarkContext(loc, weather, minute, party, flags);
    }

    private static String id(Optional<BarkQueryEngine.BarkMatch> match) {
        return match.map(m -> m.rule().id()).orElse(null);
    }
}
