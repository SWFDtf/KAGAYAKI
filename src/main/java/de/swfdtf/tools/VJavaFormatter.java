package de.swfdtf.tools;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Deterministischer Formatter für {@code .vjava}-Quelltext ({@code #5239}).
 *
 * <p>Ablauf je Zeile: Zeilenenden auf {@code \n} normalisieren, Leerraum am Zeilenende entfernen, führende Tabs
 * in Leerzeichen der konfigurierten Einrückung umwandeln, Leerzeilenfolgen begrenzen, Klammerstil anwenden und
 * zu lange Zeilen an Kommata (bzw. Leerzeichen bei Dialogzeilen) umbrechen. Kommentarzeilen sowie Inhalte in
 * {@code @->{ … }<<}-Java-Blöcken bleiben unverändert erhalten; Umbrüche liegen nie innerhalb von
 * Zeichenketten und nie vor einer öffnenden geschweiften Klammer.</p>
 *
 * <p>Die Ausgabe ist idempotent: {@code format(format(x)) == format(x)}. Der Umbruch arbeitet auf Zeilenebene
 * (Greedy, begrenzt auf die Zeilenbreite) und nutzt keinen vollständigen Wadler-Printer auf dem CST.</p>
 */
public final class VJavaFormatter {

    private static final String JAVA_OPEN = "@->{";
    private static final String JAVA_CLOSE = "}<<";

    private VJavaFormatter() {
    }

    /**
     * Formatiert Quelltext nach der Konfiguration.
     *
     * @param source Quelltext
     * @param cfg    Formatter-Einstellungen
     * @return formatierter Quelltext mit genau einem abschließenden Zeilenumbruch (leer bei leerem Eingabetext)
     */
    public static String format(String source, FormatterConfig cfg) {
        Objects.requireNonNull(source, "source");
        Objects.requireNonNull(cfg, "cfg");
        List<Line> logical = new ArrayList<>();
        boolean inJava = false;
        int blanks = 0;
        for (String raw : source.split("\r\n|\n|\r", -1)) {
            if (inJava) {
                logical.add(new Line(raw, false));
                if (raw.contains(JAVA_CLOSE)) {
                    inJava = false;
                }
                continue;
            }
            String text = raw.stripTrailing();
            if (text.isEmpty()) {
                blanks++;
                if (blanks <= cfg.maxBlankLines()) {
                    logical.add(new Line("", false));
                }
                continue;
            }
            blanks = 0;
            String norm = normalizeLead(text, cfg.indent());
            String body = norm.stripLeading();
            boolean code = !text.contains(JAVA_OPEN);
            boolean comment = body.startsWith("#") || body.startsWith("//");
            if (!code) {
                logical.add(new Line(norm, false));
                int open = text.indexOf(JAVA_OPEN);
                inJava = text.indexOf(JAVA_CLOSE, open + JAVA_OPEN.length()) < 0;
                continue;
            }
            if (!comment) {
                if (FormatterConfig.BRACE_NEXT_LINE.equals(cfg.braceStyle())
                        && norm.endsWith(" {") && !"{".equals(body)) {
                    logical.add(new Line(norm.substring(0, norm.length() - 2), true));
                    logical.add(new Line(leadOf(norm) + "{", false));
                    continue;
                }
                if (FormatterConfig.BRACE_SAME_LINE.equals(cfg.braceStyle()) && "{".equals(body)
                        && !logical.isEmpty()) {
                    Line prev = logical.get(logical.size() - 1);
                    if (prev.wrappable() && !prev.text().isBlank()) {
                        logical.set(logical.size() - 1, new Line(prev.text() + " {", true));
                        continue;
                    }
                }
            }
            logical.add(new Line(norm, !comment));
        }
        List<String> out = new ArrayList<>();
        for (Line line : logical) {
            if (line.wrappable()) {
                out.addAll(wrap(line.text(), cfg));
            } else {
                out.add(line.text());
            }
        }
        while (!out.isEmpty() && out.get(out.size() - 1).isEmpty()) {
            out.remove(out.size() - 1);
        }
        if (out.isEmpty()) {
            return "";
        }
        return String.join("\n", out) + "\n";
    }

    private static String normalizeLead(String text, int indent) {
        int i = 0;
        while (i < text.length() && (text.charAt(i) == ' ' || text.charAt(i) == '\t')) {
            i++;
        }
        StringBuilder sb = new StringBuilder(text.length() + 8);
        for (int k = 0; k < i; k++) {
            if (text.charAt(k) == '\t') {
                sb.append(" ".repeat(indent));
            } else {
                sb.append(' ');
            }
        }
        sb.append(text, i, text.length());
        return sb.toString();
    }

    private static String leadOf(String line) {
        int i = 0;
        while (i < line.length() && line.charAt(i) == ' ') {
            i++;
        }
        return line.substring(0, i);
    }

    private static List<String> wrap(String line, FormatterConfig cfg) {
        List<String> result = new ArrayList<>();
        int width = cfg.width();
        String cont = leadOf(line) + " ".repeat(cfg.indent());
        boolean dialogue = cfg.dialogueWrap() && line.indexOf('"') >= 0;
        String rest = line;
        while (rest.length() > width) {
            int cut = breakPoint(rest, width, dialogue, cont.length());
            if (cut < 0) {
                break;
            }
            String piece = rest.substring(0, cut).stripTrailing();
            String next = rest.substring(cut).stripLeading();
            result.add(piece);
            rest = cont + next;
        }
        result.add(rest);
        return result;
    }

    private static int breakPoint(String s, int width, boolean dialogue, int minPiece) {
        boolean[] inString = stringMap(s);
        int bestBelow = -1;
        int firstAbove = -1;
        for (int i = minPiece + 1; i < s.length() - 1; i++) {
            if (s.charAt(i) != ' ' || inString[i]) {
                continue;
            }
            char prev = s.charAt(i - 1);
            boolean candidate = prev == ',' || (dialogue && prev != ' ');
            if (!candidate || s.charAt(i + 1) == '{') {
                continue;
            }
            if (i <= width) {
                bestBelow = i;
            } else {
                firstAbove = i;
                break;
            }
        }
        return bestBelow >= 0 ? bestBelow : firstAbove;
    }

    private static boolean[] stringMap(String s) {
        boolean[] map = new boolean[s.length()];
        boolean in = false;
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '"' && (i == 0 || s.charAt(i - 1) != '\\')) {
                in = !in;
                map[i] = true;
            } else {
                map[i] = in;
            }
        }
        return map;
    }

    /**
     * Logische Zeile vor dem Umbruch.
     *
     * @param text      Zeileninhalt inklusive normalisierter Einrückung
     * @param wrappable {@code true}, wenn die Zeile umbrochen werden darf
     */
    private record Line(String text, boolean wrappable) {
    }
}
