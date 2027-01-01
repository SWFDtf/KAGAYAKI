package de.swfdtf.audio;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;

/**
 * Offline-Mixdown in Stems ({@code #2122}): jeder Bus läuft allein durch eine frische {@link AudioBusMatrix}. Ohne
 * Master-Limiter ist der Weg linear, die Summe der Stems entspricht dem gemeinsamen Mix.
 */
public final class StemBouncer {

    private static final int BLOCK = 1024;

    private StemBouncer() {
    }

    /**
     * Rendert die Stems.
     *
     * @param matrix  liefert je Aufruf eine gleich eingestellte Matrix ohne Zustand
     * @param sources Eingangssignal je Bus
     * @param frames  Länge
     * @return Stem je Bus mit Quelle
     */
    public static Map<String, float[]> bounce(Supplier<AudioBusMatrix> matrix, Map<String, float[]> sources,
            int frames) {
        Map<String, float[]> stems = new LinkedHashMap<>();
        for (Map.Entry<String, float[]> source : sources.entrySet()) {
            AudioBusMatrix fresh = matrix.get();
            float[] stem = new float[frames];
            float[] in = new float[BLOCK];
            float[] out = new float[BLOCK];
            for (int at = 0; at < frames; at += BLOCK) {
                int n = Math.min(BLOCK, frames - at);
                java.util.Arrays.fill(in, 0);
                int available = Math.max(0, Math.min(n, source.getValue().length - at));
                if (available > 0) {
                    System.arraycopy(source.getValue(), at, in, 0, available);
                }
                fresh.process(Map.of(source.getKey(), in), out, n);
                System.arraycopy(out, 0, stem, at, n);
            }
            stems.put(source.getKey(), stem);
        }
        return stems;
    }

    /**
     * Schreibt die Stems als 32-Bit-Float-WAV, je Bus eine Datei {@code <Bus>.wav}.
     *
     * @param directory  Zielordner
     * @param stems      Ergebnis von {@link #bounce}
     * @param sampleRate Abtastrate in Hz
     * @return geschriebene Dateien
     * @throws IOException bei Schreibfehlern
     */
    public static List<Path> write(Path directory, Map<String, float[]> stems, int sampleRate) throws IOException {
        Files.createDirectories(directory);
        List<Path> files = new java.util.ArrayList<>();
        for (Map.Entry<String, float[]> stem : stems.entrySet()) {
            ByteBuffer wav = ByteBuffer.allocate(44 + 4 * stem.getValue().length).order(ByteOrder.LITTLE_ENDIAN);
            wav.put(new byte[] {'R', 'I', 'F', 'F'}).putInt(wav.capacity() - 8)
                    .put(new byte[] {'W', 'A', 'V', 'E', 'f', 'm', 't', ' '}).putInt(16)
                    .putShort((short) 3).putShort((short) 1).putInt(sampleRate).putInt(4 * sampleRate)
                    .putShort((short) 4).putShort((short) 32)
                    .put(new byte[] {'d', 'a', 't', 'a'}).putInt(4 * stem.getValue().length);
            for (float x : stem.getValue()) {
                wav.putFloat(x);
            }
            Path file = directory.resolve(stem.getKey() + ".wav");
            Files.write(file, wav.array());
            files.add(file);
        }
        return files;
    }
}
