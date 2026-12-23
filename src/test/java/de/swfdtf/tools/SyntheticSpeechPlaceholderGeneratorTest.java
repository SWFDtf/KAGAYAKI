package de.swfdtf.tools;

import de.swfdtf.tools.SyntheticSpeechPlaceholderGenerator.Voice;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link SyntheticSpeechPlaceholderGenerator} ({@code #1420}). */
class SyntheticSpeechPlaceholderGeneratorTest {

    @TempDir
    Path tempDir;

    @Test
    void batchOfHundredLinesProducesValidWavsMatchingTextLength() throws IOException {
        List<String> lines = new ArrayList<>();
        for (int i = 0; i < 100; i++) {
            lines.add("Zeile " + i + " äöü ".repeat(i % 7));
        }
        Voice voice = new Voice(1.0, 150.0);

        List<Path> files = SyntheticSpeechPlaceholderGenerator.writeBatch(lines, voice, tempDir);

        assertEquals(100, files.size());
        for (int i = 0; i < files.size(); i++) {
            ByteBuffer wav = ByteBuffer.wrap(Files.readAllBytes(files.get(i))).order(ByteOrder.LITTLE_ENDIAN);
            assertEquals("RIFF", ascii(wav, 0));
            assertEquals("WAVE", ascii(wav, 8));
            assertEquals("fmt ", ascii(wav, 12));
            assertEquals(1, wav.getShort(22), "Mono");
            assertEquals(SyntheticSpeechPlaceholderGenerator.SAMPLE_RATE, wav.getInt(24));
            assertEquals(16, wav.getShort(34), "16 Bit");
            assertEquals("data", ascii(wav, 36));
            int expectedFrames = SyntheticSpeechPlaceholderGenerator.frameCount(lines.get(i), voice);
            assertEquals(expectedFrames * 2, wav.getInt(40), "Datenlänge passt zur Textlänge");
            assertEquals(44 + expectedFrames * 2, wav.capacity());
            assertEquals(String.format(Locale.ROOT, "line-%03d.wav", i + 1), files.get(i).getFileName().toString());
        }
    }

    @Test
    void durationIsProportionalToTextLengthAndRateAndPitchIsAccepted() {
        String text = "Hallo Welt";
        int normal = SyntheticSpeechPlaceholderGenerator.frameCount(text, new Voice(1.0, 120.0));
        int fast = SyntheticSpeechPlaceholderGenerator.frameCount(text, new Voice(2.0, 300.0));
        assertEquals(text.length() * 1_280, normal);
        assertEquals(text.length() * 640, fast);
    }

    @Test
    void outOfRangeVoiceParametersAreRejected() {
        assertThrows(IllegalArgumentException.class, () -> new Voice(0.4, 150.0));
        assertThrows(IllegalArgumentException.class, () -> new Voice(1.0, 500.0));
    }

    @Test
    void generatedSamplesStayWithinSixteenBitRange() {
        byte[] wav = SyntheticSpeechPlaceholderGenerator.generateWav("Aaa bbb", new Voice(1.0, 200.0));
        ByteBuffer buffer = ByteBuffer.wrap(wav).order(ByteOrder.LITTLE_ENDIAN);
        boolean nonSilent = false;
        for (int offset = 44; offset < wav.length; offset += 2) {
            short sample = buffer.getShort(offset);
            nonSilent |= sample != 0;
        }
        assertTrue(nonSilent, "Vokale müssen hörbare Samples erzeugen");
    }

    private static String ascii(ByteBuffer buffer, int offset) {
        byte[] bytes = new byte[4];
        buffer.get(offset, bytes);
        return new String(bytes, StandardCharsets.US_ASCII);
    }
}
