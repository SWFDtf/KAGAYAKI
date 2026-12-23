package de.swfdtf.ui;

import de.swfdtf.audio.AudioEngine;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

/** Drag-and-Drop-Codeerzeugung {@code #1361}. */
class AssetDropInserterTest {

    private static final String SCRIPT = "label start:\n    \"Hallo\"\n    \"Welt\"\n";

    private static RichCodeTextArea editor() {
        RichCodeTextArea editor = new RichCodeTextArea();
        editor.layout(new Rect2f(0, 0, 600, 400));
        editor.setText(SCRIPT);
        return editor;
    }

    private static float rowY(RichCodeTextArea editor, int row) {
        return editor.getContentBounds().y() + row * RichCodeTextArea.LINE_HEIGHT + 4.0f;
    }

    @Test
    void droppingRainGeneratesExactPlayMusicCommandThatParses() {
        RichCodeTextArea editor = editor();
        String command = AssetDropInserter.drop(editor, 300.0f, rowY(editor, 1), "assets/audio/bgm/rain.ogg")
                .orElseThrow();
        assertEquals("play music rain fadein 1.0", command);
        assertEquals("label start:\n    \"Hallo\"\n    play music rain fadein 1.0\n    \"Welt\"\n", editor.getText(),
                "Drop mitten in der Zeile zerteilt die Anweisung nicht");
        VJavaAst.ScriptFileAst ast = VJavaParser.parse(Path.of("drop.vjava"), editor.getText());
        assertNotNull(ast);
    }

    @Test
    void droppedImagesAndFontsParseToo() {
        for (String asset : new String[] {"assets/images/bg_room.png", "assets/images/eileen_happy.png",
            "assets/audio/sfx/door.wav", "assets/fonts/noto.ttf"}) {
            RichCodeTextArea editor = editor();
            AssetDropInserter.drop(editor, 500.0f, rowY(editor, 0), asset).orElseThrow();
            assertNotNull(VJavaParser.parse(Path.of("drop.vjava"), editor.getText()), editor.getText());
        }
    }

    @Test
    void bareNameResolvesAtRuntime(@TempDir Path project) throws IOException {
        Path rain = project.resolve("assets/audio/bgm/rain.ogg");
        Files.createDirectories(rain.getParent());
        Files.write(rain, new byte[] {1});
        AudioEngine audio = new AudioEngine();
        try {
            audio.setProjectRoot(project);
            assertEquals(rain.toAbsolutePath().normalize(), audio.resolveAudioPath("rain").toAbsolutePath()
                    .normalize());
        } finally {
            audio.dispose();
        }
    }
}
