package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2759}: Zeilenhöhe und Laufweite je Schriftsystem. */
class Chapter9ScriptProfileTest {

    private static StyledTextLayout layout(String text, ScriptTypographyProfile profile) {
        FontManager fonts = new FontManager();
        fonts.setScriptTypographyProfile(profile);
        return new StyledTextLayout(TextTagParser.parse(text), fonts, 600, 20, 1.0f, "#FFFFFF", false);
    }

    @Test
    void lineHeightFollowsTheScriptsActuallyInTheLine() {
        ScriptTypographyProfile profile = ScriptTypographyProfile.parse("Han:1.45, Arab:1.65, Latn:1.25, x:?", "");

        var lines = layout("abc 123\nabc 漢字\nعربي abc", profile).getLines();

        assertEquals(25.0f, lines.get(0).height(), 0.01f);
        assertEquals(29.0f, lines.get(1).height(), 0.01f);
        assertEquals(33.0f, lines.get(2).height(), 0.01f);
    }

    @Test
    void trackingWidensOnlyItsScript() {
        ScriptTypographyProfile profile = ScriptTypographyProfile.parse("", "Han:0.1");

        float plain = layout("漢字漢字", ScriptTypographyProfile.NONE).getTotalWidth();
        assertTrue(layout("漢字漢字", profile).getTotalWidth() >= plain + 5.9f);
        assertEquals(layout("abcd", ScriptTypographyProfile.NONE).getTotalWidth(),
                layout("abcd", profile).getTotalWidth(), 0.001f);
    }
}
