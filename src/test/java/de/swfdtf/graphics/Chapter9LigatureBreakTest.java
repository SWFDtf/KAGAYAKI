package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2706}: ZWNJ trennt eine Ligatur, {@code -liga} sperrt sie. */
class Chapter9LigatureBreakTest {

    private static List<TextShaper.ShapedGlyph> shape(String text, String features) throws IOException {
        Path file = Path.of("src/test/resources/fonts/arabic/Amiri-Regular.ttf");
        var font = OpenTypeFontFile.parse(Files.readAllBytes(file));
        return new OpenTypeShaper(font).shape(text, "latn", null, FontFeatureSet.parse(features)).glyphs();
    }

    @Test
    void zeroWidthNonJoinerBreaksTheLigature() throws IOException {
        List<TextShaper.ShapedGlyph> joined = shape("Auflage", "");
        List<TextShaper.ShapedGlyph> broken = shape("Auf\u200Clage", "");
        assertEquals("Auflage".length() - 1, joined.size());
        List<TextShaper.ShapedGlyph> visible = broken.stream().filter(g -> g.xAdvance() > 0).toList();
        assertEquals("Auflage".length(), visible.size(), broken.toString());
        assertTrue(shape("fl", "").size() == 1 && shape("fl", "-liga").size() == 2);
    }
}
