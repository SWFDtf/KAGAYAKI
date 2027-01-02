package de.swfdtf.state;

import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.List;

/** Shrinks the oldest thumbnails before a cloud quota overflows ({@code #2275}). */
public final class CloudQuotaBudgeter {

    /** Share of the quota at which shrinking starts. */
    public static final double THRESHOLD = 0.9;

    private static final int MIN_EDGE = 32;

    private CloudQuotaBudgeter() {
    }

    /**
     * Halves old thumbnails until the total is below the threshold or nothing can shrink further.
     *
     * @param thumbnails PNG bytes, oldest first; the newest one is never touched
     * @param otherBytes bytes used by everything else, including the pending upload
     * @param quotaBytes cloud limit
     * @return thumbnails in the same order
     * @throws IOException if a thumbnail cannot be read or written
     */
    public static List<byte[]> fit(List<byte[]> thumbnails, long otherBytes, long quotaBytes) throws IOException {
        List<byte[]> result = new ArrayList<>(thumbnails);
        long total = otherBytes;
        for (byte[] thumbnail : result) {
            total += thumbnail.length;
        }
        long limit = (long) (quotaBytes * THRESHOLD);
        boolean shrunk = true;
        while (total >= limit && shrunk) {
            shrunk = false;
            for (int i = 0; i < result.size() - 1 && total >= limit; i++) {
                byte[] smaller = halve(result.get(i));
                if (smaller.length < result.get(i).length) {
                    total -= result.get(i).length - smaller.length;
                    result.set(i, smaller);
                    shrunk = true;
                }
            }
        }
        return result;
    }

    private static byte[] halve(byte[] png) throws IOException {
        ByteBuffer input = MemoryUtil.memAlloc(png.length);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            input.put(png).flip();
            IntBuffer w = stack.mallocInt(1);
            IntBuffer h = stack.mallocInt(1);
            IntBuffer c = stack.mallocInt(1);
            ByteBuffer pixels = STBImage.stbi_load_from_memory(input, w, h, c, 4);
            if (pixels == null) {
                throw new IOException("unreadable thumbnail");
            }
            try {
                int width = w.get(0) / 2;
                int height = h.get(0) / 2;
                if (Math.min(width, height) < MIN_EDGE) {
                    return png;
                }
                byte[] small = new byte[width * height * 4];
                int row = w.get(0) * 4;
                for (int i = 0; i < small.length; i++) {
                    int at = (i / 4 / width) * 2 * row + (i / 4 % width) * 8 + i % 4;
                    small[i] = (byte) (((pixels.get(at) & 0xFF) + (pixels.get(at + 4) & 0xFF)
                            + (pixels.get(at + row) & 0xFF) + (pixels.get(at + row + 4) & 0xFF)) / 4);
                }
                return SaveManager.encodeRgbaToPng(width, height, small);
            } finally {
                STBImage.stbi_image_free(pixels);
            }
        } finally {
            MemoryUtil.memFree(input);
        }
    }
}
