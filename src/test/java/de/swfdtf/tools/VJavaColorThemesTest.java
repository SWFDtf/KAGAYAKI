package de.swfdtf.tools;

import com.google.gson.JsonArray;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5377}: Alle Token-Typen der beiden Schemata erreichen WCAG-AA-Kontrast (4,5:1) gegen den
 * jeweiligen Hintergrund.
 */
class VJavaColorThemesTest {

    @Test
    void everyTokenTypeMeetsWcagAaOnBothThemes() {
        assertTrue(VJavaColorThemes.wcagFailures(VJavaColorThemes.DARK_SLATE).isEmpty());
        assertTrue(VJavaColorThemes.wcagFailures(VJavaColorThemes.LIGHT).isEmpty());
    }

    @Test
    void contrastMatchesWcagReferenceValues() {
        assertEquals(21.0, VJavaColorThemes.contrastRatio("#000000", "#ffffff"), 1e-9);
        assertEquals(1.0, VJavaColorThemes.contrastRatio("#777777", "#777777"), 1e-9);
    }

    @Test
    void lowContrastColorIsReportedAsFailure() {
        var theme = new VJavaColorThemes.Theme("Test", "#ffffff", Map.of(
                VJavaSyntaxHighlighter.TokenType.KEYWORD, "#eeeeee",
                VJavaSyntaxHighlighter.TokenType.STRING, "#000000",
                VJavaSyntaxHighlighter.TokenType.COMMENT, "#000000",
                VJavaSyntaxHighlighter.TokenType.VARIABLE, "#000000",
                VJavaSyntaxHighlighter.TokenType.JAVA_BLOCK, "#000000",
                VJavaSyntaxHighlighter.TokenType.NUMBER, "#000000",
                VJavaSyntaxHighlighter.TokenType.DEFAULT, "#000000"));

        assertEquals(List.of(VJavaSyntaxHighlighter.TokenType.KEYWORD),
                VJavaColorThemes.wcagFailures(theme));
    }

    @Test
    void vsCodeTokenColorsCoverEveryTokenTypeWithScopes() {
        JsonArray entries = JsonParser.parseString(VJavaColorThemes.toVsCodeTokenColors(VJavaColorThemes.DARK_SLATE))
                .getAsJsonArray();

        assertEquals(VJavaSyntaxHighlighter.TokenType.values().length, entries.size());
        for (var element : entries) {
            var item = element.getAsJsonObject();
            assertTrue(item.get("scope").getAsString().endsWith(".vjava"));
            assertTrue(item.getAsJsonObject("settings").get("foreground").getAsString().startsWith("#"));
        }
    }
}
