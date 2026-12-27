package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

/**
 * OpenGL-Seitenspeicher für {@link GlyphAtlas} ({@code #2647}): jede Seite ist eine {@code GL_TEXTURE_2D} im
 * Format {@code R8} oder {@code RGBA8}. Benötigt einen aktuellen GL-Kontext.
 */
public final class GlyphAtlasGlStorage implements GlyphAtlas.PageStorage {

    private final Map<Integer, GlyphAtlas.Format> formats = new HashMap<>();

    /** Erzeugt einen leeren Speicher; Texturen entstehen erst durch {@link #allocatePage(int, GlyphAtlas.Format)}. */
    public GlyphAtlasGlStorage() {
    }

    @Override
    public int allocatePage(int size, GlyphAtlas.Format format) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
        boolean red = format == GlyphAtlas.Format.R8;
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, red ? GL30.GL_R8 : GL11.GL_RGBA8, size, size, 0,
                red ? GL11.GL_RED : GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        formats.put(tex, format);
        return tex;
    }

    @Override
    public void upload(int page, int x, int y, int width, int height, byte[] pixels) {
        RenderPipeline2D.flushPendingQuads();
        GlyphAtlas.Format format = formats.get(page);
        ByteBuffer data = MemoryUtil.memAlloc(pixels.length);
        try {
            data.put(pixels).flip();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, page);
            GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 1);
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, x, y, width, height,
                    format == GlyphAtlas.Format.R8 ? GL11.GL_RED : GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, data);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
        } finally {
            MemoryUtil.memFree(data);
        }
    }

    @Override
    public void freePage(int page) {
        RenderPipeline2D.flushPendingQuads();
        formats.remove(page);
        GL11.glDeleteTextures(page);
    }

    /**
     * Liefert die Anzahl derzeit allokierter Seiten dieses Speichers.
     *
     * @return Seitenzahl
     */
    public int livePages() {
        return formats.size();
    }
}
