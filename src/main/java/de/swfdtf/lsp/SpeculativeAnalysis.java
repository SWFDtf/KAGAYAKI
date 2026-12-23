package de.swfdtf.lsp;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Vorausschauende Analyse ({@code #5421}): berechnet in den Tipppausen die Diagnosen für die wahrscheinlichsten
 * nächsten Zustände des bearbeiteten Dokuments (nächstes Zeichen aus Wortvervollständigung und
 * Zeichen-Trigrammen, Zeilenumbruch mit Einrückung, Rückschritt) auf einer eigenen Spiegel-Datenbank. Trifft der
 * tatsächliche Tastendruck eine Vorhersage und sind alle anderen Dateien unverändert, liegt das Ergebnis bereit.
 */
final class SpeculativeAnalysis {

    private static final int MODEL_CANDIDATES = 9;
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}_]+");

    private record Entry(Map<String, String> others, List<AnalysisDatabase.Diagnostic> diagnostics) {
    }

    private final AnalysisDatabase mirror = new AnalysisDatabase();
    private final DiagnosticsProvider provider;
    private final Map<String, Entry> cache = new ConcurrentHashMap<>();
    private final ExecutorService worker = Executors.newSingleThreadExecutor(r -> {
        Thread t = new Thread(r, "vjava-speculation");
        t.setDaemon(true);
        t.setPriority(Thread.MIN_PRIORITY);
        return t;
    });
    private volatile long generation;
    private long hits;
    private long misses;

    SpeculativeAnalysis(Function<AnalysisDatabase, DiagnosticsProvider> factory) {
        this.provider = factory.apply(mirror);
    }

    /** Liefert vorberechnete Diagnosen oder rechnet mit dem echten Provider. */
    List<AnalysisDatabase.Diagnostic> diagnostics(String uri, AnalysisDatabase db, DiagnosticsProvider real) {
        Entry entry = cache.get(key(uri, db.fileText(uri)));
        if (entry != null && entry.others().equals(snapshot(db, uri))) {
            hits++;
            return entry.diagnostics();
        }
        misses++;
        return real.compute(uri);
    }

    /** Verwirft alle Vorhersagen (Konfiguration, Dateien oder Sprache geändert). */
    void invalidate() {
        generation++;
        cache.clear();
    }

    void setLocale(Locale locale) {
        worker.execute(() -> provider.setLocale(locale));
        invalidate();
    }

    /** Berechnet im Hintergrund die Folgezustände zur Einfügemarke {@code caret}. */
    void speculate(String uri, int caret, AnalysisDatabase db) {
        String text = db.fileText(uri);
        if (text == null || caret < 0 || caret > text.length()) {
            return;
        }
        Map<String, String> others = snapshot(db, uri);
        invalidate();
        long mine = generation;
        worker.execute(() -> {
            try {
                for (String file : List.copyOf(mirror.files())) {
                    if (!others.containsKey(file) && !file.equals(uri)) {
                        mirror.removeFile(file);
                    }
                }
                others.forEach(mirror::setFileText);
                for (String candidate : predictions(text, caret)) {
                    if (mine != generation) {
                        return;
                    }
                    mirror.setFileText(uri, candidate);
                    List<AnalysisDatabase.Diagnostic> result = provider.compute(uri);
                    if (mine == generation) {
                        cache.put(key(uri, candidate), new Entry(others, result));
                    }
                }
            } catch (RuntimeException e) {
                // Vorhersagen sind optional; der echte Pfad rechnet dann selbst.
                cache.clear();
            }
        });
    }

    /** Wartet, bis alle Hintergrundrechnungen beendet sind. */
    void awaitIdle() throws InterruptedException {
        try {
            worker.submit(() -> {
            }).get();
        } catch (ExecutionException e) {
            throw new IllegalStateException(e);
        }
    }

    long hits() {
        return hits;
    }

    long misses() {
        return misses;
    }

    void close() {
        invalidate();
        worker.shutdown();
    }

    private static String key(String uri, String text) {
        return uri + '\n' + text;
    }

    private static Map<String, String> snapshot(AnalysisDatabase db, String except) {
        Map<String, String> out = new HashMap<>();
        for (String file : db.files()) {
            if (!file.equals(except)) {
                out.put(file, db.fileText(file));
            }
        }
        return out;
    }

    /** Wahrscheinliche Folgetexte nach einem Tastendruck an {@code caret}. */
    static List<String> predictions(String text, int caret) {
        String before = text.substring(0, caret);
        String after = text.substring(caret);
        Set<String> typed = new LinkedHashSet<>();

        int wordStart = caret;
        while (wordStart > 0 && (Character.isLetterOrDigit(before.charAt(wordStart - 1))
                || before.charAt(wordStart - 1) == '_')) {
            wordStart--;
        }
        String prefix = before.substring(wordStart);
        if (!prefix.isEmpty()) {
            Map<String, Integer> next = new HashMap<>();
            Matcher words = WORD.matcher(text);
            while (words.find()) {
                String word = words.group();
                if (words.start() != wordStart && word.length() > prefix.length() && word.startsWith(prefix)) {
                    next.merge(String.valueOf(word.charAt(prefix.length())), 1, Integer::sum);
                }
            }
            ranked(next).stream().limit(4).forEach(typed::add);
        }
        for (int order = 2; order >= 1 && typed.size() < MODEL_CANDIDATES; order--) {
            if (before.length() < order) {
                continue;
            }
            String context = before.substring(before.length() - order);
            Map<String, Integer> next = new HashMap<>();
            for (int i = text.indexOf(context); i >= 0; i = text.indexOf(context, i + 1)) {
                int follow = i + order;
                if (follow < text.length() && follow != caret && text.charAt(follow) != '\n') {
                    next.merge(String.valueOf(text.charAt(follow)), 1, Integer::sum);
                }
            }
            for (String c : ranked(next)) {
                if (typed.size() >= MODEL_CANDIDATES) {
                    break;
                }
                typed.add(c);
            }
        }
        typed.add(" ");
        typed.add("\"");

        String line = before.substring(before.lastIndexOf('\n') + 1);
        int indent = line.length() - line.stripLeading().length();
        typed.add("\n" + " ".repeat(line.stripTrailing().endsWith(":") ? indent + 4 : indent));

        List<String> out = new ArrayList<>();
        typed.forEach(t -> out.add(before + t + after));
        if (caret > 0) {
            out.add(before.substring(0, caret - 1) + after);
        }
        return out;
    }

    private static List<String> ranked(Map<String, Integer> counts) {
        return counts.entrySet().stream()
                .sorted(Map.Entry.<String, Integer>comparingByValue().reversed()
                        .thenComparing(Map.Entry.comparingByKey()))
                .map(Map.Entry::getKey)
                .toList();
    }
}
