package de.swfdtf.net;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5068}: Präsenz-Statuswechsel erreicht alle Freunde in unter 1 s; Freundschaftsanfragen und
 * Lobby-Einladungen werden sauber verwaltet.
 */
class PresenceServiceTest {

    @Test
    void statusChangeReachesAllFriendsInUnderOneSecond() {
        PresenceService service = new PresenceService();
        int player = 1;
        int friendCount = 50;

        Map<Integer, Long> deliveryNanos = new HashMap<>();
        Map<Integer, PresenceService.Presence> received = new HashMap<>();
        List<Integer> nonFriendNotifications = new ArrayList<>();

        for (int f = 100; f < 100 + friendCount; f++) {
            assertTrue(service.sendFriendRequest(player, f));
            assertTrue(service.acceptFriendRequest(f, player));
            service.subscribePresence(f, (recipient, updated) -> {
                deliveryNanos.put(recipient, System.nanoTime());
                received.put(recipient, updated);
            });
        }
        // 20 Nicht-Freunde dürfen keine Benachrichtigung erhalten
        for (int other = 500; other < 520; other++) {
            service.subscribePresence(other, (recipient, updated) -> nonFriendNotifications.add(recipient));
        }

        long beforeNanos = System.nanoTime();
        service.updatePresence(player, PresenceService.Status.IN_GAME, "Kapitel 4", "lobby-42", 12_345L);

        assertEquals(friendCount, received.size(), "Alle 50 Freunde müssen benachrichtigt werden");
        assertTrue(nonFriendNotifications.isEmpty(), "Nicht-Freunde dürfen keine Präsenz-Updates erhalten");

        long maxLatencyNanos = 0L;
        for (int f = 100; f < 100 + friendCount; f++) {
            PresenceService.Presence p = received.get(f);
            assertNotNull(p);
            assertEquals(PresenceService.Status.IN_GAME, p.status());
            assertEquals("Kapitel 4", p.activity());
            assertEquals("lobby-42", p.lobbyId());
            long latency = deliveryNanos.get(f) - beforeNanos;
            maxLatencyNanos = Math.max(maxLatencyNanos, latency);
        }
        assertTrue(maxLatencyNanos < 1_000_000_000L,
                "Statuswechsel muss Freunde in unter 1 s erreichen, dauerte: " + maxLatencyNanos + " ns");
    }

    @Test
    void managesFriendRequestsRemovalAndLobbyInvites() {
        PresenceService service = new PresenceService();
        assertFalse(service.sendFriendRequest(1, 1));
        assertTrue(service.sendFriendRequest(1, 2));
        assertTrue(service.pendingRequestsFor(2).contains(1));

        // Ablehnen
        assertTrue(service.declineFriendRequest(2, 1));
        assertFalse(service.areFriends(1, 2));
        assertNull(service.sendLobbyInvite(1, 2, "room-1", 100L));

        // Erneut anfragen und annehmen
        assertTrue(service.sendFriendRequest(1, 2));
        assertTrue(service.acceptFriendRequest(2, 1));
        assertTrue(service.areFriends(1, 2));
        assertTrue(service.friendsOf(1).contains(2));

        List<PresenceService.LobbyInvite> receivedInvites = new ArrayList<>();
        service.subscribeInvites(2, receivedInvites::add);
        PresenceService.LobbyInvite invite = service.sendLobbyInvite(1, 2, "room-9", 500L);
        assertNotNull(invite);
        assertEquals(1, receivedInvites.size());
        assertEquals("room-9", receivedInvites.get(0).lobbyId());

        // Entfernen beendet künftige Benachrichtigungen
        List<PresenceService.Presence> afterRemoval = new ArrayList<>();
        service.subscribePresence(2, (r, p) -> afterRemoval.add(p));
        assertTrue(service.removeFriend(1, 2));
        service.updatePresence(1, PresenceService.Status.AWAY, "Pause", "", 900L);
        assertTrue(afterRemoval.isEmpty());
    }
}
