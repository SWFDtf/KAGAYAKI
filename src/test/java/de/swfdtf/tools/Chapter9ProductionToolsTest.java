package de.swfdtf.tools;

import de.swfdtf.parser.ProjectScanner;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #2723 #2728 #2734 #2741 #2742 #2745}. */
class Chapter9ProductionToolsTest {

    @TempDir
    Path dir;

    private static byte[] fontWithFsType(int fsType) {
        ByteBuffer font = ByteBuffer.allocate(40).putInt(0x00010000).putShort((short) 1).position(12);
        font.putInt(0x4F532F32).putInt(0).putInt(28).putInt(12).position(36).putShort((short) fsType);
        return font.array();
    }

    @Test
    void restrictedFontBlocksTheReleaseExport() throws IOException {
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    \"Hallo\"\n    return\n");
        Files.createDirectories(dir.resolve("assets/fonts"));
        Files.write(dir.resolve("assets/fonts/zu.ttf"), fontWithFsType(2));
        Files.write(dir.resolve("assets/fonts/frei.ttf"), fontWithFsType(8));
        assertEquals(List.of("assets/fonts/zu.ttf"), FontLicenseAuditor.restrictedFonts(dir));
        var error = assertThrows(IllegalStateException.class,
                () -> StandaloneBuilder.build(dir, dir.resolve("out"), null));
        assertTrue(error.getMessage().contains("zu.ttf"), error.getMessage());
    }

    @Test
    void xliffChoicesCarrySpeakerAndQuestion() throws IOException {
        Files.writeString(dir.resolve("main.vjava"), "define m = Character(\"Mia\")\nlabel start:\n"
                + "    m \"Kommst du mit?\"\n    menu:\n        \"Ja\":\n            return\n"
                + "        \"Nein\":\n            return\n");
        Path out = dir.resolve("a.xliff");
        new TranslationExportService().exportXliff(ProjectScanner.scan(dir), out);
        String xliff = Files.readString(out);
        assertEquals(2, xliff.split("speaker: m; question: Kommst du mit\\?", -1).length - 1, xliff);
    }

    @Test
    void untranslatedVoiceTakesAreListed() throws IOException {
        Files.writeString(dir.resolve("main.vjava"), "label start:\n    voice \"vo/a.ogg\"\n    \"Eins\"\n"
                + "    voice \"vo/b.ogg\"\n    \"Zwei\"\n");
        Files.createDirectories(dir.resolve("tl/english"));
        Files.writeString(dir.resolve("tl/english/s.vjava"),
                "translate english strings:\n    old \"Eins\"\n    new \"One\"\n");
        Files.createDirectories(dir.resolve("assets/vo"));
        for (String name : List.of("a", "b", "c")) {
            Files.write(dir.resolve("assets/vo/" + name + ".ogg"), new byte[] {1});
        }
        assertEquals(List.of("assets/vo/b.ogg", "assets/vo/c.ogg"),
                VoiceSubtitleCoverage.orphans(ProjectScanner.scan(dir), "assets/vo", "english"));
    }

    private static Path silence(Path file, int millis) throws IOException {
        int data = 8000 * millis / 1000 * 2;
        ByteBuffer wav = ByteBuffer.allocate(44 + data).order(ByteOrder.LITTLE_ENDIAN);
        wav.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + data)
                .put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16).putShort((short) 1)
                .putShort((short) 1).putInt(8000).putInt(16000).putShort((short) 2).putShort((short) 16)
                .put("data".getBytes(StandardCharsets.US_ASCII)).putInt(data);
        return Files.write(file, wav.array());
    }

    @Test
    void shorterTakeMovesTheCuesByTheSameAmount() throws IOException {
        var cues = List.of(new VoiceSubtitleSyncService.SubtitleCue(1000, 2000, "Hallo"));
        var moved = SubtitleRetimer.retime(cues, silence(dir.resolve("alt.wav"), 3000),
                silence(dir.resolve("neu.wav"), 2550));
        assertEquals(550, moved.get(0).startMs());
        assertEquals(1550, moved.get(0).endMs());
    }

    @Test
    void decimalSeparatorsLineUp() {
        assertArrayEquals(new double[] {3, 0, 4},
                TabularAligner.offsets(List.of("12,5", "1.250,00", "3"), Locale.GERMANY, String::length));
        assertArrayEquals(new double[] {3, 0, 4},
                TabularAligner.offsets(List.of("12.5", "1,250.00", "3"), Locale.US, String::length));
    }
}
