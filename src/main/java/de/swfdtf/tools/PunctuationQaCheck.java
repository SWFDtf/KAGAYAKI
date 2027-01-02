package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;

/** Satzzeichen- und Leerzeichenregeln je Sprache samt Normalisierung ({@code #2686}). */
public final class PunctuationQaCheck {

    private record Rule(String code, Pattern pattern, String replacement) {
    }

    private static final List<Rule> COMMON = List.of(
            new Rule("QA_DOUBLE_SPACE", Pattern.compile("(?<=\\S) {2,}(?=\\S)"), " "),
            new Rule("QA_EDGE_SPACE", Pattern.compile("^[ \\t]+|[ \\t]+$"), ""),
            new Rule("QA_DOUBLE_PUNCTUATION", Pattern.compile("(?<![.,;:])([,;:])\\1+"), "$1"),
            new Rule("QA_DOUBLE_PUNCTUATION", Pattern.compile("(?<!\\.)\\.\\.(?!\\.)"), "."));

    private static final List<Rule> ENGLISH = List.of(
            new Rule("QA_SPACE_BEFORE_PUNCTUATION", Pattern.compile("(?<=\\S)[ \\u00A0\\u202F]+(?=[!?:;,.](?!\\.))"),
                    ""),
            new Rule("QA_SPACE_AFTER_PUNCTUATION", Pattern.compile("(?<=\\p{L}[,;!?])(?=\\p{L})"), " "));

    private static final List<Rule> FRENCH = List.of(
            new Rule("QA_FRENCH_SPACE", Pattern.compile("(?<=[^ \\u00A0\\u202F!?:;/])(?=[!?;]|:(?!//|\\d))"),
                    "\u202F"),
            new Rule("QA_SPACE_BEFORE_PUNCTUATION", Pattern.compile("(?<=\\S)[ \\u00A0\\u202F]+(?=[,.](?!\\.))"), ""),
            new Rule("QA_FRENCH_QUOTES", Pattern.compile("(?<=«)(?![ \\u00A0\\u202F])|(?<![ \\u00A0\\u202F])(?=»)"),
                    "\u00A0"));

    private PunctuationQaCheck() {
    }

    /**
     * Prüft die Zeichensetzung.
     *
     * @param text Übersetzung
     * @param language Sprachkürzel, {@code fr} und {@code en} haben eigene Regeln
     * @return Warnungen
     */
    public static List<QaFinding> check(String text, String language) {
        List<QaFinding> out = new ArrayList<>();
        for (Rule rule : rules(language)) {
            if (rule.pattern().matcher(text).find() && out.stream().noneMatch(f -> f.code().equals(rule.code()))) {
                out.add(new QaFinding(rule.code(), VJavaLinter.Severity.WARNING, "in \"" + text + "\""));
            }
        }
        return out;
    }

    /**
     * Gleicht die Zeichensetzung an.
     *
     * @param text Übersetzung
     * @param language Sprachkürzel
     * @return Text, auf den {@link #check} nicht mehr anschlägt
     */
    public static String normalize(String text, String language) {
        String result = text;
        for (Rule rule : rules(language)) {
            result = rule.pattern().matcher(result).replaceAll(rule.replacement());
        }
        return result;
    }

    private static List<Rule> rules(String language) {
        List<Rule> rules = new ArrayList<>(COMMON);
        rules.addAll(language.startsWith("fr") ? FRENCH : language.startsWith("en") ? ENGLISH : List.of());
        return rules;
    }
}
