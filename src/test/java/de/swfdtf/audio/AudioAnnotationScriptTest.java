package de.swfdtf.audio;

import de.swfdtf.core.EngineLogger;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaAudioAst;
import de.swfdtf.parser.VJavaParseException;
import de.swfdtf.parser.VJavaParser;
import de.swfdtf.state.PreferencesState;
import de.swfdtf.tools.VJavaLinter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AudioAnnotationScriptTest {

    private static final String SCRIPT = """
            @audio_material boden wood
            @audio_material wand gummi
            @audio_portal flur kueche 1.2

            label start:
                play sound "hit.ogg" pitch=0.9..1.1 lpf=4000
                play sound "hit.ogg" lpf=5
                return
            """;

    @Test
    void annotationsAndModifiersParseAndAreChecked(@TempDir Path dir) throws IOException {
        Files.writeString(dir.resolve("main.vjava"), SCRIPT);
        VJavaAst.ScriptFileAst file = VJavaParser.parse(Path.of("main.vjava"), SCRIPT);
        assertEquals(3, file.audioDeclarations().size());
        VJavaAudioAst.AudioPortalDecl portal = (VJavaAudioAst.AudioPortalDecl) file.audioDeclarations().get(2);
        assertEquals(1.2, portal.width(), 1e-9);
        VJavaAst.PlayStatement play = (VJavaAst.PlayStatement) file.labels().get(0).statements().get(0);
        assertEquals(0.9, play.pitchMin(), 1e-9);
        assertEquals(1.1, play.pitchMax(), 1e-9);
        assertEquals(4000.0, play.lowPassHz(), 1e-9);

        List<String> codes = VJavaLinter.lint(dir).issues().stream().map(VJavaLinter.LintIssue::code).toList();
        assertEquals(1, codes.stream().filter("UNKNOWN_ACOUSTIC_MATERIAL"::equals).count(), codes.toString());
        assertEquals(1, codes.stream().filter("INVALID_SOUND_MODIFIER"::equals).count(), codes.toString());

        assertThrows(VJavaParseException.class, () -> VJavaParser.parse(Path.of("a.vjava"),
                "label a:\n    play sound \"x.ogg\" pitch=1.2..0.8\n"));
        assertThrows(VJavaParseException.class, () -> VJavaParser.parse(Path.of("a.vjava"), "@audio_portal a b -1\n"));
    }

    @Test
    void shapedPlaybackFiltersHighTones(@TempDir Path dir) {
        AudioEngine audio = new AudioEngine(dir, new PreferencesState(), null, new EngineLogger(), true);
        audio.init();
        audio.registerInMemoryAudio("hi", AudioDecoder.synthesizeTone(8000.0, 1.0, 48000, 0.8f));
        audio.playShaped("sound", "hi", false, 0.0, 1.0, 0.0, 1.0, 0.0);
        audio.update(0.1);
        float open = audio.getChannel("sound").getCurrentRms();
        audio.playShaped("sound", "hi", false, 0.0, 1.0, 0.0, 1.1, 500.0);
        audio.update(0.1);
        float filtered = audio.getChannel("sound").getCurrentRms();
        assertTrue(open > 0.1f && filtered < open * 0.1f, open + " " + filtered);
        audio.dispose();
    }
}
