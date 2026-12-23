package de.swfdtf.parser;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;

/**
 * Lernende Fehlerkorrektur für vJava ({@code #5410}): erzeugt Ein-Schritt-Reparaturen rund um die vom Parser
 * gemeldete Zeile, behält nur parsebare Kandidaten und ordnet sie mit einem kleinen, aus gültigen Skripten
 * trainierten Sequenzmodell (Trigramme über Tokenklassen mit Einrückungswechsel). Es ist ein statistisches Modell,
 * kein neuronales Netz.
 */
public final class NeuralSyntaxRepair {

    private static final int MAX_SUGGESTIONS = 5;
    private static final Path VIRTUAL_FILE = Path.of("repair.vjava");

    private final Map<String, Integer> trigrams = new HashMap<>();
    private final Map<String, Integer> contexts = new HashMap<>();
    private final Set<String> headWords = new TreeSet<>();
    private final Set<String> tokenClasses = new TreeSet<>();

    private NeuralSyntaxRepair() {
    }

    /**
     * Ein Reparaturvorschlag.
     *
     * @param source      vollständige reparierte Quelle
     * @param line        1-basierte geänderte Zeile
     * @param description Art der Änderung
     * @param score       Bewertung, größer ist plausibler
     */
    public record Suggestion(String source, int line, String description, double score) {
    }

    /**
     * Trainiert das Modell.
     *
     * @param corpus gültige {@code .vjava}-Quelltexte
     * @return trainiertes Modell
     */
    public static NeuralSyntaxRepair train(List<String> corpus) {
        NeuralSyntaxRepair model = new NeuralSyntaxRepair();
        for (String source : corpus) {
            for (String line : source.split("\n")) {
                String head = firstWord(line);
                if (!head.isEmpty()) {
                    model.headWords.add(head);
                }
            }
        }
        for (String source : corpus) {
            List<String> lines = List.of(source.split("\n"));
            int previousIndent = 0;
            for (String line : lines) {
                if (isTrivia(line)) {
                    continue;
                }
                List<String> sequence = model.sequence(line, previousIndent);
                previousIndent = indent(line);
                for (int i = 2; i < sequence.size(); i++) {
                    String context = sequence.get(i - 2) + ' ' + sequence.get(i - 1);
                    model.contexts.merge(context, 1, Integer::sum);
                    model.trigrams.merge(context + ' ' + sequence.get(i), 1, Integer::sum);
                    model.tokenClasses.add(sequence.get(i));
                }
            }
        }
        return model;
    }

    /**
     * Schlägt Reparaturen vor, beste zuerst.
     *
     * @param source Quelltext
     * @return höchstens fünf Vorschläge; leer bei gültiger Quelle oder ohne passende Ein-Schritt-Reparatur
     */
    public List<Suggestion> suggest(String source) {
        Optional<VJavaParseException> error = check(source);
        if (error.isEmpty()) {
            return List.of();
        }
        List<String> lines = new ArrayList<>(List.of(source.split("\n", -1)));
        int reported = Math.max(0, Math.min(lines.size() - 1, error.get().getLineNumber() - 1));
        Map<String, Suggestion> found = new LinkedHashMap<>();
        for (int offset : new int[] {0, -1, 1, -2}) {
            int index = reported + offset;
            while (offset < 0 && index > 0 && isTrivia(lines.get(index))) {
                index--;
            }
            if (index < 0 || index >= lines.size() || isTrivia(lines.get(index))) {
                continue;
            }
            String original = lines.get(index);
            double before = score(lines, index, original);
            for (Map.Entry<String, Edit> candidate : edits(lines, index).entrySet()) {
                lines.set(index, candidate.getKey());
                String repaired = String.join("\n", lines);
                if (!found.containsKey(repaired) && check(repaired).isEmpty()) {
                    double score = score(lines, index, candidate.getKey()) - before - candidate.getValue().cost()
                            - Math.abs(offset) * 0.5;
                    found.put(repaired, new Suggestion(repaired, index + 1, candidate.getValue().name(), score));
                }
                lines.set(index, original);
            }
        }
        return found.values().stream()
                .sorted(Comparator.comparingDouble(Suggestion::score).reversed())
                .limit(MAX_SUGGESTIONS)
                .toList();
    }

    private record Edit(String name, double cost) {
    }

