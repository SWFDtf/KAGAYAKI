package de.swfdtf.graphics;

import org.lwjgl.stb.STBImage;
import org.lwjgl.stb.STBImageWrite;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Path;

/**
 * Lesen und Schreiben von PNG-Dateien als {@code ARGB}-Pixelfeld über STB, ohne {@code java.awt}.
 *
 * <p>Wird von den Bild-Werkzeugen {@link AutoPivotAnalyzer} und {@link ChannelPackerCli} verwendet.
 */
public final class RasterImageFile {

    private RasterImageFile() {
    }

    /**
     * Gelesenes Bild.
     *
     * @param width Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param argb Pixel als {@code ARGB}, zeilenweise
     */
    public record Raster(int width, int height, int[] argb) {
    }

    /**
     * Liest eine Bilddatei und wandelt sie in {@code ARGB} um.
     *
     * @param file Pfad zur Bilddatei
     * @return Bild mit vier Kanälen
     * @throws IOException wenn die Datei nicht gelesen werden kann
     */
    public static Raster read(Path file) throws IOException {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer w = stack.mallocInt(1);
            IntBuffer h = stack.mallocInt(1);
            IntBuffer c = stack.mallocInt(1);
            ByteBuffer data = STBImage.stbi_load(file.toString(), w, h, c, 4);
            if (data == null) {
                throw new IOException("Bild nicht lesbar: " + file + " (" + STBImage.stbi_failure_reason() + ")");
            }
            try {
                int width = w.get(0);
                int height = h.get(0);
                int[] argb = new int[width * height];
                for (int i = 0; i < argb.length; i++) {
                    int o = i * 4;
                    argb[i] = ((data.get(o + 3) & 0xFF) << 24) | ((data.get(o) & 0xFF) << 16)
                            | ((data.get(o + 1) & 0xFF) << 8) | (data.get(o + 2) & 0xFF);
                }
                return new Raster(width, height, argb);
            } finally {
                STBImage.stbi_image_free(data);
            }
        }
    }

    /**
     * Schreibt ein {@code ARGB}-Pixelfeld als PNG mit vier Kanälen.
     *
     * @param file Zieldatei
     * @param width Breite in Pixeln, positiv
     * @param height Höhe in Pixeln, positiv
     * @param argb Pixel als {@code ARGB}, Länge {@code width * height}
     * @throws IOException wenn die Datei nicht geschrieben werden kann
     */
    public static void writePng(Path file, int width, int height, int[] argb) throws IOException {
        ByteBuffer buffer = MemoryUtil.memAlloc(width * height * 4);
        try {
            for (int p : argb) {
                buffer.put((byte) (p >> 16)).put((byte) (p >> 8)).put((byte) p).put((byte) (p >>> 24));
            }
            buffer.flip();
            if (!STBImageWrite.stbi_write_png(file.toString(), width, height, 4, buffer, width * 4)) {
                throw new IOException("PNG nicht schreibbar: " + file);
            }
        } finally {
            MemoryUtil.memFree(buffer);
        }
    }
}
