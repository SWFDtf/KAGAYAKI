package de.swfdtf.tools;

import de.swfdtf.tools.PseudoLocEngine.Profile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link PseudoLocEngine} ({@code #2643}). */
class PseudoLocEngineTest {

    private static final String SOURCE = "Hallo {name}, du hast [count] Münzen {b}Gold{/b} und [item].";
    private static final Pattern TOKEN = Pattern.compile("\\{[^{}]*\\}|\\[[^\\[\\]]*\\]");
    private static final String SEGMENT = "S0001";

    private static List<String> tokens(String text) {
        List<String> found = new ArrayList<>();
        Matcher m = TOKEN.matcher(text);
        while (m.find()) {
            found.add(m.group());
        }
        return found;
    }

    @ParameterizedTest
    @EnumSource(Profile.class)
    void protectsTagsAndVarsVerbatimInOrder(Profile profile) {
        String out = PseudoLocEngine.transform(SOURCE, profile, SEGMENT);
        assertEquals(tokens(SOURCE), tokens(out), "Platzhalter müssen unversehrt und in Reihenfolge bleiben");
    }

    @ParameterizedTest
    @EnumSource(Profile.class)
    void lengthFollowsProfileFactorExactly(Profile profile) {
        String out = PseudoLocEngine.transform(SOURCE, profile, SEGMENT);
        int visible = PseudoLocEngine.visibleCodePointCount(SOURCE);
        int pad = PseudoLocEngine.expectedPadCodePoints(visible, profile);
        int tokenCp = 0;
        for (String token : tokens(SOURCE)) {
            tokenCp += token.codePointCount(0, token.length());
        }
        int prefixCp = (profile.prefixCode() + ':' + SEGMENT + ' ').length();
        boolean rtl = profile == Profile.RTL_MIRROR;
        int bidi = rtl ? 2 + 2 * tokens(SOURCE).size() : 0;
        int expected = prefixCp + tokenCp + visible + pad + bidi;
        assertEquals(expected, out.codePointCount(0, out.length()),
                "Länge muss deterministisch dem Profil-Faktor folgen");
    }

    @Test
    void deExpansionAddsThirtyFivePercentPadding() {
        assertEquals(35, PseudoLocEngine.expectedPadCodePoints(100, Profile.DE_EXPANSION));
        String out = PseudoLocEngine.transform("abcdefghij", Profile.DE_EXPANSION, SEGMENT);
        assertEquals(4, out.chars().filter(c -> c == '~').count(), "10 * 0,35 = 3,5 wird zu 4 aufgerundet");
    }

    @Test
    void profileFactorsAreExact() {
        assertEquals(35, PseudoLocEngine.expectedPadCodePoints(100, Profile.DE_EXPANSION));
        assertEquals(20, PseudoLocEngine.expectedPadCodePoints(100, Profile.ACCENTED));
        assertEquals(30, PseudoLocEngine.expectedPadCodePoints(100, Profile.CJK_FULLWIDTH));
        assertEquals(30, PseudoLocEngine.expectedPadCodePoints(100, Profile.RTL_MIRROR));
        assertEquals(2, PseudoLocEngine.expectedPadCodePoints(3, Profile.DE_EXPANSION),
                "3 * 0,35 = 1,05 wird aufgerundet");
    }

    @ParameterizedTest
    @EnumSource(Profile.class)
    void isDeterministic(Profile profile) {
        assertEquals(PseudoLocEngine.transform(SOURCE, profile, SEGMENT),
                PseudoLocEngine.transform(SOURCE, profile, SEGMENT));
    }

    @Test
    void segmentPrefixIsUniquePerSegment() {
        String a = PseudoLocEngine.transform("Text", Profile.DE_EXPANSION, "S0001");
        String b = PseudoLocEngine.transform("Text", Profile.DE_EXPANSION, "S0002");
        assertTrue(a.startsWith("DE:S0001 "));
        assertTrue(b.startsWith("DE:S0002 "));
        assertFalse(a.equals(b));
    }

    @Test
    void profilesUseOwnLocaleTagAndPrefix() {
        assertEquals("de-PSEUDO", Profile.DE_EXPANSION.localeTag());
        assertEquals("acc-PSEUDO", Profile.ACCENTED.localeTag());
        assertEquals("ja-PSEUDO", Profile.CJK_FULLWIDTH.localeTag());
        assertEquals("ar-PSEUDO", Profile.RTL_MIRROR.localeTag());
        assertEquals("ACC", Profile.ACCENTED.prefixCode());
    }

    @Test
    void accentedProfileMapsLettersToDiacritics() {
        String out = PseudoLocEngine.transform("a", Profile.ACCENTED, SEGMENT);
        assertTrue(out.contains("à"), out);
    }

    @Test
    void cjkProfileUsesFullwidthForm() {
        String out = PseudoLocEngine.transform("H", Profile.CJK_FULLWIDTH, SEGMENT);
        assertTrue(out.contains("Ｈ"), "H muss als Vollbreite U+FF28 erscheinen");
    }

    @Test
    void rtlProfileWrapsWithBidiControls() {
        String out = PseudoLocEngine.transform("abc {x}", Profile.RTL_MIRROR, SEGMENT);
        assertEquals(0x202B, out.codePointAt("AR:S0001 ".length()), "RLE direkt nach dem Präfix");
        assertTrue(out.codePoints().anyMatch(cp -> cp == 0x2066), "Platzhalter werden isoliert");
    }

    @Test
    void rejectsInvalidSegmentIdAndNulls() {
        assertThrows(IllegalArgumentException.class,
                () -> PseudoLocEngine.transform("x", Profile.DE_EXPANSION, "bad id"));
        assertThrows(NullPointerException.class, () -> PseudoLocEngine.transform(null, Profile.DE_EXPANSION, "a"));
    }
}
