package de.swfdtf.tools;

import de.swfdtf.audio.AudioDecoder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #2735}: Stille und Lautheit neuer Aufnahmen. */
class Chapter9VoiceImportTest {

    @TempDir
    Path dir;

    private Path take(String name, int silenceMs, double amplitude) throws IOException {
        int rate = 48000;
        short[] pcm = new short[rate * (silenceMs + 3000) / 1000];
        for (int i = rate * silenceMs / 1000; i < pcm.length; i++) {
            pcm[i] = (short) (amplitude * 32767 * Math.sin(2 * Math.PI * 997 * i / rate));
        }
        return Files.write(dir.resolve(name), AudioDecoder.encodeWav(pcm, 1, rate));
    }

    @Test
    void leadingSilenceIsReportedWithMilliseconds() throws IOException {
        // Ein 997-Hz-Sinus mit Amplitude 0,224 liegt bei etwa -16 LUFS.
        assertEquals(List.of(), VoiceImportCheck.check(take("gut.wav", 0, 0.224)));
        List<QaFinding> late = VoiceImportCheck.check(take("spaet.wav", 900, 0.224));
        assertEquals("VO_LEADING_SILENCE_EXCESS", late.get(0).code(), late.toString());
        assertEquals("spaet.wav: 900 ms Stille", late.get(0).message());
        assertEquals("VO_LOUDNESS_OFF", VoiceImportCheck.check(take("leise.wav", 0, 0.02)).get(0).code());
    }
}
