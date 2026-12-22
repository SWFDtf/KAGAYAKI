package de.swfdtf.tools;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.regex.Pattern;

/**
 * Deklarative Umbau-Regeln (Codemods) für {@code .vjava}-Quelltext ({@code #5337}).
 *
 * <p>Eine {@link CallRule} benennt Aufrufstellen {@code alt(…)} in {@code neu(…)} um. Der Scanner läuft
 * zeichenweise über den Quelltext und erkennt Zeilenkommentare ({@code //} und {@code #}), Blockkommentare,
 * Zeichenketten in {@code "} oder {@code '} mit Escapes sowie vollständige Bezeichner. Alles außerhalb der
 * Treffer wird byte-genau übernommen, daher bleiben Kommentare, Leerzeilen, Einrückung und Zeilenenden erhalten.</p>
 *
 * <p>Ein Bezeichner trifft nur, wenn danach (nach Leerraum in derselben Zeile) eine öffnende Klammer folgt.
 * Auch Deklarationen wie {@code void alt(} und Methodenaufrufe wie {@code obj.alt(} werden umbenannt. Alle Regeln
 * werden in einem Durchlauf gegen den Originaltext angewendet, sie verketten sich also nicht.</p>
 */
public final class VJavaCodemod {

    /**
     * Regel: benennt Aufrufstellen von {@code from} in {@code to} um.
     *
     * @param from bisheriger Bezeichner
     * @param to   neuer Bezeichner
     */
    public record CallRule(String from, String to) {

        private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_$][A-Za-z0-9_$]*");

        /**
         * Prüft beide Bezeichner.
         *
         * @throws IllegalArgumentException bei einem ungültigen Bezeichner
         */
        public CallRule {
            Objects.requireNonNull(from, "from");
            Objects.requireNonNull(to, "to");
            if (!IDENTIFIER.matcher(from).matches() || !IDENTIFIER.matcher(to).matches()) {
                throw new IllegalArgumentException("Ungültiger Bezeichner in Regel: " + from + " -> " + to);
            }
        }
    }

    /**
     * Ergebnis eines Durchlaufs.
     *
     * @param text         umgeschriebener Quelltext
     * @param replacements Anzahl ersetzter Aufrufstellen
     */
    public record Result(String text, int replacements) {
    }

    /** Nur statische Nutzung. */
    private VJavaCodemod() {
    }

    /**
     * Wendet die Regeln auf {@code source} an.
     *
     * @param source Quelltext (nicht {@code null})
     * @param rules  Regeln (nicht {@code null}); doppelte {@code from}-Bezeichner sind unzulässig
     * @return Ergebnis mit umgeschriebenem Text und Trefferanzahl
     * @throws IllegalArgumentException bei doppelten {@code from}-Bezeichnern
     */
    public static Result apply(String source, List<CallRule> rules) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(rules, "rules");
        Map<String, String> renames = new HashMap<>();
        for (CallRule rule : rules) {
            if (renames.put(rule.from(), rule.to()) != null) {
                throw new IllegalArgumentException("Doppelte Regel für " + rule.from());
            }
        }
        if (renames.isEmpty()) {
            return new Result(source, 0);
        }
        StringBuilder out = new StringBuilder(source.length());
        int replacements = 0;
        int n = source.length();
        int i = 0;
        while (i < n) {
            char c = source.charAt(i);
            int end;
            if (c == '#' || (c == '/' && i + 1 < n && source.charAt(i + 1) == '/')) {
                end = lineEnd(source, i);
            } else if (c == '/' && i + 1 < n && source.charAt(i + 1) == '*') {
                int close = source.indexOf("*/", i + 2);
                end = close < 0 ? n : close + 2;
            } else if (c == '"' || c == '\'') {
                end = literalEnd(source, i, c);
            } else if (Character.isDigit(c)) {
                end = identifierEnd(source, i);
            } else if (Character.isJavaIdentifierStart(c)) {
                end = identifierEnd(source, i);
                String target = renames.get(source.substring(i, end));
                if (target != null && followedByParen(source, end)) {
                    out.append(target);
                    replacements++;
                    i = end;
                    continue;
                }
            } else {
                out.append(c);
                i++;
                continue;
            }
            out.append(source, i, end);
            i = end;
        }
        return new Result(out.toString(), replacements);
    }

    /**
     * Liefert den Index des Zeilenendes.
     *
     * @param src  Quelltext
     * @param from Startindex
     * @return Index des ersten Zeilenumbruchs ab {@code from} oder die Länge des Textes
     */
    private static int lineEnd(String src, int from) {
        int j = from;
        while (j < src.length() && src.charAt(j) != '\n' && src.charAt(j) != '\r') {
            j++;
        }
        return j;
    }

    /**
     * Liefert das Ende (exklusiv) einer Zeichenkette; ungeschlossen endet sie am Zeilenende.
     *
     * @param src   Quelltext
     * @param start Index des öffnenden Anführungszeichens
     * @param quote öffnendes Anführungszeichen ({@code "} oder {@code '})
     * @return Index hinter dem Literal
     */
    private static int literalEnd(String src, int start, char quote) {
        int n = src.length();
        int j = start + 1;
        while (j < n) {
            char ch = src.charAt(j);
            if (ch == '\n' || ch == '\r') {
                return j;
            }
            if (ch == '\\' && j + 1 < n && src.charAt(j + 1) != '\n' && src.charAt(j + 1) != '\r') {
                j += 2;
                continue;
            }
            if (ch == quote) {
                return j + 1;
            }
            j++;
        }
        return n;
    }

    /**
     * Liefert das Ende (exklusiv) eines Bezeichners oder einer Zahl.
     *
     * @param src   Quelltext
     * @param start Startindex
     * @return Index hinter dem Token
     */
    private static int identifierEnd(String src, int start) {
        int j = start + 1;
        while (j < src.length() && Character.isJavaIdentifierPart(src.charAt(j))) {
            j++;
        }
        return j;
    }

    /**
     * Prüft, ob nach Leerraum (Leerzeichen/Tab) in derselben Zeile eine öffnende Klammer folgt.
     *
     * @param src  Quelltext
     * @param from Index hinter dem Bezeichner
     * @return {@code true}, wenn direkt danach {@code (} steht
     */
    private static boolean followedByParen(String src, int from) {
        int j = from;
        while (j < src.length() && (src.charAt(j) == ' ' || src.charAt(j) == '\t')) {
            j++;
        }
        return j < src.length() && src.charAt(j) == '(';
    }
}
