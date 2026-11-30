package de.swfdtf.core;

import de.swfdtf.parser.JavaBlockCompiler;
import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.parser.VJavaAst;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1239}: Hot-Swap-Patch-Engine für {@code .vjava}- und {@code @->{...}<<}-Blöcke im Live-Lauf.
 */
class HotSwapPatchEngineTest {

    private static final String SCRIPT = """
            define lena = Character("Lena")
            default entries = 0
            default result = 0

            label start:
                @->{
                    state.set("entries", state.getInt("entries", 0) + 1);
                }<<
                lena "Zeile eins"
                @->{
                    state.set("result", 6 * %s);
                }<<
                lena "Ergebnis [result]"
                return
            """;

    @Test
    void changedJavaBlockMidDialogueTakesEffectOnNextStepWithoutLabelRestart(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("project.vjava.json"), """
                {"name": "HotSwap", "version": "1.0.0", "entryLabel": "start", "defaultLanguage": "deutsch"}
                """, StandardCharsets.UTF_8);
        Path main = dir.resolve("main.vjava");
        Files.writeString(main, SCRIPT.formatted("7"), StandardCharsets.UTF_8);
        VJavaAst.ProjectAst initial = ProjectScanner.scan(dir);
        ScriptSession session = new ScriptSession(initial,
                new EngineAPI(EngineConfig.builder().headless(true).build()));
        session.start();
        ScriptRuntime rt = session.getRuntime();
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, rt.getStatus());
        assertEquals("Zeile eins", rt.getActiveDialogue().interpolatedText());
        int ipBefore = rt.getStatementIndex();
        session.getStateStore().set("playerName", "Mira");

        HotSwapPatchEngine<VJavaAst.ProjectAst> engine = new HotSwapPatchEngine<>(units(initial),
                (ast, changed) -> session.hotSwapProject(ast));

        // Änderung des Berechnungsblocks mitten im Dialog, eingereicht von einem Watcher-Thread
        Files.writeString(main, SCRIPT.formatted("100"), StandardCharsets.UTF_8);
        VJavaAst.ProjectAst updated = ProjectScanner.scan(dir);
        CountDownLatch staged = new CountDownLatch(1);
        boolean[] submitted = new boolean[1];
        Thread watcher = new Thread(() -> {
            submitted[0] = engine.submit(units(updated), updated);
            staged.countDown();
        });
        watcher.start();
        assertTrue(staged.await(5, TimeUnit.SECONDS));
        assertTrue(submitted[0]);
        assertTrue(engine.hasPending());
        // noch nicht eingespielt: der laufende Dialog bleibt unberührt
        assertEquals("Zeile eins", rt.getActiveDialogue().interpolatedText());
        assertEquals(ipBefore, rt.getStatementIndex());

        // nächster Step: Patch an der Step-Grenze einspielen, dann weiter
        HotSwapPatchEngine.PatchReport report = engine.applyAtStepBoundary().orElseThrow();
        assertTrue(report.applied(), report.error());
        assertTrue(report.changedUnits().contains("label:start"));
        assertTrue(report.changedUnits().stream().anyMatch(u -> u.startsWith("java:")));
        assertEquals(ipBefore, rt.getStatementIndex(), "Instruktionszeiger bleibt erhalten");
        session.advance();

        assertEquals("Ergebnis 600", rt.getActiveDialogue().interpolatedText());
        assertEquals(600, session.getStateStore().getInt("result", -1));
        assertEquals(1, session.getStateStore().getInt("entries", -1), "Label wurde nicht neu gestartet");
        assertEquals("Mira", session.getStateStore().getString("playerName", ""));
        assertEquals("start", rt.getCurrentLabel());
        assertEquals(1, engine.generation());
    }

    @Test
    void unchangedSubmitIsIgnoredAndFailedPatchKeepsRunningState() {
        int[] applied = new int[1];
        HotSwapPatchEngine<String> engine = new HotSwapPatchEngine<>(Map.of("a", "x = 1"), (p, changed) -> {
            if (p.equals("broken")) {
                throw new IllegalStateException("Compile-Fehler");
            }
            applied[0]++;
        });
        assertFalse(engine.submit(Map.of("a", "x = 1"), "same"));
        assertTrue(engine.applyAtStepBoundary().isEmpty());

        assertTrue(engine.submit(Map.of("a", "x = 2"), "broken"));
        HotSwapPatchEngine.PatchReport failed = engine.applyAtStepBoundary().orElseThrow();
        assertFalse(failed.applied());
        assertEquals("Compile-Fehler", failed.error());
        assertEquals(0, engine.generation());

        assertTrue(engine.submit(Map.of("a", "x = 2", "b", "neu"), "ok"));
        HotSwapPatchEngine.PatchReport ok = engine.applyAtStepBoundary().orElseThrow();
        assertTrue(ok.applied());
        assertEquals(Set.of("a"), ok.changedUnits());
        assertEquals(Set.of("b"), ok.addedUnits());
        assertEquals(1, applied[0]);
        assertFalse(engine.submit(Map.of("a", "x = 2", "b", "neu"), "again"));
    }

    private static Map<String, String> units(VJavaAst.ProjectAst ast) {
        Map<String, String> out = new LinkedHashMap<>();
        ast.labels().forEach((name, label) -> out.put("label:" + name, label.statements().toString()));
        for (VJavaAst.JavaBlockNode block : JavaBlockCompiler.collectJavaBlocks(ast)) {
            out.put("java:" + block.id(), block.code());
        }
        return out;
    }
}
