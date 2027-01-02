package de.swfdtf.net;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Text-Chat-Dienst mit Lobby-, Team- und Privat-Kanälen sowie Moderation ({@code #5069}): erzwingt ein
 * gleitendes Rate-Limit (bei Überschreitung automatische Stummschaltung für {@link Config#muteDurationMillis()},
 * Standard 30 s), individuelle Blocklisten und einen Groß-/Kleinschreibungs-unabhängigen Wortfilter.
 *
 * <p>Alle Zeitprüfungen arbeiten über explizites {@code nowMillis} (virtuelle Zeit). Nicht thread-sicher.</p>
 */
public final class ChatService {

    /**
     * Unterstützte Chat-Kanaltypen.
     */
    public enum Channel {
        /** Öffentlicher Raum- bzw. Lobby-Chat. */
        LOBBY,
        /** Team-interner Chat. */
        TEAM,
        /** Direktnachricht zwischen zwei Spielern. */
        PRIVATE
    }

    /**
     * Ergebnisstatus eines Sendeversuchs.
     */
    public enum SendStatus {
        /** Nachricht wurde zugestellt. */
        DELIVERED,
        /** Absender ist derzeit stummgeschaltet. */
        MUTED,
        /** Absender hat das Rate-Limit überschritten und wurde sofort stummgeschaltet. */
        RATE_LIMITED_AND_MUTED,
        /** Empfänger hat den Absender blockiert (bei Privatnachrichten). */
        BLOCKED,
        /** Absender ist kein Mitglied des angegebenen Lobby- oder Team-Kanals. */
        NOT_IN_CHANNEL,
        /** Leere oder nur aus Leerzeichen bestehende Nachricht. */
        EMPTY_MESSAGE
    }

    /**
     * Konfiguration für Rate-Limit, Stummschaltung und Nachrichtenlänge.
     *
     * @param maxMessagesInWindow maximal erlaubte Nachrichten im Zeitfenster ({@code >= 1})
     * @param rateWindowMillis    Länge des gleitenden Rate-Limit-Fensters in ms ({@code >= 1})
     * @param muteDurationMillis  Dauer der automatischen Stummschaltung bei Überschreitung in ms ({@code >= 1})
     * @param maxMessageLength    maximale Zeichenzahl einer Nachricht ({@code >= 1})
     */
    public record Config(
            int maxMessagesInWindow,
            long rateWindowMillis,
            long muteDurationMillis,
            int maxMessageLength) {

        /**
         * Validiert alle Konfigurationsparameter.
         *
         * @throws IllegalArgumentException bei nicht positiven Werten
         */
        public Config {
            if (maxMessagesInWindow < 1 || rateWindowMillis < 1L
                    || muteDurationMillis < 1L || maxMessageLength < 1) {
                throw new IllegalArgumentException("Alle ChatService-Konfigurationswerte müssen positiv sein");
            }
        }

        /**
         * Standardkonfiguration: 5 Nachrichten pro 5 s, 30 s automatische Stummschaltung, max. 500 Zeichen.
         *
         * @return Standardkonfiguration
         */
        public static Config defaults() {
            return new Config(5, 5_000L, 30_000L, 500);
        }
    }

    /**
     * Zugestellte, bereits gefilterte Chat-Nachricht.
     *
     * @param messageId    fortlaufende Nachrichten-ID
     * @param channel      Kanaltyp
     * @param channelId    Kanal-Kennung (bei {@link Channel#PRIVATE} leer)
     * @param senderId     Absender-ID
     * @param recipientId  Empfänger-ID (bei {@link Channel#PRIVATE}, sonst {@code -1})
     * @param text         gefilterter Nachrichtentext
     * @param sentAtMillis Sendezeitpunkt in ms
     */
    public record ChatMessage(
            long messageId,
            Channel channel,
            String channelId,
            int senderId,
            int recipientId,
            String text,
            long sentAtMillis) {
    }

    /**
     * Rückgabewert eines Sendeversuchs.
     *
     * @param status           Statuscode
     * @param message          erzeugte Nachricht oder {@code null}, falls nicht zugestellt
     * @param mutedUntilMillis Ablaufzeitpunkt einer Stummschaltung in ms ({@code 0}, falls nicht stummgeschaltet)
     */
    public record SendResult(SendStatus status, ChatMessage message, long mutedUntilMillis) {
    }

    /**
     * Empfänger ausgelieferter Chat-Nachrichten.
     */
    @FunctionalInterface
    public interface DeliveryListener {

        /**
         * Liefert eine Nachricht an einen einzelnen Empfänger aus.
         *
         * @param recipientId Empfänger-Spieler-ID
         * @param message     Nachricht
         */
        void onMessage(int recipientId, ChatMessage message);
    }

    private final Config config;
    private final Map<String, Set<Integer>> channels = new HashMap<>();
    private final Map<Integer, Set<Integer>> blockLists = new HashMap<>();
    private final Map<Integer, Deque<Long>> rateHistory = new HashMap<>();
    private final Map<Integer, Long> mutedUntil = new HashMap<>();
    private final List<String> filteredWords = new ArrayList<>();
    private final DeliveryListener deliveryListener;
    private long nextMessageId = 1L;

    /**
     * Erzeugt einen Chat-Dienst mit Standardkonfiguration.
     *
     * @param deliveryListener Empfänger für ausgehende Nachrichten
     */
    public ChatService(DeliveryListener deliveryListener) {
        this(Config.defaults(), deliveryListener);
    }

    /**
     * Erzeugt einen Chat-Dienst mit eigener Konfiguration.
     *
     * @param config           Konfiguration
     * @param deliveryListener Empfänger für ausgehende Nachrichten
     */
    public ChatService(Config config, DeliveryListener deliveryListener) {
        this.config = Objects.requireNonNull(config, "config");
        this.deliveryListener = Objects.requireNonNull(deliveryListener, "deliveryListener");
    }

    /**
     * Nimmt einen Spieler in einen Lobby- oder Team-Kanal auf.
     *
     * @param channel   {@link Channel#LOBBY} oder {@link Channel#TEAM}
     * @param channelId eindeutige Kanal-ID
     * @param playerId  Spieler-ID
     */
    public void joinChannel(Channel channel, String channelId, int playerId) {
        Objects.requireNonNull(channel, "channel");
        Objects.requireNonNull(channelId, "channelId");
        if (channel == Channel.PRIVATE || channelId.isBlank()) {
            throw new IllegalArgumentException("Nur LOBBY/TEAM mit nicht leerer channelId erlaubt");
        }
        channels.computeIfAbsent(channelKey(channel, channelId), ignored -> new LinkedHashSet<>()).add(playerId);
    }

    /**
     * Entfernt einen Spieler aus einem Lobby- oder Team-Kanal.
     *
     * @param channel   Kanaltyp
     * @param channelId Kanal-ID
     * @param playerId  Spieler-ID
     */
    public void leaveChannel(Channel channel, String channelId, int playerId) {
        Set<Integer> members = channels.get(channelKey(channel, channelId));
        if (members != null) {
            members.remove(playerId);
            if (members.isEmpty()) {
                channels.remove(channelKey(channel, channelId));
            }
        }
    }

    /**
     * Fügt ein zu maskierendes Wort zum Wortfilter hinzu (Groß-/Kleinschreibung wird ignoriert).
     *
     * @param word gesperrtes Wort
     */
    public void addFilteredWord(String word) {
        Objects.requireNonNull(word, "word");
        String normalized = word.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty()) {
            throw new IllegalArgumentException("Filterwort darf nicht leer sein");
        }
        if (!filteredWords.contains(normalized)) {
            filteredWords.add(normalized);
        }
    }

    /**
     * Blockiert Nachrichten von {@code blockedId} für {@code blockerId}.
     *
     * @param blockerId blockierender Spieler
     * @param blockedId blockierter Absender
     */
    public void blockPlayer(int blockerId, int blockedId) {
        if (blockerId != blockedId) {
            blockLists.computeIfAbsent(blockerId, ignored -> new HashSet<>()).add(blockedId);
        }
    }

    /**
     * Hebt eine Blockierung wieder auf.
     *
     * @param blockerId blockierender Spieler
     * @param blockedId ehemals blockierter Absender
     */
    public void unblockPlayer(int blockerId, int blockedId) {
        Set<Integer> set = blockLists.get(blockerId);
        if (set != null) {
            set.remove(blockedId);
        }
    }

    /**
     * Prüft, ob {@code blockerId} den Spieler {@code senderId} blockiert hat.
     *
     * @param blockerId Empfänger
     * @param senderId  Absender
     * @return {@code true}, wenn blockiert
     */
    public boolean isBlocked(int blockerId, int senderId) {
        Set<Integer> set = blockLists.get(blockerId);
        return set != null && set.contains(senderId);
    }

    /**
     * Prüft, ob ein Spieler zum Zeitpunkt {@code nowMillis} stummgeschaltet ist.
     *
     * @param playerId  Spieler-ID
     * @param nowMillis aktueller Zeitpunkt in ms
     * @return {@code true}, wenn stummgeschaltet
     */
    public boolean isMuted(int playerId, long nowMillis) {
        long until = mutedUntil.getOrDefault(playerId, 0L);
        return nowMillis < until;
    }

    /**
     * Ablaufzeitpunkt einer aktiven oder vergangenen Stummschaltung in ms ({@code 0}, falls nie stummgeschaltet).
     *
     * @param playerId Spieler-ID
     * @return Zeitstempel in ms
     */
    public long mutedUntilMillis(int playerId) {
        return mutedUntil.getOrDefault(playerId, 0L);
    }

    /**
     * Sendet eine Chat-Nachricht in einen Lobby-, Team- oder Privat-Kanal.
     *
     * @param channel     Kanaltyp
     * @param channelId   Kanal-ID (bei {@link Channel#PRIVATE} ignoriert)
     * @param senderId    Absender-ID
     * @param recipientId Empfänger-ID bei {@link Channel#PRIVATE} (sonst {@code -1})
     * @param rawText     ungefilterter Nachrichtentext
     * @param nowMillis   aktueller Zeitpunkt in ms
     * @return Sendeergebnis
     */
    public SendResult send(
            Channel channel,
            String channelId,
            int senderId,
            int recipientId,
            String rawText,
            long nowMillis) {
        Objects.requireNonNull(channel, "channel");
        if (rawText == null || rawText.trim().isEmpty()) {
            return new SendResult(SendStatus.EMPTY_MESSAGE, null, 0L);
        }
        long existingMute = mutedUntil.getOrDefault(senderId, 0L);
        if (nowMillis < existingMute) {
            return new SendResult(SendStatus.MUTED, null, existingMute);
        }

        // Gleitendes Rate-Limit-Fenster prüfen
        Deque<Long> history = rateHistory.computeIfAbsent(senderId, ignored -> new ArrayDeque<>());
        long windowStart = nowMillis - config.rateWindowMillis();
        while (!history.isEmpty() && history.peekFirst() <= windowStart) {
            history.removeFirst();
        }
        if (history.size() >= config.maxMessagesInWindow()) {
            long until = nowMillis + config.muteDurationMillis();
            mutedUntil.put(senderId, until);
            history.clear();
            return new SendResult(SendStatus.RATE_LIMITED_AND_MUTED, null, until);
        }

        String trimmed = rawText.trim();
        if (trimmed.length() > config.maxMessageLength()) {
            trimmed = trimmed.substring(0, config.maxMessageLength());
        }
        String sanitized = applyWordFilter(trimmed);

        if (channel == Channel.PRIVATE) {
            if (isBlocked(recipientId, senderId)) {
                return new SendResult(SendStatus.BLOCKED, null, 0L);
            }
            history.addLast(nowMillis);
            ChatMessage msg = new ChatMessage(nextMessageId++, Channel.PRIVATE, "", senderId, recipientId,
                    sanitized, nowMillis);
            deliveryListener.onMessage(recipientId, msg);
            if (recipientId != senderId) {
                deliveryListener.onMessage(senderId, msg);
            }
            return new SendResult(SendStatus.DELIVERED, msg, 0L);
        }

        Objects.requireNonNull(channelId, "channelId");
        Set<Integer> members = channels.get(channelKey(channel, channelId));
        if (members == null || !members.contains(senderId)) {
            return new SendResult(SendStatus.NOT_IN_CHANNEL, null, 0L);
        }
        history.addLast(nowMillis);
        ChatMessage msg = new ChatMessage(nextMessageId++, channel, channelId, senderId, -1, sanitized, nowMillis);
        for (int memberId : members) {
            if (!isBlocked(memberId, senderId)) {
                deliveryListener.onMessage(memberId, msg);
            }
        }
        return new SendResult(SendStatus.DELIVERED, msg, 0L);
    }

    /**
     * Aktive Konfiguration.
     *
     * @return Konfiguration
     */
    public Config config() {
        return config;
    }

    private String applyWordFilter(String text) {
        if (filteredWords.isEmpty()) {
            return text;
        }
        String result = text;
        String lower = result.toLowerCase(Locale.ROOT);
        for (String banned : filteredWords) {
            int idx = lower.indexOf(banned);
            if (idx < 0) {
                continue;
            }
            StringBuilder sb = new StringBuilder(result.length());
            int pos = 0;
            String mask = "*".repeat(banned.length());
            while (idx >= 0) {
                sb.append(result, pos, idx).append(mask);
                pos = idx + banned.length();
                idx = lower.indexOf(banned, pos);
            }
            sb.append(result, pos, result.length());
            result = sb.toString();
            lower = result.toLowerCase(Locale.ROOT);
        }
        return result;
    }

    private static String channelKey(Channel channel, String channelId) {
        return channel.name() + ":" + channelId;
    }
}
