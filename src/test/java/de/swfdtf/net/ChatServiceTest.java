package de.swfdtf.net;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5069}: Spammer wird nach Überschreitung des Rate-Limits für exakt 30 s stummgeschaltet;
 * Lobby-, Team- und Privat-Kanäle, Blockliste und Wortfilter greifen korrekt.
 */
class ChatServiceTest {

    private record Delivery(int recipientId, ChatService.ChatMessage message) {
    }

    @Test
    void rateLimitViolationMutesSpammerForExactly30Seconds() {
        List<Delivery> deliveries = new ArrayList<>();
        ChatService chat = new ChatService((recipient, msg) -> deliveries.add(new Delivery(recipient, msg)));
        chat.joinChannel(ChatService.Channel.LOBBY, "lobby-1", 1);
        chat.joinChannel(ChatService.Channel.LOBBY, "lobby-1", 2);

        // 5 Nachrichten innerhalb von 5 s sind erlaubt
        for (int i = 0; i < 5; i++) {
            ChatService.SendResult ok = chat.send(
                    ChatService.Channel.LOBBY, "lobby-1", 1, -1, "msg " + i, 1_000L + i * 100L);
            assertEquals(ChatService.SendStatus.DELIVERED, ok.status());
        }
        int deliveredBeforeMute = deliveries.size();
        assertEquals(10, deliveredBeforeMute); // 5 Nachrichten × 2 Empfänger

        // 6. Nachricht bei t = 1500 ms überschreitet Rate-Limit -> sofort 30 s Mute (bis 31 500 ms)
        ChatService.SendResult violation = chat.send(
                ChatService.Channel.LOBBY, "lobby-1", 1, -1, "spam!", 1_500L);
        assertEquals(ChatService.SendStatus.RATE_LIMITED_AND_MUTED, violation.status());
        assertNull(violation.message());
        assertEquals(31_500L, violation.mutedUntilMillis());
        assertTrue(chat.isMuted(1, 1_500L));
        assertTrue(chat.isMuted(1, 31_499L));

        // Während der 30 s werden alle weiteren Nachrichten blockiert
        for (long t : new long[] {2_000L, 15_000L, 31_499L}) {
            ChatService.SendResult muted = chat.send(
                    ChatService.Channel.LOBBY, "lobby-1", 1, -1, "noch mehr spam", t);
            assertEquals(ChatService.SendStatus.MUTED, muted.status());
            assertEquals(31_500L, muted.mutedUntilMillis());
        }
        assertEquals(deliveredBeforeMute, deliveries.size(), "Während Stummschaltung darf nichts zugestellt werden");

        // Nach exakt 30 s (t = 31 500 ms) darf der Spieler wieder schreiben
        assertFalse(chat.isMuted(1, 31_500L));
        ChatService.SendResult recovered = chat.send(
                ChatService.Channel.LOBBY, "lobby-1", 1, -1, "wieder da", 31_500L);
        assertEquals(ChatService.SendStatus.DELIVERED, recovered.status());
        assertEquals(deliveredBeforeMute + 2, deliveries.size());
    }

    @Test
    void enforcesChannelsBlocklistAndCaseInsensitiveWordFilter() {
        List<Delivery> deliveries = new ArrayList<>();
        ChatService chat = new ChatService((recipient, msg) -> deliveries.add(new Delivery(recipient, msg)));
        chat.addFilteredWord("verboten");

        chat.joinChannel(ChatService.Channel.TEAM, "red", 1);
        chat.joinChannel(ChatService.Channel.TEAM, "red", 2);
        chat.joinChannel(ChatService.Channel.TEAM, "red", 3);
        chat.blockPlayer(2, 1);

        // Team-Nachricht mit gesperrtem Wort: Spieler 2 hat 1 blockiert, Spieler 1 und 3 erhalten gefilterten Text
        ChatService.SendResult teamRes = chat.send(
                ChatService.Channel.TEAM, "red", 1, -1, "Das ist VERBOTEN hier", 500L);
        assertEquals(ChatService.SendStatus.DELIVERED, teamRes.status());
        assertEquals("Das ist ******** hier", teamRes.message().text());
        assertEquals(2, deliveries.size());
        assertTrue(deliveries.stream().noneMatch(d -> d.recipientId() == 2));

        // Privatnachricht an blockierenden Empfänger wird abgelehnt
        ChatService.SendResult privBlocked = chat.send(
                ChatService.Channel.PRIVATE, "", 1, 2, "Hallo", 600L);
        assertEquals(ChatService.SendStatus.BLOCKED, privBlocked.status());

        // Nach Entblocken funktioniert Privatnachricht
        chat.unblockPlayer(2, 1);
        deliveries.clear();
        ChatService.SendResult privOk = chat.send(
                ChatService.Channel.PRIVATE, "", 1, 2, "Hallo", 700L);
        assertEquals(ChatService.SendStatus.DELIVERED, privOk.status());
        assertEquals(2, deliveries.size()); // Empfänger + Kopie an Absender

        // Nicht-Mitglied kann nicht in fremden Team-Kanal schreiben
        ChatService.SendResult notInChannel = chat.send(
                ChatService.Channel.TEAM, "red", 99, -1, "Spion", 800L);
        assertEquals(ChatService.SendStatus.NOT_IN_CHANNEL, notInChannel.status());
    }
}
