package de.swfdtf.tools;

import de.swfdtf.narrative.SceneNode;
import de.swfdtf.narrative.StoryFlowchartExtractor;
import de.swfdtf.narrative.StoryGraph;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;
import java.util.stream.Stream;

/**
 * Erweiterbarer Narrative-Linter ({@code #4250}).
 *
 * <p>Ein Lauf parst alle {@code .vjava}-Dateien eines Projekts einmal und führt danach die registrierten
 * {@link Rule}s aus. Jede Regel liefert {@link Diagnostic}s mit Diagnosecode, Schweregrad und Fundstelle.
 * Der Lauf gilt als fehlgeschlagen, sobald eine Diagnose den Schweregrad {@link Severity#ERROR} hat.</p>
 *
 * <p>Registrierte Codes: {@code NAR001} (unerreichbare Szene), {@code NAR002} (Sackgasse), {@code NAR003}
 * (Zwangs-Loop ohne Ausgang), {@code NAR004_UNSAT_GUARD}, {@code NAR002_ORPHAN_FLAG} ({@code #4244}),
 * {@code NAR005_EMPTY_CHOICE} und {@code NAR006_UNKNOWN_SPEAKER}. Weitere Codes bis {@code NAR020} entstehen
 * durch zusätzliche {@link Rule}s, ohne Leerregeln zu erfinden.</p>
 */
public final class NarrativeLinter {

    /** Diagnosecode für eine leere Auswahlmöglichkeit. */
    public static final String CODE_EMPTY_CHOICE = "NAR005_EMPTY_CHOICE";
    /** Diagnosecode für einen Sprecher, der in keiner Figurendefinition vorkommt. */
    public static final String CODE_UNKNOWN_SPEAKER = "NAR006_UNKNOWN_SPEAKER";

    private static final String ENTRY_LABEL = "start";

    /** Schweregrad einer Diagnose. */
    public enum Severity {
        /** Fehler: lässt {@code checkNarrative} scheitern. */
        ERROR,
        /** Warnung: wird gemeldet, bricht den Lauf aber nicht ab. */
        WARNING,
        /** Hinweis. */
        INFO
    }

    /**
     * Eine Diagnose mit Fundstelle.
     *
     * @param code       Diagnosecode, z. B. {@code NAR003}
     * @param severity   Schweregrad
     * @param sourceFile Quelldatei (leer, wenn nicht zuordenbar)
     * @param lineNumber 1-basierte Zeile (0, wenn nicht zuordenbar)
     * @param message    menschenlesbare Beschreibung
     */
    public record Diagnostic(String code, Severity severity, String sourceFile, int lineNumber, String message) {
        /** Prüft die Komponenten. */
        public Diagnostic {
            Objects.requireNonNull(code, "code");
            Objects.requireNonNull(severity, "severity");
            Objects.requireNonNull(message, "message");
            sourceFile = sourceFile != null ? sourceFile : "";
        }
    }

    /**
     * Eingabe einer Regel: Projekt, geparste Skripte, Story-Graph und Einstiegsschlüssel.
     *
     * @param projectRoot Projektwurzel
     * @param scripts     geparste Skripte
     * @param graph       aus den Skripten abgeleiteter Story-Graph
     * @param entryKey    Schlüssel des Einstiegslabels
     */
    public record Context(Path projectRoot, List<VJavaAst.ScriptFileAst> scripts, StoryGraph graph,
                          String entryKey) {
        /** Kopiert die Skriptliste defensiv. */
        public Context {
            scripts = List.copyOf(scripts);
        }
    }

    /** Eine Lint-Regel. */
    @FunctionalInterface
    public interface Rule {
        /**
         * Prüft den Kontext.
         *
         * @param context Eingabe der Regel
         * @return gefundene Diagnosen (leer, wenn keine)
         */
        List<Diagnostic> check(Context context);
    }

    /**
     * Ergebnis eines Laufs.
     *
     * @param diagnostics sortierte Diagnosen
     */
    public record Report(List<Diagnostic> diagnostics) {
        /** Kopiert die Diagnoseliste defensiv. */
        public Report {
            diagnostics = List.copyOf(diagnostics);
        }

