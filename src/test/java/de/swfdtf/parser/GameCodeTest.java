package de.swfdtf.parser;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Eigene {@code .java}-Dateien: Aufruf, await, Ereignisse, Speichern, Sperre, Hot-Reload. */
class GameCodeTest {

    @TempDir
    Path dir;

    private static final String KAMPF = """
            import de.swfdtf.game.*;
            import java.util.*;

            public class Kampf {
                Game game;
                @Save int hp = 100;
                @Save List<String> log = new ArrayList<>();
                int frames;
                String lastLabel = "";
                int loads;
                Await<String> offen;
                int starts;

                @VJava public int angriff(int schaden) { hp -= schaden; log.add("hit " + schaden); return hp; }
                @VJava public int hp() { return hp; }
                @VJava public int frames() { return frames; }
                @VJava public String lastLabel() { return lastLabel; }
                @VJava public int loads() { return loads; }
                @VJava public int starts() { return starts; }
                @VJava public static String gruss(String name) { return "Hallo " + name; }
                @VJava public Await<String> starten() { starts++; offen = new Await<>(); return offen; }
                @VJava public void fertig(String wert) { offen.complete(wert); }
                @VJava public void spaeter(String label) { game.after(1.0, () -> game.jump(label)); }
                @VJava public void unter(String label) { game.call(label, r -> game.vars().set("zurueck", r)); }
                @VJava public void weg(Runnable danach) { danach.run(); }
                @VJava public int kaputt() { int[] a = new int[0]; return a[3]; }
                public int geheim() { return 1; }

                @EveryFrame void tick(double dt) { frames++; }
                @OnLabel("ziel") void ziel() { lastLabel = "ziel"; }
                @OnLoad void geladen() { loads++; }
                @Draw("hud") void hud(GameCanvas canvas) { frames += 1000; }
            }
            """;

    private static final String GEGNER = """
            import de.swfdtf.game.*;

            public class Gegner {
                public String name;
                int hp;

                public Gegner(String name, int hp) { this.name = name; this.hp = hp; }

                @VJava public void treffer(int n) { hp -= n; }
                @VJava public int hp() { return hp; }
            }
            """;

    private static final String RUCKSACK = """
            package inventar;

            import de.swfdtf.game.*;
            import java.util.*;

            public class Rucksack {
                @Save final Map<String, Integer> dinge = new LinkedHashMap<>();

                @VJava public void nimm(String d) { dinge.merge(d, 1, Integer::sum); }
                @VJava public boolean hat(String d) { return dinge.containsKey(d); }
                @VJava public int anzahl() { return dinge.size(); }
            }
            """;

    private static final String SCRIPT = """
            @Java import {Kampf, Gegner, inventar.Rucksack}

            label start:
                $ schaden = Kampf.angriff(5)
                $ wolf = Gegner("Wolf", 30)
                $ baer = new Gegner("Baer", 50)
                wolf.treffer(10)
                Rucksack.nimm("Schluessel")
                if Rucksack.hat("Schluessel"):
                    "Du hast [Rucksack.anzahl()] Ding, [wolf.name] [wolf.hp()], [Kampf.gruss('Mia')]."
                wolf.treffer(5)
                $ r = Kampf.angriff(1)
                "Zwei [wolf.hp()] [Kampf.hp()]"
                $ ergebnis = await Kampf.starten()
                "Ergebnis [ergebnis]"
                "Ende"

            label ziel:
                "Ziel [Kampf.lastLabel()]"

            label unterprogramm:
                "Unten"
                return 7
            """;

