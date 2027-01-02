package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2777}: Ziffern je Sprache und Setting. */
class Chapter9NumeralStyleTest {

    private static String expand(String language, boolean kanji, int chapter) {
        return NumeralStyle.expand("[chapter:num] [[chapter:num] [gone:num]", language,
                Map.<String, Object>of("chapter", chapter, "kanjiNumerals", kanji)::get);
    }

    @Test
    void chapterNumberFollowsSettingAndLanguage() {
        assertEquals("十四 [[chapter:num] [gone:num]", expand("ja", true, 14));
        assertEquals("١٤ [[chapter:num] [gone:num]", expand("ar_EG", false, 14));
        assertEquals("14 [[chapter:num] [gone:num]", expand("deutsch", false, 14));
        assertEquals("二千二十七", NumeralStyle.format(2027, "ja", true));
        assertEquals("一万百十", NumeralStyle.format(10110, "ja", true));
    }
}
