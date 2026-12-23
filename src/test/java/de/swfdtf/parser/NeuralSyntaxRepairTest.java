package de.swfdtf.parser;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.function.UnaryOperator;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #5410}: eingestreute Syntaxfehler in Demo-Skripten; gezählt wird nur, wenn der erste
 * Vorschlag exakt das Original wiederherstellt. Das Modell kennt die jeweils geprüfte Datei nicht.
 */
class NeuralSyntaxRepairTest {

    private static final int ERRORS_PER_KIND_AND_FILE = 3;

    @Test
    void firstSuggestionRestoresAtLeastSeventyPercentOfErrors() throws IOException {
        Map<String, UnaryOperator<String>> mutations = new LinkedHashMap<>();
        mutations.put("Doppelpunkt fehlt", l -> l.endsWith(":") ? l.substring(0, l.length() - 1) : l);
        mutations.put("Schluss-Anführung fehlt", l -> l.endsWith("\"") ? l.substring(0, l.length() - 1) : l);
        mutations.put("Anfangs-Anführung fehlt", l -> l.strip().startsWith("\"") ? l.replaceFirst("\"", "") : l);
        mutations.put("Buchstabendreher", l -> l.replaceFirst("^( +)(show|scene|jump|play|call|menu|pause|label)\\b",
                "$1$2x"));
        mutations.put("Klammer fehlt", l -> l.endsWith(")") ? l.substring(0, l.length() - 1) : l);
        mutations.put("Einrückung zu tief", l -> l.startsWith("    ") ? "  " + l : l);
        mutations.put("Zeichen doppelt", l -> l.endsWith("\"") || l.endsWith(":") ? l + l.charAt(l.length() - 1) : l);

        List<Path> files;
        try (Stream<Path> walk = Files.walk(Path.of("demo"))) {
            files = walk.filter(p -> p.toString().endsWith(".vjava") && !p.toString().contains("build")
                    && !p.toString().contains("src")).sorted().toList();
        }
        Random random = new Random(5410);
        Map<String, int[]> perKind = new LinkedHashMap<>();
        int total = 0;
        int correct = 0;
        for (Path held : files) {
            List<String> corpus = new ArrayList<>();
            for (Path other : files) {
                if (!other.equals(held)) {
                    corpus.add(Files.readString(other, StandardCharsets.UTF_8));
                }
            }
            NeuralSyntaxRepair model = NeuralSyntaxRepair.train(corpus);
            String source = Files.readString(held, StandardCharsets.UTF_8);
            VJavaParser.parse(held, source);
            String[] lines = source.split("\n", -1);
            for (Map.Entry<String, UnaryOperator<String>> mutation : mutations.entrySet()) {
                List<String> broken = new ArrayList<>();
                List<Integer> order = new ArrayList<>();
                for (int i = 0; i < lines.length; i++) {
                    order.add(i);
                }
                Collections.shuffle(order, random);
                for (int index : order) {
                    String line = lines[index];
                    String changed = line.strip().startsWith("//") ? line : mutation.getValue().apply(line);
                    if (changed.equals(line)) {
                        continue;
                    }
                    lines[index] = changed;
                    String mutated = String.join("\n", lines);
                    lines[index] = line;
                    if (rejected(held, mutated)) {
                        broken.add(mutated);
                    }
                    if (broken.size() == ERRORS_PER_KIND_AND_FILE) {
                        break;
                    }
                }
                for (String mutated : broken) {
                    List<NeuralSyntaxRepair.Suggestion> suggestions = model.suggest(mutated);
                    boolean ok = !suggestions.isEmpty() && suggestions.get(0).source().equals(source);
                    total++;
                    correct += ok ? 1 : 0;
                    int[] count = perKind.computeIfAbsent(mutation.getKey(), k -> new int[2]);
                    count[0] += ok ? 1 : 0;
                    count[1]++;
                }
            }
        }
        StringBuilder report = new StringBuilder(String.format(Locale.ROOT, "#5410: %d/%d (%.1f %%)", correct, total,
                100.0 * correct / total));
        perKind.forEach((kind, c) -> report.append(", ").append(kind).append(' ')
                .append(c[0]).append('/').append(c[1]));
        System.out.println(report);
        assertTrue(total >= 80, "Zu wenige Testfehler: " + total);
        assertTrue(correct >= 0.7 * total, report.toString());
    }

    private static boolean rejected(Path file, String source) {
        try {
            VJavaParser.parse(file, source);
            return false;
        } catch (VJavaParseException ex) {
            return true;
        }
    }
}
