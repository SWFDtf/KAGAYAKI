package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2716}: Titel auf einem Bogen. */
class Chapter9CurvedTextTest {

    @Test
    void glyphsFollowTheArcWithSteadySpacing() {
        try (FontManager fonts = new FontManager()) {
            List<CurvedTextWidget.Draw> draws = new CurvedTextWidget("IIIIIIII", "0,200 0,0 400,0 400,200")
                    .setStyle(32.0f, null).draws(fonts, 0.0f, 0.0f, false);

            assertEquals(8, draws.size());
            assertTrue(draws.get(0).degrees() < -45.0f, "Anfang steigt");
            assertTrue(draws.get(7).degrees() > draws.get(0).degrees(), "Drehung folgt der Tangente");
            float first = distance(draws, 0);
            for (int i = 1; i < 7; i++) {
                assertEquals(first, distance(draws, i), first * 0.1f, "Abstand " + i);
            }
        }
    }

    private static float distance(List<CurvedTextWidget.Draw> draws, int i) {
        return draws.get(i + 1).pivot().distance(draws.get(i).pivot());
    }
}
