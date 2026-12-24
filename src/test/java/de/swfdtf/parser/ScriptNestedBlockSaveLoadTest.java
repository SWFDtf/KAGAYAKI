package de.swfdtf.parser;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import de.swfdtf.core.EngineAPI;
import de.swfdtf.core.EngineConfig;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Speichern, Laden und Rollback in eingerückten Blöcken: der Ablauf muss an derselben Stelle weitergehen. */
class ScriptNestedBlockSaveLoadTest {

    private static final String SCRIPT = """
            default flag = true
            default n = 0

            label s_if:
                "a"
                if flag:
                    "b"
                    $ flag = false
                    "c"
                else:
                    "x"
                "d"

            label s_else:
                if n > 5:
                    "x"
                elif n > 3:
                    "y"
                else:
                    "a"
                    "b"
                "c"

            label s_menu:
                "a"
                menu:
                    "eins":
                        "b"
                        "c"
                    "zwei":
                        "x"
                "d"

            label s_menu_jump:
                menu:
                    "eins" -> jump s_tail
                "x"

            label s_tail:
                "t"

            label s_while:
                while n < 3:
                    "w[n]"
                    $ n = n + 1
                    "v[n]"
                "ende"

            label s_repeat:
                repeat 3:
                    $ n = n + 1
                    "r[n]"
                "ende"

            label s_match:
                match n:
                    case 7:
                        "x"
                    default:
                        "a"
                        "b"
                "c"

            label s_random:
                random:
                    1:
                        "a"
                        "b"
                    1:
                        "c"
                        "d"
                "e"

            label s_call:
                if flag:
                    "a"
                    call s_sub
                    "d"
                "e"

            label s_sub:
                if n == 0:
                    "b"
                    "c"
                return

            label s_deep:
                repeat 2:
                    if flag:
                        "a"
                        menu:
                            "los":
                                while n < 2:
                                    call s_sub2
                                    $ n = n + 1
                                "b"
                    $ n = 0
                    "c"
                "d"

            label s_sub2:
                repeat 2:
                    "s[n]"
                return

            label s_input:
                if flag:
                    "a"
                    input name "Name?"
                    "hallo [name]"
                "d"
            """;

    private static ScriptSession open(Path dir) throws Exception {
        EngineAPI api = new EngineAPI(EngineConfig.builder().projectDir(dir).headless(true).build());
        return new ScriptSession(ProjectScanner.scan(dir), api);
    }

    private static String describe(ScriptSession s) {
        ScriptRuntime r = s.getRuntime();
        return switch (r.getStatus()) {
            case WAITING_DIALOGUE -> r.getActiveDialogue().interpolatedText();
            case WAITING_MENU -> "menu:" + r.getActiveMenu().options().size();
            case WAITING_INPUT -> "input:" + r.getActiveInput().prompt();
            default -> r.getStatus().name();
        };
    }

    private static void step(ScriptSession s) {
        switch (s.getRuntime().getStatus()) {
            case WAITING_MENU -> s.choose(0);
            case WAITING_INPUT -> s.submitInput("y");
            default -> s.advance();
        }
    }

    private static List<String> rest(ScriptSession s) {
        List<String> seen = new ArrayList<>();
        for (int i = 0; i < 60 && s.getRuntime().getStatus() != ScriptRuntime.Status.ENDED; i++) {
            seen.add(describe(s));
            step(s);
        }
        seen.add(describe(s));
        return seen;
    }

    private static ScriptSession runTo(Path dir, String label, int steps) throws Exception {
        ScriptSession s = open(dir);
        s.start(label);
        for (int i = 0; i < steps; i++) {
            step(s);
        }
        return s;
    }

