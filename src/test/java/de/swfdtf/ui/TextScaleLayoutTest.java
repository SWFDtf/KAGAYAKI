package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Geänderte Textgröße: Beschriftungen wachsen sofort, und alte Schrift-Atlanten bleiben nicht liegen. */
class TextScaleLayoutTest {

    @Test
    void existingWidgetGrowsAfterScaleChange() {
        try (FontManager fonts = new FontManager()) {
            TextWidget label = new TextWidget("Einstellungen");
            label.setFontManager(fonts);
            float before = label.getLayout().getTotalHeight();
            fonts.setGlobalTextScale(1.75f);
            assertTrue(label.getLayout().getTotalHeight() > before * 1.5f, "Label wächst ohne neuen Text");
        }
    }

    @Test
    void draggingTheSliderDoesNotPileUpAtlases() {
        try (FontManager fonts = new FontManager()) {
            TextWidget label = new TextWidget("Einstellungen");
            label.setFontManager(fonts);
            label.getLayout();
            int perScale = fonts.getCachedAtlasCount();
            for (int step = 0; step <= 200; step++) {
                fonts.setGlobalTextScale(0.75f + step * 0.005f);
                label.getLayout();
            }
            assertEquals(perScale, fonts.getCachedAtlasCount());
        }
    }
}
