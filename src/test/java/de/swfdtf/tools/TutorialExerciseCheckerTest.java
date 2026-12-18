package de.swfdtf.tools;

import de.swfdtf.tools.TutorialExerciseChecker.Exercise;
import de.swfdtf.tools.TutorialExerciseChecker.Report;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #3046}: Der Verifikator erkennt semantisch korrekte Lösungen unabhängig von Formatierung oder
 * Bezeichnernamen und weist strukturell falsche Lösungen mit Hinweis zurück.
 */
class TutorialExerciseCheckerTest {

    private final TutorialExerciseChecker checker = new TutorialExerciseChecker();
    private final Exercise exercise = TutorialExerciseChecker.menuAndJumpExercise();

    private static final String REFERENCE = """
            define lena = Character("Lena")

            label start:
                lena "Wohin gehst du?"
                menu:
                    "Wald" -> jump wald
                    "Burg" -> jump burg
                return

            label wald:
                return

            label burg:
                return
            """;

    @Test
    void referenceSolutionPasses() {
        Report report = checker.check(exercise, REFERENCE);
        assertTrue(report.parsed());
        assertTrue(report.solved(), report.toString());
        assertEquals(2, report.results().size());
    }

    @Test
    void equivalentSolutionsWithDifferentFormattingAndIdentifiersPass() {
        List<String> variants = List.of(
                // andere Bezeichner für Sprecher, Labels und Optionstexte
                """
                define zorro = Character("Zorro", color="#ff0000")
                label anfang:
                    zorro "Los geht's!"
                    menu "Was nun?":
                        "Links ab" -> ziel_a
                        "Rechts ab" -> ziel_b
                    return
                label ziel_a:
                    return
                label ziel_b:
                    return
                """,
                // Blockform mit jump im Optionsblock, Kommentare und Leerzeilen
                """
                # Kommentar vor dem Label


                label start:
                    # noch ein Kommentar
                    menu:

                        "A":
                            jump x

                        "B":
                            jump x
                    return


                label x:
                    return
                """,
                // verschachtelt in if, andere Einrückungstiefe
                """
                default gold = 5
                label start:
                  if gold > 1:
                    menu:
                      "ja" -> jump ende
                      "nein" -> jump ende
                  return
                label ende:
                  return
                """,
                // mehr als zwei Optionen, jump außerhalb des Menüs
                """
                label start:
                    menu:
                        "eins" -> jump l1
                        "zwei" -> jump l1
                        "drei" -> jump l1
                    jump l1
                label l1:
                    return
                """);
        for (int i = 0; i < variants.size(); i++) {
            Report report = checker.check(exercise, variants.get(i));
            assertTrue(report.parsed(), "Variante " + i + ": " + report.parseError());
            assertTrue(report.solved(), "Variante " + i + ": " + report);
        }
    }

    @Test
    void menuWithSingleOptionIsRejectedWithHint() {
        Report report = checker.check(exercise, """
                label start:
                    menu:
                        "nur eine" -> jump ende
                label ende:
                    return
                """);
        assertTrue(report.parsed());
        assertFalse(report.solved());
        assertFalse(report.results().get(0).passed());
        assertTrue(report.results().get(0).hint().contains("menu"));
        assertTrue(report.results().get(1).passed());
    }

    @Test
    void missingJumpOrMissingTargetLabelIsRejected() {
        Report noJump = checker.check(exercise, """
                label start:
                    menu:
                        "a":
                            "weiter"
                        "b":
                            "auch weiter"
                    return
                """);
        assertTrue(noJump.results().get(0).passed());
        assertFalse(noJump.results().get(1).passed());
        assertFalse(noJump.solved());

        Report ghost = checker.check(exercise, """
                label start:
                    menu:
                        "a" -> jump gibt_es_nicht
                        "b" -> jump gibt_es_nicht
                    return
                """);
        assertFalse(ghost.results().get(1).passed());
    }

    @Test
    void keywordsInsideStringsOrCommentsDoNotCount() {
        Report report = checker.check(exercise, """
                label start:
                    # menu:
                    # "a" -> jump start
                    "Hier steht menu: und jump start als reiner Text."
                    return
                """);
        assertTrue(report.parsed());
        assertFalse(report.results().get(0).passed());
        assertFalse(report.results().get(1).passed());
    }

    @Test
    void syntaxErrorYieldsFailedReportInsteadOfException() {
        Report report = checker.check(exercise, "label start:\n    menu:\n        \"a\" -> -> jump\n   ?!");
        assertFalse(report.solved());
        if (!report.parsed()) {
            assertFalse(report.parseError().isBlank());
            assertTrue(report.results().isEmpty());
        }
    }

    @Test
    void everyOptionJumpsPredicateDistinguishesOptionBodies() {
        TutorialExerciseChecker.Exercise strict = new TutorialExerciseChecker.Exercise("strict", "alle Optionen",
                List.of(new TutorialExerciseChecker.Check("all", "jede Option springt", "hint",
                        TutorialExerciseChecker.everyMenuOptionJumps())));
        assertTrue(checker.check(strict, REFERENCE).solved());
        assertFalse(checker.check(strict, """
                label start:
                    menu:
                        "a" -> jump start
                        "b":
                            "bleibt hier"
                    return
                """).solved());
    }
}
