package de.swfdtf.tools;

import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.function.Consumer;

/**
 * Live-AST-Verifikator für Onboarding-Übungen ({@code #3046}). Der vom Einsteiger geschriebene
 * {@code .vjava}-Code wird mit dem echten {@link VJavaParser} geparst und anschließend gegen strukturierte
 * AST-Prädikate geprüft (z. B. „ein {@code menu} mit mindestens 2 Optionen und ein {@code jump} auf ein vorhandenes
 * Label“). Weil ausschließlich der Syntaxbaum ausgewertet wird, spielen Formatierung (Einrückung, Leerzeilen,
 * Kommentare, Direktsprung {@code ->} oder Block mit {@code jump}) und frei gewählte Bezeichner (Labels, Sprecher,
 * Optionstexte) keine Rolle; Text in Strings oder Kommentaren wird nie als Anweisung gezählt. Syntaxfehler führen
 * nicht zu einer Ausnahme, sondern zu einem fehlgeschlagenen Ergebnis mit Hinweis.
 *
 * <p>Der Walker besucht verschachtelte Anweisungen in {@code if}/{@code elif}/{@code else}, {@code while},
 * {@code repeat} und in Menüoptionen.</p>
 */
public final class TutorialExerciseChecker {

    /** Ein einzelnes Prädikat über den Syntaxbaum. */
    @FunctionalInterface
    public interface AstPredicate {

        /**
         * Wertet das Prädikat aus.
         *
         * @param script geparstes Skript
         * @return {@code true}, wenn die Struktur vorhanden ist
         */
        boolean test(VJavaAst.ScriptFileAst script);
    }

    /**
     * Eine Teilprüfung einer Übung.
     *
     * @param id          stabile Kennung
     * @param description Beschreibung für den Lernenden
     * @param hint        Hinweis bei Nichterfüllung
     * @param predicate   AST-Prädikat
     */
    public record Check(String id, String description, String hint, AstPredicate predicate) {

        /** Prüft Pflichtfelder. */
        public Check {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(description, "description");
            Objects.requireNonNull(hint, "hint");
            Objects.requireNonNull(predicate, "predicate");
        }
    }

    /**
     * Eine Übung aus mehreren Teilprüfungen.
     *
     * @param id     Übungs-ID
     * @param title  Titel
     * @param checks Teilprüfungen (alle müssen bestehen)
     */
    public record Exercise(String id, String title, List<Check> checks) {

        /** Kopiert die Prüfungen unveränderlich. */
        public Exercise {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(title, "title");
            checks = List.copyOf(checks);
        }
    }

    /**
     * Ergebnis einer Teilprüfung.
     *
     * @param id          Prüf-ID
     * @param description Beschreibung
     * @param passed      ob erfüllt
     * @param hint        Hinweis (leer, wenn erfüllt)
     */
    public record CheckResult(String id, String description, boolean passed, String hint) {
    }

    /**
     * Gesamtergebnis.
     *
     * @param exerciseId  Übungs-ID
     * @param parsed      ob der Code syntaktisch gültig war
     * @param parseError  Parserfehlertext oder leer
     * @param results     Ergebnisse je Teilprüfung (leer bei Syntaxfehler)
     */
    public record Report(String exerciseId, boolean parsed, String parseError, List<CheckResult> results) {

        /** Kopiert die Ergebnisse unveränderlich. */
        public Report {
            results = List.copyOf(results);
        }

        /**
         * Gibt an, ob die Übung gelöst ist.
         *
         * @return {@code true}, wenn der Code geparst wurde und alle Teilprüfungen bestehen
         */
        public boolean solved() {
            return parsed && results.stream().allMatch(CheckResult::passed);
        }
    }

    /** Erzeugt einen Verifikator. */
    public TutorialExerciseChecker() {
    }

    /**
     * Die Referenzübung: ein {@code menu} mit mindestens zwei Optionen und ein {@code jump} auf ein vorhandenes
     * Label.
     *
     * @return Übung {@code menu_and_jump}
     */
    public static Exercise menuAndJumpExercise() {
        return new Exercise("menu_and_jump", "Verzweigung mit menu und jump", List.of(
                new Check("menu", "Ein menu mit mindestens 2 Optionen", "Lege ein menu mit zwei Optionen an.",
                        menuWithAtLeast(2)),
                new Check("jump", "Ein jump auf ein vorhandenes Label",
                        "Springe mit jump zu einem Label, das es in deinem Skript gibt.", jumpToExistingLabel())));
    }

