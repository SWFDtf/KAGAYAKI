package de.swfdtf.parser;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.graphics.SceneController;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.stage3d.Stage3DInput;
import de.swfdtf.graphics.stage3d.Stage3DSimulation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.jar.JarEntry;
import java.util.jar.JarOutputStream;
import javax.tools.ToolProvider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Randfaelle eigener Java-Klassen: Kopien, gegenseitige Verweise, Neuladen, Bibliotheken, Engine-Zugriff. */
class GameCodeEdgeTest {

    @TempDir
    Path dir;

    private final List<String> errors = new ArrayList<>();

    private void write(String path, String content) throws IOException {
        Path file = dir.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    private ScriptSession session() throws IOException {
        EngineAPI api = new EngineAPI(EngineConfig.builder().headless(true).projectDir(dir).build());
        ScriptSession session = new ScriptSession(ProjectScanner.scan(dir), api,
                new SceneController(new SceneGraph(), null, api.getLogger(), dir, false), dir.resolve("saves"));
        session.getRuntime().setGameErrorListener(errors::add);
        return session;
    }

    private static Object eval(ScriptSession session, String expression) {
        return ConditionEvaluator.evaluate(expression, session.getStateStore(), null);
    }

    private static String text(ScriptSession session) {
        return session.getRuntime().getActiveDialogue().interpolatedText();
    }

    @Test
    void constructorParametersNeedNotMatchFields() throws IOException {
        write("s.vjava", "@Java import {Held}\nlabel start:\n    $ h = Held(\" Mia \")\n    \"a\"\n    \"b\"\n");
        write("Held.java", """
                import de.swfdtf.game.*;

                public class Held {
                    String name;
                    @Save int hp = 5;
                    public Held(String n) { name = n.trim(); }
                    @VJava public String name() { return name; }
                }
                """);
        ScriptSession session = session();
        session.start();
        session.advance();
        assertEquals("b", text(session));
        assertEquals("Mia", eval(session, "h.name()"));
        assertEquals(1, errors.size(), errors.toString());
        assertTrue(errors.get(0).contains("Konstruktor ohne Parameter"), errors.get(0));
    }

    @Test
    void saveFieldsWithoutEmptyConstructorAreNoError() throws IOException {
        write("s.vjava", "@Java import {Held}\nlabel start:\n    $ h = Held(\"Mia\")\n    \"a\"\n");
        write("Held.java", """
                import de.swfdtf.game.*;

                public class Held {
                    String name;
                    @Save int hp = 5;
                    public Held(String name) { this.name = name; }
                }
                """);
        session().start();
        assertEquals(List.of(), errors);
    }

    @Test
    void mutualReferencesFailTheSaveButNotTheGame() throws IOException {
        write("s.vjava", """
                @Java import {Paar}
                label start:
                    $ a = Paar()
                    $ b = Paar()
                    a.mit(b)
                    b.mit(a)
                    "eins"
                    "zwei"
                """);
        write("Paar.java", """
                import de.swfdtf.game.*;

                public class Paar {
                    Paar ziel;
                    @VJava public void mit(Paar p) { ziel = p; }
                }
                """);
        ScriptSession session = session();
        session.start();
        session.advance();
        assertTrue(session.rollback());
        session.advance();
        assertEquals("zwei", text(session));
        assertThrows(IOException.class, () -> session.saveToSlot("x", "x", 0, 0, null));
    }

    @Test
    void hotReloadDuringAwaitCallsAgain() throws IOException {
        String source = """
                import de.swfdtf.game.*;

                public class Spiel {
                    Await<String> offen;
                    @Save public int starts;
                    @VJava public Await<String> los() { starts++; offen = new Await<>(); return offen; }
                    @VJava public void fertig() { offen.complete("ALT"); }
                }
                """;
        write("s.vjava", "@Java import {Spiel}\nlabel start:\n    $ r = await Spiel.los()\n    \"[r]\"\n");
        write("Spiel.java", source);
        ScriptSession session = session();
        session.start();
        write("Spiel.java", source.replace("ALT", "NEU"));
        session.hotSwapProject(ProjectScanner.scan(dir));
        assertEquals(ScriptRuntime.Status.PAUSING, session.getRuntime().getStatus());
        assertEquals(2, eval(session, "Spiel.starts"), "die Methode wurde erneut aufgerufen");
        session.getRuntime().runExpression("Spiel.fertig()");
        session.update(0.1);
        assertEquals("NEU", text(session));
    }

    @Test
    void changedFieldTypeKeepsTheOtherValues() throws IOException {
        String source = """
                import de.swfdtf.game.*;

                public class Werte {
                    @Save int a = 1;
                    @Save public int b = 1;
                    @VJava public void setze() { a = 7; b = 8; }
                }
                """;
        write("s.vjava", "@Java import {Werte}\nlabel start:\n    Werte.setze()\n    \"x\"\n");
        write("Werte.java", source);
        ScriptSession session = session();
        session.start();
        write("Werte.java", source.replace("@Save int a = 1;", "@Save String a = \"\";")
                .replace("a = 7;", "a = \"\";"));
        session.hotSwapProject(ProjectScanner.scan(dir));
        assertEquals(8, eval(session, "Werte.b"));
    }

    @Test
    void librariesOnlyWithFullAccess() throws IOException {
        Path build = dir.resolve("build");
        write("build/ext/Extern.java", "package ext; public class Extern { public static int zahl() { return 42; } }");
        assertEquals(0, ToolProvider.getSystemJavaCompiler().run(null, null, null, "-d", build.toString(),
                build.resolve("ext/Extern.java").toString()));
        Files.createDirectories(dir.resolve("lib"));
        try (OutputStream out = Files.newOutputStream(dir.resolve("lib/extern.jar"));
             JarOutputStream jar = new JarOutputStream(out)) {
            jar.putNextEntry(new JarEntry("ext/Extern.class"));
            jar.write(Files.readAllBytes(build.resolve("ext/Extern.class")));
        }
        write("s.vjava", "@Java import {Nutzer}\nlabel start:\n    \"[Nutzer.zahl()]\"\n");
        write("Nutzer.java", """
                import de.swfdtf.game.*;

                public class Nutzer {
                    @VJava public int zahl() { return ext.Extern.zahl(); }
                }
                """);
        assertThrows(VJavaCompileException.class, () -> session().start());
        write("project.vjava.json", "{\"title\": \"t\", \"java\": {\"fullAccess\": true}}");
        ScriptSession session = session();
        session.start();
        assertEquals("42", text(session));
    }

    @Test
    void engineAccessAndRealClick() throws IOException {
        write("s.vjava", """
                @Java import {Welt}

                object3d boden:
                    plane 40 40

                object3d kiste:
                    box 1 2 0.2

                label start:
                    $ n = 2
                    Welt.los()
                    scene3d empty
                    spawn3d boden boden at 0 0 0
                    spawn3d truhe kiste at 0 0 3
                    explore3d
                """);
        write("Welt.java", """
                import de.swfdtf.game.*;

                public class Welt {
                    Game game;
                    int klicks;
                    @VJava public void los() {
                        game.vars().set("n", game.vars().getInt("n", 0) * 10);
                        game.scene().background("raum");
                        game.audio().music("thema.ogg");
                    }
                    @VJava public int klicks() { return klicks; }
                    @OnClick("truhe") void auf() { klicks++; }
                }
                """);
        ScriptSession session = session();
        session.start();
        assertEquals(20, session.getStateStore().get("n"));
        assertNotNull(session.getRuntime().getSceneController().getBackgroundTag());
        assertTrue(session.getRuntime().getAudioEvents().toString().contains("thema.ogg"));
        assertEquals(List.of(), errors);
        session.update(Stage3DSimulation.STEP);
        for (Stage3DInput.Phase phase : List.of(Stage3DInput.Phase.DOWN, Stage3DInput.Phase.UP)) {
            session.getRuntime().setStage3dInput(new Stage3DInput(0, 0, 0, 0, 0, false,
                    List.of(new Stage3DInput.Pointer(0, phase, 640, 360)), 1280, 720), false);
            session.update(Stage3DSimulation.STEP);
        }
        assertEquals(1, eval(session, "Welt.klicks()"));
        assertEquals(ScriptRuntime.Status.EXPLORING, session.getRuntime().getStatus(), "kein on_click: kein Sprung");
    }

    @Test
    void cstParsesTheNewSyntax() {
        String source = "@Java import {Kampf}\n\nlabel start:\n    Kampf.los()\n    $ x = await Kampf.start()\n";
        assertEquals(List.of(), VJavaCstParser.parse(source).errors());
    }
}
