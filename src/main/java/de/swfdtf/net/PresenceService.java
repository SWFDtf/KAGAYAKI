package de.swfdtf.net;

import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Freundesliste und Präsenzdienst ({@code #5068}): verwaltet gegenseitige Freundschaften über Einladungen
 * (Anfrage, Annahme, Ablehnung, Entfernen), Online-Status, aktuelle Spielaktivität, Lobby-Einladungen sowie
 * unmittelbare Push-Benachrichtigungen an alle verbundenen Freunde.
 *
 * <p>Nicht thread-sicher.</p>
 */
public final class PresenceService {

    /**
     * Präsenzstatus eines Spielers.
     */
    public enum Status {
        /** Nicht verbunden. */
        OFFLINE,
        /** Online im Hauptmenü. */
        ONLINE,
        /** Abwesend / inaktiv. */
        AWAY,
        /** Befindet sich in einer Multiplayer-Lobby. */
        IN_LOBBY,
        /** Befindet sich in einer laufenden Partie. */
        IN_GAME
    }

    /**
     * Unveränderlicher Präsenzeintrag eines Spielers.
     *
     * @param playerId        Spieler-ID
     * @param status          aktueller Online-Status
     * @param activity        frei formulierte Aktivitätsbeschreibung (z. B. Kapitel oder Modus)
     * @param lobbyId         optionale Lobby-ID (leer, falls nicht in einer Lobby)
     * @param updatedAtMillis Zeitstempel der letzten Änderung in ms
     */
    public record Presence(int playerId, Status status, String activity, String lobbyId, long updatedAtMillis) {

        /**
         * Validiert Nicht-Null der Felder.
         */
        public Presence {
            Objects.requireNonNull(status, "status");
            Objects.requireNonNull(activity, "activity");
            Objects.requireNonNull(lobbyId, "lobbyId");
        }
    }

    /**
     * Einladung eines Freundes in eine Lobby.
     *
     * @param inviteId     eindeutige Einladungs-ID
     * @param fromPlayerId einladender Spieler
     * @param toPlayerId   eingeladener Freund
     * @param lobbyId      Ziel-Lobby-ID
     * @param sentAtMillis Versandzeitpunkt in ms
     */
    public record LobbyInvite(String inviteId, int fromPlayerId, int toPlayerId, String lobbyId, long sentAtMillis) {

        /**
         * Validiert Nicht-Null der Zeichenketten.
         */
        public LobbyInvite {
            Objects.requireNonNull(inviteId, "inviteId");
            Objects.requireNonNull(lobbyId, "lobbyId");
        }
    }

    /**
     * Empfänger für Präsenzänderungen befreundeter Spieler.
     */
    @FunctionalInterface
    public interface PresenceListener {

        /**
         * Wird unmittelbar ausgelöst, sobald ein Freund seinen Status oder seine Aktivität ändert.
         *
         * @param recipientPlayerId benachrichtigter Freund
         * @param updated           neuer Präsenzstatus des geänderten Spielers
         */
        void onPresenceChanged(int recipientPlayerId, Presence updated);
    }

    /**
     * Empfänger für eingehende Lobby-Einladungen.
     */
    @FunctionalInterface
    public interface InviteListener {

        /**
         * Wird ausgelöst, wenn ein Freund eine Lobby-Einladung sendet.
         *
         * @param invite Einladungsdaten
         */
        void onLobbyInvite(LobbyInvite invite);
    }

    private final Map<Integer, Set<Integer>> friends = new HashMap<>();
    private final Map<Integer, Set<Integer>> pendingRequests = new HashMap<>();
    private final Map<Integer, Presence> presences = new HashMap<>();
    private final Map<Integer, PresenceListener> presenceListeners = new HashMap<>();
    private final Map<Integer, InviteListener> inviteListeners = new HashMap<>();
    private long nextInviteId = 1L;

    /**
     * Erzeugt einen neuen Präsenzdienst.
     */
    public PresenceService() {
    }

    /**
     * Sendet eine Freundschaftsanfrage von {@code fromPlayerId} an {@code toPlayerId}.
     *
     * @param fromPlayerId Absender
     * @param toPlayerId   Empfänger
     * @return {@code true}, wenn die Anfrage neu hinterlegt wurde; {@code false} bei Selbst-Anfrage, bestehender
     *         Freundschaft oder bereits offener Anfrage
     */
    public boolean sendFriendRequest(int fromPlayerId, int toPlayerId) {
        if (fromPlayerId == toPlayerId || areFriends(fromPlayerId, toPlayerId)) {
            return false;
        }
        return pendingRequests.computeIfAbsent(toPlayerId, ignored -> new LinkedHashSet<>()).add(fromPlayerId);
    }

    /**
     * Nimmt eine offene Freundschaftsanfrage an und stellt eine beidseitige Freundschaft her.
     *
     * @param playerId    annehmender Spieler
     * @param requesterId ursprünglicher Absender der Anfrage
     * @return {@code true}, wenn eine offene Anfrage angenommen wurde
     */
    public boolean acceptFriendRequest(int playerId, int requesterId) {
        Set<Integer> inbox = pendingRequests.get(playerId);
        if (inbox == null || !inbox.remove(requesterId)) {
            return false;
        }
        Set<Integer> reverseInbox = pendingRequests.get(requesterId);
        if (reverseInbox != null) {
            reverseInbox.remove(playerId);
        }
        friends.computeIfAbsent(playerId, ignored -> new LinkedHashSet<>()).add(requesterId);
        friends.computeIfAbsent(requesterId, ignored -> new LinkedHashSet<>()).add(playerId);
        return true;
    }

    /**
     * Lehnt eine offene Freundschaftsanfrage ab.
     *
     * @param playerId    ablehnender Spieler
     * @param requesterId Absender der Anfrage
     * @return {@code true}, wenn die Anfrage entfernt wurde
     */
    public boolean declineFriendRequest(int playerId, int requesterId) {
        Set<Integer> inbox = pendingRequests.get(playerId);
        return inbox != null && inbox.remove(requesterId);
    }

    /**
     * Beendet eine bestehende Freundschaft beidseitig.
     *
     * @param playerA erster Spieler
     * @param playerB zweiter Spieler
     * @return {@code true}, wenn eine Freundschaft bestand und entfernt wurde
     */
    public boolean removeFriend(int playerA, int playerB) {
        Set<Integer> listA = friends.get(playerA);
        Set<Integer> listB = friends.get(playerB);
        boolean removedA = listA != null && listA.remove(playerB);
        boolean removedB = listB != null && listB.remove(playerA);
        return removedA || removedB;
    }

    /**
     * Prüft, ob zwei Spieler befreundet sind.
     *
     * @param playerA erster Spieler
     * @param playerB zweiter Spieler
     * @return {@code true} bei bestehender Freundschaft
     */
    public boolean areFriends(int playerA, int playerB) {
        Set<Integer> set = friends.get(playerA);
        return set != null && set.contains(playerB);
    }

    /**
     * Unveränderliche Sicht auf die Freunde eines Spielers.
     *
     * @param playerId Spieler-ID
     * @return Menge der Freundes-IDs
     */
    public Set<Integer> friendsOf(int playerId) {
        Set<Integer> set = friends.get(playerId);
        return set == null ? Set.of() : Collections.unmodifiableSet(new LinkedHashSet<>(set));
    }

    /**
     * Unveränderliche Sicht auf offene eingehende Freundschaftsanfragen eines Spielers.
     *
     * @param playerId Spieler-ID
     * @return Menge anfragender Spieler-IDs
     */
    public Set<Integer> pendingRequestsFor(int playerId) {
        Set<Integer> set = pendingRequests.get(playerId);
        return set == null ? Set.of() : Collections.unmodifiableSet(new LinkedHashSet<>(set));
    }

    /**
     * Registriert einen Empfänger für Präsenzänderungen aller Freunde eines Spielers.
     *
     * @param playerId Spieler-ID
     * @param listener Listener
     */
    public void subscribePresence(int playerId, PresenceListener listener) {
        presenceListeners.put(playerId, Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Meldet den Präsenz-Listener eines Spielers ab.
     *
     * @param playerId Spieler-ID
     */
    public void unsubscribePresence(int playerId) {
        presenceListeners.remove(playerId);
    }

    /**
     * Registriert einen Empfänger für Lobby-Einladungen eines Spielers.
     *
     * @param playerId Spieler-ID
     * @param listener Listener
     */
    public void subscribeInvites(int playerId, InviteListener listener) {
        inviteListeners.put(playerId, Objects.requireNonNull(listener, "listener"));
    }

    /**
     * Aktualisiert Präsenzstatus, Aktivität und Lobby eines Spielers und benachrichtigt unmittelbar alle abonnierten
     * Freunde.
     *
     * @param playerId  Spieler-ID
     * @param status    neuer Status
     * @param activity  Aktivitätsbeschreibung (darf leer sein)
     * @param lobbyId   Lobby-ID (darf leer sein)
     * @param nowMillis Zeitstempel in ms
     * @return neuer Präsenzeintrag
     */
    public Presence updatePresence(int playerId, Status status, String activity, String lobbyId, long nowMillis) {
        Presence updated = new Presence(playerId, status, activity == null ? "" : activity,
                lobbyId == null ? "" : lobbyId, nowMillis);
        presences.put(playerId, updated);
        Set<Integer> friendSet = friends.get(playerId);
        if (friendSet != null) {
            for (int friendId : friendSet) {
                PresenceListener listener = presenceListeners.get(friendId);
                if (listener != null) {
                    listener.onPresenceChanged(friendId, updated);
                }
            }
        }
        return updated;
    }

    /**
     * Aktuelle Präsenz eines Spielers (standardmäßig {@link Status#OFFLINE}).
     *
     * @param playerId Spieler-ID
     * @return Präsenz
     */
    public Presence presenceOf(int playerId) {
        return presences.getOrDefault(playerId, new Presence(playerId, Status.OFFLINE, "", "", 0L));
    }

    /**
     * Sendet eine Lobby-Einladung an einen befreundeten Spieler.
     *
     * @param fromPlayerId einladender Spieler
     * @param toPlayerId   eingeladener Freund
     * @param lobbyId      Ziel-Lobby-ID
     * @param nowMillis    Zeitstempel in ms
     * @return gesendete {@link LobbyInvite} oder {@code null}, wenn die Spieler nicht befreundet sind
     * @throws IllegalArgumentException bei leerer Lobby-ID
     */
    public LobbyInvite sendLobbyInvite(int fromPlayerId, int toPlayerId, String lobbyId, long nowMillis) {
        Objects.requireNonNull(lobbyId, "lobbyId");
        if (lobbyId.isBlank()) {
            throw new IllegalArgumentException("lobbyId darf nicht leer sein");
        }
        if (!areFriends(fromPlayerId, toPlayerId)) {
            return null;
        }
        LobbyInvite invite = new LobbyInvite("inv-" + (nextInviteId++), fromPlayerId, toPlayerId, lobbyId, nowMillis);
        InviteListener listener = inviteListeners.get(toPlayerId);
        if (listener != null) {
            listener.onLobbyInvite(invite);
        }
        return invite;
    }
}