    /**
     * Prädikat: es gibt irgendwo ein {@code menu} mit mindestens {@code minOptions} Optionen.
     *
     * @param minOptions Mindestanzahl Optionen
     * @return Prädikat
     */
    public static AstPredicate menuWithAtLeast(int minOptions) {
        return script -> {
            boolean[] found = {false};
            walk(script, s -> {
                if (s instanceof VJavaAst.MenuStatement menu && menu.choices().size() >= minOptions) {
                    found[0] = true;
                }
            });
            return found[0];
        };
    }

    /**
     * Prädikat: es gibt mindestens einen {@code jump} (als Anweisung oder als Direktsprung einer Menüoption bzw.
     * Timeout-Ziel), dessen Ziel ein im Skript definiertes Label ist.
     *
     * @return Prädikat
     */
    public static AstPredicate jumpToExistingLabel() {
        return script -> {
            Set<String> labels = new HashSet<>();
            script.labels().forEach(l -> labels.add(l.name()));
            boolean[] found = {false};
            walk(script, s -> {
                if (s instanceof VJavaAst.JumpStatement jump && !jump.isExpression()
                        && labels.contains(jump.targetLabel())) {
                    found[0] = true;
                } else if (s instanceof VJavaAst.MenuStatement menu) {
                    for (VJavaAst.MenuChoice c : menu.choices()) {
                        if (c.inlineJumpTarget() != null && labels.contains(c.inlineJumpTarget())) {
                            found[0] = true;
                        }
                    }
                }
            });
            return found[0];
        };
    }

    /**
     * Prädikat: jede Option mindestens eines {@code menu} führt in einen {@code jump} (Direktsprung oder
     * {@code jump} im Optionsblock).
     *
     * @return Prädikat
     */
    public static AstPredicate everyMenuOptionJumps() {
        return script -> {
            boolean[] found = {false};
            walk(script, s -> {
                if (s instanceof VJavaAst.MenuStatement menu && !menu.choices().isEmpty()
                        && menu.choices().stream().allMatch(TutorialExerciseChecker::choiceJumps)) {
                    found[0] = true;
                }
            });
            return found[0];
        };
    }

    private static boolean choiceJumps(VJavaAst.MenuChoice choice) {
        if (choice.inlineJumpTarget() != null) {
            return true;
        }
        boolean[] found = {false};
        walkStatements(choice.body(), s -> {
            if (s instanceof VJavaAst.JumpStatement) {
                found[0] = true;
            }
        });
        return found[0];
    }

    /**
     * Prüft Quelltext gegen eine Übung.
     *
     * @param exercise Übung
     * @param source   {@code .vjava}-Quelltext des Einsteigers
     * @return Ergebnis mit Hinweisen je fehlgeschlagener Teilprüfung
     */
    public Report check(Exercise exercise, String source) {
        Objects.requireNonNull(exercise, "exercise");
        Objects.requireNonNull(source, "source");
        VJavaAst.ScriptFileAst script;
        try {
            script = VJavaParser.parse(Path.of("exercise.vjava"), source);
        } catch (RuntimeException ex) {
            return new Report(exercise.id(), false, String.valueOf(ex.getMessage()), List.of());
        }
        List<CheckResult> results = new ArrayList<>();
        for (Check check : exercise.checks()) {
            boolean ok = check.predicate().test(script);
            results.add(new CheckResult(check.id(), check.description(), ok, ok ? "" : check.hint()));
        }
        return new Report(exercise.id(), true, "", results);
    }

    private static void walk(VJavaAst.ScriptFileAst script, Consumer<VJavaAst.Statement> visitor) {
        for (VJavaAst.LabelNode label : script.labels()) {
            walkStatements(label.statements(), visitor);
        }
    }

    private static void walkStatements(List<VJavaAst.Statement> statements, Consumer<VJavaAst.Statement> visitor) {
        for (VJavaAst.Statement statement : statements) {
            visitor.accept(statement);
            if (statement instanceof VJavaAst.MenuStatement menu) {
                for (VJavaAst.MenuChoice choice : menu.choices()) {
                    walkStatements(choice.body(), visitor);
                }
            } else if (statement instanceof VJavaAst.IfStatement ifs) {
                for (VJavaAst.IfBranch branch : ifs.branches()) {
                    walkStatements(branch.body(), visitor);
                }
            } else if (statement instanceof VJavaAst.WhileStatement loop) {
                walkStatements(loop.body(), visitor);
            } else if (statement instanceof VJavaAst.RepeatStatement loop) {
                walkStatements(loop.body(), visitor);
            }
        }
    }
}
