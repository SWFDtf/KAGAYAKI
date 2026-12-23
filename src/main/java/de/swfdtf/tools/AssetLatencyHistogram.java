package de.swfdtf.tools;

import de.swfdtf.graphics.TextureManager;
import org.lwjgl.opengl.GL11;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;

/**
 * Misst Datei-I/O, STB-Dekodierung und {@code glTexSubImage2D}-Upload getrennt und führt je Phase ein
 * Histogramm zur Ruckel-Diagnose ({@code #1287}).
 */
public final class AssetLatencyHistogram {

    /** Ladephase. */
    public enum Phase {
        /** Datei lesen. */
        IO,
        /** STB-Dekodierung. */
        DECODE,
        /** Textur-Upload. */
        UPLOAD
    }

    /**
     * Dekodiertes Bild vor dem Upload.
     *
     * @param asset       Assetname
     * @param rgba        RGBA8-Pixel
     * @param width       Breite
     * @param height      Höhe
     * @param ioNanos     Lesedauer
     * @param decodeNanos Dekodierdauer
     */
    public record Decoded(String asset, byte[] rgba, int width, int height, long ioNanos, long decodeNanos) {
    }

    /**
     * Messwerte eines Ladevorgangs.
     *
     * @param asset       Assetname
     * @param ioNanos     Lesedauer
     * @param decodeNanos Dekodierdauer
     * @param uploadNanos Uploaddauer
     */
    public record Load(String asset, long ioNanos, long decodeNanos, long uploadNanos) {
        /**
         * Anzeigezeile.
         *
         * @return Millisekunden je Phase
         */
        public String format() {
            return String.format(Locale.ROOT, "%s | I/O %.2f ms | Dekodierung %.2f ms | Upload %.2f ms",
                    asset, ioNanos / 1e6, decodeNanos / 1e6, uploadNanos / 1e6);
        }
    }

    /** Lädt dekodierte Pixel in eine Textur (auf dem GL-Thread aufzurufen). */
    @FunctionalInterface
    public interface Uploader {
        /**
         * Führt den Upload aus.
         *
         * @param rgba   direkter RGBA8-Puffer
         * @param width  Breite
         * @param height Höhe
         */
        void upload(ByteBuffer rgba, int width, int height);
    }

    private static final double[] BOUNDS_MS = {1, 2, 4, 8, 16, 33, 66, 133};

    private final long[][] buckets = new long[Phase.values().length][BOUNDS_MS.length + 1];
    private final List<Load> loads = new ArrayList<>();

    /** Erzeugt ein leeres Histogramm. */
    public AssetLatencyHistogram() {
    }

    /**
     * Upload per {@code glTexSubImage2D} in die gebundene 2D-Textur passender Größe; wartet mit
     * {@code glFinish}, damit die Messung die Übertragung enthält.
     *
     * @return GL-Uploader
     */
    public static Uploader glSubImageUploader() {
        return (rgba, width, height) -> {
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, width, height, GL11.GL_RGBA,
                    GL11.GL_UNSIGNED_BYTE, rgba);
            GL11.glFinish();
        };
    }

    /**
     * Liest und dekodiert asynchron.
     *
     * @param file     Bilddatei
     * @param executor Hintergrund-Executor
     * @return Ergebnis mit getrennten Zeiten
     */
    public CompletableFuture<Decoded> decodeAsync(Path file, Executor executor) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                long t0 = System.nanoTime();
                byte[] bytes = Files.readAllBytes(file);
                long t1 = System.nanoTime();
                int[] size = new int[2];
                byte[] rgba = TextureManager.decodeImageBytesRgba(bytes, size, file.toString());
                long t2 = System.nanoTime();
                return new Decoded(file.getFileName().toString(), rgba, size[0], size[1], t1 - t0, t2 - t1);
            } catch (IOException ex) {
                throw new UncheckedIOException(ex);
            }
        }, executor);
    }

    /**
     * Lädt ein dekodiertes Bild hoch und verbucht alle drei Phasen.
     *
     * @param decoded  dekodiertes Bild
     * @param uploader Upload-Funktion
     * @return Messwerte
     */
    public Load upload(Decoded decoded, Uploader uploader) {
        ByteBuffer buffer = MemoryUtil.memAlloc(decoded.rgba().length);
        try {
            buffer.put(decoded.rgba()).flip();
            long t0 = System.nanoTime();
            uploader.upload(buffer, decoded.width(), decoded.height());
            Load load = new Load(decoded.asset(), decoded.ioNanos(), decoded.decodeNanos(), System.nanoTime() - t0);
            record(load);
            return load;
        } finally {
            MemoryUtil.memFree(buffer);
        }
    }

    /**
     * Verbucht eine fertige Messung.
     *
     * @param load Messwerte
     */
    public synchronized void record(Load load) {
        loads.add(load);
        add(Phase.IO, load.ioNanos());
        add(Phase.DECODE, load.decodeNanos());
        add(Phase.UPLOAD, load.uploadNanos());
    }

    /**
     * Klassenzähler einer Phase.
     *
     * @param phase Phase
     * @return Zähler je Klasse (Obergrenzen 1, 2, 4, 8, 16, 33, 66, 133 ms, Rest)
     */
    public synchronized long[] counts(Phase phase) {
        return buckets[phase.ordinal()].clone();
    }

    /**
     * Anzeige mit Einzelwerten und Histogramm.
     *
     * @return Text
     */
    public synchronized String render() {
        StringBuilder out = new StringBuilder();
        loads.forEach(load -> out.append(load.format()).append('\n'));
        for (Phase phase : Phase.values()) {
            out.append(phase);
            for (int i = 0; i <= BOUNDS_MS.length; i++) {
                String bound = i < BOUNDS_MS.length ? "<" + (int) BOUNDS_MS[i] : ">=133";
                out.append(' ').append(bound).append("ms:").append(buckets[phase.ordinal()][i]);
            }
            out.append('\n');
        }
        return out.toString();
    }

    private void add(Phase phase, long nanos) {
        int i = 0;
        while (i < BOUNDS_MS.length && nanos / 1e6 >= BOUNDS_MS[i]) {
            i++;
        }
        buckets[phase.ordinal()][i]++;
    }
}
