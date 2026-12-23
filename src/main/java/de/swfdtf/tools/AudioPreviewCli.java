package de.swfdtf.tools;

import de.swfdtf.audio.AudioDecoder;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * Wandelt eine Audiodatei des Spiels mit dem Decoder der Engine in PCM-WAV um ({@code #5354}). Das IntelliJ-Plugin
 * spielt damit Ogg-Vorbis-Dateien vor, ohne selbst einen Decoder mitzubringen.
 */
public final class AudioPreviewCli {

    private AudioPreviewCli() {
    }

    /**
     * Schreibt die dekodierte Eingabe als 16-Bit-WAV.
     *
     * @param args Eingabedatei ({@code .ogg}/{@code .wav}) und Ausgabedatei
     * @throws IOException wenn Lesen, Dekodieren oder Schreiben scheitert
     */
    public static void main(String[] args) throws IOException {
        if (args.length != 2) {
            throw new IllegalArgumentException("Aufruf: AudioPreviewCli <eingabe> <ausgabe.wav>");
        }
        Files.write(Path.of(args[1]), toWav(AudioDecoder.decode(Path.of(args[0]))));
    }

    static byte[] toWav(AudioDecoder.DecodedAudio audio) {
        short[] samples = audio.pcm16();
        int data = samples.length * 2;
        ByteBuffer wav = ByteBuffer.allocate(44 + data).order(ByteOrder.LITTLE_ENDIAN);
        wav.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + data);
        wav.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16);
        wav.putShort((short) 1).putShort((short) audio.channels()).putInt(audio.sampleRate());
        wav.putInt(audio.sampleRate() * audio.channels() * 2);
        wav.putShort((short) (audio.channels() * 2)).putShort((short) 16);
        wav.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(data);
        for (short sample : samples) {
            wav.putShort(sample);
        }
        return wav.array();
    }
}
