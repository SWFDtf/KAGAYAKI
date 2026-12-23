package de.swfdtf.platform;

import java.text.Normalizer;
import java.util.Map;
import java.util.Objects;

/**
 * Prototyp der Screenreader-Brücke für Dialogtext ({@code #5617}). Bereitet Sprecher und Text als Ansage für VoiceOver
 * ({@code AXAnnouncementRequested}) und NVDA (UI-Automation-Live-Region) auf und übergibt das Ereignis an einen
 * {@link SpeechSink}. Ein echtes Vorlesen unter VoiceOver oder NVDA ist damit nicht belegt.
 */
public final class DialogSpeechAnnouncement {

    /** Native Barrierefreiheits-API, die die Ansage empfängt. */
    public enum Api {
        /** macOS VoiceOver über NSAccessibility. */
        VOICEOVER,
        /** Windows-Screenreader NVDA über UI Automation. */
        NVDA
    }

    /**
     * Ein an die native API gemeldetes Ereignis.
     *
     * @param api        Ziel-API
     * @param event      Ereignisname im Vokabular der API
     * @param attributes Ereignisattribute
     */
    public record SpeechEvent(Api api, String event, Map<String, String> attributes) {
        /** Kopiert die Attribute defensiv. */
        public SpeechEvent {
            attributes = Map.copyOf(attributes);
        }
    }

    /** Austauschpunkt für die native Anbindung. */
    @FunctionalInterface
    public interface SpeechSink {
        /**
         * Übergibt ein Ereignis an die native API.
         *
         * @param event Ereignis
         */
        void post(SpeechEvent event);
    }

    private final SpeechSink sink;

    /**
     * Erzeugt die Brücke.
     *
     * @param sink nativer Sink
     */
    public DialogSpeechAnnouncement(SpeechSink sink) {
        this.sink = Objects.requireNonNull(sink, "sink");
    }

    /**
     * Meldet einen Dialogtext als Ansage an die gewählte API.
     *
     * @param api     Ziel-API
     * @param speaker Sprecher oder {@code null} für Erzählertext
     * @param text    Dialogtext
     * @return das gemeldete Ereignis
     * @throws IllegalArgumentException wenn der Text leer ist
     */
    public SpeechEvent announce(Api api, String speaker, String text) {
        Objects.requireNonNull(api, "api");
        String spoken = spokenText(speaker, text);
        SpeechEvent event = switch (api) {
            case VOICEOVER -> new SpeechEvent(api, "AXAnnouncementRequested",
                    Map.of("AXAnnouncement", spoken, "AXPriority", "50"));
            case NVDA -> new SpeechEvent(api, "UIA_LiveRegionChangedEvent",
                    Map.of("Name", spoken, "LiveSetting", "polite"));
        };
        sink.post(event);
        return event;
    }

    /**
     * Baut den anzusagenden Text: Leerraum wird zusammengefasst, Sprecher vorangestellt, Unicode in NFC normalisiert.
     *
     * @param speaker Sprecher oder {@code null}
     * @param text    Dialogtext
     * @return Ansagetext
     * @throws IllegalArgumentException wenn der Text leer ist
     */
    static String spokenText(String speaker, String text) {
        String body = collapse(text);
        if (body.isEmpty()) {
            throw new IllegalArgumentException("leerer Dialogtext");
        }
        String name = collapse(speaker);
        String joined = name.isEmpty() ? body : name + ": " + body;
        return Normalizer.normalize(joined, Normalizer.Form.NFC);
    }

    private static String collapse(String raw) {
        return raw == null ? "" : raw.replaceAll("[\\p{Cntrl}\\s]+", " ").strip();
    }
}
