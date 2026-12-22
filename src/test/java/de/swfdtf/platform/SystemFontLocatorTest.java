package de.swfdtf.platform;

import de.swfdtf.core.SystemGlyphSource;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.graphics.TextTagParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** {@code #5503}: Glyphen, die der Projektschrift fehlen, kommen im Textlayout aus einer Systemschrift. */
class SystemFontLocatorTest {

    private static final Path ARIAL = Path.of("/System/Library/Fonts/Supplemental/Arial.ttf");

    @AfterEach
    void reset() {
        SystemGlyphSource.install(null);
    }

    private static List<StyledTextLayout.GlyphQuad> layout(FontManager fonts, String text) {
        return StyledTextLayout.layout(TextTagParser.parse(text), fonts, 800.0f, 32.0f, 1.0f, "#ffffff", false)
                .getGlyphQuads();
    }

    @Test
    void missingCjkGlyphUsesSystemFontInTextLayout() throws IOException {
        assumeTrue(Files.isRegularFile(ARIAL), "macOS mit Arial nötig");
        SystemFontLocator.install();
        try (FontManager fonts = new FontManager(null, true)) {
            fonts.registerFont("project.ttf", ARIAL);
            fonts.setDefaultFontPath("project.ttf");
            var quads = layout(fonts, "A漢あ한");
            var primary = fonts.getAtlas(null, 32.0f, false);
            assertFalse(primary.supportsCodepoint('漢'), "Voraussetzung: Projektschrift ohne CJK");
            assertEquals(primary, quads.get(0).atlas(), "Vorhandene Glyphen bleiben in der Projektschrift");
            for (var quad : quads.subList(1, quads.size())) {
                assertTrue(quad.atlas().supportsCodepoint(quad.codepoint()), "Tofu: " + quad.codepoint());
                assertTrue(quad.width() > 0 && quad.height() > 0);
            }
        }
    }

    @Test
    void disabledSystemFallbackAndUnknownGlyphStayOnProjectFont() throws IOException {
        assumeTrue(Files.isRegularFile(ARIAL), "macOS mit Arial nötig");
        SystemFontLocator.install();
        try (FontManager fonts = new FontManager(null, false)) {
            fonts.registerFont("project.ttf", ARIAL);
            fonts.setDefaultFontPath("project.ttf");
            assertEquals(fonts.getAtlas(null, 32.0f, false), layout(fonts, "漢").get(0).atlas());
        }
        assertTrue(new SystemFontLocator(List.of(ARIAL)).fontFor('漢').isEmpty());
        assertTrue(SystemFontLocator.forOs(HostOs.MACOS).fontFor(0x10FFFD).isEmpty());
    }
}
