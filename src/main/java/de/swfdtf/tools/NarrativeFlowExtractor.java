package de.swfdtf.tools;

import de.swfdtf.parser.VJavaAst;

import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.SortedSet;
import java.util.TreeMap;
import java.util.TreeSet;

/**
 * Extrahiert den Story-Flussgraphen eines Skripts aus dessen KIR-Senkung ({@link IrLowering#lowerScript}).
 *
 * <p>Knoten sind Labels, die vom Einstiegslabel aus erreichbar sind. Eine Kante {@code A -> B} entsteht, wenn in
 * Label {@code A} ein Sprung nach Label {@code B} liegt. Eine Kante hat die Art {@link EdgeKind#MENU}, wenn der
 * Sprung von einer Auswahlzeile eines {@code menu} stammt, sonst {@link EdgeKind#JUMP}.
 *
 * <p>Die Zuordnung von KIR-Blöcken zu Labels folgt den Quellankern: Ein Block gehört dem Label, dessen Zeilenbereich
 * seine erste Anweisung enthält. Sprünge innerhalb desselben Labels sind keine Kanten des Graphen. Sprünge aus
 * {@code if}-Zweigen werden über den Sprung im Zweig erfasst. Menüoptionen in verschachtelten Blöcken werden als
 * {@link EdgeKind#JUMP} geführt.
 */
public final class NarrativeFlowExtractor {

    /** Art einer Kante. */
    public enum EdgeKind {
        /** Sprung über {@code jump} oder über den Abschluss eines Zweiges. */
        JUMP,
        /** Auswahl einer Menüoption, die zu einem anderen Label führt. */
        MENU
    }

    /**
     * Gerichtete Kante zwischen zwei Labels.
     *
     * @param from Quelllabel
     * @param to   Zielllabel
     * @param kind Art der Kante
     */
    public record Edge(String from, String to, EdgeKind kind) implements Comparable<Edge> {

        /**
         * Prüft, dass alle Felder gesetzt sind.
         *
         * @throws NullPointerException bei fehlenden Feldern
         */
        public Edge {
            Objects.requireNonNull(from, "from");
            Objects.requireNonNull(to, "to");
            Objects.requireNonNull(kind, "kind");
        }

        /**
         * Sortiert nach Quelle, Ziel und Art.
         *
         * @param other andere Kante
         * @return Vergleichsergebnis
         */
        @Override
        public int compareTo(Edge other) {
            int result = from.compareTo(other.from);
            if (result == 0) {
                result = to.compareTo(other.to);
            }
            if (result == 0) {
                result = kind.compareTo(other.kind);
            }
            return result;
        }
    }

    /**
     * Flussgraph eines Skripts.
     *
     * @param entry  Einstiegslabel
     * @param labels erreichbare Labels, sortiert
     * @param edges  Kanten, sortiert
     */
    public record FlowGraph(String entry, SortedSet<String> labels, SortedSet<Edge> edges) {

        /**
         * Kopiert die Mengen unveränderlich.
         *
         * @param entry  Einstiegslabel
         * @param labels Labels
         * @param edges  Kanten
         */
        public FlowGraph {
            Objects.requireNonNull(entry, "entry");
            labels = Collections.unmodifiableSortedSet(new TreeSet<>(labels));
            edges = Collections.unmodifiableSortedSet(new TreeSet<>(edges));
        }

        /**
         * Serialisiert den Graphen als deterministischen Text, der sich mit einer Referenz vergleichen lässt.
         *
         * <p>Format: Zeile {@code entry <label>}, je Label eine Zeile {@code label <label>}, je Kante eine Zeile
         * {@code edge <von> -> <nach> <jump|menu>}.
         *
         * @return Text mit abschließendem Zeilenumbruch
         */
        public String toText() {
            StringBuilder sb = new StringBuilder();
            sb.append("entry ").append(entry).append('\n');
            for (String label : labels) {
                sb.append("label ").append(label).append('\n');
            }
            for (Edge edge : edges) {
                sb.append("edge ").append(edge.from()).append(" -> ").append(edge.to()).append(' ')
                        .append(edge.kind().name().toLowerCase(Locale.ROOT)).append('\n');
            }
            return sb.toString();
        }
    }

    private NarrativeFlowExtractor() {
    }