    private Map<String, Edit> edits(List<String> lines, int index) {
        String line = lines.get(index);
        String eol = line.endsWith("\r") ? "\r" : "";
        String body = line.substring(0, line.length() - eol.length()).stripTrailing();
        Map<String, Edit> result = new LinkedHashMap<>();
        for (String closer : List.of(":", "\"", ")", "]", "}", "):", "\":")) {
            result.putIfAbsent(body + closer + eol, new Edit("'" + closer + "' ergänzt", 0.2));
        }
        for (int i = indent(body); i < body.length(); i++) {
            char c = body.charAt(i);
            if (i == indent(body) || body.charAt(i - 1) == ' ' || c == ':') {
                for (char insert : new char[] {'"', '('}) {
                    result.putIfAbsent(body.substring(0, i) + insert + body.substring(i) + eol,
                            new Edit("'" + insert + "' eingefügt", 0.6));
                }
            }
            if (!Character.isLetterOrDigit(c) && c != ' ') {
                result.putIfAbsent(body.substring(0, i) + body.substring(i + 1) + eol,
                        new Edit("'" + c + "' entfernt", 1.0));
            }
        }
        String head = firstWord(body);
        if (!head.isEmpty()) {
            int start = indent(body);
            for (String word : headWords) {
                if (!word.equals(head) && distance(head, word) == 1) {
                    result.putIfAbsent(body.substring(0, start) + word + body.substring(start + head.length()) + eol,
                            new Edit("Schreibweise '" + word + "'", 0.3));
                }
            }
        }
        Set<Integer> indents = new TreeSet<>();
        for (int near = index - 1; near >= 0; near--) {
            if (!isTrivia(lines.get(near))) {
                indents.add(indent(lines.get(near)));
                indents.add(indent(lines.get(near)) + 4);
                indents.add(Math.max(0, indent(lines.get(near)) - 4));
                break;
            }
        }
        for (int width : indents) {
            if (width != indent(body)) {
                result.putIfAbsent(" ".repeat(width) + body.strip() + eol, new Edit("Einrückung " + width, 0.4));
            }
        }
        result.remove(line);
        return result;
    }

    private double score(List<String> lines, int index, String line) {
        int previous = 0;
        for (int i = index - 1; i >= 0; i--) {
            if (!isTrivia(lines.get(i))) {
                previous = indent(lines.get(i));
                break;
            }
        }
        double total = logProbability(sequence(line, previous));
        for (int i = index + 1; i < lines.size(); i++) {
            if (!isTrivia(lines.get(i))) {
                total += logProbability(sequence(lines.get(i), indent(line)));
                break;
            }
        }
        return total;
    }

    private double logProbability(List<String> sequence) {
        double sum = 0.0;
        for (int i = 2; i < sequence.size(); i++) {
            String context = sequence.get(i - 2) + ' ' + sequence.get(i - 1);
            sum += Math.log((trigrams.getOrDefault(context + ' ' + sequence.get(i), 0) + 0.05)
                    / (contexts.getOrDefault(context, 0) + 0.05 * (tokenClasses.size() + 1)));
        }
        return sum / Math.max(1, sequence.size() - 2);
    }

    private List<String> sequence(String line, int previousIndent) {
        List<String> result = new ArrayList<>();
        result.add("<s>");
        int delta = Integer.compare(indent(line), previousIndent);
        result.add(delta > 0 ? "<in>" : delta < 0 ? "<out>" : "<same>");
        for (GreenToken token : VJavaCstParser.tokenize(line.strip())) {
            VJavaSyntaxKind kind = token.kind();
            if (kind == VJavaSyntaxKind.WHITESPACE || kind == VJavaSyntaxKind.NEWLINE
                    || kind == VJavaSyntaxKind.COMMENT) {
                continue;
            }
            if (kind == VJavaSyntaxKind.IDENT) {
                result.add(headWords.contains(token.text()) ? token.text() : "ID");
            } else if (kind == VJavaSyntaxKind.STRING) {
                result.add("STR");
            } else {
                result.add(kind.name());
            }
        }
        result.add("</s>");
        return result;
    }

    private static Optional<VJavaParseException> check(String source) {
        try {
            VJavaParser.parse(VIRTUAL_FILE, source);
            return Optional.empty();
        } catch (VJavaParseException ex) {
            return Optional.of(ex);
        }
    }

    private static String firstWord(String line) {
        String body = line.strip();
        int end = 0;
        while (end < body.length() && (Character.isLetter(body.charAt(end)) || body.charAt(end) == '_')) {
            end++;
        }
        return body.substring(0, end);
    }

    private static int indent(String line) {
        int i = 0;
        while (i < line.length() && line.charAt(i) == ' ') {
            i++;
        }
        return i;
    }

    private static boolean isTrivia(String line) {
        String body = line.strip();
        return body.isEmpty() || body.startsWith("#") || body.startsWith("//");
    }

    private static int distance(String a, String b) {
        if (Math.abs(a.length() - b.length()) > 1) {
            return 2;
        }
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
