package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztests der Importer {@code #5372}–{@code #5375}. */
class ScriptImportersTest {

    @TempDir
    private Path dir;

    private static final String RENPY = """
            define g = Character(_("Gast"), color="#c8ffc8")
            default seen = False

            init python:
                points = max(0, 1)

            label start:
                play music "theme.opus"
                scene bg room
                with fade
                show anna happy
                with dissolve
                menu:
                    g "Kommst du \\"mit\\"?"
                    "Ja":
                        $ seen = True
                        jump yes
                    "Nein":
                        "Schade."
                        $ renpy.pause(1.0)

            label yes:
                if seen:
                    g "{b}Toll{/b}."
                else:
                    g "Nanu."
                return
            """;

    @Test
    void renpyConstructsBecomeRunnableProject() throws IOException {
        Path game = dir.resolve("game");
        Files.createDirectories(game.resolve("images"));
        byte[] png = PngImageCodec.encode(new PngImageCodec.Image(1, 1, new byte[4]));
        Files.write(game.resolve("images/bg room.png"), png);
        Files.write(game.resolve("images/anna happy.png"), png);
        Files.writeString(game.resolve("script.rpy"), RENPY);

        RenPyImporter.Result result = RenPyImporter.convertProject(game, dir.resolve("out"));

        String script = result.scripts().get("script.vjava");
        assertTrue(script.contains("@->{"), script);
        assertTrue(script.contains("// TODO Python"), script);
        assertTrue(script.contains("show anna happy"), script);
        assertTrue(result.warnings().stream().anyMatch(w -> w.contains("Audio")), result.warnings().toString());
        List<String> paths = ImportedStoryRunner.playAll(dir.resolve("out"));
        assertEquals(2, paths.size());
        assertTrue(paths.get(0).contains("Gast: {b}Toll{/b}."), paths.get(0));
        // "Nein" fällt wie in Ren'Py in das nächste Label durch.
        assertTrue(paths.get(1).contains("Schade.") && paths.get(1).contains("Gast: Nanu."), paths.get(1));
    }

    /** Läuft gegen das Original aus dem Ren'Py-SDK: {@code KAGAYAKI_THE_QUESTION=<sdk>/the_question/game}. */
    @Test
    @EnabledIfEnvironmentVariable(named = "KAGAYAKI_THE_QUESTION", matches = ".+")
    void theQuestionConvertsIntoRunnableProject() {
        RenPyImporter.Result result = RenPyImporter.convertProject(
                Path.of(System.getenv("KAGAYAKI_THE_QUESTION")), dir.resolve("question"));

        List<String> paths = ImportedStoryRunner.playAll(dir.resolve("question"));
        assertEquals(3, paths.size(), String.join("---\n", paths));
        assertEquals(2, paths.stream().filter(p -> p.contains("Good Ending")).count());
        assertEquals(1, paths.stream().filter(p -> p.contains("Bad Ending")).count());
        assertEquals(1, paths.stream().filter(p -> p.contains("Our first game is based")).count());
        System.out.println("The Question: " + result.warnings());
    }

    private static final String INK = """
            VAR courage = 0
            -> gate

            === gate ===
            You stand at the old gate.
            * [Knock] The sound echoes.
              ~ courage += 1
              ** [Wait]
                 Nobody comes.
              ** [Shout] "Hello!" you call.
              -- You step back.
            * Climb over[.] the wall.
            + {courage > 5} [Secret way] -> garden
            - A light appears.
            -> hall.door

            === hall ===
            = door
            { courage > 0:
                The keeper nods at you.
            - else:
                The keeper frowns.
            }
            - (again)
            * [Enter] -> garden
            * [Ask] "May I?"
              -> again

            === garden ===
            {courage > 0: Proudly|Quietly} you enter the garden.
            -> END
            """;

    @Test
    void inkKeepsAllBranches() {
        NarrativeScriptImporter.Result result = NarrativeScriptImporter.importScript("gate.ink", INK);
        assertEquals(List.of(), result.warnings(), result.vjava());
        result.writeTo(dir, "Ink");

        List<String> paths = ImportedStoryRunner.playAll(dir);
        String all = String.join("---\n", paths);
        for (String choice : List.of("Knock", "Wait", "Shout", "Climb over.", "Enter", "Ask")) {
            assertTrue(all.contains("> " + choice + "\n"), choice + "\n" + result.vjava());
        }
        for (String text : List.of("The sound echoes.", "Nobody comes.", "\"Hello!\" you call.", "You step back.",
                "Climb over the wall.", "The keeper nods", "The keeper frowns.", "Proudly you", "Quietly you")) {
            assertTrue(all.contains(text), text + "\n" + all);
        }
        // Drei Wege zur Halle (Wait, Shout, Climb) mal zwei Wege darin (Enter; Ask, dann nur noch Enter).
        assertEquals(6, paths.size(), all);
    }

    @Test
    void yarnUsesTheSameEntryPoint() {
        NarrativeScriptImporter.Result result = NarrativeScriptImporter.importScript("a.yarn",
                "title: start\n---\n-> Links\n    Du gehst links.\n-> Rechts\n    Du gehst rechts.\n===\n");
        result.writeTo(dir, "Yarn");
        assertEquals(2, ImportedStoryRunner.playAll(dir).size());
    }

    private static final String TWEE = """
            :: StoryTitle
            Die Höhle

            :: StoryData
            {"start": "Eingang der Höhle"}

            :: Eingang der Höhle [dunkel] {"position":"1,1"}
            <<set $lamp = true>>
            Du siehst [[einen Gang->Gang]] und [[Tiefe]].
            [[Zurück|Start]]

            :: Gang
            [[Eingang der Höhle<-Zurück gehen]]
            [[Nach unten->Tiefe][$deep = true]]
            [[Verschollen]]

            :: Tiefe
            Ende [hier] {jetzt}.

            :: Start
            Draußen.
            """;

    @Test
    void everyTwinePassageLinkBecomesValidJump() {
        TwineImporter.Result result = TwineImporter.importStory(TWEE);
        result.writeTo(dir, "Twine");

        long links = Pattern.compile("\\[\\[").matcher(TWEE).results().count();
        List<String> targets = Pattern.compile("(?m)^ {12}jump (\\S+)$").matcher(result.vjava()).results()
                .map(m -> m.group(1)).toList();
        assertEquals(links, targets.size(), result.vjava());
        assertTrue(result.labels().values().containsAll(targets));
        var ast = de.swfdtf.parser.ProjectScanner.scan(dir);
        assertTrue(ast.labels().keySet().containsAll(targets));
        assertTrue(!VJavaLinter.lint(ast).hasErrors(), VJavaLinter.lint(ast).toString());
        assertTrue(result.warnings().contains("Passage fehlt: Verschollen"), result.warnings().toString());
    }

    @Test
    void twineHtmlPassagesAreImported() {
        TwineImporter.Result result = TwineImporter.importStory("<tw-storydata name=\"x\" startnode=\"2\">"
                + "<tw-passagedata pid=\"1\" name=\"Ende\" tags=\"\">Aus &amp; vorbei.</tw-passagedata>"
                + "<tw-passagedata pid=\"2\" name=\"Anfang\" tags=\"\">Los. [[Weiter-&gt;Ende]]</tw-passagedata>"
                + "</tw-storydata>");
        result.writeTo(dir, "Twine");
        List<String> paths = ImportedStoryRunner.playAll(dir);
        assertEquals(1, paths.size());
        assertTrue(paths.get(0).contains("> Weiter") && paths.get(0).contains("Aus & vorbei."), paths.get(0));
    }

    private static final String FOUNTAIN = """
            Title: Testfilm
            Author: Niemand

            INT. KÜCHE - TAG

            Anna gießt Tee ein. [[Notiz]]

            ANNA
            (leise)
            Er ist *heiß*.

            BEN (O.S.)
            Danke.

            CUT TO:

            .TRAUMSEQUENZ

            EXT. GARTEN - NACHT #2#

            ANNA ^
            Schau.
            """;

    @Test
    void fountainHeadingsBecomeLabelsAndDialogueSpeakerLines() {
        FountainImporter.Result result = FountainImporter.importScript(FOUNTAIN);
        result.writeTo(dir, "Fountain");

        assertEquals(List.of("INT. KÜCHE - TAG", "TRAUMSEQUENZ", "EXT. GARTEN - NACHT"),
                List.copyOf(result.scenes().values()));
        var ast = de.swfdtf.parser.ProjectScanner.scan(dir);
        assertTrue(ast.labels().keySet().containsAll(result.scenes().keySet()), result.vjava());
        assertEquals(List.of("ANNA", "BEN"), List.copyOf(result.characters().values()));
        assertEquals(3, result.dialogues());
        String path = ImportedStoryRunner.playAll(dir).get(0);
        assertTrue(path.contains("ANNA: Er ist heiß.\nBEN: Danke.\n"), path);
        assertTrue(path.endsWith("ANNA: Schau.\n"), path);
        assertTrue(!path.contains("Notiz") && !path.contains("CUT TO"), path);
    }
}
