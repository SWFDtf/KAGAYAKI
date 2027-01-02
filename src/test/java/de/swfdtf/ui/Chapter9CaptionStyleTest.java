package de.swfdtf.ui;

import de.swfdtf.audio.ClosedCaptionQueue;
import de.swfdtf.state.PreferencesState;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2753}: Untertitel anpassen. */
class Chapter9CaptionStyleTest {

    @Test
    void opacitySizeAndSpeakerPrefixApplyToTheNextFrame() {
        ClosedCaptionQueue queue = new ClosedCaptionQueue();
        ClosedCaptionOverlayScreen overlay = new ClosedCaptionOverlayScreen(queue);
        PreferencesState prefs = new PreferencesState();
        overlay.bindPreferences(prefs);
        overlay.applyPreset(CaptionStylePresetsBar.Preset.BOX);
        queue.push(ClosedCaptionQueue.CaptionCategory.DIALOGUE, "Lyra", "Hallo", 5.0);

        prefs.setCaptionOpacity(0.0f);
        overlay.syncFromQueue();
        assertEquals("#00000000", overlay.boxColor());

        prefs.setCaptionOpacity(0.85f);
        prefs.setCaptionScale(1.5f);
        prefs.setCaptionSpeakerPrefix(false);
        overlay.syncFromQueue();
        assertEquals("#000000d9", overlay.boxColor());
        assertEquals("Hallo", overlay.getCaptionWidgets().get(0).getText());
        assertEquals(33.0f, overlay.getCaptionWidgets().get(0).getFontSize(), 0.01f);
    }
}
