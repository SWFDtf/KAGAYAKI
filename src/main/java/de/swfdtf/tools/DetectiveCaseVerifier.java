package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Statischer Detektiv-Fall-Lösbarkeits-Prüfer ({@code #3060}, {@code DETECTIVE_BOARD}): analysiert den
 * Dialog- und Beweis-Graphen eines Detektiv-Projekts auf Sackgassen ({@value #CODE_DEAD_END}), fehlende
 * erreichbare Überführungs-Endings ({@value #CODE_NO_CONVICTION_ENDING}), fehlende Tatmotive
 * ({@value #CODE_MISSING_MOTIVE}) sowie unerreichbare Pflichtindizien ({@value #CODE_UNREACHABLE_MANDATORY_CLUE})
 * und optionale Indizien ({@value #CODE_UNREACHABLE_OPTIONAL_CLUE}).
 */
public final class DetectiveCaseVerifier {

    /** Diagnosecode für eine Sackgasse im Ermittlungs-Dialoggraphen. */
    public static final String CODE_DEAD_END = "CASE_DEADEND_001";
    /** Diagnosecode, wenn kein Lösungs- bzw. Überführungs-Ending erreichbar ist. */
    public static final String CODE_NO_CONVICTION_ENDING = "CASE_DEADEND_002";
    /** Diagnosecode, wenn ein Verdächtiger/Täter ohne deklariertes Tatmotiv geführt wird. */
    public static final String CODE_MISSING_MOTIVE = "CASE_DEADEND_003";
    /** Diagnosecode, wenn ein Pflichtindiz durch keinen Dialogpfad erreichbar ist. */
    public static final String CODE_UNREACHABLE_MANDATORY_CLUE = "CASE_DEADEND_004";
    /** Diagnosecode für ein unerreichbares optionales Indiz. */
    public static final String CODE_UNREACHABLE_OPTIONAL_CLUE = "CASE_DEADEND_005";

    private static final Pattern PRESENT_EVIDENCE_PATTERN = Pattern.compile(
            "presentEvidence\\s*\\(\\s*\"([^\"]+)\"\\s*,\\s*\"([^\"]+)\"\\s*\\)");
    private static final Pattern REQUIRED_CLUE_DIRECTIVE = Pattern.compile(
            "@required_clue\\s+([A-Za-z0-9_.-]+)");
    private static final Pattern CLUE_ID_PATTERN = Pattern.compile("\\b(clue\\d+)\\b");
    private static final Pattern CLUE_RANGE_PATTERN = Pattern.compile("\\bclue(\\d+)\\s*(?:bis|to|-)\\s*clue(\\d+)\\b",
            Pattern.CASE_INSENSITIVE);
    private static final Pattern SCREEN_JUMP_PATTERN = Pattern.compile(
            "\\b(?:Jump|Call)\\(\\s*\"([^\"]+)\"\\s*\\)");

    /** Schweregrad einer Fall-Diagnose. */
    public enum Severity {
        /** Blockierender Lösbarkeitsfehler. */
        ERROR,
        /** Hinweis oder nicht-blockierender Befund. */
        WARNING
    }

    /**
     * Einzelne Diagnose des Fall-Prüfers.
     *
     * @param code       stabiler Diagnosecode (z. B. {@value #CODE_UNREACHABLE_MANDATORY_CLUE})
     * @param severity   Schweregrad
     * @param subject    betroffener Knoten, Verdächtiger oder Indiz-ID
     * @param message    verständliche Beschreibung
     * @param sourceFile zugehörige Quelldatei (leer, falls modellbasiert)
     * @param lineNumber 1-basierte Zeilennummer ({@code 0}, falls unbekannt)
     */
    public record Diagnostic(
            String code,
            Severity severity,
            String subject,
            String message,
            String sourceFile,
            int lineNumber
    ) {
        /** Prüft Pflichtfelder. */
        public Diagnostic {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(severity, "severity");
            subject = subject == null ? "" : subject;
            message = message == null ? "" : message;
            sourceFile = sourceFile == null ? "" : sourceFile;
        }
    }

    /**
     * Beschreibung eines Indizes im Beweis-Graphen.
     *
     * @param id             eindeutige Indiz-ID
     * @param mandatory      {@code true} für Pflichtindizien (erforderlich zur Lösung)
     * @param grantedAtNodes Dialog-Knoten/Labels, in denen das Indiz gefunden wird
     */
    public record ClueSpec(String id, boolean mandatory, Set<String> grantedAtNodes) {
        /** Prüft ID und kopiert Knotenmenge. */
        public ClueSpec {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Indiz-ID darf nicht leer sein");
            }
            grantedAtNodes = Set.copyOf(Objects.requireNonNull(grantedAtNodes, "grantedAtNodes"));
        }
    }

    /**
     * Beschreibung eines Verdächtigen inklusive Tatmotiv.
     *
     * @param id      Verdächtigen-ID
     * @param culprit {@code true}, wenn diese Person der Täter des Falls ist
     * @param motive  hinterlegtes Tatmotiv (leer/{@code null} löst {@value #CODE_MISSING_MOTIVE} aus)
     */
    public record SuspectSpec(String id, boolean culprit, String motive) {
        /** Prüft ID. */
        public SuspectSpec {
            if (id == null || id.isBlank()) {
                throw new IllegalArgumentException("Verdächtigen-ID darf nicht leer sein");
            }
            motive = motive == null ? "" : motive.trim();
        }
    }

    /**
     * Statischer Beweis- und Dialog-Graph eines Detektiv-Falls.
     *
     * @param entryNode   Startknoten (z. B. {@code "start"})
     * @param edges       gerichtete Dialogkanten je Knoten
     * @param endingNodes gültige Abschlussknoten (z. B. {@code "ending_conviction"})
     * @param clues       alle deklarierten Indizien
     * @param suspects    alle deklarierten Verdächtigen mit Tatmotiv
     */
    public record CaseGraph(
            String entryNode,
            Map<String, Set<String>> edges,
            Set<String> endingNodes,
            List<ClueSpec> clues,
            List<SuspectSpec> suspects
    ) {
        /** Kopiert alle Sammlungen unveränderlich. */
        public CaseGraph {
            if (entryNode == null || entryNode.isBlank()) {
                throw new IllegalArgumentException("entryNode darf nicht leer sein");
            }
            Map<String, Set<String>> copy = new LinkedHashMap<>();
            for (Map.Entry<String, Set<String>> e : Objects.requireNonNull(edges, "edges").entrySet()) {
                copy.put(e.getKey(), Set.copyOf(e.getValue()));
            }
            edges = Map.copyOf(copy);
            endingNodes = Set.copyOf(Objects.requireNonNull(endingNodes, "endingNodes"));
            clues = List.copyOf(Objects.requireNonNull(clues, "clues"));
            suspects = List.copyOf(Objects.requireNonNull(suspects, "suspects"));
        }
    }

    /**
     * Gesamtergebnis der statischen Fallprüfung.
     *
     * @param reachableNodes über Dialogpfade ab dem Einstiegspunkt erreichbare Knoten
     * @param diagnostics    erkannte Diagnosen
     */
    public record VerificationReport(Set<String> reachableNodes, List<Diagnostic> diagnostics) {
        /** Kopiert Sammlungen unveränderlich. */
        public VerificationReport {
            reachableNodes = Set.copyOf(reachableNodes);
            diagnostics = List.copyOf(diagnostics);
        }

        /**
         * Gibt an, ob der Fall lösbar ist (keine Fehlerdiagnosen).
         *
         * @return {@code true} ohne {@link Severity#ERROR}
         */
        public boolean solvable() {
            return diagnostics.stream().noneMatch(d -> d.severity() == Severity.ERROR);
        }

        /**
         * Prüft, ob ein bestimmter Diagnosecode gemeldet wurde.
         *
         * @param code Diagnosecode (z. B. {@value #CODE_UNREACHABLE_MANDATORY_CLUE})
         * @return {@code true}, wenn vorhanden
         */
        public boolean hasCode(String code) {
            return diagnostics.stream().anyMatch(d -> d.code().equals(code));
        }

        /**
         * Zählt alle Fehlerdiagnosen.
         *
         * @return Anzahl {@link Severity#ERROR}
         */
        public long errorCount() {
            return diagnostics.stream().filter(d -> d.severity() == Severity.ERROR).count();
        }
    }

    private DetectiveCaseVerifier() {
    }

    /**
     * Scannt und prüft ein {@code DETECTIVE_BOARD}-Projektverzeichnis statisch auf Lösbarkeit.
     *
     * @param projectDir Projektwurzel mit {@code project.vjava.json} und {@code .vjava}-Skripten
     * @return Prüfbericht
     */
    public static VerificationReport verify(Path projectDir) {
        Objects.requireNonNull(projectDir, "projectDir");
        VJavaAst.ProjectAst ast = ProjectScanner.scan(projectDir.toAbsolutePath().normalize());
        return verify(ast);
    }

    /**
     * Prüft einen gescannten {@link VJavaAst.ProjectAst} statisch auf Sackgassen, unerreichbare Indizien und
     * fehlende Tatmotive.
     *
     * @param project Projekt-AST
     * @return Prüfbericht
     */
    public static VerificationReport verify(VJavaAst.ProjectAst project) {
        Objects.requireNonNull(project, "project");
        String entry = project.descriptor() != null
                && project.descriptor().getEntryLabel() != null
                && !project.descriptor().getEntryLabel().isBlank()
                ? project.descriptor().getEntryLabel()
                : "start";

        Map<String, Set<String>> dialogEdges = new LinkedHashMap<>();
        Set<String> endingNodes = new LinkedHashSet<>();
        Map<String, Set<String>> clueGrantNodes = new LinkedHashMap<>();
        Set<String> mandatoryClues = new LinkedHashSet<>();
        Set<String> referencedSuspects = new LinkedHashSet<>();
        Map<String, VJavaAst.LabelNode> labels = project.labels();

        for (VJavaAst.LabelNode label : labels.values()) {
            Set<String> out = dialogEdges.computeIfAbsent(label.name(), k -> new LinkedHashSet<>());
            boolean hasReturn = collectLabelMetadata(
                    label.name(), label.statements(), out, clueGrantNodes, mandatoryClues, referencedSuspects);
            if (hasReturn || label.name().toLowerCase(Locale.ROOT).startsWith("ending")) {
                endingNodes.add(label.name());
            }
        }

        // Auch Screen-Hotspot-Sprünge berücksichtigen, sofern kein Dialogpfad-Bruch getestet wird:
        // Hotspots im Screen gelten nur als erreichbar, wenn der jeweilige Dialog-Hub selbst auf sie verweist
        // oder das Label direkt aus einem erreichbaren Dialoglabel angesprungen wird.
        // Zusätzliche Pflichtindizien aus default-Variablen oder Top-Level-Java-Blöcken auslesen.
        String declaredMotive = "";
        String declaredCulprit = "";
        for (VJavaAst.SetVarStatement defVar : project.defaultVariables()) {
            String name = defVar.varName().toLowerCase(Locale.ROOT);
            String expr = stripQuotes(defVar.expression());
            if ("culprit_motive".equals(name) || "motive".equals(name) || "tatmotiv".equals(name)) {
                declaredMotive = expr;
            } else if ("culprit".equals(name) || "accused".equals(name)) {
                if (!expr.isBlank()) {
                    declaredCulprit = expr;
                }
            } else if ("required_clues".equals(name) && !expr.isBlank()) {
                for (String token : expr.split(",")) {
                    String trimmed = token.trim();
                    if (!trimmed.isEmpty()) {
                        mandatoryClues.add(trimmed);
                    }
                }
            }
        }

        // Falls Screen-Definitionen selbst Sprungziele angeben, die sonst nicht über Menüs erreichbar sind,
        // bleiben Dialogpfad-Analysen strikt auf dem Dialog-Graph (start -> labels).
        Set<String> allClues = new LinkedHashSet<>(clueGrantNodes.keySet());
        allClues.addAll(mandatoryClues);

        List<ClueSpec> clueSpecs = new ArrayList<>();
        for (String clueId : allClues) {
            Set<String> grantNodes = clueGrantNodes.getOrDefault(clueId, Set.of());
            clueSpecs.add(new ClueSpec(clueId, mandatoryClues.contains(clueId), grantNodes));
        }

        // Tatmotiv-Prüfung: mindestens für den Täter (aus presentEvidence / default / ending_conviction)
        if (declaredCulprit.isBlank() && !referencedSuspects.isEmpty()) {
            declaredCulprit = referencedSuspects.iterator().next();
        }
        List<SuspectSpec> suspects = new ArrayList<>();
        if (!declaredCulprit.isBlank()) {
            suspects.add(new SuspectSpec(declaredCulprit, true, declaredMotive));
        }

        CaseGraph graph = new CaseGraph(entry, dialogEdges, endingNodes, clueSpecs, suspects);
        return verify(graph, labels);
    }

    /**
     * Prüft einen explizit aufgebauten {@link CaseGraph} statisch auf Sackgassen, fehlende Endings,
     * fehlende Tatmotive und unerreichbare Pflichtindizien ({@value #CODE_UNREACHABLE_MANDATORY_CLUE}).
     *
     * @param graph Fall-Graph
     * @return Prüfbericht
     */
    public static VerificationReport verify(CaseGraph graph) {
        return verify(graph, Map.of());
    }

    private static VerificationReport verify(CaseGraph graph, Map<String, VJavaAst.LabelNode> labels) {
        Objects.requireNonNull(graph, "graph");
        Set<String> reachable = computeReachable(graph.entryNode(), graph.edges());
        List<Diagnostic> diagnostics = new ArrayList<>();

        // 1. Sackgassen: erreichbare Knoten ohne ausgehende Kante und ohne Ending-Status
        for (String node : reachable) {
            Set<String> outgoing = graph.edges().getOrDefault(node, Set.of());
            if (outgoing.isEmpty() && !graph.endingNodes().contains(node)) {
                VJavaAst.LabelNode lbl = labels.get(node);
                diagnostics.add(new Diagnostic(
                        CODE_DEAD_END,
                        Severity.ERROR,
                        node,
                        "Sackgasse: Knoten '" + node + "' hat keinen Ausgang und ist kein gültiges Ende.",
                        lbl != null ? lbl.sourceFile() : "",
                        lbl != null ? lbl.lineNumber() : 0));
            }
        }

        // 2. Erreichbares Überführungs-/Lösungs-Ending
        boolean endingReachable = false;
        for (String ending : graph.endingNodes()) {
            if (reachable.contains(ending)) {
                endingReachable = true;
                break;
            }
        }
        if (!endingReachable) {
            diagnostics.add(new Diagnostic(
                    CODE_NO_CONVICTION_ENDING,
                    Severity.ERROR,
                    graph.entryNode(),
                    "Kein Lösungs- oder Überführungs-Ending ab '" + graph.entryNode() + "' erreichbar.",
                    "",
                    0));
        }

        // 3. Tatmotive für Täter/Verdächtige
        for (SuspectSpec suspect : graph.suspects()) {
            if (suspect.culprit() && suspect.motive().isBlank()) {
                diagnostics.add(new Diagnostic(
                        CODE_MISSING_MOTIVE,
                        Severity.ERROR,
                        suspect.id(),
                        "Fehlendes Tatmotiv für Täter '" + suspect.id() + "'.",
                        "",
                        0));
            }
        }

        // 4. Indizien-Erreichbarkeit über Dialogpfade
        for (ClueSpec clue : graph.clues()) {
            boolean clueReachable = false;
            for (String grantNode : clue.grantedAtNodes()) {
                if (reachable.contains(grantNode)) {
                    clueReachable = true;
                    break;
                }
            }
            if (!clueReachable) {
                if (clue.mandatory()) {
                    diagnostics.add(new Diagnostic(
                            CODE_UNREACHABLE_MANDATORY_CLUE,
                            Severity.ERROR,
                            clue.id(),
                            "Pflichtindiz '" + clue.id() + "' ist durch keinen Dialogpfad ab '"
                                    + graph.entryNode() + "' erreichbar.",
                            "",
                            0));
                } else {
                    diagnostics.add(new Diagnostic(
                            CODE_UNREACHABLE_OPTIONAL_CLUE,
                            Severity.WARNING,
                            clue.id(),
                            "Optionales Indiz '" + clue.id() + "' ist durch keinen Dialogpfad erreichbar.",
                            "",
                            0));
                }
            }
        }

        return new VerificationReport(reachable, diagnostics);
    }

    /**
     * Hilfsfunktion für Screen-Hotspots: extrahiert {@code Jump("...")}-Ziele aus einem Screen-AST.
     *
     * @param screen Screen-Definition
     * @return gefundene Sprungziele
     */
    public static Set<String> extractScreenJumpTargets(VJavaAst.ScreenDef screen) {
        Objects.requireNonNull(screen, "screen");
        Set<String> targets = new LinkedHashSet<>();
        collectScreenTargets(screen.items(), targets);
        return Set.copyOf(targets);
    }

    private static void collectScreenTargets(List<VJavaAst.ScreenItem> items, Set<String> targets) {
        for (VJavaAst.ScreenItem item : items) {
            String action = item.properties().get("action");
            if (action != null) {
                Matcher matcher = SCREEN_JUMP_PATTERN.matcher(action);
                while (matcher.find()) {
                    targets.add(matcher.group(1));
                }
            }
            collectScreenTargets(item.children(), targets);
        }
    }

    private static Set<String> computeReachable(String entry, Map<String, Set<String>> edges) {
        Set<String> visited = new LinkedHashSet<>();
        if (!edges.containsKey(entry)) {
            return visited;
        }
        Deque<String> queue = new ArrayDeque<>();
        visited.add(entry);
        queue.add(entry);
        while (!queue.isEmpty()) {
            String cur = queue.poll();
            for (String next : edges.getOrDefault(cur, Set.of())) {
                if (edges.containsKey(next) && visited.add(next)) {
                    queue.add(next);
                }
            }
        }
        return visited;
    }

    private static boolean collectLabelMetadata(
            String labelName,
            List<VJavaAst.Statement> statements,
            Set<String> outgoing,
            Map<String, Set<String>> clueGrantNodes,
            Set<String> mandatoryClues,
            Set<String> referencedSuspects
    ) {
        boolean hasReturn = false;
        for (VJavaAst.Statement st : statements) {
            switch (st) {
                case VJavaAst.JumpStatement jump -> {
                    if (!jump.isExpression()) {
                        outgoing.add(jump.targetLabel());
                    }
                }
                case VJavaAst.CallStatement call -> outgoing.add(call.targetLabel());
                case VJavaAst.ReturnStatement ignored -> hasReturn = true;
                case VJavaAst.MenuStatement menu -> {
                    for (VJavaAst.MenuChoice choice : menu.choices()) {
                        if (choice.inlineJumpTarget() != null) {
                            outgoing.add(choice.inlineJumpTarget());
                        }
                        hasReturn |= collectLabelMetadata(labelName, choice.body(), outgoing,
                                clueGrantNodes, mandatoryClues, referencedSuspects);
                    }
                    if (menu.timeoutJumpLabel() != null) {
                        outgoing.add(menu.timeoutJumpLabel());
                    }
                }
                case VJavaAst.IfStatement ifStmt -> {
                    for (VJavaAst.IfBranch branch : ifStmt.branches()) {
                        hasReturn |= collectLabelMetadata(labelName, branch.body(), outgoing,
                                clueGrantNodes, mandatoryClues, referencedSuspects);
                    }
                }
                case VJavaAst.MatchStatement match -> {
                    for (VJavaAst.MatchCase c : match.cases()) {
                        hasReturn |= collectLabelMetadata(labelName, c.body(), outgoing,
                                clueGrantNodes, mandatoryClues, referencedSuspects);
                    }
                    if (match.defaultBody() != null) {
                        hasReturn |= collectLabelMetadata(labelName, match.defaultBody(), outgoing,
                                clueGrantNodes, mandatoryClues, referencedSuspects);
                    }
                }
                case VJavaAst.WhileStatement loop ->
                    hasReturn |= collectLabelMetadata(labelName, loop.body(), outgoing,
                            clueGrantNodes, mandatoryClues, referencedSuspects);
                case VJavaAst.RepeatStatement loop ->
                    hasReturn |= collectLabelMetadata(labelName, loop.body(), outgoing,
                            clueGrantNodes, mandatoryClues, referencedSuspects);
                case VJavaAst.ParallelStatement parallel ->
                    hasReturn |= collectLabelMetadata(labelName, parallel.statements(), outgoing,
                            clueGrantNodes, mandatoryClues, referencedSuspects);
                case VJavaAst.RandomStatement random -> {
                    for (VJavaAst.RandomBranch branch : random.branches()) {
                        hasReturn |= collectLabelMetadata(labelName, branch.body(), outgoing,
                                clueGrantNodes, mandatoryClues, referencedSuspects);
                    }
                }
                case VJavaAst.SayStatement say -> extractClueGrantsFromText(labelName, say.text(), clueGrantNodes);
                case VJavaAst.SetVarStatement setVar -> {
                    String var = setVar.varName().toLowerCase(Locale.ROOT);
                    if (var.startsWith("has_clue") || var.startsWith("clue_")) {
                        clueGrantNodes.computeIfAbsent(var.replace("has_", ""), k -> new LinkedHashSet<>())
                                .add(labelName);
                    }
                    if ("accused".equals(var)) {
                        String val = stripQuotes(setVar.expression());
                        if (!val.isBlank()) {
                            referencedSuspects.add(val);
                        }
                    }
                }
                case VJavaAst.JavaBlockStatement javaBlock -> {
                    String code = javaBlock.block().code();
                    Matcher m = PRESENT_EVIDENCE_PATTERN.matcher(code);
                    while (m.find()) {
                        referencedSuspects.add(m.group(1));
                        mandatoryClues.add(m.group(2));
                    }
                    Matcher req = REQUIRED_CLUE_DIRECTIVE.matcher(code);
                    while (req.find()) {
                        mandatoryClues.add(req.group(1));
                    }
                }
                case VJavaAst.OnInteractStatement ev -> outgoing.add(ev.targetLabel());
                case VJavaAst.OnCollideStatement ev -> outgoing.add(ev.targetLabel());
                case VJavaAst.OnOverlapStatement ev -> outgoing.add(ev.targetLabel());
                case VJavaAst.TriggerZoneStatement ev -> outgoing.add(ev.targetLabel());
                case VJavaAst.AfterTimerStatement ev -> outgoing.add(ev.targetLabel());
                case VJavaAst.OnTweenEndStatement ev -> outgoing.add(ev.targetLabel());
                case VJavaAst.OnEventStatement ev -> outgoing.add(ev.targetLabel());
                case VJavaAst.SpawnCutsceneStatement ev -> outgoing.add(ev.targetLabel());
                default -> {
                }
            }
        }
        return hasReturn;
    }

    private static void extractClueGrantsFromText(
            String labelName,
            String text,
            Map<String, Set<String>> clueGrantNodes
    ) {
        if (text == null || text.isBlank()) {
            return;
        }
        Matcher range = CLUE_RANGE_PATTERN.matcher(text);
        while (range.find()) {
            int from = Integer.parseInt(range.group(1));
            int to = Integer.parseInt(range.group(2));
            if (from <= to && to - from <= 100) {
                for (int i = from; i <= to; i++) {
                    clueGrantNodes.computeIfAbsent("clue" + i, k -> new LinkedHashSet<>()).add(labelName);
                }
            }
        }
        Matcher single = CLUE_ID_PATTERN.matcher(text);
        while (single.find()) {
            clueGrantNodes.computeIfAbsent(single.group(1), k -> new LinkedHashSet<>()).add(labelName);
        }
    }

    private static String stripQuotes(String expr) {
        if (expr == null) {
            return "";
        }
        String trimmed = expr.trim();
        if (trimmed.length() >= 2 && trimmed.startsWith("\"") && trimmed.endsWith("\"")) {
            return trimmed.substring(1, trimmed.length() - 1).trim();
        }
        return trimmed;
    }
}
