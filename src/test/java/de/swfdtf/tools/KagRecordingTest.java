package de.swfdtf.tools;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Akzeptanztest für {@code #1266}. */
class KagRecordingTest {

    @Test
    void replayingTheSameFileTwiceGivesIdenticalHash(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("s.vjava"), "label start:\n    $p = 0\n    repeat 20:\n        random:\n"
                + "            50:\n                $p = p * 3 + 1\n            50:\n                $p = p + 7\n"
                + "    \"eins\"\n    menu:\n        \"a\":\n            $w = 1\n        \"b\":\n"
                + "            $w = 2\n    \"ende\"\n");
        Supplier<ScriptRuntime> factory = () -> new ScriptRuntime(ProjectScanner.scan(dir));
        KagRecording recording = new KagRecording(42L, "start");
        ScriptRuntime live = factory.get();
        recording.start(live);
        recording.record(live, new KagRecording.Event(KagRecording.Kind.FRAME, 16_666_667L, 0, 0));
        recording.record(live, new KagRecording.Event(KagRecording.Kind.MOUSE, 100, 200, 1));
        recording.record(live, new KagRecording.Event(KagRecording.Kind.CHOICE, 1, 0, 0));
        recording.record(live, new KagRecording.Event(KagRecording.Kind.KEY, 32, 1, 0));
        Path file = dir.resolve("bug.kagrec");
        recording.save(file);

        KagRecording loaded = KagRecording.load(file);
        assertEquals(recording.events(), loaded.events());
        KagRecording.StateSnapshot first = loaded.replayToEnd(factory);
        assertEquals(first, loaded.replayToEnd(factory));
        assertEquals(KagRecording.StateSnapshot.of(live), first);
        assertEquals(2, live.getStateStore().getInt("w", 0));
        assertNotEquals(first, KagRecording.StateSnapshot.of(loaded.replay(factory, 1)));
    }
}
