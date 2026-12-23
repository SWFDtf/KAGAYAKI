package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.lang.management.ManagementFactory;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Akzeptanztest für {@code #1172} (Ergebnismenge): hinter {@code player.pos.} stehen exakt {@code x: Float},
 * {@code y: Float} und die Vec2-Extensions.
 */
class VJavaMemberCompletionTest {

    private static final String SOURCE = """
            module game
            record Vec2(x: Float, y: Float)
            def length(v: Vec2) -> Float:
                return v.x * v.x + v.y * v.y
            record Player(pos: Vec2)
            let player = Player(Vec2(1.0, 2.0))
            let text = player.pos.
            """;

    @Test
    void cursorAfterFieldAccessListsExactlyFieldsAndExtensions() {
        int offset = SOURCE.indexOf("player.pos.") + "player.pos.".length();

        List<String> items = VJavaMemberCompletion.complete(SOURCE, offset);

        assertEquals(List.of("x: Float", "y: Float", "length: (Vec2) -> Float"), items);
    }

    @Test
    void completionLatencyIsMeasuredAndBoundedOnlyOnIdleMachine() {
        int offset = SOURCE.indexOf("player.pos.") + "player.pos.".length();
        VJavaMemberCompletion.complete(SOURCE, offset);
        long best = Long.MAX_VALUE;
        for (int i = 0; i < 20; i++) {
            long start = System.nanoTime();
            VJavaMemberCompletion.complete(SOURCE, offset);
            best = Math.min(best, System.nanoTime() - start);
        }
        System.out.println("VJavaMemberCompletion: bestes Latenz-Ergebnis = " + best / 1_000 + " us");
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        assumeTrue(Runtime.getRuntime().availableProcessors() >= 8 && load >= 0 && load < 6.0,
                "Zeitgrenze nur bei freier Maschine (Kerne >= 8, Last < 3/4 der Kerne)");
        assertTrue(best < 5_000_000L, "Latenz " + best + " ns");
    }
}
