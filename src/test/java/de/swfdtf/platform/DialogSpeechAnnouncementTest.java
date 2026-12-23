package de.swfdtf.platform;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Prüft die Ansage von Dialogtext für VoiceOver und NVDA ({@code #5617}) gegen einen aufzeichnenden Sink. Ein Vorlesen
 * auf einem echten Gerät ist damit nicht belegt.
 */
class DialogSpeechAnnouncementTest {

    @Test
    void voiceOverReceivesSpeakerAndNormalizedText() {
        List<DialogSpeechAnnouncement.SpeechEvent> sent = new ArrayList<>();
        var bridge = new DialogSpeechAnnouncement(sent::add);
        // Ka\u0308mpfer in NFD, Zeilenumbruch im Text
        bridge.announce(DialogSpeechAnnouncement.Api.VOICEOVER, "Erz\u00e4hler",
                "Der Ka\u0308mpfer\n kommt.");
        assertEquals(1, sent.size());
        assertEquals("AXAnnouncementRequested", sent.get(0).event());
        assertEquals("Erz\u00e4hler: Der K\u00e4mpfer kommt.", sent.get(0).attributes().get("AXAnnouncement"));
    }

    @Test
    void nvdaReceivesSameSpokenTextAsLiveRegion() {
        List<DialogSpeechAnnouncement.SpeechEvent> sent = new ArrayList<>();
        new DialogSpeechAnnouncement(sent::add).announce(DialogSpeechAnnouncement.Api.NVDA, "Mira", "Hallo  Welt");
        assertEquals("Mira: Hallo Welt", sent.get(0).attributes().get("Name"));
        assertEquals("polite", sent.get(0).attributes().get("LiveSetting"));
    }

    @Test
    void narratorTextWithoutSpeakerIsAnnouncedAlone() {
        assertEquals("Es war einmal.", DialogSpeechAnnouncement.spokenText(null, " Es war\teinmal. "));
    }

    @Test
    void emptyTextIsRejected() {
        var bridge = new DialogSpeechAnnouncement(event -> { });
        assertThrows(IllegalArgumentException.class,
                () -> bridge.announce(DialogSpeechAnnouncement.Api.VOICEOVER, "Mira", "   "));
    }
}