    /**
     * Senkt das Skript ab dem Einstiegslabel und extrahiert den Flussgraphen.
     *
     * @param project    gescanntes Projekt
     * @param entryLabel Einstiegslabel
     * @return Flussgraph
     * @throws IrLowering.UnsupportedConstructException bei Konstrukten, die die KIR-Senkung nicht unterstützt
     */
    public static FlowGraph extract(VJavaAst.ProjectAst project, String entryLabel) {
        IrLowering.LoweredScript lowered = IrLowering.lowerScriptForFlow(project, entryLabel);
        KagayakiIr.Function main = lowered.module().function("main");
        LabelOwners owners = new LabelOwners(project);
        Set<String> menuLines = menuChoiceLines(project);
        Map<Integer, KagayakiIr.Block> blocks = new HashMap<>();
        for (KagayakiIr.Block block : main.blocks()) {
            blocks.put(block.id(), block);
        }
        SortedSet<String> labels = new TreeSet<>();
        SortedSet<Edge> edges = new TreeSet<>();
        for (KagayakiIr.Block block : main.blocks()) {
            String owner = owners.ownerOf(entryAnchor(block));
            if (owner != null) {
                labels.add(owner);
            }
            if (block.terminator() instanceof KagayakiIr.Jump jump) {
                addEdge(owners, blocks, menuLines, edges, jump.anchor(), jump.target());
            } else if (block.terminator() instanceof KagayakiIr.Branch branch) {
                addEdge(owners, blocks, menuLines, edges, branch.anchor(), branch.ifTrue());
                addEdge(owners, blocks, menuLines, edges, branch.anchor(), branch.ifFalse());
            }
        }
        return new FlowGraph(entryLabel, labels, edges);
    }

    private static void addEdge(LabelOwners owners, Map<Integer, KagayakiIr.Block> blocks, Set<String> menuLines,
                                SortedSet<Edge> edges, KagayakiIr.Anchor from, int targetBlock) {
        String source = owners.ownerOf(from);
        KagayakiIr.Block target = blocks.get(targetBlock);
        String destination = target == null ? null : owners.ownerOf(entryAnchor(target));
        if (source == null || destination == null || source.equals(destination)) {
            return;
        }
        boolean menu = from != null && menuLines.contains(key(from.file(), from.line()));
        edges.add(new Edge(source, destination, menu ? EdgeKind.MENU : EdgeKind.JUMP));
    }

    private static KagayakiIr.Anchor entryAnchor(KagayakiIr.Block block) {
        if (!block.instructions().isEmpty()) {
            return block.instructions().get(0).anchor();
        }
        return block.terminator().anchor();
    }

    private static Set<String> menuChoiceLines(VJavaAst.ProjectAst project) {
        Set<String> lines = new HashSet<>();
        for (VJavaAst.LabelNode label : project.labels().values()) {
            collectMenuChoiceLines(label.statements(), lines);
        }
        return lines;
    }

    private static void collectMenuChoiceLines(java.util.List<VJavaAst.Statement> statements, Set<String> lines) {
        for (VJavaAst.Statement statement : statements) {
            switch (statement) {
                case VJavaAst.MenuStatement menu -> {
                    for (VJavaAst.MenuChoice choice : menu.choices()) {
                        lines.add(key(choice.sourceFile(), choice.lineNumber()));
                        for (VJavaAst.Statement child : choice.body()) {
                            lines.add(key(child.sourceFile(), child.lineNumber()));
                        }
                        collectMenuChoiceLines(choice.body(), lines);
                    }
                }
                case VJavaAst.IfStatement ifStmt -> {
                    for (VJavaAst.IfBranch branch : ifStmt.branches()) {
                        collectMenuChoiceLines(branch.body(), lines);
                    }
                }
                case VJavaAst.WhileStatement whileStmt -> collectMenuChoiceLines(whileStmt.body(), lines);
                case VJavaAst.RepeatStatement repeatStmt -> collectMenuChoiceLines(repeatStmt.body(), lines);
                case VJavaAst.ParallelStatement parallelStmt ->
                        collectMenuChoiceLines(parallelStmt.statements(), lines);
                case VJavaAst.MatchStatement matchStmt -> {
                    for (VJavaAst.MatchCase mc : matchStmt.cases()) {
                        collectMenuChoiceLines(mc.body(), lines);
                    }
                    if (matchStmt.defaultBody() != null) {
                        collectMenuChoiceLines(matchStmt.defaultBody(), lines);
                    }
                }
                case VJavaAst.RandomStatement rndStmt -> {
                    for (VJavaAst.RandomBranch rb : rndStmt.branches()) {
                        collectMenuChoiceLines(rb.body(), lines);
                    }
                }
                default -> {
                    // Keine verschachtelten Menü-Auswahlen.
                }
            }
        }
    }

    private static String key(String file, int line) {
        return file + ":" + line;
    }

    /** Ordnet Quellpositionen dem Label zu, dessen Zeilenbereich sie enthält. */
    private static final class LabelOwners {

        private final Map<String, TreeMap<Integer, String>> byFile = new HashMap<>();

        LabelOwners(VJavaAst.ProjectAst project) {
            for (VJavaAst.LabelNode label : project.labels().values()) {
                byFile.computeIfAbsent(label.sourceFile(), f -> new TreeMap<>())
                        .put(label.lineNumber(), label.name());
            }
        }

        String ownerOf(KagayakiIr.Anchor anchor) {
            if (anchor == null) {
                return null;
            }
            TreeMap<Integer, String> lines = byFile.get(anchor.file());
            if (lines == null) {
                return null;
            }
            Map.Entry<Integer, String> owner = lines.floorEntry(anchor.line());
            return owner == null ? null : owner.getValue();
        }
    }
}
