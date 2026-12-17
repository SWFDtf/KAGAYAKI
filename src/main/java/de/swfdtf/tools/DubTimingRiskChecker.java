package de.swfdtf.tools;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Zielsprachabhängige Lip-Flap- und Voice-Budget-Prüfung ({@code #2642}).
 *
 * <p>Schätzt die Sprechdauer einer Übersetzung aus Silben pro Sekunde je Zielsprache und setzt sie
 * ins Verhältnis zur Referenz-Audiodauer der Quellsprache. Jede Zeile erhält ein Duration-Ratio
 * ({@code geschätzt / Referenz}); Zeilen mit einem Ratio über {@link #RISK_RATIO} (1,25) werden als
 * {@link #CODE_RISK} markiert. Die Silbenzahl ist eine Näherung über Vokalgruppen je Wort bzw. für
 * Japanisch über Schriftzeichen; die Silben-pro-Sekunde-Werte sind feste Richtwerte je Sprache.
 *
 * <p>CLI: {@code run(args, out, err)} liest eine TSV-Datei mit den Spalten {@code id}, {@code lang},
 * {@code referenzSekunden}, {@code text} (eine Kopfzeile ist optional) und gibt einen Bericht aus.
 * Rückgabe {@code 0} ohne Risiko, {@code 1} bei mindestens einem Risiko, {@code 2} bei Nutzungs- oder
 * Lesefehlern.
 */
public final class DubTimingRiskChecker {

    /** Schwelle des Duration-Ratio, ab der eine Zeile riskant ist (exklusiv). */
    public static final double RISK_RATIO = 1.25;
    /** Diagnosecode für riskante Zeilen. */
    public static final String CODE_RISK = "DUB_TIMING_RISK";

    private static final Map<String, Double> SYLLABLES_PER_SECOND = Map.of(
            "de", 4.6, "en", 4.3, "fr", 5.0, "es", 5.2, "pl", 4.9, "ru", 4.6, "ar", 4.4, "ja", 7.0);
    private static final Pattern WORD_SPLIT = Pattern.compile("[\\s\\p{Punct}]+");
    private static final Pattern VOWEL_GROUP = Pattern.compile("[aeiouyäöüáàâéèêíìîóòôúùûœæəаеёиоуыэюяaeiouy]+");
    private static final int EXIT_OK = 0;
    private static final int EXIT_RISK = 1;
    private static final int EXIT_USAGE = 2;

    /**
     * Erstellt einen {@code DubTimingRiskChecker}; die Klasse besitzt nur statische Methoden.
     */
    public DubTimingRiskChecker() {
    }

    /**
     * Ergebniszeile der Prüfung.
     *
     * @param lineId Zeilen-ID
     * @param language Zielsprache (Kleinbuchstaben, z. B. {@code de})
     * @param estimatedSeconds geschätzte Sprechdauer der Übersetzung in Sekunden
     * @param referenceSeconds Referenz-Audiodauer der Quellsprache in Sekunden
     * @param ratio Duration-Ratio ({@code estimatedSeconds / referenceSeconds})
     * @param risk {@code true}, wenn {@code ratio > RISK_RATIO}
     */
    public record Row(
            String lineId,
            String language,
            double estimatedSeconds,
            double referenceSeconds,
            double ratio,
            boolean risk) {

        /**
         * Prüft die Felder.
         *
         * @param lineId Zeilen-ID
         * @param language Zielsprache
         * @param estimatedSeconds geschätzte Sprechdauer
         * @param referenceSeconds Referenzdauer
         * @param ratio Duration-Ratio
         * @param risk Risikoflag
         * @throws NullPointerException wenn ein Textfeld {@code null} ist
         */
        public Row {
            Objects.requireNonNull(lineId, "lineId");
            Objects.requireNonNull(language, "language");
        }
    }

    /**
     * Bewertet eine einzelne Übersetzungszeile.
     *
     * @param lineId Zeilen-ID
     * @param language Zielsprache (z. B. {@code de}, {@code ru}; unbekannte Sprachen nutzen 4,5 Silben/s)
     * @param translatedText übersetzter Text
     * @param referenceSeconds Referenz-Audiodauer der Quellsprache in Sekunden (muss {@code > 0} sein)
     * @return bewertete Zeile
     * @throws NullPointerException wenn ein Textargument {@code null} ist
     * @throws IllegalArgumentException wenn die Referenzdauer nicht positiv ist
     */
    public static Row evaluate(String lineId, String language, String translatedText, double referenceSeconds) {
        Objects.requireNonNull(lineId, "lineId");
        Objects.requireNonNull(language, "language");
        Objects.requireNonNull(translatedText, "translatedText");
        if (!(referenceSeconds > 0.0) || Double.isInfinite(referenceSeconds)) {
            throw new IllegalArgumentException("Referenzdauer muss endlich und > 0 sein: " + referenceSeconds);
        }
        String lang = language.toLowerCase(Locale.ROOT);
        double rate = SYLLABLES_PER_SECOND.getOrDefault(lang, 4.5);
        double estimated = countSyllables(translatedText, lang) / rate;
        double ratio = estimated / referenceSeconds;
        return new Row(lineId, lang, estimated, referenceSeconds, ratio, ratio > RISK_RATIO);
    }

    /**
     * Zählt Silben näherungsweise: je Wort eine Silbe pro Vokalgruppe (mindestens eine). Für Japanisch
     * zählt jedes Schriftzeichen als eine Silbe.
     *
     * @param text Text
     * @param language Sprachkürzel
     * @return geschätzte Silbenzahl
     */
    static int countSyllables(String text, String language) {
        if ("ja".equals(language)) {
            return (int) text.codePoints().filter(Character::isLetterOrDigit).count();
        }
        int total = 0;
        for (String word : WORD_SPLIT.split(text.toLowerCase(Locale.ROOT))) {
            if (word.isEmpty()) {
                continue;
            }
            int groups = 0;
            Matcher matcher = VOWEL_GROUP.matcher(word);
            while (matcher.find()) {
                groups++;
            }
            total += Math.max(1, groups);
        }
        return total;
    }

    /**
     * Formatiert Bewertungszeilen als Text-Tabelle mit Duration-Ratio je Zeile.
     *
     * @param rows bewertete Zeilen
     * @return Bericht mit einer Zeile je Eintrag und Zusammenfassung
     * @throws NullPointerException wenn {@code rows} {@code null} ist
     */
    public static String formatReport(List<Row> rows) {
        Objects.requireNonNull(rows, "rows");
        StringBuilder out = new StringBuilder();
        out.append("id\tlang\test_s\tref_s\tratio\tstatus\n");
        int risks = 0;
        for (Row row : rows) {
            out.append(String.format(Locale.ROOT, "%s\t%s\t%.2f\t%.2f\t%.3f\t%s%n", row.lineId(), row.language(),
                    row.estimatedSeconds(), row.referenceSeconds(), row.ratio(), row.risk() ? CODE_RISK : "OK"));
            if (row.risk()) {
                risks++;
            }
        }
        out.append(String.format(Locale.ROOT, "Zeilen: %d, %s: %d%n", rows.size(), CODE_RISK, risks));
        return out.toString();
    }

    /**
     * CLI-Einstieg: liest eine TSV-Datei und schreibt den Bericht auf {@code out}.
     *
     * @param args {@code <datei.tsv>} mit Spalten {@code id}, {@code lang}, {@code referenzSekunden}, {@code text}
     * @param out Ausgabe für den Bericht
     * @param err Ausgabe für Fehlermeldungen
     * @return {@code 0} ohne Risiko, {@code 1} mit Risiko, {@code 2} bei Nutzungs- oder Lesefehlern
     * @throws NullPointerException wenn ein Argument {@code null} ist
     */
    public static int run(String[] args, PrintStream out, PrintStream err) {
        Objects.requireNonNull(args, "args");
        Objects.requireNonNull(out, "out");
        Objects.requireNonNull(err, "err");
        if (args.length != 1) {
            err.println("Nutzung: dub-timing <datei.tsv>");
            return EXIT_USAGE;
        }
        List<String> lines;
        try {
            lines = Files.readAllLines(Path.of(args[0]), StandardCharsets.UTF_8);
        } catch (IOException | InvalidPathException e) {
            err.println("Datei nicht lesbar: " + args[0] + " (" + e.getMessage() + ")");
            return EXIT_USAGE;
        }
        List<Row> rows = new ArrayList<>();
        for (int i = 0; i < lines.size(); i++) {
            String line = lines.get(i);
            if (line.isBlank() || (i == 0 && line.startsWith("id\t"))) {
                continue;
            }
            String[] cols = line.split("\t", -1);
            if (cols.length < 4) {
                err.println("Zeile " + (i + 1) + ": 4 Spalten erwartet");
                return EXIT_USAGE;
            }
            try {
                rows.add(evaluate(cols[0], cols[1], cols[3], Double.parseDouble(cols[2])));
            } catch (IllegalArgumentException e) {
                err.println("Zeile " + (i + 1) + ": " + e.getMessage());
                return EXIT_USAGE;
            }
        }
        out.print(formatReport(rows));
        return rows.stream().anyMatch(Row::risk) ? EXIT_RISK : EXIT_OK;
    }
}
