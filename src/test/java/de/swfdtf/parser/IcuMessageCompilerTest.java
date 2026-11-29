package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * P0-Welle 10, Ziel {@code #2623}: ICU-MessageFormat-Compiler mit CLDR-Pluralregeln. Die Testsuite prüft für die
 * zwölf CLDR-Sprachfamilien {@code en de pl ru ar ja zh fr ga cy he vi} (a) die CLDR-Beispielwerte
 * ({@code @integer}/{@code @decimal} aus {@code plurals.xml}/{@code ordinals.xml}), (b) erschöpfend alle Ganzzahlen
 * 0–10.000 sowie Dezimalzahlen mit einer und zwei Nachkommastellen gegen eine unabhängig formulierte Referenz der
 * CLDR-Regeln und (c) die formatierten Ausgaben verschachtelter Nachrichten — jeweils mit 0 Abweichungen.
 */
class IcuMessageCompilerTest {

    private static final String ALL_CATEGORIES =
            "{n, plural, zero {Z:#} one {O:#} two {T:#} few {F:#} many {M:#} other {X:#}}";

    /** Unabhängige Referenz: Kategorie aus (i, v, f, n) — handformuliert nach CLDR 44. */
    private record Ref(Function<double[], String> cardinal, Function<double[], String> ordinal) {
    }

    private static final Map<String, Ref> REFERENCE = new LinkedHashMap<>();

    static {
        Function<double[], String> other = o -> "other";
        REFERENCE.put("en", new Ref(o -> o[0] == 1 && o[1] == 0 ? "one" : "other", o -> {
            double n10 = o[3] % 10;
            double n100 = o[3] % 100;
            if (n10 == 1 && n100 != 11) {
                return "one";
            }
            if (n10 == 2 && n100 != 12) {
                return "two";
            }
            return n10 == 3 && n100 != 13 ? "few" : "other";
        }));
        REFERENCE.put("de", new Ref(o -> o[0] == 1 && o[1] == 0 ? "one" : "other", other));
        REFERENCE.put("pl", new Ref(o -> {
            long i = (long) o[0];
            if (o[1] != 0) {
                return "other";
            }
            if (i == 1) {
                return "one";
            }
            long m10 = i % 10;
            long m100 = i % 100;
            if (m10 >= 2 && m10 <= 4 && (m100 < 12 || m100 > 14)) {
                return "few";
            }
            return "many";
        }, other));
        REFERENCE.put("ru", new Ref(o -> {
            long i = (long) o[0];
            if (o[1] != 0) {
                return "other";
            }
            long m10 = i % 10;
            long m100 = i % 100;
            if (m10 == 1 && m100 != 11) {
                return "one";
            }
            if (m10 >= 2 && m10 <= 4 && (m100 < 12 || m100 > 14)) {
                return "few";
            }
            return "many";
        }, other));
        REFERENCE.put("ar", new Ref(o -> {
            double n = o[3];
            if (n == 0) {
                return "zero";
            }
            if (n == 1) {
                return "one";
            }
            if (n == 2) {
                return "two";
            }
            double m = n % 100;
            if (m == Math.rint(m) && m >= 3 && m <= 10) {
                return "few";
            }
            return m == Math.rint(m) && m >= 11 && m <= 99 ? "many" : "other";
        }, other));
        REFERENCE.put("ja", new Ref(other, other));
        REFERENCE.put("zh", new Ref(other, other));
        REFERENCE.put("fr", new Ref(o -> {
            if (o[0] == 0 || o[0] == 1) {
                return "one";
            }
            return o[1] == 0 && ((long) o[0]) % 1_000_000 == 0 ? "many" : "other";
        }, o -> o[3] == 1 ? "one" : "other"));
        REFERENCE.put("ga", new Ref(o -> {
            double n = o[3];
            if (n == 1) {
                return "one";
            }
            if (n == 2) {
                return "two";
            }
            if (n == Math.rint(n) && n >= 3 && n <= 6) {
                return "few";
            }
            return n == Math.rint(n) && n >= 7 && n <= 10 ? "many" : "other";
        }, o -> o[3] == 1 ? "one" : "other"));
        REFERENCE.put("cy", new Ref(IcuMessageCompilerTest::welshCardinal, IcuMessageCompilerTest::welshOrdinal));
        REFERENCE.put("he", new Ref(o -> {
            if (o[0] == 1 && o[1] == 0 || o[0] == 0 && o[1] != 0) {
                return "one";
            }
            return o[0] == 2 && o[1] == 0 ? "two" : "other";
        }, other));
        REFERENCE.put("vi", new Ref(other, o -> o[3] == 1 ? "one" : "other"));
    }

    private static int exactSmallInteger(double n) {
        return n == Math.rint(n) ? (int) Math.min(n, 100) : -1;
    }

    private static String welshCardinal(double[] o) {
        return switch (exactSmallInteger(o[3])) {
            case 0 -> "zero";
            case 1 -> "one";
            case 2 -> "two";
            case 3 -> "few";
            case 6 -> "many";
            default -> "other";
        };
    }

    private static String welshOrdinal(double[] o) {
        return switch (exactSmallInteger(o[3])) {
            case 0, 7, 8, 9 -> "zero";
            case 1 -> "one";
            case 2 -> "two";
            case 3, 4 -> "few";
            case 5, 6 -> "many";
            default -> "other";
        };
    }

    private static double[] ops(BigDecimal value) {
        CldrPluralRules.Operands o = CldrPluralRules.Operands.of(value);
        return new double[] {o.i(), o.v(), o.f(), o.n()};
    }

    @Test
    void exhaustiveCldrCategoriesForTwelveLanguageFamiliesHaveZeroDeviations() {
        assertEquals(12, REFERENCE.size());
        List<BigDecimal> samples = new ArrayList<>();
        for (int i = 0; i <= 10_000; i++) {
            samples.add(BigDecimal.valueOf(i));
        }
        for (int i = 0; i <= 2_500; i++) {
            samples.add(BigDecimal.valueOf(i, 1));
            samples.add(BigDecimal.valueOf(i * 7L + 3, 2));
        }
        samples.add(new BigDecimal("1000000"));
        samples.add(new BigDecimal("2000000"));
        samples.add(new BigDecimal("1.0"));
        samples.add(new BigDecimal("2.00"));
        int deviations = 0;
        List<String> examples = new ArrayList<>();
        for (Map.Entry<String, Ref> e : REFERENCE.entrySet()) {
            CldrPluralRules cardinal = CldrPluralRules.forLanguage(e.getKey(), false);
            CldrPluralRules ordinal = CldrPluralRules.forLanguage(e.getKey(), true);
            for (BigDecimal sample : samples) {
                String expected = e.getValue().cardinal().apply(ops(sample));
                String actual = cardinal.select(CldrPluralRules.Operands.of(sample)).keyword();
                if (!expected.equals(actual)) {
                    deviations++;
                    examples.add(e.getKey() + " " + sample + " " + expected + "/" + actual);
                }
                if (sample.scale() == 0) {
                    String expectedOrdinal = e.getValue().ordinal().apply(ops(sample));
                    String actualOrdinal = ordinal.select(CldrPluralRules.Operands.of(sample)).keyword();
                    if (!expectedOrdinal.equals(actualOrdinal)) {
                        deviations++;
                        examples.add(e.getKey() + " ord " + sample + " " + expectedOrdinal + "/" + actualOrdinal);
                    }
                }
            }
        }
        assertEquals(0, deviations, () -> String.join("\n", examples.subList(0, Math.min(20, examples.size()))));
    }

    @Test
    void cldrSampleValuesMatchPublishedExamples() {
        assertSamples("ru", false, "one", "1", "21", "31", "101", "1001");
        assertSamples("ru", false, "few", "2", "3", "4", "22", "24", "102", "1002");
        assertSamples("ru", false, "many", "0", "5", "11", "12", "14", "19", "100", "111");
        assertSamples("ru", false, "other", "0.0", "1.5", "10.1");
        assertSamples("pl", false, "few", "2", "22", "104");
        assertSamples("pl", false, "many", "0", "5", "12", "21", "112");
        assertSamples("ar", false, "few", "3", "10", "103", "110");
        assertSamples("ar", false, "many", "11", "26", "99", "111");
        assertSamples("ar", false, "other", "100", "102", "0.1", "1.5");
        assertSamples("ar", false, "one", "1", "1.0", "1.00");
        assertSamples("fr", false, "one", "0", "1", "0.5", "1.5");
        assertSamples("fr", false, "many", "1000000");
        assertSamples("ga", false, "few", "3", "6");
        assertSamples("ga", false, "many", "7", "10");
        assertSamples("cy", false, "many", "6");
        assertSamples("cy", false, "other", "4", "5", "7", "100", "0.1");
        assertSamples("he", false, "one", "1", "0.1", "0.5");
        assertSamples("he", false, "two", "2");
        assertSamples("he", false, "other", "0", "3", "17", "20", "1.5");
        assertSamples("en", false, "other", "0", "2", "1.0");
        assertSamples("en", true, "one", "1", "21", "101");
        assertSamples("en", true, "two", "2", "22", "102");
        assertSamples("en", true, "few", "3", "23", "103");
        assertSamples("en", true, "other", "0", "4", "11", "12", "13", "111");
        assertSamples("cy", true, "zero", "0", "7", "8", "9");
        assertSamples("cy", true, "many", "5", "6");
        assertSamples("vi", true, "one", "1");
        assertSamples("ja", false, "other", "0", "1", "2", "1.5");
        assertSamples("zh", true, "other", "1", "2", "3");
    }

    private static void assertSamples(String lang, boolean ordinal, String keyword, String... values) {
        CldrPluralRules rules = CldrPluralRules.forLanguage(lang, ordinal);
        for (String v : values) {
            assertEquals(keyword, rules.select(CldrPluralRules.Operands.of(v)).keyword(), lang + " " + v);
        }
    }

    private static String fmt(String lang, String pattern, Object... keyValues) {
        Map<String, Object> args = new LinkedHashMap<>();
        for (int i = 0; i < keyValues.length; i += 2) {
            args.put((String) keyValues[i], keyValues[i + 1]);
        }
        return IcuMessageCompiler.compile(pattern, Locale.forLanguageTag(lang)).format(args);
    }

    @Test
    void formattedPluralOutputsForTwelveLanguages() {
        Map<String, Map<Object, String>> expected = new LinkedHashMap<>();
        expected.put("en", Map.of(1, "O:1", 0, "X:0", 2, "X:2", new BigDecimal("1.0"), "X:1"));
        expected.put("de", Map.of(1, "O:1", 5, "X:5", 1000, "X:1.000"));
        expected.put("pl", Map.of(1, "O:1", 3, "F:3", 5, "M:5", 22, "F:22", 1.5, "X:1,5"));
        expected.put("ru", Map.of(21, "O:21", 23, "F:23", 11, "M:11", 2.5, "X:2,5"));
        expected.put("ar", Map.of(0, "Z:٠", 1, "O:١", 2, "T:٢", 3, "F:٣", 11, "M:١١", 100, "X:١٠٠"));
        expected.put("ja", Map.of(1, "X:1", 2, "X:2"));
        expected.put("zh", Map.of(1, "X:1", 1000, "X:1,000"));
        expected.put("fr", Map.of(0, "O:0", 1, "O:1", 2, "X:2", 1.5, "O:1,5"));
        expected.put("ga", Map.of(1, "O:1", 2, "T:2", 4, "F:4", 8, "M:8", 11, "X:11"));
        expected.put("cy", Map.of(0, "Z:0", 1, "O:1", 2, "T:2", 3, "F:3", 6, "M:6", 4, "X:4"));
        expected.put("he", Map.of(1, "O:1", 2, "T:2", 3, "X:3", 0.5, "O:0.5"));
        expected.put("vi", Map.of(1, "X:1", 3, "X:3"));
        int checked = 0;
        for (Map.Entry<String, Map<Object, String>> lang : expected.entrySet()) {
            for (Map.Entry<Object, String> c : lang.getValue().entrySet()) {
                assertEquals(c.getValue(), fmt(lang.getKey(), ALL_CATEGORIES, "n", c.getKey()),
                        lang.getKey() + " " + c.getKey());
                checked++;
            }
        }
        assertEquals(47, checked);
    }

    @Test
    void nestedSelectPluralOffsetExactMatchesAndOrdinals() {
        String pattern = "{gender, select, female {{count, plural, offset:1 =0 {Sie ist allein.} "
                + "=1 {Sie und {other}.} one {Sie, {other} und # weitere Person.} "
                + "other {Sie, {other} und # weitere Personen.}}} "
                + "other {{count, plural, offset:1 =0 {Er ist allein.} other {Er und # weitere.}}}}";
        assertEquals("Sie ist allein.", fmt("de", pattern, "gender", "female", "count", 0, "other", "Anna"));
        assertEquals("Sie und Anna.", fmt("de", pattern, "gender", "female", "count", 1, "other", "Anna"));
        assertEquals("Sie, Anna und 1 weitere Person.",
                fmt("de", pattern, "gender", "female", "count", 2, "other", "Anna"));
        assertEquals("Sie, Anna und 4 weitere Personen.",
                fmt("de", pattern, "gender", "female", "count", 5, "other", "Anna"));
        assertEquals("Er und 2 weitere.", fmt("de", pattern, "gender", "male", "count", 3, "other", "Ben"));

        String ordinal = "{n, selectordinal, one {#st} two {#nd} few {#rd} other {#th}}";
        String[] expected = {"1st", "2nd", "3rd", "4th", "11th", "12th", "13th", "21st", "22nd", "23rd", "112th"};
        int[] values = {1, 2, 3, 4, 11, 12, 13, 21, 22, 23, 112};
        for (int i = 0; i < values.length; i++) {
            assertEquals(expected[i], fmt("en", ordinal, "n", values[i]));
        }
        assertEquals("Ein Apfel und 3 Birnen",
                fmt("de", "{a, plural, one {Ein Apfel} other {# Äpfel}} und {b, plural, one {eine Birne} "
                        + "other {# Birnen}}", "a", 1, "b", 3));
    }

    @Test
    void numberAndDateSkeletonsUseLocaleData() {
        assertEquals("25%", fmt("en", "{p, number, ::percent}", "p", 0.25));
        assertEquals("25\u00A0%", fmt("de", "{p, number, percent}", "p", 0.25));
        assertEquals("3,50\u00A0€", fmt("de", "{v, number, ::currency/EUR}", "v", 3.5));
        assertEquals("3.00", fmt("en", "{x, number, ::.00}", "x", 3));
        assertEquals("12345", fmt("en", "{x, number, ::group-off}", "x", 12345));
        assertEquals("1,234", fmt("en", "{x, number, integer}", "x", 1234.4));
        assertEquals("Nov 29, 2026", fmt("en", "{d, date, ::yMMMd}", "d", LocalDate.of(2026, 11, 29)));
        assertEquals("2026年11月29日", fmt("ja", "{d, date, ::yMMMd}", "d", LocalDate.of(2026, 11, 29)));
        assertEquals("29.11.2026", fmt("de", "{d, date, medium}", "d", LocalDate.of(2026, 11, 29)));
    }

    @Test
    void apostropheQuotingAndTypeSignature() {
        assertEquals("It's {literal} 5 #", fmt("en", "It''s '{'literal'}' {n} #", "n", 5));
        assertEquals("# ist 3", fmt("de", "{n, plural, other {'#' ist #}}", "n", 3));
        IcuMessageCompiler.CompiledMessage message = IcuMessageCompiler.compile(
                "{name} hat {n, plural, one {# Nachricht} other {# Nachrichten}} am {d, date, short} ({g, select, "
                        + "a {A} other {B}})", Locale.GERMAN);
        assertEquals(Map.of("name", IcuMessageCompiler.ArgType.ANY, "n", IcuMessageCompiler.ArgType.NUMBER,
                "d", IcuMessageCompiler.ArgType.DATE, "g", IcuMessageCompiler.ArgType.SELECT),
                message.argumentTypes());
        assertTrue(message.nodes().stream().anyMatch(n -> n instanceof IcuMessageCompiler.PluralArg));
    }

    @Test
    void compileErrorsAndArgumentTypeChecks() {
        assertThrows(IllegalArgumentException.class,
                () -> IcuMessageCompiler.compile("{n, plural, one {x}}", Locale.ENGLISH));
        assertThrows(IllegalArgumentException.class,
                () -> IcuMessageCompiler.compile("{n, plural, single {x} other {y}}", Locale.ENGLISH));
        assertThrows(IllegalArgumentException.class,
                () -> IcuMessageCompiler.compile("{g, select, a {x}}", Locale.ENGLISH));
        assertThrows(IllegalArgumentException.class,
                () -> IcuMessageCompiler.compile("{n, plural, other {x}} {n, date}", Locale.ENGLISH));
        assertThrows(IllegalArgumentException.class, () -> IcuMessageCompiler.compile("{n", Locale.ENGLISH));
        assertThrows(IllegalArgumentException.class, () -> IcuMessageCompiler.compile("a}", Locale.ENGLISH));
        IcuMessageCompiler.CompiledMessage plural =
                IcuMessageCompiler.compile("{n, plural, other {#}}", Locale.ENGLISH);
        assertThrows(IllegalArgumentException.class, () -> plural.format(Map.of("n", "viele")));
        assertThrows(IllegalArgumentException.class, () -> plural.format(Map.of()));
        IllegalArgumentException batch = assertThrows(IllegalArgumentException.class,
                () -> IcuMessageCompiler.compileAll(Map.of("ok", "{a}", "bad", "{b, plural, one {x}}"),
                        Locale.ENGLISH));
        assertTrue(batch.getMessage().startsWith("bad:"));
        assertEquals(17, CldrPluralRules.supportedLanguages().size());
        assertEquals("de", CldrPluralRules.forLanguage("deutsch", false).language());
    }
}
