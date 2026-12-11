package de.swfdtf.ui;

import de.swfdtf.parser.SyntaxNode;
import de.swfdtf.parser.SyntaxToken;
import de.swfdtf.parser.VJavaCstParser;
import de.swfdtf.parser.VJavaSyntaxKind;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;

/**
 * Faltbarer Bereich eines {@code .vjava}-Dokuments, berechnet aus dem fehlertoleranten Syntaxbaum ({@code #1248}):
 * {@code label}, {@code menu}, {@code screen}, {@code transform} und Java-Blöcke {@code @->{ … }<<}.
 *
 * @param startLine  1-basierte Kopfzeile (bleibt sichtbar)
 * @param endLine    letzte versteckte Zeile (inklusive)
 * @param statements Anzahl der Statements im Bereich (bei Java-Blöcken: nicht leere Code-Zeilen)
 */
public record CodeFoldRange(int startLine, int endLine, int statements) {

    /**
     * Einzeilige Vorschau des zugeklappten Bereichs.
     *
     * @return z. B. {@code ... (14 Statements)}
     */
    public String preview() {
        return "... (" + statements + (statements == 1 ? " Statement)" : " Statements)");
    }

    /**
     * Berechnet alle faltbaren Bereiche.
     *
     * @param source Dokumenttext mit {@code \n}-Zeilenenden
     * @return Bereiche, nach Kopfzeile sortiert, je Kopfzeile höchstens einer
     */
    public static List<CodeFoldRange> compute(String source) {
        int[] lineStarts = lineStarts(source);
        List<CodeFoldRange> ranges = new ArrayList<>();
        for (SyntaxNode node : VJavaCstParser.parse(source).root().descendants()) {
            List<SyntaxToken> tokens = node.tokens().stream()
                    .filter(t -> !t.kind().isTrivia() && !t.text().isBlank())
                    .toList();
            if (tokens.isEmpty() || node.parent() == null) {
                continue;
            }
            boolean javaBlock = node.kind() == VJavaSyntaxKind.JAVA_BLOCK_STMT;
            String head = tokens.get(0).text();
            if (!javaBlock && !head.equals("label") && !head.equals("menu") && !head.equals("screen")
                    && !head.equals("transform")) {
                continue;
            }
            SyntaxToken last = tokens.get(tokens.size() - 1);
            int start = lineOf(lineStarts, tokens.get(0).offset());
            int end = lineOf(lineStarts, last.offset() + last.text().stripTrailing().length() - 1);
            if (end <= start || ranges.stream().anyMatch(r -> r.startLine == start)) {
                continue;
            }
            int statements;
            if (javaBlock) {
                statements = (int) tokens.stream()
                        .filter(t -> t.kind() == VJavaSyntaxKind.JAVA_BLOCK)
                        .flatMap(t -> t.text().lines())
                        .map(String::strip)
                        .filter(l -> !l.isEmpty() && !l.equals("@->{") && !l.equals("}<<"))
                        .count();
            } else {
                statements = (int) node.descendants().stream()
                        .filter(d -> d != node && (d.kind().name().endsWith("_STMT")
                                || d.kind().name().endsWith("_DECL")))
                        .count();
            }
            ranges.add(new CodeFoldRange(start, end, statements));
        }
        ranges.sort(Comparator.comparingInt(CodeFoldRange::startLine));
        return ranges;
    }

    private static int[] lineStarts(String source) {
        int[] starts = new int[(int) source.chars().filter(c -> c == '\n').count() + 1];
        int line = 1;
        for (int i = 0; i < source.length(); i++) {
            if (source.charAt(i) == '\n') {
                starts[line++] = i + 1;
            }
        }
        return starts;
    }

    private static int lineOf(int[] lineStarts, int offset) {
        int found = Arrays.binarySearch(lineStarts, offset);
        return found >= 0 ? found + 1 : -found - 1;
    }
}
