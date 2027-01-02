package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextTagParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2708}: Verlauf am Leseende, bei Hebräisch links. */
class Chapter9OverflowFadeTest {

    private static StyledTextLayout layout(float[] fade) {
        var layout = new StyledTextLayout(TextTagParser.parse("x"), new FontManager(), 600, 24, 1.2f, "#FFFFFF",
                false);
        layout.setEdgeFade(fade[1], fade[2]);
        return layout;
    }

    @Test
    void fadeSitsAtTheReadingEnd() {
        float[] latin = TextWidget.overflowFade(300, 120, "Ein sehr langer Titel");
        assertArrayEquals(new float[] {0, 88, 120}, latin);
        assertEquals(1, layout(latin).edgeFadeAlpha(10));
        assertEquals(0.5f, layout(latin).edgeFadeAlpha(104));
        assertEquals(0, layout(latin).edgeFadeAlpha(200));

        float[] hebrew = TextWidget.overflowFade(300, 120, "כותרת ארוכה מאוד");
        assertArrayEquals(new float[] {-180, 212, 180}, hebrew);
        assertEquals(0, layout(hebrew).edgeFadeAlpha(100));
        assertEquals(0.5f, layout(hebrew).edgeFadeAlpha(196));
        assertEquals(1, layout(hebrew).edgeFadeAlpha(290));
    }

    @Test
    void shortTextIsNotFaded() {
        assertArrayEquals(new float[] {0, 0, 0}, TextWidget.overflowFade(100, 120, "kurz"));
        assertEquals(1, layout(new float[] {0, 0, 0}).edgeFadeAlpha(500));
    }
}
