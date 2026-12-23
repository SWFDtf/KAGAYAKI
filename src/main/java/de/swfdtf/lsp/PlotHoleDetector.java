package de.swfdtf.lsp;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Story-Konsistenz-Review ({@code #5414}): führt je Figur einen Wissensstand (tot, abgereist) entlang aller
 * Story-Pfade (Sprünge, Aufrufe, Menüs, Verzweigungen) und meldet, wenn eine tote oder abgereiste Figur spricht
 * oder auftritt. Die Fakten stammen aus Erzählsätzen (feste Muster, Deutsch und Englisch) und aus Variablen der
 * Form {@code tot_x}, {@code x_dead}, {@code x_alive}. Regelbasiert, ohne Sprachmodell: umschriebene Ereignisse
 * werden nicht erkannt. Labels mit {@code flashback} oder {@code rueckblick} im Namen werden nicht beanstandet.
 */
public final class PlotHoleDetector {

    /** Code: tote Figur spricht. */
    public static final String DEAD_SPEAKS = "PLOT_DEAD_SPEAKS";
    /** Code: tote Figur wird gezeigt. */
    public static final String DEAD_APPEARS = "PLOT_DEAD_APPEARS";
    /** Code: abgereiste Figur spricht. */
    public static final String GONE_SPEAKS = "PLOT_GONE_SPEAKS";

    /**
     * Ein gefundener Widerspruch.
     *
     * @param code        Art
     * @param characterId betroffene Figur
     * @param file        Skriptdatei
     * @param line        Zeile (1-basiert)
     * @param message     Erklärung mit der Ursache
     */
    public record Finding(String code, String characterId, String file, int line, String message) {
    }

    private static final int FLAGS = Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE;
    private static final Pattern UNCERTAIN = Pattern.compile(
            "\\b(nicht|fast|beinahe|wenn|falls|träumt|angeblich|vielleicht|not|almost|if|dreams)\\b", FLAGS);
    private static final Pattern SENTENCE = Pattern.compile("[^.!?]+[.!?]?");

    private final VJavaAst.ProjectAst project;
    private final Map<String, Pattern[]> patterns = new LinkedHashMap<>();
    private final Map<String, Set<String>> entry = new HashMap<>();
    private final Map<String, Finding> findings = new LinkedHashMap<>();
    private final Set<String> active = new HashSet<>();
    private boolean changed;

    private PlotHoleDetector(VJavaAst.ProjectAst project) {
        this.project = project;
        for (VJavaAst.CharacterDef c : project.characters().values()) {
            String name = "(?<!\\p{L})(?:" + Pattern.quote(c.displayName()) + "|" + Pattern.quote(c.id())
                    + ")(?!\\p{L})";
            patterns.put(c.id(), new Pattern[]{
                Pattern.compile(name + "[^,;]*?\\b(stirbt|starb|ist tot|ist gestorben|ist ermordet|dies|died|is dead"
                        + "|wird (ermordet|getötet|erschossen|erstochen))\\b|\\b(tötet|erschießt|ersticht|ermordet"
                        + "|kills|killed)\\s+" + name, FLAGS),
                Pattern.compile(name + "[^,;]*?\\b(verlässt (die Stadt|das Land)|reist (für immer )?ab"
                        + "|ist abgereist|leaves town|left town)\\b", FLAGS),
                Pattern.compile(name + "[^,;]*?\\b(kehrt zurück|ist zurück|lebt|wird wiederbelebt|returns)\\b", FLAGS)
            });
        }
    }

    /**
     * Analysiert ein Projektverzeichnis.
     *
     * @param projectRoot Projektwurzel
     * @return Widersprüche, nach Datei und Zeile sortiert
     */
    public static List<Finding> analyze(Path projectRoot) {
        return analyze(ProjectScanner.scan(Objects.requireNonNull(projectRoot, "projectRoot")));
    }

    /**
     * Analysiert ein geparstes Projekt ab dem Label {@code start}, danach alle unerreichten Labels für sich.
     *
     * @param project Projekt
     * @return Widersprüche, nach Datei und Zeile sortiert
     */
    public static List<Finding> analyze(VJavaAst.ProjectAst project) {
        PlotHoleDetector detector = new PlotHoleDetector(project);
        if (project.labels().containsKey("start")) {
            detector.entry.put("start", new HashSet<>());
            detector.fixpoint();
        }
        for (String label : project.labels().keySet().stream().sorted().toList()) {
            if (!detector.entry.containsKey(label)) {
                detector.entry.put(label, new HashSet<>());
                detector.fixpoint();
            }
        }
        return detector.findings.values().stream()
                .sorted(Comparator.comparing(Finding::file).thenComparingInt(Finding::line))
                .toList();
    }

    private void fixpoint() {
        do {
            changed = false;
            for (String label : List.copyOf(entry.keySet())) {
                run(label, new HashSet<>(entry.get(label)));
            }
        } while (changed);
    }

    /** Führt ein Label aus; liefert den Zustand am Ende bzw. bei {@code return}, sonst {@code null}. */
    private Set<String> run(String label, Set<String> state) {
        VJavaAst.LabelNode node = project.labels().get(label);
        if (node == null || !active.add(label)) {
            return state;
        }
        Set<String> returns = new HashSet<>();
        boolean[] returned = {false};
        Set<String> end = block(label, node.statements(), state, returns, returned);
        active.remove(label);
        if (end != null) {
            returns.addAll(end);
            return returns;
        }
        return returned[0] ? returns : null;
    }

    private Set<String> block(String label, List<VJavaAst.Statement> statements, Set<String> state,
                              Set<String> returns, boolean[] returned) {
        Set<String> cur = state;
        for (VJavaAst.Statement st : statements) {
            cur = step(label, st, cur, returns, returned);
            if (cur == null) {
                return null;
            }
        }
        return cur;
    }

    private Set<String> step(String label, VJavaAst.Statement st, Set<String> state, Set<String> returns,
                             boolean[] returned) {
        switch (st) {
            case VJavaAst.SayStatement say -> {
                if (say.speakerId() == null || say.speakerId().isBlank()) {
                    narrate(say, state);
                } else {
                    check(label, say.speakerId(), "dead:", DEAD_SPEAKS, "spricht, ist aber tot", say.sourceFile(),
                            say.lineNumber(), state);
                    check(label, say.speakerId(), "gone:", GONE_SPEAKS, "spricht, ist aber abgereist",
                            say.sourceFile(), say.lineNumber(), state);
                }
            }
            case VJavaAst.ShowStatement show -> {
                for (VJavaAst.CharacterDef c : project.characters().values()) {
                    if (show.tag().equals(c.id()) || show.tag().equals(c.imageTag())) {
                        check(label, c.id(), "dead:", DEAD_APPEARS, "wird gezeigt, ist aber tot", show.sourceFile(),
                                show.lineNumber(), state);
                    }
                }
            }
            case VJavaAst.SetVarStatement set -> assign(set, state);
            case VJavaAst.JumpStatement jump -> {
                if (!jump.isExpression()) {
                    enter(jump.targetLabel(), state);
                }
                return null;
            }
            case VJavaAst.CallStatement call -> {
                enter(call.targetLabel(), state);
                return run(call.targetLabel(), new HashSet<>(state));
            }
            case VJavaAst.ReturnStatement ignored -> {
                returns.addAll(state);
                returned[0] = true;
                return null;
            }
            case VJavaAst.IfStatement branch -> {
                List<List<VJavaAst.Statement>> arms = new ArrayList<>();
                branch.branches().forEach(b -> arms.add(b.body()));
                if (branch.branches().stream().noneMatch(b -> b.conditionExpr() == null)) {
                    arms.add(List.of());
                }
                return join(label, arms, state, returns, returned);
            }
            case VJavaAst.MenuStatement menu -> {
                List<List<VJavaAst.Statement>> arms = new ArrayList<>();
                for (VJavaAst.MenuChoice choice : menu.choices()) {
                    if (choice.inlineJumpTarget() != null && !choice.inlineJumpTarget().isBlank()) {
                        enter(choice.inlineJumpTarget(), state);
                    } else {
                        arms.add(choice.body());
                    }
                }
                return join(label, arms, state, returns, returned);
            }
            case VJavaAst.MatchStatement match -> {
                List<List<VJavaAst.Statement>> arms = new ArrayList<>();
                match.cases().forEach(c -> arms.add(c.body()));
                arms.add(match.defaultBody() == null ? List.of() : match.defaultBody());
                return join(label, arms, state, returns, returned);
            }
            case VJavaAst.RandomStatement random -> {
                return join(label, random.branches().stream().map(VJavaAst.RandomBranch::body).toList(), state,
                        returns, returned);
            }
            case VJavaAst.WhileStatement loop -> {
                return join(label, List.of(loop.body(), List.of()), state, returns, returned);
            }
            case VJavaAst.RepeatStatement loop -> {
                return block(label, loop.body(), state, returns, returned);
            }
            default -> {
                // Anweisungen ohne Einfluss auf den Wissensstand.
            }
        }
        return state;
    }

    private Set<String> join(String label, List<? extends List<VJavaAst.Statement>> arms, Set<String> state,
                             Set<String> returns, boolean[] returned) {
        Set<String> out = null;
        for (List<VJavaAst.Statement> arm : arms) {
            Set<String> end = block(label, arm, new HashSet<>(state), returns, returned);
            if (end != null) {
                if (out == null) {
                    out = new HashSet<>();
                }
                out.addAll(end);
            }
        }
        return out;
    }

    private void enter(String label, Set<String> state) {
        if (!project.labels().containsKey(label)) {
            return;
        }
        Set<String> known = entry.get(label);
        if (known == null) {
            entry.put(label, new HashSet<>(state));
            changed = true;
        } else if (known.addAll(state)) {
            changed = true;
        }
    }

    private void check(String label, String id, String fact, String code, String what, String file, int line,
                       Set<String> state) {
        String lower = label.toLowerCase(Locale.ROOT);
        if (lower.contains("flashback") || lower.contains("rueckblick") || lower.contains("rückblick")) {
            return;
        }
        if (state.contains(fact + id)) {
            VJavaAst.CharacterDef def = project.characters().get(id);
            String name = def == null ? id : def.displayName();
            findings.putIfAbsent(code + '|' + file + '|' + line,
                    new Finding(code, id, file, line, name + " " + what + " (Label " + label + ")."));
        }
    }

    private void narrate(VJavaAst.SayStatement say, Set<String> state) {
        Matcher sentences = SENTENCE.matcher(say.text() == null ? "" : say.text());
        while (sentences.find()) {
            String sentence = sentences.group();
            if (sentence.endsWith("?") || UNCERTAIN.matcher(sentence).find()) {
                continue;
            }
            patterns.forEach((id, p) -> {
                if (p[0].matcher(sentence).find()) {
                    state.add("dead:" + id);
                } else if (p[1].matcher(sentence).find()) {
                    state.add("gone:" + id);
                } else if (p[2].matcher(sentence).find()) {
                    state.remove("dead:" + id);
                    state.remove("gone:" + id);
                }
            });
        }
    }

    private void assign(VJavaAst.SetVarStatement set, Set<String> state) {
        String value = set.expression().trim().toLowerCase(Locale.ROOT);
        if (!value.equals("true") && !value.equals("false")) {
            return;
        }
        boolean truth = value.equals("true");
        for (String id : patterns.keySet()) {
            String var = set.varName().toLowerCase(Locale.ROOT);
            String key = id.toLowerCase(Locale.ROOT);
            boolean death = var.equals("tot_" + key) || var.equals(key + "_tot") || var.equals("dead_" + key)
                    || var.equals(key + "_dead");
            boolean alive = var.equals(key + "_alive") || var.equals(key + "_lebt");
            if (death || alive) {
                if (death == truth) {
                    state.add("dead:" + id);
                } else {
                    state.remove("dead:" + id);
                }
            }
        }
    }
}
