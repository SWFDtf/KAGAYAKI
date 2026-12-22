package de.swfdtf.lsp;

import de.swfdtf.narrative.ChoiceEdge;
import de.swfdtf.narrative.StoryFlowchartExtractor;
import de.swfdtf.narrative.StoryGraph;
import de.swfdtf.narrative.StoryNode;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;
import de.swfdtf.tools.StoryReachabilityAnalyzer;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Story-spezifische Diagnosen für den Sprachserver ({@code #5266}).
 *
 * <p>Der Linter arbeitet auf den Texten offener und gespeicherter {@code .vjava}-Dateien, damit ungespeicherte
 * Änderungen sofort gemeldet werden. Unerreichbare Labels ({@link #CODE_UNREACHABLE}) stammen aus
 * {@link StoryReachabilityAnalyzer}. Darüber hinaus prüft er:</p>
 * <ul>
 *   <li>{@link #CODE_DEAD_END_WITHOUT_RETURN}: erreichbares Label, dessen Körper nicht mit {@code return},
 *       {@code jump}, {@code menu}, {@code if}, {@code match} oder {@code random} endet,</li>
 *   <li>{@link #CODE_NEVER_SET_FLAG}: Flag, das in einer Bedingung gelesen, aber nie gesetzt wird,</li>
 *   <li>{@link #CODE_CHARACTER_WITHOUT_DIALOG}: Charakter ohne Dialogzeile.</li>
 * </ul>
 *
 * <p>Flags und Dialoge werden zeilenweise erkannt: Bedingungen von {@code if}, {@code elif} und {@code while}
 * liefern Lesestellen, {@code $ name = …}, {@code set}, {@code local} und {@code default} liefern Schreibstellen.
 * Funktionsaufrufe (Name vor {@code (}) und Schlüsselwörter zählen nicht als Flag.</p>
 */
public final class NarrativeLinter {

    /** Unerreichbares Label (aus {@link StoryReachabilityAnalyzer}). */
    public static final String CODE_UNREACHABLE = StoryReachabilityAnalyzer.CODE_UNREACHABLE;

    /** Erreichbares Label ohne abschließenden Kontrollfluss, also ohne {@code return}. */
    public static final String CODE_DEAD_END_WITHOUT_RETURN = "NAR012_DEAD_END_WITHOUT_RETURN";

    /** Flag wird gelesen, ist aber nirgends gesetzt oder mit {@code default} deklariert. */
    public static final String CODE_NEVER_SET_FLAG = "NAR010_NEVER_SET_FLAG";

    /** Charakter ist definiert, spricht aber in keiner Dialogzeile. */
    public static final String CODE_CHARACTER_WITHOUT_DIALOG = "NAR011_CHARACTER_WITHOUT_DIALOG";

    private static final String ENTRY_LABEL = "start";
    private static final Pattern IDENTIFIER = Pattern.compile("[A-Za-z_][A-Za-z0-9_]*");
    private static final Pattern CONDITION_LINE = Pattern.compile("^(?:if|elif|while)\\s.*");
    private static final Pattern WRITE_LINE = Pattern.compile(
            "^(?:\\$\\s+|set\\s+|default\\s+|local\\s+)?([A-Za-z_][A-Za-z0-9_]*)\\s*[-+*/%]?=(?!=)");
    private static final Set<String> NON_FLAG_WORDS = Set.of("if", "elif", "else", "while", "and", "or", "not",
            "in", "True", "False", "None", "true", "false", "null");

    /**
     * Eine story-spezifische Diagnose mit Fundort.
     *
     * @param code    Diagnosecode
     * @param file    Quelldatei
     * @param line    1-basierte Zeile
     * @param message Meldung
     */
    public record Finding(String code, Path file, int line, String message) {
    }

    /** Nicht instanziierbar. */
    private NarrativeLinter() {
    }

    /**
     * Lintet die übergebenen Quelltexte.
     *
     * @param sources Quelltexte je Datei; Dateien, die nicht geparst werden können, werden übersprungen
     * @return Diagnosen nach Datei und Zeile sortiert
     */
    public static List<Finding> lint(Map<Path, String> sources) {
        List<VJavaAst.ScriptFileAst> scripts = new ArrayList<>();
        Map<Path, String> parsed = new HashMap<>();
        for (Map.Entry<Path, String> e : sources.entrySet()) {
            try {
                scripts.add(VJavaParser.parse(e.getKey(), e.getValue()));
                parsed.put(e.getKey(), e.getValue());
            } catch (RuntimeException ex) {
                // Syntaxfehler melden die Parser-Diagnosen; hier wird die Datei ausgelassen.
            }
        }
        List<Finding> out = new ArrayList<>();
        Set<String> unreachable = new HashSet<>();
        out.addAll(reachability(scripts, unreachable));
        out.addAll(deadEnds(scripts, unreachable));
        out.addAll(neverSetFlags(parsed));
        out.addAll(charactersWithoutDialog(scripts, parsed));
        out.sort((a, b) -> {
            int byFile = a.file().toString().compareTo(b.file().toString());
            return byFile != 0 ? byFile : Integer.compare(a.line(), b.line());
        });
        return out;
    }

    /**
     * Meldet jedes Label, das vom Einstieg aus nicht erreichbar ist, einzeln, und sammelt die Schlüssel der
     * unerreichbaren Labels für die Sackgassenprüfung.
     */
    private static List<Finding> reachability(List<VJavaAst.ScriptFileAst> scripts, Set<String> unreachable) {
        StoryGraph graph = StoryFlowchartExtractor.fromScripts(scripts);
        Optional<StoryNode> entry = graph.nodeByKey(StoryFlowchartExtractor.labelKey(ENTRY_LABEL));
        if (entry.isEmpty()) {
            return List.of();
        }
        boolean[] seen = reachableNodes(graph, entry.get().id());
        List<Finding> out = new ArrayList<>();
        for (VJavaAst.ScriptFileAst script : scripts) {
            for (VJavaAst.LabelNode label : script.labels()) {
                String key = StoryFlowchartExtractor.labelKey(label.name());
                Optional<StoryNode> node = graph.nodeByKey(key);
                if (node.isPresent() && !seen[node.get().id()]) {
                    unreachable.add(key);
                    out.add(new Finding(CODE_UNREACHABLE, script.filePath(), label.lineNumber(),
                            "Label '" + label.name() + "' ist vom Einstieg aus nicht erreichbar"));
                }
            }
        }
        return out;
    }

    private static boolean[] reachableNodes(StoryGraph graph, int startId) {
        boolean[] seen = new boolean[graph.nodes().size()];
        Deque<Integer> queue = new ArrayDeque<>();
        seen[startId] = true;
        queue.add(startId);
        while (!queue.isEmpty()) {
            int current = queue.poll();
            for (ChoiceEdge edge : graph.outgoing(current)) {
                if (!seen[edge.to()]) {
                    seen[edge.to()] = true;
                    queue.add(edge.to());
                }
            }
        }
        return seen;
    }

    /** Erreichbare Labels, deren letzte Anweisung keinen Kontrollfluss beendet. */
    private static List<Finding> deadEnds(List<VJavaAst.ScriptFileAst> scripts, Set<String> unreachable) {
        List<Finding> out = new ArrayList<>();
        for (VJavaAst.ScriptFileAst script : scripts) {
            for (VJavaAst.LabelNode label : script.labels()) {
                String key = StoryFlowchartExtractor.labelKey(label.name());
                if (unreachable.contains(key) || endsWithControlFlow(label)) {
                    continue;
                }
                out.add(new Finding(CODE_DEAD_END_WITHOUT_RETURN, script.filePath(), label.lineNumber(),
                        "Label '" + label.name() + "' endet ohne return oder jump"));
            }
        }
        return out;
    }

    private static boolean endsWithControlFlow(VJavaAst.LabelNode label) {
        if (label.statements().isEmpty()) {
            return false;
        }
        VJavaAst.Statement last = label.statements().get(label.statements().size() - 1);
        return last instanceof VJavaAst.ReturnStatement
                || last instanceof VJavaAst.JumpStatement
                || last instanceof VJavaAst.MenuStatement
                || last instanceof VJavaAst.IfStatement
                || last instanceof VJavaAst.MatchStatement
                || last instanceof VJavaAst.RandomStatement;
    }

    private static List<Finding> neverSetFlags(Map<Path, String> sources) {
        Set<String> written = new HashSet<>();
        Map<String, Finding> firstRead = new HashMap<>();
        for (Map.Entry<Path, String> e : sources.entrySet()) {
            String[] lines = e.getValue().split("\\R", -1);
            for (int i = 0; i < lines.length; i++) {
                String line = lines[i].trim();
                if (line.startsWith("//") || line.startsWith("#") || line.startsWith("::")) {
                    continue;
                }
                Matcher w = WRITE_LINE.matcher(line);
                if (w.find()) {
                    written.add(w.group(1));
                }
                if (CONDITION_LINE.matcher(line).matches()) {
                    collectReads(line, e.getKey(), i + 1, firstRead);
                }
            }
        }
        List<Finding> out = new ArrayList<>();
        for (Map.Entry<String, Finding> e : firstRead.entrySet()) {
            if (!written.contains(e.getKey())) {
                Finding f = e.getValue();
                out.add(new Finding(CODE_NEVER_SET_FLAG, f.file(), f.line(),
                        "Flag '" + e.getKey() + "' wird gelesen, aber nie gesetzt"));
            }
        }
        return out;
    }

    private static void collectReads(String condition, Path file, int line, Map<String, Finding> reads) {
        Matcher m = IDENTIFIER.matcher(condition);
        while (m.find()) {
            String name = m.group();
            boolean call = m.end() < condition.length() && condition.charAt(m.end()) == '(';
            if (!call && !NON_FLAG_WORDS.contains(name)) {
                reads.putIfAbsent(name, new Finding(CODE_NEVER_SET_FLAG, file, line, ""));
            }
        }
    }

    private static List<Finding> charactersWithoutDialog(List<VJavaAst.ScriptFileAst> scripts,
                                                        Map<Path, String> sources) {
        List<Finding> out = new ArrayList<>();
        for (VJavaAst.ScriptFileAst script : scripts) {
            String text = sources.get(script.filePath());
            if (text == null) {
                continue;
            }
            for (VJavaAst.CharacterDef character : script.characters()) {
                String id = Pattern.quote(character.id());
                int defineLine = lineMatching(text, Pattern.compile("^\\s*define\\s+" + id + "\\s*="));
                Pattern dialog = Pattern.compile("^\\s*(?:say\\s+)?" + id + "\\s+\"");
                if (defineLine > 0 && !anyLineMatches(sources.values(), dialog)) {
                    out.add(new Finding(CODE_CHARACTER_WITHOUT_DIALOG, script.filePath(), defineLine,
                            "Charakter '" + character.id() + "' hat keine Dialogzeile"));
                }
            }
        }
        return out;
    }

    private static int lineMatching(String text, Pattern pattern) {
        String[] lines = text.split("\\R", -1);
        for (int i = 0; i < lines.length; i++) {
            if (pattern.matcher(lines[i]).find()) {
                return i + 1;
            }
        }
        return 0;
    }

    private static boolean anyLineMatches(Iterable<String> texts, Pattern pattern) {
        for (String text : texts) {
            if (lineMatching(text, pattern) > 0) {
                return true;
            }
        }
        return false;
    }
}
