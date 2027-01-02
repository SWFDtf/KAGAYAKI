package de.swfdtf.ui;

import de.swfdtf.graphics.TextPerfStats;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2720} Layout-Cache und {@code #2757} Messwerte. */
class Chapter9TextPerfTest {

    @Test
    void staticLabelsAreShapedOnlyOnce() {
        TextWidget label = new TextWidget("Neues Spiel");
        TextPerfStats.endFrame();
        label.measure(400.0f, 100.0f);
        assertEquals(1, TextPerfStats.endFrame().layouts());

        for (int frame = 0; frame < 5; frame++) {
            label.setText("Neues Spiel");
            label.measure(400.0f, 100.0f);
        }
        TextPerfStats.Frame warm = TextPerfStats.endFrame();
        assertEquals(0, warm.layouts());
        assertEquals(0, warm.shapingMicros());
    }

    @Test
    void theOverlayWarnsAboutAtlasThrashing() {
        TextPerfOverlay overlay = new TextPerfOverlay();
        TextPerfStats.Frame frame = new TextPerfStats.Frame(12, 3, 7, 5, 2);
        overlay.show(frame, 50);
        assertFalse(overlay.reportText().contains("WARNUNG"));
        overlay.show(frame, 51);
        assertTrue(overlay.reportText().contains("WARNUNG"));
        assertTrue(overlay.reportText().contains("12 µs"), overlay.reportText());
    }
}
