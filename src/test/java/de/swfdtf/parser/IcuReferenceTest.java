package de.swfdtf.parser;

import com.ibm.icu.text.MessageFormat;
import com.ibm.icu.util.ULocale;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2623}: dieselben Muster durch {@link IcuMessageCompiler} und ICU4J, 12 Sprachfamilien. */
class IcuReferenceTest {

    private static final List<String> LANGUAGES =
            List.of("en", "de", "pl", "ru", "ar", "ja", "zh", "fr", "ga", "cy", "he", "vi");

    private static final String PLURAL =
            "{n, plural, zero {Z #} one {O #} two {T #} few {F #} many {M #} other {X #}}";

    private static final List<String> PATTERNS = List.of(
            PLURAL,
            "{n, selectordinal, zero {Z #} one {O #} two {T #} few {F #} many {M #} other {X #}}",
            "{n, plural, offset:1 =0 {niemand} =1 {nur du} one {du und # weiterer} other {du und # weitere}}",
            "{g, select, female {{n, plural, one {sie hat #} other {sie hat #}}} "
                    + "other {{n, plural, one {#} other {#}}}}",
            "Wert {n, number} von {n, number, integer}");

    private static List<Number> values() {
        List<Number> values = new ArrayList<>();
        for (int i = 0; i <= 2000; i++) {
            values.add(i);
        }
        values.addAll(List.of(10_000, 100_000, 1_000_000, 2_000_000, 1_000_001));
        for (int i = 0; i <= 300; i++) {
            values.add(BigDecimal.valueOf(i, 1));
        }
        return values;
    }

    @Test
    void sameOutputAsIcu4jInTwelveLanguages() {
        List<String> differences = new ArrayList<>();
        int compared = 0;
        for (String language : LANGUAGES) {
            Locale locale = Locale.forLanguageTag(language);
            for (String pattern : PATTERNS) {
                IcuMessageCompiler.CompiledMessage ours = IcuMessageCompiler.compile(pattern, locale);
                MessageFormat reference = new MessageFormat(pattern, ULocale.forLanguageTag(language));
                boolean select = pattern.startsWith("{g");
                for (Number value : values()) {
                    Map<String, Object> args = select ? Map.of("n", value, "g", "female") : Map.of("n", value);
                    String expected = reference.format(args);
                    String actual = ours.format(args);
                    compared++;
                    if (!expected.equals(actual) && differences.size() < 40) {
                        differences.add(language + " " + pattern.substring(0, 20) + " n=" + value
                                + " ICU4J=" + expected + " wir=" + actual);
                    }
                }
            }
        }
        for (String language : LANGUAGES) {
            for (String style : List.of("short", "medium", "long")) {
                String pattern = "{d, date, " + style + "}";
                var day = java.time.LocalDate.of(2027, 3, 5);
                var date = new java.util.Date(day.atTime(12, 0).toInstant(java.time.ZoneOffset.UTC).toEpochMilli());
                String expected = new MessageFormat(pattern, ULocale.forLanguageTag(language))
                        .format(Map.of("d", date));
                String actual = IcuMessageCompiler.compile(pattern, Locale.forLanguageTag(language))
                        .format(Map.of("d", day));
                compared++;
                if (!expected.equals(actual)) {
                    differences.add("DATUM " + language + " " + style + " ICU4J=" + expected + " wir=" + actual);
                }
            }
        }
        System.out.println("[#2623] Vergleiche gegen ICU4J: " + compared);
        assertTrue(differences.isEmpty(), () -> String.join("\n", differences));
    }
}
