package de.swfdtf.parser;

import java.util.List;
import java.util.Objects;
import java.util.stream.Collectors;

/**
 * Fehlermeldungen mit Erwartungsmengen ({@code #5334}): benennt erwartete Token natürlichsprachlich und schlägt die
 * wahrscheinlichste Korrektur vor (fehlendes Token einfügen oder vertipptes Schlüsselwort ersetzen).
 */
public final class ExpectedTokenReporter {

    /**
     * Meldung mit optionaler Korrektur.
     *
     * @param message      Text für den Nutzer
     * @param replacedLine korrigierte Zeile oder {@code null}, wenn kein Vorschlag vorliegt
     */
    public record Report(String message, String replacedLine) {
    }

    private ExpectedTokenReporter() {
    }

    /**
     * Meldet ein fehlendes Token am Zeilenende.
     *
     * @param line     Zeile ohne Einrückung
     * @param expected fehlendes Token, z. B. {@code :}
     * @return Meldung mit Einfügevorschlag
     */
    public static Report missingAtEndOfLine(String line, String expected) {
        String text = Objects.requireNonNull(line, "line").stripTrailing();
        String name = describe(expected);
        String fixed = text + expected;
        return new Report("Expected '" + expected + "' at end of line: " + text + " — hier wird " + name
                + " erwartet, gefunden wurde das Zeilenende. Vorschlag: '" + expected + "' nach '" + text
                + "' einfügen: '" + fixed + "'", fixed);
    }

    /**
     * Meldet ein unbekanntes Anfangswort und schlägt das ähnlichste erwartete vor (Editierdistanz höchstens 2).
     *
     * @param line     Zeile ohne Einrückung
     * @param expected erlaubte Anfangswörter
     * @return Meldung, mit korrigierter Zeile falls ein Wort nahe genug liegt
     */
    public static Report unknownStatement(String line, List<String> expected) {
        String word = line.split("[\\s:(]", 2)[0];
        String best = null;
        int bestDistance = Math.min(3, word.length());
        for (String candidate : expected) {
            int d = distance(word, candidate);
            if (d < bestDistance) {
                best = candidate;
                bestDistance = d;
            }
        }
        String message = "Unknown statement: '" + line + "' — erwartet wird " + oneOf(expected);
        if (best == null) {
            return new Report(message, null);
        }
        String fixed = best + line.substring(word.length());
        return new Report(message + ". Meinten Sie '" + best + "'? Vorschlag: '" + fixed + "'", fixed);
    }

    /**
     * Zählt Erwartungen als Satzteil auf.
     *
     * @param expected Token
     * @return z. B. {@code 'jump', 'call' oder 'return'}
     */
    static String oneOf(List<String> expected) {
        List<String> quoted = expected.stream().map(ExpectedTokenReporter::describe).collect(Collectors.toList());
        if (quoted.size() < 2) {
            return String.join("", quoted);
        }
        return String.join(", ", quoted.subList(0, quoted.size() - 1)) + " oder " + quoted.get(quoted.size() - 1);
    }

    private static String describe(String token) {
        return switch (token) {
            case ":" -> "ein Doppelpunkt ':'";
            case ")" -> "eine schließende Klammer ')'";
            default -> "'" + token + "'";
        };
    }

    private static int distance(String a, String b) {
        int[][] d = new int[a.length() + 1][b.length() + 1];
        for (int i = 0; i <= a.length(); i++) {
            for (int j = 0; j <= b.length(); j++) {
                if (i == 0 || j == 0) {
                    d[i][j] = i + j;
                    continue;
                }
                int cost = a.charAt(i - 1) == b.charAt(j - 1) ? 0 : 1;
                d[i][j] = Math.min(Math.min(d[i - 1][j] + 1, d[i][j - 1] + 1), d[i - 1][j - 1] + cost);
                if (i > 1 && j > 1 && a.charAt(i - 1) == b.charAt(j - 2) && a.charAt(i - 2) == b.charAt(j - 1)) {
                    d[i][j] = Math.min(d[i][j], d[i - 2][j - 2] + 1);
                }
            }
        }
        return d[a.length()][b.length()];
    }
}
