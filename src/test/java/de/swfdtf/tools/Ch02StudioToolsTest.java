package de.swfdtf.tools;

import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptDebugger;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.net.InetAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests zu {@code #1319}, {@code #1329} und {@code #1332}. */
class Ch02StudioToolsTest {

    private static VJavaAst.ProjectAst project(Path dir, String script) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), script, StandardCharsets.UTF_8);
        return ProjectScanner.scan(dir);
    }

    private static EngineAPI engine(Path dir) {
        EngineAPI engine = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        engine.getLogger().setConsoleOutputEnabled(false);
        return engine;
    }

    @Test
    void tenStepMacroReproducesIdenticalDocument(@TempDir Path dir) throws IOException {
        String original = "label start:\n    eva \"Hallo\"\n    return\n";
        StudioCommandPalette palette = new StudioCommandPalette();
        int[] actions = {0};
        palette.register(new StudioCommandPalette.PaletteCommand("studio.save", "Speichern", null, null,
                () -> actions[0]++));
        EditorMacro macro = new EditorMacro();
        EditorMacro.Document recorded = new EditorMacro.Document(original);
        macro.record(recorded, palette, "gotoStart");
        macro.record(recorded, palette, "find", "Hallo");
        macro.record(recorded, palette, "insert", "${gruss}\tWelt".replace("${gruss}", "Moin"));
        macro.record(recorded, palette, "lineEnd");
        macro.record(recorded, palette, "insert", "\n    bo \"\\t\"");
        macro.record(recorded, palette, "lineStart");
        macro.record(recorded, palette, "find", "bo");
        macro.record(recorded, palette, "replaceAll", "eva", "eve");
        macro.record(recorded, palette, "gotoEnd");
        macro.record(recorded, palette, "action", "studio.save");
        assertEquals(10, macro.steps().size());

        Path file = dir.resolve("gruss.kagmacro");
        macro.save(file);
        EditorMacro loaded = EditorMacro.load(file);
        assertEquals(macro.steps(), loaded.steps());
        for (int run = 0; run < 2; run++) {
            EditorMacro.Document copy = new EditorMacro.Document(original);
            loaded.bind(palette, "gruss", () -> copy, Map.of());
            assertTrue(palette.executeById("macro.gruss"));
            assertEquals(recorded.text(), copy.text());
        }
        assertEquals(3, actions[0]);

        EditorMacro parameterized = new EditorMacro();
        Files.writeString(file, "replaceAll\teva\t${name}\n", StandardCharsets.UTF_8);
        parameterized = EditorMacro.load(file);
        EditorMacro.Document doc = new EditorMacro.Document("eva");
        parameterized.play(doc, palette, Map.of("name", "bo"));
        assertEquals("bo", doc.text());
    }

    @Test
    void choiceInSourceViewportMovesTranslationViewportToSameState(@TempDir Path dir) throws IOException {
        VJavaAst.ProjectAst ast = project(dir, """
                label start:
                    menu:
                        "Links":
                            $ weg = 1
                            "Du gehst links."
                        "Rechts":
                            $ weg = 2
                            "Du gehst rechts."
                    return
                """);
        ScriptSession source = new ScriptSession(ast, engine(dir));
        ScriptSession target = new ScriptSession(ast, engine(dir));
        target.getLocalizationManager().registerTranslation("en", "Du gehst rechts.",
                "You slowly and carefully turn towards the right.");
        target.getLocalizationManager().setLanguage("en");
        SplitLanguagePreview preview = new SplitLanguagePreview(source, target, 30);
        assertTrue(preview.inSync());

        preview.choose(1);

        assertTrue(preview.inSync());
        assertEquals("Du gehst rechts.", preview.sourceText());
        assertEquals("You slowly and carefully turn towards the right.", preview.targetText());
        assertEquals(source.getStateStore().get("weg"), target.getStateStore().get("weg"));
        assertTrue(preview.targetOverflows());
    }

    @Test
    @Timeout(30)
    void breakpointHitPausesConnectedClientAtSameStatementWithWatches(@TempDir Path dir)
            throws IOException, InterruptedException {
        VJavaAst.ProjectAst ast = project(dir, """
                default punkte = 0

                label start:
                    $ punkte = 7
                    "Eins."
                    "Zwei."
                    return
                """);
        ScriptRuntime runtime = new ScriptRuntime(ast, engine(dir));
        ScriptDebugger debugger = new ScriptDebugger();
        debugger.attach(runtime);
        BlockingQueue<SharedDebugSession.Message> inbox = new LinkedBlockingQueue<>();
        InetAddress loopback = InetAddress.getLoopbackAddress();
        try (SharedDebugSession.Host host = new SharedDebugSession.Host(debugger, runtime, loopback, "t0k",
                List.of("punkte * 2"));
             SharedDebugSession.Client client = new SharedDebugSession.Client(loopback, host.port(), "t0k",
                     inbox::add)) {
            assertNotNull(next(inbox, "breakpoints"));
            client.addBreakpoint("start", 1);
            for (int i = 0; i < 500 && debugger.getBreakpoints().isEmpty(); i++) {
                host.poll();
                Thread.sleep(10);
            }
            assertEquals(List.of("start:1"), next(inbox, "breakpoints").breakpoints());

            runtime.start();
            SharedDebugSession.Message pause = next(inbox, "paused");
            VJavaAst.Statement statement = debugger.getPausedStatement().orElseThrow();
            assertEquals("start", pause.label());
            assertEquals(statement.sourceFile() + ":" + statement.lineNumber(), pause.location());
            assertEquals("14", pause.watches().get("punkte * 2"));

            client.stepOver();
            SharedDebugSession.Message stepped = null;
            for (int i = 0; i < 500 && stepped == null; i++) {
                host.poll();
                stepped = inbox.poll(10, TimeUnit.MILLISECONDS);
            }
            assertNotNull(stepped);
            assertEquals("paused", stepped.type());
            assertEquals(statement.sourceFile() + ":" + statement.lineNumber(), stepped.location(),
                    "die übersprungene Dialogzeile ist jetzt aktiv");
            assertEquals("Eins.", runtime.getActiveDialogue().interpolatedText());
        }
    }

    private static SharedDebugSession.Message next(BlockingQueue<SharedDebugSession.Message> inbox, String type)
            throws InterruptedException {
        SharedDebugSession.Message message = inbox.poll(5, TimeUnit.SECONDS);
        assertNotNull(message, "keine Nachricht " + type);
        assertEquals(type, message.type());
        return message;
    }
}
