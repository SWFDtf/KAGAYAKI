package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.FloatBuffer;

/**
 * OpenGL-Texturen einer {@link GeometryClipmap} ({@code #3836}): je Ebene eine {@code R32F}-Höhentextur und eine
 * {@code RG32F}-Normalentextur (nx, nz) der Kantenlänge {@link GeometryClipmap#size()}, die als toroidale
 * Ring-Puffer per {@code glTexSubImage2D} nur an den neu eintretenden Streifen beschrieben werden. Benötigt einen
 * aktuellen GL-Kontext (3.3 Core oder neuer).
 */
public final class GlGeometryClipmap implements GeometryClipmap.UploadSink, AutoCloseable {

    private final int size;
    private final int[] heightTextures;
    private final int[] normalTextures;
    /** Direkte Stagingpuffer: der {@code float[]}-Overload von LWJGL kopiert bei jedem Aufruf das ganze Array. */
    private final FloatBuffer heightStaging;
    private final FloatBuffer normalStaging;

    /**
     * Legt die Texturen für alle Ebenen an.
     *
     * @param levels Anzahl der Ebenen
     * @param size   Texturkante je Ebene
     */
    public GlGeometryClipmap(int levels, int size) {
        this.size = size;
        heightTextures = new int[levels];
        normalTextures = new int[levels];
        heightStaging = ByteBuffer.allocateDirect(size * size * Float.BYTES).order(ByteOrder.nativeOrder())
                .asFloatBuffer();
        normalStaging = ByteBuffer.allocateDirect(2 * size * size * Float.BYTES).order(ByteOrder.nativeOrder())
                .asFloatBuffer();
        for (int l = 0; l < levels; l++) {
            heightTextures[l] = allocate(GL30.GL_R32F);
            normalTextures[l] = allocate(GL30.GL_RG32F);
        }
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, 0);
    }

    private int allocate(int internalFormat) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internalFormat, size, size, 0,
                internalFormat == GL30.GL_R32F ? GL11.GL_RED : GL30.GL_RG, GL11.GL_FLOAT, (FloatBuffer) null);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_NEAREST);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL11.GL_REPEAT);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL11.GL_REPEAT);
        return tex;
    }

    /**
     * Höhentextur einer Ebene.
     *
     * @param level Ebene
     * @return GL-Textur-ID ({@code R32F})
     */
    public int heightTexture(int level) {
        return heightTextures[level];
    }

    /**
     * Normalentextur einer Ebene.
     *
     * @param level Ebene
     * @return GL-Textur-ID ({@code RG32F}, nx und nz)
     */
    public int normalTexture(int level) {
        return normalTextures[level];
    }

    @Override
    public void upload(int level, int texX, int texZ, int width, int height, float[] heights, float[] normals) {
        GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
        GL11.glPixelStorei(GL11.GL_UNPACK_ROW_LENGTH, 0);
        int texels = width * height;
        heightStaging.clear();
        heightStaging.put(heights, 0, texels).flip();
        normalStaging.clear();
        normalStaging.put(normals, 0, 2 * texels).flip();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, heightTextures[level]);
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, texX, texZ, width, height, GL11.GL_RED, GL11.GL_FLOAT,
                heightStaging);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, normalTextures[level]);
        GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, texX, texZ, width, height, GL30.GL_RG, GL11.GL_FLOAT,
                normalStaging);
    }

    @Override
    public void close() {
        GL11.glDeleteTextures(heightTextures);
        GL11.glDeleteTextures(normalTextures);
    }
}
