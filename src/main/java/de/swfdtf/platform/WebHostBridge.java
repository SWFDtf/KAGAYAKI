package de.swfdtf.platform;

import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * {@code postMessage}-Protokoll zwischen Spiel und einbettender Webseite ({@code #5556}).
 *
 * <p>Die Webseite sendet {@code {type: "kagayaki:command", command: "subscribe" | "pause" | "resume"}}. Abonnenten
 * erhalten {@code {type: "kagayaki:event", event: "chapterStarted", chapter: …}} sowie {@code paused} und
 * {@code resumed}. Nur ausdrücklich erlaubte Ursprünge werden beachtet; es gibt keinen Platzhalter {@code *}.
 * Die Browser-Anbindung implementiert {@link Transport}. Nicht thread-sicher (Browser-Hauptthread).</p>
 */
public final class WebHostBridge {

    /** Nachrichtentyp der Befehle. */
    public static final String COMMAND_TYPE = "kagayaki:command";

    /** Nachrichtentyp der Ereignisse. */
    public static final String EVENT_TYPE = "kagayaki:event";

    /** Sendeseite der Brücke ({@code window.parent.postMessage}). */
    @FunctionalInterface
    public interface Transport {

        /**
         * Sendet eine Nachricht.
         *
         * @param message      flaches Nachrichtenobjekt
         * @param targetOrigin Ziel-Ursprung
         */
        void post(Map<String, String> message, String targetOrigin);
    }

    private final Set<String> allowedOrigins;
    private final Transport transport;
    private final Consumer<Boolean> pause;
    private final Set<String> subscribers = new LinkedHashSet<>();

    /**
     * Erzeugt die Brücke.
     *
     * @param allowedOrigins erlaubte Ursprünge der einbettenden Seite, z. B. {@code https://example.org}
     * @param transport      Sendeseite
     * @param pause          pausiert ({@code true}) oder setzt das Spiel fort ({@code false})
     */
    public WebHostBridge(Set<String> allowedOrigins, Transport transport, Consumer<Boolean> pause) {
        this.allowedOrigins = Set.copyOf(allowedOrigins);
        if (this.allowedOrigins.contains("*")) {
            throw new IllegalArgumentException("Platzhalter-Ursprung ist nicht erlaubt");
        }
        this.transport = Objects.requireNonNull(transport, "transport");
        this.pause = Objects.requireNonNull(pause, "pause");
    }

    /**
     * Verarbeitet eine eingehende {@code message}-Nachricht.
     *
     * @param origin  Ursprung des Absenders ({@code MessageEvent.origin})
     * @param message flaches Nachrichtenobjekt
     * @return {@code true}, wenn ein Befehl ausgeführt wurde
     */
    public boolean receive(String origin, Map<String, String> message) {
        if (origin == null || message == null || !allowedOrigins.contains(origin)
                || !COMMAND_TYPE.equals(message.get("type"))) {
            return false;
        }
        String command = message.getOrDefault("command", "");
        switch (command) {
            case "subscribe" -> subscribers.add(origin);
            case "pause" -> {
                pause.accept(true);
                emit("paused", Map.of());
            }
            case "resume" -> {
                pause.accept(false);
                emit("resumed", Map.of());
            }
            default -> {
                return false;
            }
        }
        return true;
    }

    /**
     * Meldet den Kapitelbeginn an alle Abonnenten.
     *
     * @param chapter Kapitelkennung
     */
    public void chapterStarted(String chapter) {
        emit("chapterStarted", Map.of("chapter", Objects.requireNonNull(chapter, "chapter")));
    }

    private void emit(String event, Map<String, String> data) {
        Map<String, String> message = new LinkedHashMap<>(data);
        message.put("type", EVENT_TYPE);
        message.put("event", event);
        for (String origin : subscribers) {
            transport.post(Map.copyOf(message), origin);
        }
    }
}
