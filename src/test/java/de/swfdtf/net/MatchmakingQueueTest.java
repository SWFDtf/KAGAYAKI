package de.swfdtf.net;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5065}: Simulation mit 10 000 Spielern über Regionen und Glicko-2-Ratings bildet Matches mit
 * mittlerer Rating-Differenz unter 100; Toleranz wächst über die Wartezeit und Ping-Grenzen werden durchgesetzt.
 */
class MatchmakingQueueTest {

    @Test
    void tenThousandPlayersFormMatchesWithMeanRatingDifferenceUnder100() {
        MatchmakingQueue queue = new MatchmakingQueue(MatchmakingQueue.Config.defaults());
        Random rnd = new Random(5065);
        String[] regions = {"eu", "na", "ap"};
        Map<Integer, String> playerRegion = new HashMap<>();

        int totalPlayers = 10_000;
        for (int id = 1; id <= totalPlayers; id++) {
            double r = Math.max(600.0, Math.min(2500.0, 1500.0 + rnd.nextGaussian() * 300.0));
            double rd = 40.0 + rnd.nextDouble() * 160.0;
            String region = regions[rnd.nextInt(regions.length)];
            int ping = 15 + rnd.nextInt(85);
            playerRegion.put(id, region);
            assertTrue(queue.enqueue(MatchmakingQueue.Ticket.solo(
                    id, new Glicko2Rating(r, rd, 0.06), region, ping, 0L)));
        }
        assertEquals(totalPlayers, queue.queuedPlayerCount());

        List<MatchmakingQueue.Match> allMatches = new ArrayList<>();
        long[] evalTimes = {0L, 5_000L, 15_000L, 30_000L};
        for (long t : evalTimes) {
            allMatches.addAll(queue.matchmake(t));
        }

        Set<Integer> matchedPlayers = new HashSet<>();
        double totalSpread = 0.0;
        for (MatchmakingQueue.Match match : allMatches) {
            totalSpread += match.ratingSpread();
            for (List<Integer> team : match.teams()) {
                for (int playerId : team) {
                    assertTrue(matchedPlayers.add(playerId), "Spieler doppelt gematcht: " + playerId);
                    assertEquals(match.region(), playerRegion.get(playerId), "Regionen dürfen nicht gemischt werden");
                }
            }
        }

        assertTrue(matchedPlayers.size() >= 9_900,
                "Fast alle 10 000 Spieler müssen gematcht werden, gematcht: " + matchedPlayers.size());
        double meanSpread = totalSpread / allMatches.size();
        assertTrue(meanSpread < 100.0, "Mittlere Rating-Differenz muss < 100 sein, war: " + meanSpread);
    }

    @Test
    void toleranceExpandsOverWaitTimeAndEnforcesPingLimit() {
        MatchmakingQueue.Config cfg = new MatchmakingQueue.Config(1, 2, 50.0, 20.0, 300.0, 100);
        MatchmakingQueue queue = new MatchmakingQueue(cfg);

        // Zu hoher Ping wird abgelehnt
        assertFalse(queue.enqueue(MatchmakingQueue.Ticket.solo(99, Glicko2Rating.initial(), "eu", 150, 0L)));

        // Zwei Spieler mit 180 Rating-Abstand: passen bei t = 0 nicht (Toleranz 50), aber bei t = 8 s (Toleranz 210)
        assertTrue(queue.enqueue(MatchmakingQueue.Ticket.solo(
                1, new Glicko2Rating(1500.0, 60.0, 0.06), "eu", 30, 0L)));
        assertTrue(queue.enqueue(MatchmakingQueue.Ticket.solo(
                2, new Glicko2Rating(1680.0, 60.0, 0.06), "eu", 35, 0L)));

        assertTrue(queue.matchmake(0L).isEmpty());
        List<MatchmakingQueue.Match> later = queue.matchmake(8_000L);
        assertEquals(1, later.size());
        assertEquals(180.0, later.get(0).ratingSpread(), 1.0e-9);
        assertEquals(0, queue.ticketCount());

        // Cancel entfernt wartendes Ticket
        MatchmakingQueue.Ticket solo = MatchmakingQueue.Ticket.solo(3, Glicko2Rating.initial(), "eu", 20, 9_000L);
        assertTrue(queue.enqueue(solo));
        assertTrue(queue.cancel(solo.ticketId()));
        assertEquals(0, queue.queuedPlayerCount());
    }
}
