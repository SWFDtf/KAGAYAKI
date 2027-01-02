package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Vergleicht Zahlen, Einheiten und Verneinungen zwischen Quelle und Übersetzung ({@code #2685}). */
public final class NumericUnitQaCheck {

    private static final Pattern MARKUP = Pattern.compile("\\{[^{}]*}|\\[[^\\[\\]]*]");
    private static final Pattern NUMBER = Pattern.compile(
            "(\\d+(?:[.,\\u00A0\\u202F ]\\d{3})*(?:[.,]\\d+)?)(?:\\s?(km/h|mph|km|cm|mm|kg|mg|ml|°C|°F|%|m|g|l|s))?"
                    + "(?![\\p{L}\\d])|(\\d+)");
    private static final Pattern NEGATION = Pattern.compile(
            "(?U)\\b(nicht|nie|niemals|kein\\p{L}*|not|no|never|none|\\p{L}+n't|pas|jamais|aucun\\p{L}*|nunca)\\b",
            Pattern.CASE_INSENSITIVE);

    private NumericUnitQaCheck() {
    }

    /**
     * Vergleicht Zahlen, Einheiten und Verneinungen.
     *
     * @param source Quelltext
     * @param target Übersetzung
     * @return {@code QA_NUMBER_MISMATCH}, {@code QA_UNIT_MISMATCH} (Fehler), {@code QA_NEGATION_MISMATCH} (Warnung)
     */
    public static List<QaFinding> check(String source, String target) {
        List<String> sourceNumbers = new ArrayList<>();
        List<String> sourceUnits = new ArrayList<>();
        List<String> targetNumbers = new ArrayList<>();
        List<String> targetUnits = new ArrayList<>();
        scan(source, sourceNumbers, sourceUnits);
        scan(target, targetNumbers, targetUnits);
        List<QaFinding> out = new ArrayList<>();
        if (!sourceNumbers.equals(targetNumbers)) {
            out.add(new QaFinding("QA_NUMBER_MISMATCH", VJavaLinter.Severity.ERROR,
                    "Zahlen " + sourceNumbers + " werden zu " + targetNumbers));
        } else if (!sourceUnits.equals(targetUnits)) {
            out.add(new QaFinding("QA_UNIT_MISMATCH", VJavaLinter.Severity.ERROR,
                    "Einheiten " + sourceUnits + " werden zu " + targetUnits));
        }
        if (negations(source) > 0 != negations(target) > 0) {
            out.add(new QaFinding("QA_NEGATION_MISMATCH", VJavaLinter.Severity.WARNING,
                    "Verneinung nur in " + (negations(source) > 0 ? "der Quelle" : "der Übersetzung")));
        }
        return out;
    }

    static int negations(String text) {
        Matcher m = NEGATION.matcher(MARKUP.matcher(text).replaceAll(" "));
        int count = 0;
        while (m.find()) {
            count++;
        }
        return count;
    }

    private static void scan(String text, List<String> numbers, List<String> units) {
        Matcher m = NUMBER.matcher(MARKUP.matcher(text).replaceAll(" "));
        while (m.find()) {
            String number = m.group(1) != null ? m.group(1) : m.group(3);
            numbers.add(canonical(number));
            if (m.group(2) != null) {
                units.add(m.group(2).toLowerCase(Locale.ROOT));
            }
        }
        numbers.sort(null);
        units.sort(null);
    }

    /** {@code 1.000,5} und {@code 1,000.5} ergeben beide {@code 1000.5}. */
    private static String canonical(String number) {
        String digits = number.replaceAll("[\\u00A0\\u202F ]", "").replaceAll("[.,](?=\\d{3}(?!\\d))", "");
        return digits.replace(',', '.');
    }
}
