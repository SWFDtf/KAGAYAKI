package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2773}: fette Wortanfänge. */
class Chapter9BionicTest {

    private static final String TEXT = "Die Bibliothekarin sortiert ungewöhnlich lange Verzeichnisse. عربي";

    private static StyledTextLayout layout(boolean bionic) {
        FontManager fonts = new FontManager();
        fonts.setBionicReading(bionic);
        return new StyledTextLayout(TextTagParser.parse(TEXT), fonts, 220, 20, 1.2f, "#FFFFFF", false);
    }

    private static String glyphs(StyledTextLayout layout, boolean bold) {
        return layout.getGlyphQuads().stream().filter(q -> q.bold() == bold)
                .map(q -> Character.toString(q.codepoint())).collect(Collectors.joining());
    }

    @Test
    void wordStartsAreBoldAndTheTextReflowsWithoutClipping() {
        StyledTextLayout plain = layout(false);
        StyledTextLayout bionic = layout(true);

        assertTrue(glyphs(bionic, true).startsWith("DiBiblio"), glyphs(bionic, true));
        assertTrue(glyphs(bionic, true).chars().noneMatch(c -> c >= 0x0600 && c <= 0x06FF));
        assertEquals(plain.getGlyphQuads().size(), bionic.getGlyphQuads().size());
        assertEquals(List.of(), bionic.getLines().stream().filter(line -> line.width() > 220.5f).toList());
    }
}
