package de.swfdtf.lsp;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link LabelRefactorings} ({@code #5275}): Der Story-Ablauf (Dialogzeilen, Menüs, Variablen) bleibt nach
 * Extract und Inline in einem Playthrough durch alle Menüpfade identisch.
 */
class LabelRefactoringsTest {

    private static final String FILE = "/p/main.vjava";

    private static final String STORY = """
            define eva = Character("Eva", color="#ffffff")
            default mut = 0

            label start:
                eva "Willkommen."
                $ mut = mut + 1
                eva "Mut: [mut]"
                $ mut = mut * 2
                eva "Jetzt [mut]"
                menu:
                    "Weiter" -> jump zwei
                    "Ende" -> jump ende

            label zwei:
                eva "Zwei [mut]"
                $ mut = mut + 10
                eva "Nach zwei [mut]"
                jump ende

            label ende:
                eva "Ende [mut]"
                return
            """;

    /** Spielt die Geschichte mit festen Menüantworten durch und protokolliert Dialoge, Menüs und Variablen. */
    private static List<String> playthrough(Path dir, String source, int... choices) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), source);
        ScriptRuntime runtime = new ScriptRuntime(ProjectScanner.scan(dir));
        runtime.start();
        List<String> log = new ArrayList<>();
        int pick = 0;
        for (int step = 0; step < 500 && runtime.getStatus() != ScriptRuntime.Status.ENDED; step++) {
            switch (runtime.getStatus()) {
                case WAITING_DIALOGUE -> {
                    log.add("say:" + runtime.getActiveDialogue().speakerId() + ":"
                            + runtime.getActiveDialogue().interpolatedText());
                    runtime.advance();
                }
                case WAITING_MENU -> {
                    StringBuilder options = new StringBuilder("menu:");
                    runtime.getActiveMenu().options().forEach(o -> options.append(o.text()).append('|'));
                    log.add(options.toString());
                    runtime.choose(pick < choices.length ? choices[pick++] : 0);
                }
                default -> runtime.advance();
            }
        }
        log.add("mut=" + runtime.getStateStore().get("mut"));
        log.add("status=" + runtime.getStatus());
        return log;
    }

    private static String extract(String source, String from, String to, String name) {
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(FILE, source);
        int start = source.indexOf(from);
        int end = source.indexOf(to, start) + to.length();
        RefactoringResult r = new LabelRefactorings(db).extractLabel(FILE, start, end, name);
        assertTrue(r.isApplied(), r.warnings().toString());
        return r.applyTo(FILE, source);
    }

    @Test
    void extractedLabelKeepsTheStoryFlowIdenticalInEveryPath(@TempDir Path dir) throws IOException {
        String after = extract(STORY, "    $ mut = mut + 1", "    eva \"Mut: [mut]\"", "mut_intro");
        assertTrue(after.contains("    call mut_intro\n"), after);
        assertTrue(after.contains("label mut_intro:\n    $ mut = mut + 1\n    eva \"Mut: [mut]\"\n"), after);
        for (int choice = 0; choice <= 1; choice++) {
            Path a = Files.createDirectories(dir.resolve("a" + choice));
            Path b = Files.createDirectories(dir.resolve("b" + choice));
            List<String> original = playthrough(a, STORY, choice);
            assertEquals(original, playthrough(b, after, choice), "Menüpfad " + choice);
            assertTrue(original.size() > 5, original.toString());
        }
    }

    @Test
    void extractedMenuBlockAndMultiStatementSectionsKeepTheFlow(@TempDir Path dir) throws IOException {
        String story = """
                define eva = Character("Eva", color="#ffffff")
                default mut = 0

                label start:
                    eva "A"
                    menu:
                        "x":
                            $ mut = mut + 5
                            eva "gewählt [mut]"
                        "y":
                            $ mut = mut + 7
                    eva "B [mut]"
                """;
        String after = extract(story, "            $ mut = mut + 5", "eva \"gewählt [mut]\"", "gewaehlt");
        assertTrue(after.contains("call gewaehlt"), after);
        for (int choice = 0; choice <= 1; choice++) {
            Path a = Files.createDirectories(dir.resolve("a" + choice));
            Path b = Files.createDirectories(dir.resolve("b" + choice));
            assertEquals(playthrough(a, story, choice), playthrough(b, after, choice), "Pfad " + choice);
        }
    }

    @Test
    void inlinedLabelKeepsTheStoryFlowIdenticalAndIsRemoved(@TempDir Path dir) throws IOException {
        String story = """
                define eva = Character("Eva", color="#ffffff")
                default mut = 0

                label gruss:
                    eva "Hallo [mut]"
                    $ mut = mut + 1
                    return

                label start:
                    call gruss
                    eva "Mitte [mut]"
                    menu:
                        "a":
                            call gruss
                            eva "nach a"
                        "b":
                            eva "nach b"
                    call gruss
                    eva "Ende [mut]"
                """;
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(FILE, story);
        RefactoringResult r = new LabelRefactorings(db).inlineLabel("gruss");
        assertTrue(r.isApplied(), r.warnings().toString());
        String after = r.applyTo(FILE, story);
        assertFalse(after.contains("gruss"), after);
        assertTrue(after.contains("            eva \"Hallo [mut]\"\n            $ mut = mut + 1\n"), after);
        for (int choice = 0; choice <= 1; choice++) {
            Path a = Files.createDirectories(dir.resolve("a" + choice));
            Path b = Files.createDirectories(dir.resolve("b" + choice));
            assertEquals(playthrough(a, story, choice), playthrough(b, after, choice), "Pfad " + choice);
        }
    }

    @Test
    void extractRefusesSelectionsThatWouldChangeTheFlow() {
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(FILE, STORY);
        LabelRefactorings labels = new LabelRefactorings(db);
        int menu = STORY.indexOf("    menu:");
        int menuEnd = STORY.indexOf("\n\nlabel zwei");
        RefactoringResult withJump = labels.extractLabel(FILE, menu, menuEnd, "wahl");
        assertFalse(withJump.isApplied());
        assertTrue(withJump.warnings().get(0).contains("Ablauf"), withJump.warnings().toString());

        int jump = STORY.indexOf("    jump ende");
        assertFalse(labels.extractLabel(FILE, jump, jump + "    jump ende".length(), "x").isApplied());

        int partial = STORY.indexOf("mut + 1");
        assertFalse(labels.extractLabel(FILE, partial, partial + 4, "teil").isApplied());

        int say = STORY.indexOf("    eva \"Willkommen.\"");
        RefactoringResult clash = labels.extractLabel(FILE, say, say + "    eva \"Willkommen.\"".length(), "ende");
        assertFalse(clash.isApplied());
        assertTrue(clash.warnings().get(0).contains("existiert bereits"), clash.warnings().toString());

        assertFalse(labels.extractLabel(FILE, say, say + 5, "ungültig!").isApplied());
    }

    @Test
    void extractRefusesLocalVariablesAndLabelParameters() {
        String story = """
                define eva = Character("Eva", color="#ffffff")

                label start:
                    local tmp = 3
                    eva "x [tmp]"

                label mit_param(n):
                    eva "Zahl [n]"
                    eva "fertig"
                """;
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(FILE, story);
        LabelRefactorings labels = new LabelRefactorings(db);
        int local = story.indexOf("    local tmp = 3");
        RefactoringResult l = labels.extractLabel(FILE, local, local + "    local tmp = 3".length(), "tmp_label");
        assertFalse(l.isApplied());
        assertTrue(l.warnings().get(0).contains("local"), l.warnings().toString());
        int param = story.indexOf("    eva \"Zahl [n]\"");
        RefactoringResult p = labels.extractLabel(FILE, param, param + "    eva \"Zahl [n]\"".length(), "zahl");
        assertFalse(p.isApplied());
        assertTrue(p.warnings().get(0).contains("Parameter"), p.warnings().toString());
        int fine = story.indexOf("    eva \"fertig\"");
        assertTrue(labels.extractLabel(FILE, fine, fine + "    eva \"fertig\"".length(), "fertig").isApplied());
    }

    @Test
    void inlineRefusesLabelsThatAreStillJumpedToOrTooComplex() {
        AnalysisDatabase db = new AnalysisDatabase();
        db.setFileText(FILE, STORY);
        LabelRefactorings labels = new LabelRefactorings(db);
        RefactoringResult jumped = labels.inlineLabel("ende");
        assertFalse(jumped.isApplied());
        assertTrue(jumped.warnings().get(0).contains("nicht per 'call'"), jumped.warnings().toString());
        assertFalse(labels.inlineLabel("gibt_es_nicht").isApplied());

        String tricky = """
                define eva = Character("Eva", color="#ffffff")
                label start:
                    call einmal
                    call mit_jump
                    call rekursiv
                    call gross
                label einmal:
                    eva "x"
                label mit_jump:
                    jump start
                label rekursiv:
                    eva "r"
                    call rekursiv
                label gross:
                    eva "1"
                    eva "2"
                    eva "3"
                    eva "4"
                    eva "5"
                    eva "6"
                    eva "7"
                    eva "8"
                    eva "9"
                label mit_param(n):
                    eva "p"
                label ungenutzt:
                    eva "u"
                """;
        db.setFileText(FILE, tricky);
        assertTrue(labels.inlineLabel("einmal").isApplied());
        assertTrue(labels.inlineLabel("mit_jump").warnings().get(0).contains("Ablauf"));
        assertTrue(labels.inlineLabel("rekursiv").warnings().get(0).contains("selbst"));
        assertTrue(labels.inlineLabel("gross").warnings().get(0).contains("zu groß"));
        assertTrue(labels.inlineLabel("mit_param").warnings().get(0).contains("Parameter"));
        assertTrue(labels.inlineLabel("ungenutzt").warnings().get(0).contains("nirgends"));
    }
}
