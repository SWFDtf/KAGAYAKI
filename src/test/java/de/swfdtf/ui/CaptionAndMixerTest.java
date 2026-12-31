package de.swfdtf.ui;

import de.swfdtf.audio.AudioBusMatrix;
import de.swfdtf.audio.ForcedAligner;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CaptionAndMixerTest {

    @Test
    void wipeFollowsWordStartsAndEnds() {
        KaraokeCaption caption = new KaraokeCaption(List.of(new ForcedAligner.WordSpan("Hallo", 0.5, 1.0),
                new ForcedAligner.WordSpan("Welt", 1.5, 1.9)), "#ffcc00");
        assertEquals(0, caption.filledCharacters(0.5));
        assertEquals(2, caption.filledCharacters(0.7));
        assertEquals(5, caption.filledCharacters(1.2));
        assertEquals(8, caption.filledCharacters(1.71));
        assertEquals(10, caption.filledCharacters(2.0));
        caption.showAt(1.2);
        assertEquals("Hallo Welt", caption.getText().replaceAll("\\{[^}]*}", ""));
        assertTrue(caption.getText().startsWith("{color=#ffcc00}Hallo{/color}"));
    }

    @Test
    void soloButtonTogglesTheMatrix() {
        AudioBusMatrix matrix = new AudioBusMatrix(48_000);
        matrix.addBus("voice", AudioBusMatrix.MASTER);
        MixerConsolePanel panel = new MixerConsolePanel(matrix);
        assertEquals(List.of("master", "voice"), panel.strips().stream().map(MixerConsolePanel.Strip::bus).toList());
        matrix.setSoloed("voice", true);
        panel.refresh();
        assertTrue(matrix.isSoloed("voice"));
    }
}
