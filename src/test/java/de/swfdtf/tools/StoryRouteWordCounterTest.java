package de.swfdtf.tools;

import de.swfdtf.narrative.ChoiceEdge;
import de.swfdtf.narrative.StoryGraph;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Akzeptanztest für {@code #4236}: JSON-Report stimmt auf einem deterministischen 10-Pfad-Testgraphen exakt.
 *
 * <p>Graph: {@code start} → {@code a1|a2} → {@code b1..b5} → {@code ending_x}. Wortzahlen: start 100, a1 10, a2 20,
 * b1..b5 = 1..5, ending_x 50. Routen = 150 + a + b, also {@code 161..165} (a1) und {@code 171..175} (a2). Zehn Werte,
 * sortiert {@code 161,162,163,164,165,171,172,173,174,175}: Median = {@code (165 + 171) / 2 = 168}.</p>
 */
class StoryRouteWordCounterTest {

    private static StoryGraph tenRouteStory() {
        StoryGraph.Builder builder = StoryGraph.builder().scene("start", "start", "t.vjava", 1);
        builder.scene("a1", "a1", "t.vjava", 2).scene("a2", "a2", "t.vjava", 3);
        for (int i = 1; i <= 5; i++) {
            builder.scene("b" + i, "b" + i, "t.vjava", 3 + i);
        }
        builder.scene("ending_x", "ending_x", "t.vjava", 20);
        builder.edge("start", "a1", ChoiceEdge.Kind.CHOICE, "A1", null, 2);
        builder.edge("start", "a2", ChoiceEdge.Kind.CHOICE, "A2", null, 3);
        for (String a : List.of("a1", "a2")) {
            for (int i = 1; i <= 5; i++) {
                builder.edge(a, "b" + i, ChoiceEdge.Kind.CHOICE, "B" + i, null, 4);
            }
        }
        for (int i = 1; i <= 5; i++) {
            builder.edge("b" + i, "ending_x", ChoiceEdge.Kind.JUMP, null, null, 5);
        }
        return builder.build();
    }

    private static Map<String, Integer> words() {
        return Map.of("start", 100, "a1", 10, "a2", 20,
                "b1", 1, "b2", 2, "b3", 3, "b4", 4, "b5", 5, "ending_x", 50);
    }

    @Test
    void tenRouteReportMatchesHandComputedValuesExactly() {
        StoryRouteWordCounter.Report report = new StoryRouteWordCounter()
                .analyze(tenRouteStory(), "start", words(), Set.of("ending_x"));

        assertEquals(1, report.endings().size());
        StoryRouteWordCounter.EndingStats stats = report.endings().get(0);
        assertEquals("ending_x", stats.endingKey());
        assertEquals(10, stats.routeCount());
        assertEquals(161, stats.minWords());
        assertEquals(175, stats.maxWords());
        assertEquals(168, stats.medianWords());
    }

    @Test
    void jsonReportIsExactlyAsExpected() {
        StoryRouteWordCounter counter = new StoryRouteWordCounter();
        String json = counter.toJson(counter.analyze(tenRouteStory(), "start", words(), Set.of("ending_x")));

        assertEquals("{\"entryKey\":\"start\",\"endings\":[{\"endingKey\":\"ending_x\",\"routeCount\":10,"
                + "\"minWords\":161,\"maxWords\":175,\"medianWords\":168}]}", json);
    }

    @Test
    void unknownEndingIsRejected() {
        assertThrows(IllegalArgumentException.class, () -> new StoryRouteWordCounter()
                .analyze(tenRouteStory(), "start", words(), Set.of("gibt_es_nicht")));
    }

    @Test
    void negativeWordCountIsRejected() {
        Map<String, Integer> bad = Map.of("start", -1);
        assertThrows(IllegalArgumentException.class, () -> new StoryRouteWordCounter()
                .analyze(tenRouteStory(), "start", bad, Set.of("ending_x")));
    }
}
