package de.swfdtf.web.sub.de.swfdtf.audio;

import java.io.IOException;
import java.nio.file.Path;

/**
 * Web-Ersatz für {@code de.swfdtf.audio.AudioDecoder}: STB (LWJGL) gibt es im Browser nicht, der Linter meldet
 * Stems dort wie unlesbare Dateien. Die Wiedergabe übernimmt {@code de.swfdtf.web.audio.WebAudioMixer}.
 */
public final class AudioDecoder {

    /**
     * Entspricht {@code AudioDecoder.DecodedAudio}.
     *
     * @param monoOrInterleavedFloat Samples
     * @param pcm16                  Samples als PCM16
     * @param channels               Kanäle
     * @param sampleRate             Abtastrate
     * @param durationSeconds        Dauer
     */
    public record DecodedAudio(float[] monoOrInterleavedFloat, short[] pcm16, int channels, int sampleRate,
                               double durationSeconds) {

        /**
         * Frames je Kanal.
         *
         * @return Anzahl
         */
        public int frameCount() {
            return pcm16.length / channels;
        }
    }

    private AudioDecoder() {
    }

    /**
     * Im Browser nicht verfügbar.
     *
     * @param file Datei
     * @return nie
     * @throws IOException immer
     */
    public static DecodedAudio decode(Path file) throws IOException {
        throw new IOException("Audio-Dekodierung fehlt im Browser: " + file);
    }
}
