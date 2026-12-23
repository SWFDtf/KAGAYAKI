package de.swfdtf.parser;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.lang.management.ManagementFactory;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Akzeptanztests für {@code #1262} bis {@code #1265}. */
class ScriptDebuggerDiagnosticsTest {

    @TempDir
    static Path dir;

    private static ScriptRuntime runtime(String script) {
        try {
            Path project = Files.createTempDirectory(dir, "p");
            Files.writeString(project.resolve("t.vjava"), script);
            return new ScriptRuntime(ProjectScanner.scan(project));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Test
    void logpointInLoopPrintsValuesWithoutPausing() {
        String script = "label start:\n    $gold = 0\n    repeat 200:\n        $gold = gold + 1\n    \"ende\"\n";
        String inner = "label start:\n    $gold = 0\n    call tick\n    call tick\n    call tick\n    \"ende\"\n"
                + "label tick:\n    $gold = gold + 1\n    return\n";
        ScriptRuntime runtime = runtime(inner);
        ScriptDebugger debugger = new ScriptDebugger();
        debugger.attach(runtime);
        List<String> console = new ArrayList<>();
        debugger.setLogSink(console::add);
        debugger.addLogpoint("tick", 1, "Gold={$gold}");
        runtime.start("start");
        assertEquals(List.of("Gold=1", "Gold=2", "Gold=3"), console);
        assertTrue(!debugger.isPaused());

        long plain = best(script, false);
        long logged = best(script, true);
        System.out.println("#1262 Aufpreis ns=" + (logged - plain));
        int cores = Runtime.getRuntime().availableProcessors();
        if (cores >= 8 && ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage() < cores * 0.75) {
            assertTrue(logged - plain < 100_000, "Aufpreis ns=" + (logged - plain));
        }
    }

    private static long best(String script, boolean logpoint) {
        long best = Long.MAX_VALUE;
        for (int i = 0; i < 30; i++) {
            ScriptRuntime runtime = runtime(script);
            ScriptDebugger debugger = new ScriptDebugger();
            debugger.attach(runtime);
            debugger.setLogSink(s -> { });
            if (logpoint) {
                debugger.addLogpoint("start", 2, "Gold={$gold}");
            }
            long t0 = System.nanoTime();
            runtime.start("start");
            best = Math.min(best, System.nanoTime() - t0);
        }
        return best;
    }

    @Test
    void javaBlockWriteToWatchedKeyPausesWithExactLine() {
        ScriptRuntime runtime = runtime("label start:\n"
                + "    @->{\n"
                + "        int a = 1;\n"
                + "        state.set(\"quest_act1\", a);\n"
                + "    }<<\n"
                + "    \"danach\"\n");
        ScriptDebugger debugger = new ScriptDebugger();
        debugger.attach(runtime);
        debugger.watchData("quest_*");
        List<ScriptDebugger.BreakInfo> hits = new ArrayList<>();
        debugger.addStopListener(() -> hits.add(debugger.getLastBreak().orElseThrow()));
        runtime.start("start");
        assertEquals(ScriptDebugger.BreakKind.DATA_WATCH, hits.get(0).kind());
        assertEquals("quest_act1", hits.get(0).detail());
        assertEquals(4, hits.get(0).line());
        assertTrue(debugger.isPaused());
        assertEquals(ScriptRuntime.Status.READY, runtime.getStatus());
        debugger.continueExecution(runtime);
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());
    }

    @Test
    void invalidJumpPausesOnTheStatementBeforeTheCrash() {
        ScriptRuntime runtime = runtime("label start:\n    $x = 1\n    jump nirgendwo\n");
        ScriptDebugger debugger = new ScriptDebugger();
        debugger.attach(runtime);
        debugger.setBreakOnScriptError(true);
        runtime.start("start");
        assertTrue(debugger.isPaused());
        assertEquals(1, runtime.getStatementIndex());
        assertEquals(3, debugger.getLastBreak().orElseThrow().line());
        assertThrows(IllegalArgumentException.class, () -> debugger.continueExecution(runtime));
    }

    @Test
    void missingAssetPausesBeforeFallback() {
        ScriptRuntime runtime = runtime("image bg = \"fehlt.png\"\nlabel start:\n    scene bg\n    \"x\"\n");
        ScriptDebugger debugger = new ScriptDebugger();
        debugger.attach(runtime);
        debugger.setBreakOnMissingAsset(path -> false);
        runtime.start("start");
        assertEquals(ScriptDebugger.BreakKind.MISSING_ASSET, debugger.getLastBreak().orElseThrow().kind());
        assertEquals(0, runtime.getStatementIndex());
    }

    @Test
    void stackFramesShowTheirOwnScope() {
        ScriptRuntime runtime = runtime("label start:\n    local $n = 1\n    call sub\n    \"a\"\n"
                + "label sub:\n    local $n = 2\n    \"b\"\n    return\n");
        runtime.start("start");
        List<ScriptStackInspector.Frame> frames = ScriptStackInspector.frames(runtime);
        assertEquals(2, frames.size());
        assertEquals("start", frames.get(0).label());
        assertEquals(3, frames.get(0).line());
        assertEquals("1", String.valueOf(frames.get(0).variables().get("n")));
        assertEquals("2", String.valueOf(frames.get(1).variables().get("n")));
    }
}
