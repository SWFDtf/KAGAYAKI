package de.swfdtf.narrative;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.stream.Stream;

/**
 * Leitet den {@link StoryGraph} ({@code #4222}) aus geparsten {@code .vjava}-Skripten ab.
 *
 * <p>Abbildung: jedes {@code label} wird ein {@link SceneNode} ({@code label:<name>}); {@code jump}/{@code call}
 * werden {@link ChoiceEdge.Kind#JUMP}/{@link ChoiceEdge.Kind#CALL}-Kanten; jede Menüoption wird eine
 * {@link ChoiceEdge.Kind#CHOICE}-Kante mit ihrer Bedingung; {@code if}/{@code elif}/{@code else} und
 * {@code match}-Fälle werden {@link ChoiceEdge.Kind#BRANCH}-Kanten mit {@link ConditionGuard}; ein Menü-Timeout wird
 * eine {@link ChoiceEdge.Kind#TIMEOUT}-Kante mit Text {@code timeout(ms)}. Rümpfe von Optionen/Zweigen sind eigene
 * Unter-Szenen ({@code choice:…}, {@code branch:…}), deren durchfallende Enden per {@link ChoiceEdge.Kind#MERGE} in
 * einen {@link MergeJoinNode} laufen. Endet ein Label ohne {@code jump}/{@code return}, fällt es per
 * {@link ChoiceEdge.Kind#FALLTHROUGH} ins nächste Label derselben Datei. Ziele ohne Label-Definition werden als
 * {@link SceneNode} ohne Quelldatei aufgenommen; dynamische Sprünge ({@code jump expression}) werden ausgelassen.</p>
 */
public final class StoryFlowchartExtractor {

    private final StoryGraph.Builder builder = StoryGraph.builder();
    private final List<String[]> pendingTargets = new ArrayList<>();

    private StoryFlowchartExtractor() {
    }

