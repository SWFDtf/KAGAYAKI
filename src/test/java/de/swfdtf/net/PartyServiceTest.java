package de.swfdtf.net;

import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5067}: Party aus vier Spielern landet in allen Matchmaking-Durchläufen stets im selben Match
 * und selben Team; Leader-Rechte und atomarer Lobby-Beitritt funktionieren konsistent.
 */
class PartyServiceTest {

    @Test
    void partyOfFourAlwaysLandsInSameMatchAndSameTeam() {
        PartyService partyService = new PartyService();
        PartyService.PartyInfo party = partyService.createParty(1, 4);
        assertNotNull(party);
        for (int member = 2; member <= 4; member++) {
            assertEquals(PartyService.Result.OK, partyService.invite(party.partyId(), 1, member));
            assertEquals(PartyService.Result.OK, partyService.acceptInvite(party.partyId(), member));
        }
        List<Integer> partyMembers = List.of(1, 2, 3, 4);
        assertEquals(partyMembers, partyService.party(party.partyId()).members());

        Random rnd = new Random(5067);
        int rounds = 50;
        for (int round = 0; round < rounds; round++) {
            MatchmakingQueue queue = new MatchmakingQueue(MatchmakingQueue.Config.forTeams(4, 2));
            Map<Integer, Glicko2Rating> ratings = new HashMap<>();
            for (int m : partyMembers) {
                ratings.put(m, new Glicko2Rating(1450.0 + rnd.nextDouble() * 100.0, 80.0, 0.06));
            }
            MatchmakingQueue.Ticket partyTicket = partyService.enqueueForMatchmaking(
                    party.partyId(), 1, queue, ratings, "eu", 35, 0L);
            assertNotNull(partyTicket);

            // 60 Solo-Spieler mit gemischten Ratings einreihen
            for (int solo = 100; solo < 160; solo++) {
                double r = 1350.0 + rnd.nextDouble() * 300.0;
                assertTrue(queue.enqueue(MatchmakingQueue.Ticket.solo(
                        solo, new Glicko2Rating(r, 80.0, 0.06), "eu", 30 + rnd.nextInt(40), 0L)));
            }

            List<MatchmakingQueue.Match> matches = queue.matchmake(10_000L);
            MatchmakingQueue.Match partyMatch = null;
            for (MatchmakingQueue.Match m : matches) {
                for (List<Integer> team : m.teams()) {
                    if (team.contains(1)) {
                        partyMatch = m;
                        break;
                    }
                }
            }
            assertNotNull(partyMatch, "Party muss in Runde " + round + " gematcht werden");

            boolean allInSameTeam = false;
            for (List<Integer> team : partyMatch.teams()) {
                if (team.containsAll(partyMembers)) {
                    allInSameTeam = true;
                }
            }
            assertTrue(allInSameTeam,
                    "Alle vier Party-Mitglieder müssen in Runde " + round + " im selben Team landen");
        }
    }

    @Test
    void enforcesLeaderRightsHandoverAndAtomicLobbyJoin() {
        PartyService partyService = new PartyService();
        PartyService.PartyInfo p = partyService.createParty(10, 4);
        assertNull(partyService.createParty(10, 4));

        assertEquals(PartyService.Result.OK, partyService.invite(p.partyId(), 10, 11));
        assertEquals(PartyService.Result.OK, partyService.acceptInvite(p.partyId(), 11));
        assertEquals(PartyService.Result.OK, partyService.invite(p.partyId(), 10, 12));
        assertEquals(PartyService.Result.OK, partyService.acceptInvite(p.partyId(), 12));

        // Nicht-Leader darf weder einladen noch kicken noch promoten
        assertEquals(PartyService.Result.NOT_LEADER, partyService.invite(p.partyId(), 11, 13));
        assertEquals(PartyService.Result.NOT_LEADER, partyService.kick(p.partyId(), 11, 12));
        assertEquals(PartyService.Result.NOT_LEADER, partyService.promoteLeader(p.partyId(), 11, 12));

        // Atomarer Lobby-Beitritt: Raum mit nur 2 freien Plätzen für 3er-Party scheitert ohne Teil-Beitritt
        LobbyService lobby = new LobbyService(LobbyService.Config.defaults());
        LobbyService.CreateResult tightRoom = lobby.createRoom(99, "Eng", 3, null, Map.of());
        assertEquals(PartyService.Result.LOBBY_FAILED,
                partyService.joinLobby(p.partyId(), 10, lobby, tightRoom.roomId(), null));
        assertNull(lobby.roomOf(10));
        assertNull(lobby.roomOf(11));

        // Raum mit ausreichend Platz nimmt alle 3 Mitglieder gemeinsam auf
        LobbyService.CreateResult bigRoom = lobby.createRoom(98, "Groß", 6, "pw", Map.of());
        assertEquals(PartyService.Result.OK,
                partyService.joinLobby(p.partyId(), 10, lobby, bigRoom.roomId(), "pw"));
        assertEquals(bigRoom.roomId(), lobby.roomOf(10));
        assertEquals(bigRoom.roomId(), lobby.roomOf(11));
        assertEquals(bigRoom.roomId(), lobby.roomOf(12));

        // Leader verlässt Party -> dienstältestes Mitglied (11) übernimmt
        assertEquals(PartyService.Result.OK, partyService.leave(10));
        assertEquals(11, partyService.party(p.partyId()).leaderId());
        assertEquals(PartyService.Result.OK, partyService.kick(p.partyId(), 11, 12));
        assertEquals(PartyService.Result.OK, partyService.leave(11));
        assertEquals(0, partyService.partyCount());
    }
}