        /**
         * Anzahl der Diagnosen mit dem Schweregrad.
         *
         * @param severity Schweregrad
         * @return Anzahl
         */
        public long count(Severity severity) {
            return diagnostics.stream().filter(d -> d.severity() == severity).count();
        }

        /**
         * Gibt an, ob mindestens ein Fehler vorliegt.
         *
         * @return {@code true} bei {@link Severity#ERROR}
         */
        public boolean hasErrors() {
            return count(Severity.ERROR) > 0;
        }

        /**
         * Zusammenfassung für Konsole und Gradle-Log.
         *
         * @return eine Zeile mit Zählern je Schweregrad
         */
        public String summary() {
            return "Narrative lint: errors=" + count(Severity.ERROR) + ", warnings=" + count(Severity.WARNING)
                    + ", infos=" + count(Severity.INFO);
        }
    }

    /** Nicht instanziierbar. */
    private NarrativeLinter() {
    }

    /**
     * Liefert die Standardregeln des Linters.
     *
     * @return unveränderliche Regelliste
     */
    public static List<Rule> defaultRules() {
        return List.of(
                NarrativeLinter::reachabilityRules,
                context -> StoryFlagDependencyAnalyzer.analyze(context.scripts()),
                NarrativeLinter::emptyChoiceRule,
                NarrativeLinter::unknownSpeakerRule);
    }

    /**
     * Lintet ein Projekt mit den Standardregeln.
     *
     * @param projectRoot Projektwurzel
     * @return Bericht
     */
    public static Report lint(Path projectRoot) {
        return lint(projectRoot, defaultRules());
    }

    /**
     * Lintet ein Projekt mit den angegebenen Regeln.
     *
     * @param projectRoot Projektwurzel
     * @param rules       auszuführende Regeln
     * @return Bericht mit nach Datei, Zeile und Code sortierten Diagnosen
     * @throws UncheckedIOException bei Lesefehlern
     */
    public static Report lint(Path projectRoot, List<Rule> rules) {
        Objects.requireNonNull(projectRoot, "projectRoot");
        Objects.requireNonNull(rules, "rules");
        List<VJavaAst.ScriptFileAst> scripts = new ArrayList<>();
        for (Path file : scriptFiles(projectRoot)) {
            try {
                scripts.add(VJavaParser.parse(file));
            } catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
        }
        StoryGraph graph = StoryFlowchartExtractor.fromScripts(scripts);
        Context context = new Context(projectRoot, scripts, graph, StoryFlowchartExtractor.labelKey(ENTRY_LABEL));
        List<Diagnostic> diagnostics = new ArrayList<>();
        for (Rule rule : rules) {
            diagnostics.addAll(rule.check(context));
        }
        diagnostics.sort(Comparator.comparing(Diagnostic::sourceFile)
                .thenComparingInt(Diagnostic::lineNumber)
                .thenComparing(Diagnostic::code));
        return new Report(diagnostics);
    }