    @ParameterizedTest
    @ValueSource(strings = {"s_if", "s_else", "s_menu", "s_menu_jump", "s_while", "s_repeat", "s_match", "s_random",
        "s_call", "s_deep", "s_input"})
    void loadingContinuesAtTheSavedPlace(String label, @TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("main.vjava"), SCRIPT);
        int length = rest(runTo(dir, label, 0)).size() - 1;
        assertTrue(length > 1, "script must produce several interactions");
        for (int k = 0; k < length; k++) {
            ScriptSession saved = runTo(dir, label, k);
            saved.quickSave();
            saved.saveToSlot("slot_2", null, 0, 0, null);
            String at = describe(saved);
            List<String> expected = rest(saved);

            saved.quickLoad();
            assertEquals(expected, rest(saved), "quickLoad, same session, step " + k + " at " + at);

            ScriptSession quick = open(dir);
            quick.quickLoad();
            assertEquals(expected, rest(quick), "quickLoad, new session, step " + k + " at " + at);

            ScriptSession slot = open(dir);
            slot.start(label);
            slot.loadFromSlot("slot_2");
            assertEquals(expected, rest(slot), "slot load, new session, step " + k + " at " + at);
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"s_if", "s_else", "s_menu", "s_while", "s_repeat", "s_match", "s_call", "s_deep"})
    void rollbackInsideBlocksReplaysTheSameLines(String label, @TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("main.vjava"), SCRIPT);
        List<String> expected = rest(runTo(dir, label, 0));
        ScriptSession s = runTo(dir, label, 0);
        rest(s);
        int back = 0;
        while (s.rollback()) {
            back++;
            String at = describe(s);
            int from = expected.size() - 2 - back;
            assertTrue(from >= 0, "rolled back too far");
            assertEquals(expected.get(from), at, "rollback " + back);
        }
        assertEquals(expected, rest(s), "replay after rolling back to the start");
    }

    @Test
    void saveAfterRollbackInsideALoopKeepsTheRemainingIterations(@TempDir Path dir) throws Exception {
        Files.writeString(dir.resolve("main.vjava"), SCRIPT);
        ScriptSession s = runTo(dir, "s_repeat", 0);
        rest(s);
        while (s.rollback()) {
            continue;
        }
        s.quickSave();
        ScriptSession t = open(dir);
        t.quickLoad();
        assertEquals(List.of("r1", "r2", "r3", "ende", "ENDED"), rest(t));
    }

    @ParameterizedTest
    @ValueSource(strings = {"s_if", "s_else", "s_menu", "s_while", "s_match", "s_random", "s_call", "s_input"})
    void savesWrittenWithoutBlockInformationStillLoadAtTheSavedPlace(String label, @TempDir Path dir)
            throws Exception {
        Files.writeString(dir.resolve("main.vjava"), SCRIPT);
        int length = rest(runTo(dir, label, 0)).size() - 1;
        for (int k = 0; k < length; k++) {
            ScriptSession saved = runTo(dir, label, k);
            saved.quickSave();
            stripNewFrameFields(dir.resolve("saves").resolve("quick.ksav"));
            List<String> expected = rest(saved);

            ScriptSession old = open(dir);
            old.quickLoad();
            assertEquals(expected, rest(old), "old format, step " + k);
        }
    }

    @Test
    void changedScriptNeverRestartsTheLabel(@TempDir Path dir) throws Exception {
        Path script = dir.resolve("main.vjava");
        Files.writeString(script, SCRIPT);
        runTo(dir, "s_if", 1).quickSave();
        Files.writeString(script, SCRIPT.replace("""
                    if flag:
                        "b"
                        $ flag = false
                        "c"
                    else:
                        "x"
                """, """
                    "neu"
                """));
        ScriptSession s = open(dir);
        s.quickLoad();
        assertEquals(List.of("neu", "d", "ENDED"), rest(s));
    }

    private static void stripNewFrameFields(Path file) throws Exception {
        JsonObject root;
        try (InputStreamReader in = new InputStreamReader(
                new GZIPInputStream(Files.newInputStream(file)), StandardCharsets.UTF_8)) {
            root = JsonParser.parseReader(in).getAsJsonObject();
        }
        for (JsonElement frame : root.getAsJsonObject("scriptPosition").getAsJsonArray("callStack")) {
            List.of("block", "loopRemaining", "loopIterations").forEach(frame.getAsJsonObject()::remove);
        }
        try (OutputStreamWriter out = new OutputStreamWriter(
                new GZIPOutputStream(Files.newOutputStream(file)), StandardCharsets.UTF_8)) {
            out.write(root.toString());
        }
    }
}
