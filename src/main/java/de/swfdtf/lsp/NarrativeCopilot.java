package de.swfdtf.lsp;

import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParseException;
import de.swfdtf.parser.VJavaParser;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Dialog-Vervollständigung im Stil einer Figur ({@code #5402}). Die Sprechregeln stehen im Skript an der Figur:
 * {@code define e = Character("Eve", speech_max_words="12", speech_forbidden="du,dein",
 * speech_required_any="Ihr,Euch", speech_endings=".!", speech_model="ngram")}. Ein konfigurierbares
 * {@link DialogueModel} liefert Kandidaten; ausgegeben werden nur solche, die alle Regeln erfüllen.
 *
 * <p>Mitgeliefert ist allein das lokale Bigramm-Modell {@code ngram}, das aus den vorhandenen Zeilen der Figur
 * lernt; ein großes Sprachmodell ist nicht Teil des Prototyps.</p>
 */
public final class NarrativeCopilot {

    /** JSON-RPC-Methode der Inline-Vervollständigung. */
    public static final String METHOD = "textDocument/inlineCompletion";

    private static final int CANDIDATES = 60;
    private static final Pattern SPEAKER_PREFIX = Pattern.compile("^\\s+([\\p{L}_][\\p{L}\\p{N}_]*)\\s+\"([^\"]*)$");
    private static final Pattern WORD = Pattern.compile("[\\p{L}\\p{N}]+");

    private final Map<String, DialogueModel> models = new LinkedHashMap<>();

    /** Erzeugt den Copiloten mit dem lokalen Modell {@code ngram}. */
    public NarrativeCopilot() {
        models.put("ngram", new NGramModel());
    }

    /** Textmodell, das Fortsetzungen vorschlägt. */
    @FunctionalInterface
    public interface DialogueModel {

        /**
         * Schlägt vollständige Dialogzeilen vor.
         *
         * @param prefix  bereits getippter Zeilenanfang, möglicherweise leer
         * @param lines   bisherige Zeilen der Figur
         * @param count   gewünschte Anzahl
         * @return Vorschläge, die mit {@code prefix} beginnen
         */
        List<String> propose(String prefix, List<String> lines, int count);
    }

    /**
     * Sprechregeln einer Figur.
     *
     * @param maxWords    höchste Wortzahl, {@code 0} unbegrenzt
     * @param forbidden   verbotene Wörter in Kleinschreibung
     * @param requiredAny mindestens eines dieser Wörter muss vorkommen; leer ohne Pflicht
     * @param endings     erlaubte Schlusszeichen, leer beliebig
     */
    public record SpeechRules(int maxWords, Set<String> forbidden, Set<String> requiredAny, String endings) {

        /**
         * Liest die Regeln aus den Eigenschaften einer Figur.
         *
         * @param properties Argumente von {@code Character(...)}
         * @return Regeln
         */
        public static SpeechRules of(Map<String, String> properties) {
            String max = properties.getOrDefault("speech_max_words", "0").trim();
            return new SpeechRules(max.matches("\\d{1,4}") ? Integer.parseInt(max) : 0,
                    words(properties.get("speech_forbidden")), words(properties.get("speech_required_any")),
                    properties.getOrDefault("speech_endings", ""));
        }

        /**
         * Prüft eine Zeile.
         *
         * @param line Dialogtext
         * @return {@code true}, wenn alle Regeln erfüllt sind
         */
        public boolean accepts(String line) {
            List<String> tokens = new ArrayList<>();
            Matcher matcher = WORD.matcher(line.toLowerCase(Locale.ROOT));
            while (matcher.find()) {
                tokens.add(matcher.group());
            }
            boolean brief = maxWords == 0 || tokens.size() <= maxWords;
            boolean allowed = tokens.stream().noneMatch(forbidden::contains);
            boolean required = requiredAny.isEmpty() || tokens.stream().anyMatch(requiredAny::contains);
            boolean ending = endings.isEmpty()
                    || !line.isEmpty() && endings.indexOf(line.charAt(line.length() - 1)) >= 0;
            return !tokens.isEmpty() && brief && allowed && required && ending;
        }

        private static Set<String> words(String list) {
            Set<String> result = new LinkedHashSet<>();
            if (list != null) {
                for (String word : list.split(",")) {
                    if (!word.isBlank()) {
                        result.add(word.strip().toLowerCase(Locale.ROOT));
                    }
                }
            }
            return result;
        }
    }

    /**
     * Ein Vorschlag.
     *
     * @param speaker    Figur
     * @param line       vollständige Dialogzeile
     * @param insertText nach dem Cursor einzufügender Text samt schließendem Anführungszeichen
     */
    public record Completion(String speaker, String line, String insertText) {
    }

    /**
     * Registriert ein weiteres Modell, wählbar über {@code speech_model}.
     *
     * @param name  Modellname
     * @param model Modell
     */
    public void register(String name, DialogueModel model) {
        models.put(name, model);
    }

    /**
     * Vervollständigt die Dialogzeile, deren Anfang vor dem Cursor steht.
     *
     * @param sources    Skripte des Projekts je Bezeichner
     * @param linePrefix Zeile bis zum Cursor, etwa {@code     e "Ich }
     * @param limit      höchste Anzahl
     * @return regelkonforme Vorschläge; leer, wenn die Zeile kein Dialoganfang ist
     */
    public List<Completion> complete(Map<String, String> sources, String linePrefix, int limit) {
        Matcher current = SPEAKER_PREFIX.matcher(linePrefix);
        if (!current.matches()) {
            return List.of();
        }
        String speaker = current.group(1);
        String prefix = current.group(2);
        Map<String, String> properties = new LinkedHashMap<>();
        for (String source : sources.values()) {
            try {
                for (VJavaAst.CharacterDef def : VJavaParser.parse(Path.of("copilot.vjava"), source).characters()) {
                    if (def.id().equals(speaker)) {
                        properties.putAll(def.properties());
                    }
                }
            } catch (VJavaParseException ignored) {
                // Unfertige Datei beim Tippen: Regeln stammen aus den übrigen Dateien.
            }
        }
        Pattern said = Pattern.compile("(?m)^\\s+" + Pattern.quote(speaker) + "\\s+\"((?:[^\"\\\\\\n]|\\\\.)*)\"");
        List<String> lines = new ArrayList<>();
        for (String source : sources.values()) {
            Matcher matcher = said.matcher(source);
            while (matcher.find()) {
                lines.add(matcher.group(1));
            }
        }
        DialogueModel model = models.get(properties.getOrDefault("speech_model", "ngram"));
        if (model == null) {
            return List.of();
        }
        SpeechRules rules = SpeechRules.of(properties);
        Set<String> accepted = new LinkedHashSet<>();
        for (String candidate : model.propose(prefix, lines, CANDIDATES)) {
            if (candidate.startsWith(prefix) && rules.accepts(candidate) && candidate.indexOf('"') < 0
                    && candidate.indexOf('\n') < 0) {
                accepted.add(candidate);
                if (accepted.size() == limit) {
                    break;
                }
            }
        }
        return accepted.stream()
                .map(line -> new Completion(speaker, line, line.substring(prefix.length()) + "\""))
                .toList();
    }

    /** Bigramm-Modell über die Zeilen der Figur, ergänzt um deren Teilsätze; deterministisch. */
    private static final class NGramModel implements DialogueModel {

        @Override
        public List<String> propose(String prefix, List<String> lines, int count) {
            Map<String, List<String>> next = new LinkedHashMap<>();
            List<String> clauses = new ArrayList<>();
            for (String line : lines) {
                String previous = "";
                for (String word : line.split("\\s+")) {
                    next.computeIfAbsent(previous, k -> new ArrayList<>()).add(word);
                    previous = word;
                }
                next.computeIfAbsent(previous, k -> new ArrayList<>()).add("");
                for (String clause : line.split("(?<=[.!?,;])\\s+")) {
                    clauses.add(clause.replaceAll("[,;]$", "."));
                }
            }
            Set<String> result = new LinkedHashSet<>();
            Random random = new Random(prefix.hashCode());
            String stem = prefix.stripTrailing();
            String last = stem.substring(stem.lastIndexOf(' ') + 1);
            for (int attempt = 0; attempt < count && !lines.isEmpty(); attempt++) {
                StringBuilder line = new StringBuilder(stem);
                String word = last;
                for (int step = 0; step < 24; step++) {
                    List<String> options = next.getOrDefault(word, next.get(""));
                    word = options.get(random.nextInt(options.size()));
                    if (word.isEmpty()) {
                        break;
                    }
                    line.append(line.isEmpty() ? "" : " ").append(word);
                }
                result.add(line.toString());
            }
            result.addAll(lines);
            result.addAll(clauses);
            return result.stream().filter(line -> line.startsWith(prefix)).toList();
        }
    }
}
