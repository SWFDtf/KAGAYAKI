package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2664}: optischer Schnitt nach Pixelgröße. */
class Chapter9OpticalSizeTest {

    @Test
    void tooltipsUseTheCaptionCutAndTitlesTheDisplayCut() {
        try (FontManager fonts = new FontManager()) {
            fonts.registerOpticalFamily("serif", "c.ttf", "t.ttf", "d.ttf");

            assertEquals("c.ttf", fonts.opticalCut("serif", 11));
            assertEquals("t.ttf", fonts.opticalCut("serif", 22));
            assertEquals("d.ttf", fonts.opticalCut("serif", 48));
            assertEquals("other.ttf", fonts.opticalCut("other.ttf", 11));
        }
    }
}
