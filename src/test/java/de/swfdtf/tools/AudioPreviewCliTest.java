package de.swfdtf.tools;

import de.swfdtf.audio.AudioDecoder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Ogg-zu-WAV-Umwandlung der Audio-Vorschau ({@code #5354}).
 */
class AudioPreviewCliTest {

    @Test
    void writesDecodedOggAsWav(@TempDir Path dir) throws IOException {
        Path ogg = Path.of("src/e2eTest/resources/e2e/f04/shared_ogg/theme_440hz.ogg");
        Path wav = dir.resolve("out.wav");
        AudioPreviewCli.main(new String[] {ogg.toString(), wav.toString()});
        AudioDecoder.DecodedAudio expected = AudioDecoder.decode(ogg);
        AudioDecoder.DecodedAudio actual = AudioDecoder.decode(wav);
        assertEquals(expected.sampleRate(), actual.sampleRate());
        assertEquals(expected.channels(), actual.channels());
        assertArrayEquals(expected.pcm16(), actual.pcm16());
    }
}
