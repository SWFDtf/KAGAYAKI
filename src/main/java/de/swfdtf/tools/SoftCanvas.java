package de.swfdtf.tools;

import de.swfdtf.graphics.FontAtlas;
import org.lwjgl.stb.STBIWriteCallback;
import org.lwjgl.stb.STBImage;
import org.lwjgl.stb.STBImageWrite;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

/** Kleine CPU-Leinwand für Build-Bilder (Kontextbilder, Titelkarten): ohne GPU und ohne {@code java.awt}. */
final class SoftCanvas {

    final int width;
    final int height;
    private final byte[] rgba;

    SoftCanvas(int width, int height) {
        this.width = width;
        this.height = height;
        this.rgba = new byte[width * height * 4];
    }

    /** Farbe als {@code #rrggbb} oder {@code #rrggbbaa}. */
    void fill(int x, int y, int w, int h, String color) {
        int[] c = parse(color);
        for (int py = Math.max(0, y); py < Math.min(height, y + h); py++) {
            for (int px = Math.max(0, x); px < Math.min(width, x + w); px++) {
                blend(px, py, c[0], c[1], c[2], c[3]);
            }
        }
    }

    /** Bilddatei auf die ganze Fläche; {@code false}, wenn sie nicht lesbar ist. */
    boolean cover(Path image) throws IOException {
        if (!Files.isRegularFile(image)) {
            return false;
        }
        byte[] bytes = Files.readAllBytes(image);
        ByteBuffer source = MemoryUtil.memAlloc(bytes.length);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            source.put(bytes).flip();
            IntBuffer w = stack.mallocInt(1);
            IntBuffer h = stack.mallocInt(1);
            IntBuffer n = stack.mallocInt(1);
            ByteBuffer pixels = STBImage.stbi_load_from_memory(source, w, h, n, 4);
            if (pixels == null) {
                return false;
            }
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    int i = (y * h.get(0) / height * w.get(0) + x * w.get(0) / width) * 4;
                    blend(x, y, pixels.get(i) & 0xFF, pixels.get(i + 1) & 0xFF, pixels.get(i + 2) & 0xFF,
                            pixels.get(i + 3) & 0xFF);
                }
            }
            STBImage.stbi_image_free(pixels);
            return true;
        } finally {
            MemoryUtil.memFree(source);
        }
    }

    /** Schreibt eine Zeile in Sichtreihenfolge; {@code baseline} ist die Grundlinie. */
    void text(FontAtlas atlas, String line, float x, float baseline, String color) {
        int[] c = parse(color);
        line.codePoints().forEach(atlas::getGlyph);
        byte[] glyphs = atlas.getAtlasRgbaCopy();
        int atlasWidth = atlas.getAtlasWidth();
        int atlasHeight = atlas.getAtlasHeight();
        float pen = x;
        int[] cps = line.codePoints().toArray();
        for (int i = 0; i < cps.length; i++) {
            FontAtlas.GlyphMetrics g = atlas.getGlyph(cps[i]);
            int gx = Math.round(g.u0() * atlasWidth);
            int gy = Math.round(g.v0() * atlasHeight);
            int gw = Math.round((g.u1() - g.u0()) * atlasWidth);
            int gh = Math.round((g.v1() - g.v0()) * atlasHeight);
            for (int py = 0; py < gh; py++) {
                for (int px = 0; px < gw; px++) {
                    int alpha = glyphs[((gy + py) * atlasWidth + gx + px) * 4 + 3] & 0xFF;
                    int tx = Math.round(pen + g.x0()) + px;
                    int ty = Math.round(baseline + g.y0()) + py;
                    if (alpha > 0 && tx >= 0 && ty >= 0 && tx < width && ty < height) {
                        blend(tx, ty, c[0], c[1], c[2], c[3] * alpha / 255);
                    }
                }
            }
            pen += g.advanceWidth() + (i + 1 < cps.length
                    ? atlas.getKerning(cps[i], cps[i + 1], atlas.getBaseSize()) : 0.0f);
        }
    }

    /** RGB-Wert an der Stelle. */
    int rgb(int x, int y) {
        int i = (y * width + x) * 4;
        return (rgba[i] & 0xFF) << 16 | (rgba[i + 1] & 0xFF) << 8 | rgba[i + 2] & 0xFF;
    }

    void writeJpeg(Path file) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteBuffer pixels = MemoryUtil.memAlloc(rgba.length);
        pixels.put(rgba).flip();
        try (STBIWriteCallback sink = STBIWriteCallback.create((context, data, size) -> {
            byte[] chunk = new byte[size];
            STBIWriteCallback.getData(data, size).get(chunk);
            out.writeBytes(chunk);
        })) {
            STBImageWrite.stbi_write_jpg_to_func(sink, 0L, width, height, 4, pixels, 85);
        } finally {
            MemoryUtil.memFree(pixels);
        }
        Files.createDirectories(file.toAbsolutePath().getParent());
        Files.write(file, out.toByteArray());
    }

    private void blend(int x, int y, int r, int g, int b, int a) {
        int i = (y * width + x) * 4;
        rgba[i] = (byte) ((r * a + (rgba[i] & 0xFF) * (255 - a)) / 255);
        rgba[i + 1] = (byte) ((g * a + (rgba[i + 1] & 0xFF) * (255 - a)) / 255);
        rgba[i + 2] = (byte) ((b * a + (rgba[i + 2] & 0xFF) * (255 - a)) / 255);
        rgba[i + 3] = (byte) 0xFF;
    }

    private static int[] parse(String color) {
        String hex = color.startsWith("#") ? color.substring(1) : color;
        if (hex.length() == 3) {
            hex = "" + hex.charAt(0) + hex.charAt(0) + hex.charAt(1) + hex.charAt(1) + hex.charAt(2) + hex.charAt(2);
        }
        long value = Long.parseLong(hex, 16);
        if (hex.length() == 6) {
            value = value << 8 | 0xFF;
        }
        return new int[] {(int) (value >> 24) & 0xFF, (int) (value >> 16) & 0xFF, (int) (value >> 8) & 0xFF,
            (int) value & 0xFF};
    }
}