    private void write(String path, String content) throws IOException {
        Path file = dir.resolve(path);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content, StandardCharsets.UTF_8);
    }

    private void project(String script) throws IOException {
        write("script.vjava", script);
        write("Kampf.java", KAMPF);
        write("figuren/Gegner.java", GEGNER);
        write("inventar/Rucksack.java", RUCKSACK);
    }

    private ScriptSession session() throws IOException {
        EngineAPI api = new EngineAPI(EngineConfig.builder().headless(true).build());
        return new ScriptSession(ProjectScanner.scan(dir), api);
    }

    private static String text(ScriptSession session) {
        ScriptRuntime.DialoguePrompt dialogue = session.getRuntime().getActiveDialogue();
        return dialogue != null ? dialogue.interpolatedText() : null;
    }

    private static Object eval(ScriptSession session, String expression) {
        return ConditionEvaluator.evaluate(expression, session.getStateStore(), null);
    }

    @Test
    void callsMethodsEverywhere() throws IOException {
        project(SCRIPT);
        ScriptSession session = session();
        session.start();
        assertEquals("Du hast 1 Ding, Wolf 20, Hallo Mia.", text(session));
        assertEquals(95, session.getStateStore().get("schaden"));
        assertThrows(IllegalArgumentException.class, () -> eval(session, "Kampf.geheim()"));
        assertThrows(RuntimeException.class, () -> eval(session, "wolf.getClass()"));
        assertThrows(RuntimeException.class, () -> eval(session, "Kampf.toString()"));
        session.update(0.1);
        assertEquals(1, eval(session, "Kampf.frames()"));
        session.getRuntime().gameDrawers().get(0).draw().accept(null);
        assertEquals(1001, eval(session, "Kampf.frames()"));
    }

    @Test
    void awaitHoldsAndSurvivesSaving() throws IOException {
        project(SCRIPT);
        ScriptSession session = session();
        session.start();
        session.advance();
        session.advance();
        assertEquals(ScriptRuntime.Status.PAUSING, session.getRuntime().getStatus());
        session.advance();
        session.update(0.1);
        assertEquals(ScriptRuntime.Status.PAUSING, session.getRuntime().getStatus());
        session.saveToSlot("w", "w", 0, 0, null);
        eval(session, "Kampf.fertig(\"sieg\")");
        session.update(0.1);
        assertEquals("Ergebnis sieg", text(session));

        ScriptSession loaded = session();
        loaded.loadFromSlot("w");
        assertEquals(ScriptRuntime.Status.PAUSING, loaded.getRuntime().getStatus());
        assertEquals(94, eval(loaded, "Kampf.hp()"));
        assertEquals(1, eval(loaded, "Kampf.starts()"), "Beim Laden wird die Methode erneut aufgerufen");
        assertEquals(1, eval(loaded, "Kampf.loads()"));
        assertEquals(15, eval(loaded, "wolf.hp()"));
        assertEquals(50, eval(loaded, "baer.hp()"));
        assertEquals("Baer", eval(loaded, "baer.name"));
        assertEquals(1, eval(loaded, "Rucksack.anzahl()"));
        eval(loaded, "Kampf.fertig(\"flucht\")");
        loaded.update(0.1);
        assertEquals("Ergebnis flucht", text(loaded));
    }

    @Test
    void rollbackRestoresSaveFieldsAndObjects() throws IOException {
        project(SCRIPT);
        ScriptSession session = session();
        session.start();
        session.advance();
        assertEquals("Zwei 15 94", text(session));
        assertTrue(session.rollback());
        assertEquals(20, eval(session, "wolf.hp()"));
        assertEquals(95, eval(session, "Kampf.hp()"));
        assertTrue(session.rollForward());
        assertEquals(15, eval(session, "wolf.hp()"));
        assertEquals(94, eval(session, "Kampf.hp()"));

        session.start();
        assertEquals(95, eval(session, "Kampf.hp()"), "Neues Spiel beginnt mit frischen Objekten");
    }

    @Test
    void javaControlsTheStory() throws IOException {
        project(SCRIPT);
        ScriptSession session = session();
        session.start();
        session.getRuntime().runExpression("Kampf.spaeter(\"ziel\")");
        session.update(0.5);
        assertTrue(text(session).startsWith("Du hast"));
        session.update(0.6);
        assertEquals("Ziel ziel", text(session));

        session.start();
        session.getRuntime().runExpression("Kampf.unter(\"unterprogramm\")");
        assertEquals("Unten", text(session));
        session.advance();
        assertTrue(text(session).startsWith("Du hast"), text(session));
        assertEquals(7, session.getStateStore().get("zurueck"));
        session.getRuntime().runExpression("Kampf.weg(\"ziel\")");
        assertEquals("Ziel ziel", text(session));
    }

    @Test
    void javaErrorsAreReportedAndTheGameContinues() throws IOException {
        project("""
                @Java import {Kampf}

                label start:
                    $ x = 1
                    $ x = Kampf.kaputt()
                    Kampf.kaputt()
                    if Kampf.kaputt() > 0:
                        "nie"
                    "weiter [x]"
                """);
        ScriptSession session = session();
        List<String> errors = new ArrayList<>();
        session.getRuntime().setGameErrorListener(errors::add);
        session.start();
        assertEquals("weiter 1", text(session));
        assertTrue(errors.get(0).contains("Kampf.java:"), errors.toString());
    }

    @Test
    void duplicateNamesAndCompileErrorsName() throws IOException {
        project(SCRIPT);
        write("andere/Gegner.java", GEGNER);
        VJavaCompileException duplicate = assertThrows(VJavaCompileException.class, () -> session().start());
        assertTrue(duplicate.getMessage().contains("andere/Gegner.java"), duplicate.getMessage());
        assertTrue(duplicate.getMessage().contains("figuren/Gegner.java"), duplicate.getMessage());
        Files.delete(dir.resolve("andere/Gegner.java"));
        write("Kaputt.java", "public class Kaputt {\n    int x = \"a\";\n}\n");
        VJavaCompileException error = assertThrows(VJavaCompileException.class, () -> session().start());
        assertTrue(error.getMessage().contains("Kaputt.java:2"), error.getMessage());
    }

    @Test
    void sandboxRejectsSourceAndBytecode() throws IOException {
        List<String> bodies = List.of(
                "new Thread(() -> { }).start();",
                "java.util.concurrent.CompletableFuture.runAsync(() -> { });",
                "new java.util.Timer();",
                "java.util.List.of(1).parallelStream().count();",
                "System.getProperty(\"user.home\");",
                "Class<?> c = getClass(); try { c.getMethods(); } catch (Exception e) { }",
                "try { java.lang.invoke.MethodHandles.lookup(); } catch (Exception e) { }",
                "try { new java.io.PrintStream(\"x\"); } catch (Exception e) { }",
                "de.swfdtf.parser.ConditionEvaluator.isTruthy(1);");
        for (String body : bodies) {
            write("s.vjava", "@Java import {Boese}\nlabel start:\n    \"x\"\n");
            write("Boese.java", "public class Boese {\n    public void los() {\n        " + body + "\n    }\n}\n");
            VJavaCompileException error =
                    assertThrows(VJavaCompileException.class, () -> session().start(), body);
            assertTrue(error.getMessage().contains("Sandbox"), body + ": " + error.getMessage());
        }
        write("Boese.java", "public class Boese {\n    public native void los();\n}\n");
        assertThrows(VJavaCompileException.class, () -> session().start());
    }

    @Test
    void ordinaryJavaPassesTheBytecodeCheck() throws IOException {
        write("s.vjava", "@Java import {Gut}\nlabel start:\n    \"[Gut.alles()]\"\n");
        write("Gut.java", """
                import de.swfdtf.game.*;
                import java.util.*;
                import java.util.stream.Collectors;

                public class Gut {
                    enum Art { A, B }
                    record Paar(String a, int b) { }

                    @VJava public String alles() {
                        Paar p = new Paar("x", 1);
                        Art art = Art.B;
                        String s = switch (art) { case A -> "a"; case B -> "b"; };
                        Object o = p;
                        if (o instanceof Paar(String a, int b)) { s = s + a + b + p.equals(p); }
                        assert s != null;
                        System.out.println(s);
                        return List.of(1, 2).stream().map(i -> String.valueOf(i)).collect(Collectors.joining("+")) + s
                                + String.format(Locale.ROOT, "%d", 3) + Math.max(1, 2);
                    }
                }
                """);
        ScriptSession session = session();
        session.start();
        assertEquals("1+2bx1true32", text(session));
    }

    @Test
    void fullAccessUnlocksThreadsAndLibraries() throws IOException {
        write("s.vjava", "@Java import {Frei}\nlabel start:\n    \"[Frei.los()]\"\n");
        write("Frei.java", """
                import de.swfdtf.game.*;

                public class Frei {
                    @VJava public String los() throws InterruptedException {
                        Thread t = new Thread(() -> { });
                        t.start();
                        t.join();
                        return "frei";
                    }
                }
                """);
        assertThrows(VJavaCompileException.class, () -> session().start());
        write("project.vjava.json", "{\"title\": \"t\", \"java\": {\"fullAccess\": true}}");
        ScriptSession session = session();
        session.start();
        assertEquals("frei", text(session));
    }

    @Test
    void hotSwapKeepsValuesAndOldVersionOnError() throws IOException {
        project(SCRIPT);
        ScriptSession session = session();
        session.start();
        session.advance();
        write("Kampf.java", "public class Kampf { kaputt }");
        assertThrows(VJavaCompileException.class, () -> session.hotSwapProject(ProjectScanner.scan(dir)));
        assertEquals(94, eval(session, "Kampf.hp()"));

        write("Kampf.java", KAMPF.replace("return hp; }", "return hp * 2; }"));
        write("figuren/Gegner.java", GEGNER.replace("return hp; }", "return hp + 1000; }"));
        session.hotSwapProject(ProjectScanner.scan(dir));
        assertEquals(188, eval(session, "Kampf.hp()"), "neuer Code, alter @Save-Wert");
        assertEquals(1015, eval(session, "wolf.hp()"), "Objekt in Variable nutzt den neuen Code");
        assertTrue(session.rollback());
        assertEquals(1020, eval(session, "wolf.hp()"));
    }

    @Test
    void precompiledCodeNeedsNoSources() throws IOException {
        project(SCRIPT);
        GameBytecode bytecode = GameCodeCompiler.compileToBytecode(dir, false);
        assertEquals("inventar/Rucksack.java", bytecode.sources().get("inventar.Rucksack"));
        VJavaAst.ProjectAst ast = ProjectScanner.scan(dir);
        Files.delete(dir.resolve("Kampf.java"));
        GameCode code = GameCode.load(bytecode, ast.javaImports(), false, getClass().getClassLoader(), "x");
        ScriptRuntime runtime = new ScriptRuntime(ast, new EngineAPI(EngineConfig.builder().headless(true).build()));
        runtime.setGameCode(code);
        runtime.start();
        assertNotNull(runtime.getActiveDialogue());
        assertTrue(runtime.hasGameCode());
    }

    @Test
    void projectsWithoutImportIgnoreJavaFiles() throws IOException {
        write("s.vjava", "label start:\n    \"hallo\"\n");
        write("Kaputt.java", "das ist kein Java");
        ScriptSession session = session();
        session.start();
        assertEquals("hallo", text(session));
        assertTrue(!session.getRuntime().hasGameCode());
        assertNull(session.getStateStore().get(GameHost.SAVE_KEY));
        assertEquals(Map.of(), session.getStateStore().snapshotMap());
    }

    @Test
    void importMustComeFirst() throws IOException {
        write("s.vjava", "label start:\n    \"a\"\n@Java import {X}\n");
        assertThrows(RuntimeException.class, () -> ProjectScanner.scan(dir));
    }
}