    /**
     * Parst alle {@code .vjava}-Dateien unterhalb eines Projektverzeichnisses (ohne die von {@link ProjectScanner}
     * übersprungenen Ordner) und leitet den Graphen ab.
     *
     * @param projectRoot Projektwurzel
     * @return Story-Graph
     * @throws UncheckedIOException bei Lesefehlern
     */
    public static StoryGraph fromDirectory(Path projectRoot) {
        Objects.requireNonNull(projectRoot, "projectRoot");
        try (Stream<Path> walk = Files.walk(projectRoot)) {
            List<Path> files = walk
                    .filter(p -> p.toString().endsWith(".vjava") && Files.isRegularFile(p))
                    .filter(p -> {
                        for (Path part : projectRoot.relativize(p)) {
                            if (ProjectScanner.SKIPPED_DIRECTORIES.contains(part.toString())) {
                                return false;
                            }
                        }
                        return true;
                    })
                    .sorted(Comparator.comparing(p -> projectRoot.relativize(p).toString().replace('\\', '/')))
                    .toList();
            List<VJavaAst.ScriptFileAst> scripts = new ArrayList<>();
            for (Path file : files) {
                scripts.add(VJavaParser.parse(file));
            }
            return fromScripts(scripts);
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /**
     * Leitet den Graphen aus bereits geparsten Skripten ab.
     *
     * @param scripts geparste Skriptdateien
     * @return Story-Graph
     */
    public static StoryGraph fromScripts(List<VJavaAst.ScriptFileAst> scripts) {
        StoryFlowchartExtractor extractor = new StoryFlowchartExtractor();
        for (VJavaAst.ScriptFileAst script : scripts) {
            for (VJavaAst.LabelNode label : script.labels()) {
                String key = labelKey(label.name());
                if (!extractor.builder.hasNode(key)) {
                    extractor.builder.scene(key, label.name(), label.sourceFile(), label.lineNumber());
                }
            }
        }
        for (VJavaAst.ScriptFileAst script : scripts) {
            List<VJavaAst.LabelNode> labels = script.labels();
            for (int i = 0; i < labels.size(); i++) {
                VJavaAst.LabelNode label = labels.get(i);
                String end = extractor.walk(label.name(), labelKey(label.name()), label.statements());
                if (end != null && i + 1 < labels.size()) {
                    extractor.builder.edge(end, labelKey(labels.get(i + 1).name()),
                            ChoiceEdge.Kind.FALLTHROUGH, null, null, labels.get(i + 1).lineNumber());
                }
            }
        }
        for (String[] target : extractor.pendingTargets) {
            if (!extractor.builder.hasNode(target[0])) {
                extractor.builder.scene(target[0], target[1], null, 0);
            }
        }
        return extractor.builder.build();
    }

    /**
     * Bildet den Schlüssel eines Label-Knotens.
     *
     * @param label Labelname
     * @return Schlüssel {@code label:<name>}
     */
    public static String labelKey(String label) {
        return "label:" + label;
    }

    /** Läuft durch eine Anweisungsfolge; liefert den Knoten am Ende oder {@code null}, wenn der Fluss endet. */
    private String walk(String owner, String start, List<VJavaAst.Statement> statements) {
        String cur = start;
        for (VJavaAst.Statement st : statements) {
            if (cur == null) {
                return null;
            }
            cur = step(owner, cur, st);
        }
        return cur;
    }

    private String step(String owner, String cur, VJavaAst.Statement st) {
        switch (st) {
            case VJavaAst.JumpStatement j -> {
                if (!j.isExpression()) {
                    edgeToLabel(cur, j.targetLabel(), ChoiceEdge.Kind.JUMP, null, null, j.lineNumber());
                }
                return null;
            }
            case VJavaAst.ReturnStatement ignored -> {
                return null;
            }
            case VJavaAst.CallStatement c -> {
                edgeToLabel(cur, c.targetLabel(), ChoiceEdge.Kind.CALL, null, null, c.lineNumber());
                return cur;
            }
            case VJavaAst.MenuStatement m -> {
                return menu(owner, cur, m);
            }
            case VJavaAst.IfStatement f -> {
                String merge = unique("merge:" + owner + ":" + f.lineNumber());
                builder.merge(merge, owner);
                boolean hasElse = false;
                for (int i = 0; i < f.branches().size(); i++) {
                    VJavaAst.IfBranch b = f.branches().get(i);
                    ConditionGuard guard = b.conditionExpr() == null ? null : ConditionGuard.parse(b.conditionExpr());
                    hasElse |= guard == null;
                    branch(owner, cur, merge, "branch:" + owner + ":" + f.lineNumber() + ":" + i,
                            ChoiceEdge.Kind.BRANCH, guard == null ? "else" : null, guard, f.lineNumber(), b.body());
                }
                if (!hasElse) {
                    builder.edge(cur, merge, ChoiceEdge.Kind.BRANCH, "else", null, f.lineNumber());
                }
                return merge;
            }
            case VJavaAst.MatchStatement m -> {
                String merge = unique("merge:" + owner + ":" + m.lineNumber());
                builder.merge(merge, owner);
                for (int i = 0; i < m.cases().size(); i++) {
                    VJavaAst.MatchCase c = m.cases().get(i);
                    ConditionGuard guard = ConditionGuard.parse(
                            "(" + m.subjectExpr() + ") == (" + c.patternExpr() + ")");
                    branch(owner, cur, merge, "branch:" + owner + ":" + m.lineNumber() + ":" + i,
                            ChoiceEdge.Kind.BRANCH, null, guard, c.lineNumber(), c.body());
                }
                if (m.defaultBody() != null) {
                    branch(owner, cur, merge, "branch:" + owner + ":" + m.lineNumber() + ":default",
                            ChoiceEdge.Kind.BRANCH, "default", null, m.lineNumber(), m.defaultBody());
                } else {
                    builder.edge(cur, merge, ChoiceEdge.Kind.BRANCH, "default", null, m.lineNumber());
                }
                return merge;
            }
            case VJavaAst.WhileStatement w -> {
                walk(owner, cur, w.body());
                return cur;
            }
            case VJavaAst.RepeatStatement r -> {
                walk(owner, cur, r.body());
                return cur;
            }
            case VJavaAst.ParallelStatement p -> {
                walk(owner, cur, p.statements());
                return cur;
            }
            case VJavaAst.RandomStatement r -> {
                for (VJavaAst.RandomBranch b : r.branches()) {
                    walk(owner, cur, b.body());
                }
                return cur;
            }
            default -> {
                String target = eventTarget(st);
                if (target != null) {
                    edgeToLabel(cur, target, ChoiceEdge.Kind.EVENT, eventText(st), null, st.lineNumber());
                }
                return cur;
            }
        }
    }

    private String menu(String owner, String cur, VJavaAst.MenuStatement m) {
        String merge = unique("merge:" + owner + ":" + m.lineNumber());
        builder.merge(merge, owner);
        boolean anyFallsThrough = false;
        for (int i = 0; i < m.choices().size(); i++) {
            VJavaAst.MenuChoice c = m.choices().get(i);
            ConditionGuard guard = c.conditionExpr() == null ? null : ConditionGuard.parse(c.conditionExpr());
            if (c.inlineJumpTarget() != null) {
                edgeToLabel(cur, c.inlineJumpTarget(), ChoiceEdge.Kind.CHOICE, c.text(), guard, c.lineNumber());
            } else {
                anyFallsThrough |= branch(owner, cur, merge, "choice:" + owner + ":" + m.lineNumber() + ":" + i,
                        ChoiceEdge.Kind.CHOICE, c.text(), guard, c.lineNumber(), c.body());
            }
        }
        if (m.timeoutSeconds() != null && m.timeoutJumpLabel() != null) {
            long ms = Math.round(m.timeoutSeconds() * 1000.0);
            edgeToLabel(cur, m.timeoutJumpLabel(), ChoiceEdge.Kind.TIMEOUT, "timeout(" + ms + ")", null,
                    m.lineNumber());
        }
        return anyFallsThrough ? merge : null;
    }

    private boolean branch(String owner, String cur, String merge, String key, ChoiceEdge.Kind kind, String text,
                           ConditionGuard guard, int line, List<VJavaAst.Statement> body) {
        String node = unique(key);
        builder.scene(node, owner, null, line);
        builder.edge(cur, node, kind, text, guard, line);
        String end = walk(owner, node, body);
        if (end != null) {
            builder.edge(end, merge, ChoiceEdge.Kind.MERGE, null, null, line);
            return true;
        }
        return false;
    }

    private String unique(String base) {
        String key = base;
        for (int n = 2; builder.hasNode(key); n++) {
            key = base + "#" + n;
        }
        return key;
    }

    private void edgeToLabel(String from, String label, ChoiceEdge.Kind kind, String text, ConditionGuard guard,
                             int line) {
        String key = labelKey(label);
        pendingTargets.add(new String[] {key, label});
        builder.edge(from, key, kind, text, guard, line);
    }

    private static String eventTarget(VJavaAst.Statement st) {
        return switch (st) {
            case VJavaAst.AfterTimerStatement s -> s.targetLabel();
            case VJavaAst.OnInteractStatement s -> s.targetLabel();
            case VJavaAst.OnCollideStatement s -> s.targetLabel();
            case VJavaAst.OnOverlapStatement s -> s.targetLabel();
            case VJavaAst.TriggerZoneStatement s -> s.targetLabel();
            case VJavaAst.OnTweenEndStatement s -> s.targetLabel();
            case VJavaAst.OnEventStatement s -> s.targetLabel();
            case VJavaAst.SpawnCutsceneStatement s -> s.targetLabel();
            default -> null;
        };
    }

    private static String eventText(VJavaAst.Statement st) {
        String simple = st.getClass().getSimpleName();
        return simple.endsWith("Statement") ? simple.substring(0, simple.length() - "Statement".length()) : simple;
    }
}
