package de.swfdtf.lsp;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Semantische Suche über Skripte und Dialoge ({@code #5403}) mit lokalem Vektorindex. Jede Szene (Label oder
 * {@code scene}-Abschnitt) wird als dünn besetzter Vektor aus Wortstämmen, Begriffsfeldern und Figurennamen
 * eingebettet (TF-IDF, Kosinus). Die Begriffsfelder sind ein festes deutsches Lexikon; es handelt sich nicht um
 * gelernte Embeddings, Umschreibungen außerhalb des Lexikons werden daher nicht erkannt.
 */
public final class EmbeddingCodeSearch {

    /** JSON-RPC-Methode der Suche. */
    public static final String METHOD = "vjava/semanticSearch";

    private static final int MAX_CHUNK_LINES = 14;
    private static final Pattern WORD = Pattern.compile("\\p{L}+");
    private static final Pattern DEFINE = Pattern.compile(
            "(?m)^\\s*define\\s+([\\p{L}\\p{N}_]+)\\s*=\\s*Character\\(\\s*"
                    + "(?:name\\s*=\\s*)?\"([^\"]*)\"");
    private static final Set<String> STOPWORDS = Set.of("der", "die", "das", "den", "dem", "ein", "eine", "einer",
            "einem", "einen", "und", "oder", "in", "im", "an", "am", "auf", "zu", "mit", "von", "ist", "es", "er",
            "sie", "wo", "welcher", "welche", "szene", "stelle", "scene", "label", "show", "hide", "with", "at");

    /** Begriffsfelder: Feldname und Wortanfänge. */
    private static final Map<String, List<String>> CONCEPTS = Map.ofEntries(
            Map.entry("weinen", List.of("wein", "tränen", "träne", "schluchz", "heul", "geweint", "verweint")),
            Map.entry("lachen", List.of("lach", "gelacht", "kicher", "grins", "schmunzel")),
            Map.entry("wut", List.of("wut", "wütend", "zorn", "tobt", "brüll", "schrie", "schrei")),
            Map.entry("angst", List.of("angst", "ängst", "furcht", "fürcht", "zitter", "bang", "panik")),
            Map.entry("tod", List.of("tot", "tod", "starb", "sterb", "stirb", "leblos", "sarg")),
            Map.entry("schlaf", List.of("schlaf", "schlief", "schlummer", "müde")),
            Map.entry("kampf", List.of("kampf", "kämpf", "angriff", "schwert", "schlag", "duell")),
            Map.entry("liebe", List.of("lieb", "kuss", "küss", "umarm", "heirat", "hochzeit")),
            Map.entry("essen", List.of("essen", "aß", "isst", "apfel", "brot", "mahl", "biss")),
            Map.entry("flucht", List.of("flieh", "floh", "flucht", "geflohen", "rannte", "lauf", "lief")));

    private final List<Chunk> chunks = new ArrayList<>();
    private final Map<String, Integer> documentFrequency = new HashMap<>();
    private final Set<String> names = new HashSet<>();

    private EmbeddingCodeSearch() {
    }

    private record Chunk(String file, int line, Map<String, Double> terms) {
    }

    /**
     * Ein Treffer.
     *
     * @param file  Dateibezeichner
     * @param line  0-basierte erste Zeile der Szene
     * @param score Kosinus-Ähnlichkeit
     */
    public record Hit(String file, int line, double score) {
    }

    /**
     * Baut den Index.
     *
     * @param sources Skripte je Bezeichner
     * @return Index
     */
    public static EmbeddingCodeSearch index(Map<String, String> sources) {
        EmbeddingCodeSearch search = new EmbeddingCodeSearch();
        Map<String, String> speakers = new LinkedHashMap<>();
        for (String source : sources.values()) {
            Matcher matcher = DEFINE.matcher(source);
            while (matcher.find()) {
                speakers.put(matcher.group(1), matcher.group(2));
                Matcher word = WORD.matcher(matcher.group(2).toLowerCase(Locale.ROOT));
                while (word.find()) {
                    search.names.add(word.group());
                }
            }
        }
        sources.forEach((file, source) -> search.addFile(file, source.split("\n", -1), speakers));
        search.chunks.forEach(chunk -> chunk.terms().keySet()
                .forEach(term -> search.documentFrequency.merge(term, 1, Integer::sum)));
        return search;
    }

    private void addFile(String file, String[] lines, Map<String, String> speakers) {
        int start = 0;
        for (int i = 1; i <= lines.length; i++) {
            boolean boundary = i == lines.length || lines[i].startsWith("label ")
                    || lines[i].stripLeading().startsWith("scene ") || i - start >= MAX_CHUNK_LINES;
            if (!boundary) {
                continue;
            }
            StringBuilder text = new StringBuilder();
            for (int j = start; j < i; j++) {
                String line = lines[j].strip();
                if (line.startsWith("define ") || line.startsWith("#") || line.startsWith("//")) {
                    continue;
                }
                String head = line.split("\\s+", 2)[0];
                String name = speakers.get(head);
                text.append(name != null ? name + " " + line.substring(head.length()) : line).append('\n');
            }
            Map<String, Double> terms = terms(text.toString());
            if (!terms.isEmpty()) {
                chunks.add(new Chunk(file, start, terms));
            }
            start = i;
        }
    }

    private Map<String, Double> terms(String text) {
        Map<String, Double> result = new HashMap<>();
        Matcher matcher = WORD.matcher(text.toLowerCase(Locale.ROOT));
        while (matcher.find()) {
            String word = matcher.group();
            if (word.length() < 2 || STOPWORDS.contains(word)) {
                continue;
            }
            if (names.contains(word)) {
                result.merge("name:" + word, 1.0, Double::sum);
                continue;
            }
            result.merge(stem(word), 1.0, Double::sum);
            CONCEPTS.forEach((concept, starts) -> {
                if (starts.stream().anyMatch(word::startsWith)) {
                    result.merge("concept:" + concept, 1.0, Double::sum);
                }
            });
        }
        return result;
    }

    private static String stem(String word) {
        for (String ending : List.of("ern", "em", "en", "er", "es", "st", "te", "e", "t", "n", "s")) {
            if (word.length() - ending.length() >= 4 && word.endsWith(ending)) {
                return word.substring(0, word.length() - ending.length());
            }
        }
        return word;
    }

    private Map<String, Double> weigh(Map<String, Double> terms) {
        Map<String, Double> vector = new HashMap<>();
        double norm = 0.0;
        for (Map.Entry<String, Double> term : terms.entrySet()) {
            double boost = term.getKey().startsWith("concept:") ? 4.0 : term.getKey().startsWith("name:") ? 2.0 : 1.0;
            int frequency = documentFrequency.getOrDefault(term.getKey(), 0);
            double idf = Math.log(1.0 + (double) chunks.size() / (1 + frequency));
            double value = boost * idf * (1.0 + Math.log(term.getValue()));
            vector.put(term.getKey(), value);
            norm += value * value;
        }
        double length = Math.sqrt(norm);
        vector.replaceAll((term, value) -> value / length);
        return vector;
    }

    /**
     * Sucht die ähnlichsten Szenen.
     *
     * @param query Anfrage in natürlicher Sprache
     * @param limit höchste Anzahl
     * @return Treffer, beste zuerst
     */
    public List<Hit> search(String query, int limit) {
        Map<String, Double> wanted = weigh(terms(query));
        List<Hit> hits = new ArrayList<>();
        for (Chunk chunk : chunks) {
            Map<String, Double> vector = weigh(chunk.terms());
            double score = 0.0;
            for (Map.Entry<String, Double> term : wanted.entrySet()) {
                score += term.getValue() * vector.getOrDefault(term.getKey(), 0.0);
            }
            if (score > 0.0) {
                hits.add(new Hit(chunk.file(), chunk.line(), score));
            }
        }
        return hits.stream().sorted(Comparator.comparingDouble(Hit::score).reversed()).limit(limit).toList();
    }
}
