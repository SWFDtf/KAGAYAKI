package de.swfdtf.audio;

import de.swfdtf.parser.ProjectScanner;
import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaParseException;
import de.swfdtf.parser.VJavaParser;
import de.swfdtf.tools.VJavaLinter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AudioSnapshotScriptTest {

    private static final String SCRIPT = """
            audio_snapshot tunnel:
                bus_parameter music gain -20

            label start:
                apply_snapshot "tunnel" over 1.2s
                "Drinnen."
                apply_snapshot "tunel"
            """;

    @Test
    void scriptFadesTheMixAndLinterRejectsUnknownNames(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), SCRIPT);
        var issues = VJavaLinter.lint(ProjectScanner.scan(dir)).issues().stream()
                .filter(i -> "UNKNOWN_AUDIO_SNAPSHOT".equals(i.code())).toList();
        assertEquals(1, issues.size());
        assertEquals(7, issues.getFirst().lineNumber());

        ScriptRuntime runtime = new ScriptRuntime(ProjectScanner.scan(dir));
        try (AudioEngine audio = new AudioEngine(dir, true)) {
            audio.init();
            runtime.setAudioBridge(audio.createScriptAudioBridge());
            Object before = audio.captureAudioSnapshot();
            float full = audio.getChannel("music").getChannelMixGain();
            runtime.start();
            audio.update(0.6);
            assertEquals(Math.pow(10, -10 / 20.0), audio.getChannel("music").getChannelMixGain() / full, 0.01);
            audio.update(0.6);
            assertEquals(0.1, audio.getChannel("music").getChannelMixGain() / full, 0.005);
            audio.restoreAudioSnapshot(before);
            assertEquals(1.0, audio.getChannel("music").getChannelMixGain() / full, 0.005);
        }
    }

    @Test
    void parserRejectsLoudBoostsAndBadSyntax() {
        assertThrows(VJavaParseException.class, () -> VJavaParser.parse(Path.of("a.vjava"),
                "audio_snapshot a:\n    bus_parameter music gain 3\n"));
        assertThrows(VJavaParseException.class, () -> VJavaParser.parse(Path.of("a.vjava"),
                "label start:\n    apply_snapshot tunnel\n"));
        assertTrue(VJavaParser.parse(Path.of("a.vjava"), "label start:\n    apply_snapshot \"a\" over 2s\n")
                .labels().size() == 1);
    }
}
