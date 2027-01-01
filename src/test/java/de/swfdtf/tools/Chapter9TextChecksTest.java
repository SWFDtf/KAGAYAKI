package de.swfdtf.tools;

import de.swfdtf.parser.IcuListFormat;
import de.swfdtf.parser.IcuMessageCompiler;
import de.swfdtf.state.IcuMessageFormatter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Kapitel 9: Formate im Text und Übersetzungsprüfungen des Linters. */
class Chapter9TextChecksTest {

    @TempDir
    Path dir;

    private List<VJavaLinter.LintIssue> lint(String script, String translation, boolean strict) throws IOException {
        Files.createDirectories(dir.resolve("tl/arabic"));
        Files.writeString(dir.resolve("main.vjava"), script, StandardCharsets.UTF_8);
        Files.writeString(dir.resolve("tl/arabic/translations.vjava"), translation, StandardCharsets.UTF_8);
        return VJavaLinter.lint(dir, strict).issues();
    }

    private static String translate(String source, String target) {
        return "translate arabic strings:\n    old \"" + source + "\"\n    new \"" + target + "\"\n";
    }

    private static List<VJavaLinter.LintIssue> with(List<VJavaLinter.LintIssue> issues, String code) {
        return issues.stream().filter(i -> i.code().equals(code)).toList();
    }

    @Test
    void changedPlaceholderAndUrlAreErrors() throws IOException {
        List<VJavaLinter.LintIssue> issues = lint("label start:\n    \"Hi\"\n",
                translate("Du hast [gold] Gold. http://example.org/a", "You have [Gold] gold."), false);
        VJavaLinter.LintIssue issue = with(issues, "PROTECTED_TOKEN_CHANGED").get(0);
        assertEquals(VJavaLinter.Severity.ERROR, issue.severity());
        assertTrue(issue.message().contains("[gold]") && issue.message().contains("http://example.org/a"));
    }

    @Test
    void configuredGuardProtectsHotkeys() throws IOException {
        Files.writeString(dir.resolve(VJavaLinter.LINT_CONFIG_FILE), "{\"doNotTranslate\":[\"\\\\[Enter]\"]}",
                StandardCharsets.UTF_8);
        List<VJavaLinter.LintIssue> issues = lint("label start:\n    \"Hi\"\n",
                translate("Drücke [Enter]", "Press return"), false);
        assertEquals(1, with(issues, "PROTECTED_TOKEN_CHANGED").size(), issues.toString());
    }

    @Test
    void trailingNewlineIsWarned() throws IOException {
        List<VJavaLinter.LintIssue> issues = lint("label start:\n    \"Hi\"\n",
                translate("Hallo", "Hello\\n"), false);
        assertEquals(1, with(issues, "TRAILING_NEWLINE_MISMATCH").size(), issues.toString());
    }

    @Test
    void unbalancedIsolateNamesTheOffset() throws IOException {
        List<VJavaLinter.LintIssue> issues = lint("label start:\n    \"Hi\"\n",
                translate("Hallo", "مرحبا \u2067 abc"), false);
        assertTrue(with(issues, "BIDI_ISOLATE_UNBALANCED").get(0).message().contains("Offset 6"), issues.toString());
    }

    @Test
    void signedNumberInRtlNeedsAnIsolate() throws IOException {
        assertEquals(1, with(lint("label start:\n    \"Hi\"\n", translate("-5", "مرحبا -5"), false),
                "BIDI_UNISOLATED_NUMBER").size());
        assertEquals(0, with(lint("label start:\n    \"Hi\"\n", translate("-5", "مرحبا \u2066-5\u2069"), false),
                "BIDI_UNISOLATED_NUMBER").size());
    }

    @Test
    void cyrillicLetterInLatinWordIsWarned() throws IOException {
        List<VJavaLinter.LintIssue> issues = lint("label start:\n    \"Das H\u043Elz und Москва\"\n",
                translate("Hallo", "Hello"), false);
        assertEquals(1, with(issues, "MIXED_SCRIPT_HOMOGRAPH").size(), issues.toString());
    }

    @Test
    void concatenationIsWarnedOnlyInStrictModeWithQuickFix() throws IOException {
        String script = "default count = 3\nlabel start:\n    $ msg = \"Du findest \" + count + \" Münzen\"\n"
                + "    \"[msg]\"\n";
        assertTrue(with(lint(script, translate("Hallo", "Hello"), false), "LOC_CONCAT_ANTIPATTERN").isEmpty());
        List<VJavaLinter.LintIssue> strict = with(lint(script, translate("Hallo", "Hello"), true),
                "LOC_CONCAT_ANTIPATTERN");
        assertTrue(strict.get(0).message().contains("Du findest [count] Münzen"), strict.toString());
    }

    @Test
    void currencyAndDateSkeletonsFollowTheLocale() {
        String pattern = "{price, number, ::currency/JPY}";
        assertEquals("¥1,250", IcuMessageCompiler.compile(pattern, Locale.US).format(Map.of("price", 1250)));
        assertEquals("1.250\u00A0¥",
                IcuMessageCompiler.compile(pattern, Locale.GERMANY).format(Map.of("price", 1250)));
        assertEquals("١٢", IcuMessageCompiler.compile("{n, number, ::numbering-system/arab}", Locale.US)
                .format(Map.of("n", 12)));
        assertEquals("Jan 1, 2027", IcuMessageCompiler.compile("{d, date, ::yMMMd}", Locale.US)
                .format(Map.of("d", java.time.LocalDate.of(2027, 1, 1))));
        assertEquals("Preis: 1.250\u00A0¥",
                IcuMessageFormatter.format("Preis: " + pattern, "deutsch", key -> 1250));
    }

    @Test
    void listsUseTheRightConjunction() {
        List<String> five = List.of("A", "B", "C", "D", "E");
        assertEquals("", IcuListFormat.format(List.of(), Locale.GERMAN, "and"));
        assertEquals("A", IcuListFormat.format(five.subList(0, 1), Locale.GERMAN, "and"));
        assertEquals("A und B", IcuListFormat.format(five.subList(0, 2), Locale.GERMAN, "and"));
        assertEquals("A, B, C, D und E", IcuListFormat.format(five, Locale.GERMAN, "and"));
        assertEquals("A and B", IcuListFormat.format(five.subList(0, 2), Locale.US, "and"));
        assertEquals("A, B, C, D, and E", IcuListFormat.format(five, Locale.US, "and"));
        assertEquals("A, B, C, D, or E", IcuListFormat.format(five, Locale.US, "or"));
        assertEquals("A, B, C, D et E", IcuListFormat.format(five, Locale.FRANCE, "and"));
        assertEquals("A、B、C、D、E", IcuListFormat.format(five, Locale.JAPAN, "and"));
        Map<Locale, List<String>> expected = Map.of(
                Locale.GERMANY, List.of("", "A", "A und B", "A, B, C, D und E"),
                Locale.US, List.of("", "A", "A and B", "A, B, C, D, and E"),
                Locale.FRANCE, List.of("", "A", "A et B", "A, B, C, D et E"),
                Locale.JAPAN, List.of("", "A", "A、B", "A、B、C、D、E"));
        int[] sizes = {0, 1, 2, 5};
        expected.forEach((locale, texts) -> {
            for (int i = 0; i < sizes.length; i++) {
                assertEquals(texts.get(i), IcuListFormat.format(five.subList(0, sizes[i]), locale, "and"));
            }
        });
        assertEquals("A, B und C", IcuMessageFormatter.format("{items, list, and}", "deutsch",
                key -> List.of("A", "B", "C")));
    }
}
