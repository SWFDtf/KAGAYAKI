package de.swfdtf.net;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Party- und Gruppensystem ({@code #5067}): Spieler bilden geschlossene Gruppen mit Leader-Rechten (Einladen,
 * Kicken, Leader-Übergabe), die atomar gemeinsam in {@link LobbyService}-Räume und als ungeteiltes Team-Ticket
 * in {@link MatchmakingQueue} eintreten.
 *
 * <p>Verlässt der Party-Leader die Gruppe, übernimmt deterministisch das dienstälteste verbleibende Mitglied; eine
 * leere Party wird automatisch aufgelöst. Nicht thread-sicher.</p>
 */
public final class PartyService {

    /**
     * Ergebnisstatus einer Party-Operation.
     */
    public enum Result {
        /** Erfolgreich ausgeführt. */
        OK,
        /** Party existiert nicht. */
        NOT_FOUND,
        /** Spieler befindet sich bereits in einer Party. */
        ALREADY_IN_PARTY,
        /** Nur der Party-Leader darf diese Aktion ausführen. */
        NOT_LEADER,
        /** Maximale Gruppengröße erreicht. */
        PARTY_FULL,
        /** Spieler ist kein Mitglied dieser Party. */
        NOT_MEMBER,
        /** Keine gültige Einladung vorhanden. */
        NOT_INVITED,
        /** Ungültige Parameter. */
        INVALID_ARGUMENT,
        /** Gemeinsamer Lobby-Beitritt fehlgeschlagen (z. B. zu wenig freie Plätze). */
        LOBBY_FAILED
    }

    /**
     * Unveränderliche Momentaufnahme einer Party.
     *
     * @param partyId  eindeutige Party-ID
     * @param leaderId Spieler-ID des aktuellen Leaders
     * @param members  Mitglieder in Beitrittsreihenfolge
     * @param maxSize  maximale Mitgliederzahl
     */
    public record PartyInfo(String partyId, int leaderId, List<Integer> members, int maxSize) {
    }

    private static final class Party {
        final String id;
        final int maxSize;
        int leaderId;
        final LinkedHashSet<Integer> members = new LinkedHashSet<>();
        final Set<Integer> invites = new HashSet<>();

        Party(String id, int leaderId, int maxSize) {
            this.id = id;
            this.leaderId = leaderId;
            this.maxSize = maxSize;
            this.members.add(leaderId);
        }

        PartyInfo snapshot() {
            return new PartyInfo(id, leaderId, List.copyOf(members), maxSize);
        }
    }

    private final Map<String, Party> parties = new LinkedHashMap<>();
    private final Map<Integer, String> playerToParty = new HashMap<>();
    private long nextPartySeq = 1L;
    private long nextTicketSeq = 1L;

    /**
     * Erzeugt einen neuen Party-Dienst.
     */
    public PartyService() {
    }

    /**
     * Erstellt eine neue Party mit {@code leaderId} als erstem Mitglied und Leader.
     *
     * @param leaderId Spieler-ID des Gründers
     * @param maxSize  maximale Gruppengröße ({@code >= 2})
     * @return Momentaufnahme der neuen Party oder {@code null}, falls der Spieler bereits in einer Party ist
     * @throws IllegalArgumentException bei {@code maxSize < 2}
     */
    public PartyInfo createParty(int leaderId, int maxSize) {
        if (maxSize < 2) {
            throw new IllegalArgumentException("maxSize muss >= 2 sein");
        }
        if (playerToParty.containsKey(leaderId)) {
            return null;
        }
        String id = "party-" + (nextPartySeq++);
        Party party = new Party(id, leaderId, maxSize);
        parties.put(id, party);
        playerToParty.put(leaderId, id);
        return party.snapshot();
    }

    /**
     * Lädt einen Spieler in eine Party ein (nur für den Party-Leader erlaubt).
     *
     * @param partyId        Party-ID
     * @param actorId        ausführender Spieler (muss Leader sein)
     * @param targetPlayerId einzuladender Spieler
     * @return Statuscode
     */
    public Result invite(String partyId, int actorId, int targetPlayerId) {
        Party party = parties.get(partyId);
        if (party == null) {
            return Result.NOT_FOUND;
        }
        if (party.leaderId != actorId) {
            return Result.NOT_LEADER;
        }
        if (party.members.size() >= party.maxSize) {
            return Result.PARTY_FULL;
        }
        if (playerToParty.containsKey(targetPlayerId)) {
            return Result.ALREADY_IN_PARTY;
        }
        party.invites.add(targetPlayerId);
        return Result.OK;
    }

    /**
     * Nimmt eine bestehende Party-Einladung an.
     *
     * @param partyId  Party-ID
     * @param playerId annehmender Spieler
     * @return Statuscode
     */
    public Result acceptInvite(String partyId, int playerId) {
        Party party = parties.get(partyId);
        if (party == null) {
            return Result.NOT_FOUND;
        }
        if (playerToParty.containsKey(playerId)) {
            return Result.ALREADY_IN_PARTY;
        }
        if (!party.invites.remove(playerId)) {
            return Result.NOT_INVITED;
        }
        if (party.members.size() >= party.maxSize) {
            return Result.PARTY_FULL;
        }
        party.members.add(playerId);
        playerToParty.put(playerId, partyId);
        return Result.OK;
    }

    /**
     * Entfernt ein Mitglied aus der Party (nur für den Party-Leader erlaubt; Selbst-Kick nicht zulässig).
     *
     * @param partyId        Party-ID
     * @param actorId        ausführender Leader
     * @param targetPlayerId zu entfernendes Mitglied
     * @return Statuscode
     */
    public Result kick(String partyId, int actorId, int targetPlayerId) {
        Party party = parties.get(partyId);
        if (party == null) {
            return Result.NOT_FOUND;
        }
        if (party.leaderId != actorId) {
            return Result.NOT_LEADER;
        }
        if (actorId == targetPlayerId) {
            return Result.INVALID_ARGUMENT;
        }
        if (!party.members.remove(targetPlayerId)) {
            return Result.NOT_MEMBER;
        }
        playerToParty.remove(targetPlayerId);
        return Result.OK;
    }

    /**
     * Überträgt die Leader-Rechte an ein anderes Mitglied.
     *
     * @param partyId     Party-ID
     * @param actorId     aktueller Leader
     * @param newLeaderId Zielmitglied
     * @return Statuscode
     */
    public Result promoteLeader(String partyId, int actorId, int newLeaderId) {
        Party party = parties.get(partyId);
        if (party == null) {
            return Result.NOT_FOUND;
        }
        if (party.leaderId != actorId) {
            return Result.NOT_LEADER;
        }
        if (!party.members.contains(newLeaderId)) {
            return Result.NOT_MEMBER;
        }
        party.leaderId = newLeaderId;
        return Result.OK;
    }

    /**
     * Lässt einen Spieler seine aktuelle Party verlassen. Verlässt der Leader die Gruppe, rückt das dienstälteste
     * verbleibende Mitglied nach; leere Gruppen werden aufgelöst.
     *
     * @param playerId Spieler-ID
     * @return Statuscode
     */
    public Result leave(int playerId) {
        String partyId = playerToParty.remove(playerId);
        if (partyId == null) {
            return Result.NOT_MEMBER;
        }
        Party party = parties.get(partyId);
        if (party == null) {
            return Result.NOT_FOUND;
        }
        party.members.remove(playerId);
        if (party.members.isEmpty()) {
            parties.remove(partyId);
        } else if (party.leaderId == playerId) {
            party.leaderId = party.members.iterator().next();
        }
        return Result.OK;
    }

    /**
     * Tritt mit allen Mitgliedern der Party atomar einem {@link LobbyService}-Raum bei (nur Leader). Bei zu wenig
     * freien Plätzen oder Fehlern werden bereits beigetretene Mitglieder zurückgerollt.
     *
     * @param partyId  Party-ID
     * @param actorId  ausführender Leader
     * @param lobby    Lobby-Dienst
     * @param roomId   Zielraum-ID
     * @param password optionales Raumpasswort
     * @return Statuscode
     */
    public Result joinLobby(String partyId, int actorId, LobbyService lobby, String roomId, String password) {
        Objects.requireNonNull(lobby, "lobby");
        Party party = parties.get(partyId);
        if (party == null) {
            return Result.NOT_FOUND;
        }
        if (party.leaderId != actorId) {
            return Result.NOT_LEADER;
        }
        LobbyService.RoomInfo room = lobby.room(roomId);
        if (room == null) {
            return Result.LOBBY_FAILED;
        }
        int freeSlots = room.maxPlayers() - room.players();
        if (freeSlots < party.members.size()) {
            return Result.LOBBY_FAILED;
        }
        List<Integer> joined = new ArrayList<>(party.members.size());
        for (int memberId : party.members) {
            LobbyService.Result res = lobby.join(memberId, roomId, password);
            if (res != LobbyService.Result.OK) {
                for (int undo : joined) {
                    lobby.leave(undo);
                }
                return Result.LOBBY_FAILED;
            }
            joined.add(memberId);
        }
        return Result.OK;
    }

    /**
     * Reiht die gesamte Party als einzelnes, ungeteiltes Team-Ticket in die {@link MatchmakingQueue} ein (nur Leader).
     *
     * @param partyId    Party-ID
     * @param actorId    ausführender Leader
     * @param queue      Ziel-Warteschlange
     * @param ratings    Glicko-2-Bewertungen je Spieler (fehlende Spieler erhalten {@link Glicko2Rating#initial()})
     * @param region     Region
     * @param pingMillis gemeinsamer Ping in ms
     * @param nowMillis  aktueller Zeitstempel in ms
     * @return eingereihtes {@link MatchmakingQueue.Ticket} oder {@code null} bei fehlender Berechtigung bzw. Ablehnung
     */
    public MatchmakingQueue.Ticket enqueueForMatchmaking(
            String partyId,
            int actorId,
            MatchmakingQueue queue,
            Map<Integer, Glicko2Rating> ratings,
            String region,
            int pingMillis,
            long nowMillis) {
        Objects.requireNonNull(queue, "queue");
        Objects.requireNonNull(ratings, "ratings");
        Party party = parties.get(partyId);
        if (party == null || party.leaderId != actorId) {
            return null;
        }
        double ratingSum = 0.0;
        double rdSum = 0.0;
        double volSum = 0.0;
        for (int memberId : party.members) {
            Glicko2Rating r = ratings.getOrDefault(memberId, Glicko2Rating.initial());
            ratingSum += r.rating();
            rdSum += r.ratingDeviation();
            volSum += r.volatility();
        }
        int count = party.members.size();
        Glicko2Rating combined = new Glicko2Rating(ratingSum / count, rdSum / count, volSum / count);
        MatchmakingQueue.Ticket ticket = new MatchmakingQueue.Ticket(
                partyId + "-t" + (nextTicketSeq++),
                List.copyOf(party.members),
                combined,
                region,
                pingMillis,
                nowMillis);
        return queue.enqueue(ticket) ? ticket : null;
    }

    /**
     * Momentaufnahme einer Party nach ID.
     *
     * @param partyId Party-ID
     * @return {@link PartyInfo} oder {@code null}
     */
    public PartyInfo party(String partyId) {
        Party p = parties.get(partyId);
        return p != null ? p.snapshot() : null;
    }

    /**
     * Momentaufnahme der Party eines Spielers.
     *
     * @param playerId Spieler-ID
     * @return {@link PartyInfo} oder {@code null}
     */
    public PartyInfo partyOf(int playerId) {
        String id = playerToParty.get(playerId);
        return id != null ? party(id) : null;
    }

    /**
     * Anzahl aktuell aktiver Partys.
     *
     * @return Party-Anzahl
     */
    public int partyCount() {
        return parties.size();
    }
}