    /**
     * Liefert alle {@code .vjava}-Dateien eines Projekts ohne die von {@link ProjectScanner} übersprungenen
     * Ordner, sortiert nach relativem Pfad.
     *
     * @param projectRoot Projektwurzel
     * @return sortierte Dateiliste
     * @throws UncheckedIOException bei Lesefehlern
     */
    static List<Path> scriptFiles(Path projectRoot) {
        try (Stream<Path> walk = Files.walk(projectRoot)) {
            return walk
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
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    /**
     * Besucht jede Anweisung rekursiv (Menü-, Bedingungs-, Schleifen- und Zufallsrümpfe). Zuweisungen eines
     * {@code set:}-Blocks werden einzeln nach dem Block besucht.
     *
     * @param statements Anweisungen
     * @param visitor    Besucher
     */
    static void forEachStatement(List<VJavaAst.Statement> statements, Consumer<VJavaAst.Statement> visitor) {
        for (VJavaAst.Statement statement : statements) {
            visitor.accept(statement);
            if (statement instanceof VJavaAst.SetBlockStatement block) {
                block.assignments().forEach(visitor);
            } else if (statement instanceof VJavaAst.MenuStatement menu) {
                for (VJavaAst.MenuChoice choice : menu.choices()) {
                    forEachStatement(choice.body(), visitor);
                }
            } else if (statement instanceof VJavaAst.IfStatement ifs) {
                for (VJavaAst.IfBranch branch : ifs.branches()) {
                    forEachStatement(branch.body(), visitor);
                }
            } else if (statement instanceof VJavaAst.WhileStatement loop) {
                forEachStatement(loop.body(), visitor);
            } else if (statement instanceof VJavaAst.RepeatStatement loop) {
                forEachStatement(loop.body(), visitor);
            } else if (statement instanceof VJavaAst.RandomStatement random) {
                for (VJavaAst.RandomBranch branch : random.branches()) {
                    forEachStatement(branch.body(), visitor);
                }
            }
        }
    }

    /**
     * Besucht alle Anweisungen aller Labels eines Skripts.
     *
     * @param scripts  Skripte
     * @param visitor  Besucher
     */
    static void forEachStatementInScripts(List<VJavaAst.ScriptFileAst> scripts,
                                          Consumer<VJavaAst.Statement> visitor) {
        for (VJavaAst.ScriptFileAst script : scripts) {
            for (VJavaAst.LabelNode label : script.labels()) {
                forEachStatement(label.statements(), visitor);
            }
        }
    }

    private static List<Diagnostic> reachabilityRules(Context context) {
        List<Diagnostic> out = new ArrayList<>();
        List<StoryReachabilityAnalyzer.Diagnostic> found = new ArrayList<>(
                StoryReachabilityAnalyzer.analyze(context.graph(), context.entryKey()));
        found.addAll(StoryGuardSatisfiability.analyze(context.graph(), context.entryKey()));
        for (StoryReachabilityAnalyzer.Diagnostic d : found) {
            Severity severity = severityOf(d.code());
            String file = "";
            int line = 0;
            if (context.graph().nodeByKey(d.nodeKey()).orElse(null) instanceof SceneNode scene) {
                file = scene.sourceFile() != null ? scene.sourceFile() : "";
                line = scene.lineNumber();
            }
            out.add(new Diagnostic(d.code(), severity, file, line, d.message()));
        }
        return out;
    }

    private static List<Diagnostic> emptyChoiceRule(Context context) {
        List<Diagnostic> out = new ArrayList<>();
        forEachStatementInScripts(context.scripts(), statement -> {
            if (statement instanceof VJavaAst.MenuStatement menu) {
                for (VJavaAst.MenuChoice choice : menu.choices()) {
                    if (choice.text() == null || choice.text().isBlank()) {
                        out.add(new Diagnostic(CODE_EMPTY_CHOICE, Severity.ERROR, choice.sourceFile(),
                                choice.lineNumber(), "Auswahlmöglichkeit ohne Text"));
                    }
                }
            }
        });
        return out;
    }

    private static List<Diagnostic> unknownSpeakerRule(Context context) {
        Set<String> known = new HashSet<>();
        for (VJavaAst.ScriptFileAst script : context.scripts()) {
            for (VJavaAst.CharacterDef character : script.characters()) {
                known.add(character.id());
            }
        }
        List<Diagnostic> out = new ArrayList<>();
        forEachStatementInScripts(context.scripts(), statement -> {
            if (statement instanceof VJavaAst.SayStatement say
                    && say.speakerId() != null && !known.contains(say.speakerId())) {
                out.add(new Diagnostic(CODE_UNKNOWN_SPEAKER, Severity.ERROR, say.sourceFile(), say.lineNumber(),
                        "Sprecher '" + say.speakerId() + "' ist in keiner Figurendefinition deklariert"));
            }
        });
        return out;
    }

    /**
     * Schweregrad je Diagnosecode: Zwangs-Loops und die übrigen strukturellen Fehler sind Fehler, alles
     * andere Warnungen.
     *
     * @param code Diagnosecode
     * @return Schweregrad
     */
    static Severity severityOf(String code) {
        return switch (code) {
            case StoryReachabilityAnalyzer.CODE_TRAP, CODE_EMPTY_CHOICE, CODE_UNKNOWN_SPEAKER -> Severity.ERROR;
            default -> Severity.WARNING;
        };
    }
}
