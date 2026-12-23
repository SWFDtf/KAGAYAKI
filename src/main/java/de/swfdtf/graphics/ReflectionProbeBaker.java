package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL14;
import org.lwjgl.opengl.GL30;

/**
 * Aktualisiert eine Reflection-Probe-Cubemap inkrementell, eine Seite pro Frame ({@code #1678}). Gebacken wird in eine
 * zweite Cubemap; jede Seite erhält sofort ihre Mip-Stufen, getauscht wird erst nach der sechsten Seite.
 */
public final class ReflectionProbeBaker implements AutoCloseable {

    /** Zeichnet eine Würfelfläche in das gebundene Ziel. */
    @FunctionalInterface
    public interface FaceRenderer {
        /**
         * Rendert eine Seite.
         *
         * @param face Index {@code 0..5} in der Reihenfolge {@code +X, -X, +Y, -Y, +Z, -Z}
         * @param size Kantenlänge
         */
        void render(int face, int size);
    }

    private final int size;
    private final int levels;
    private final int[] cubes = new int[2];
    private final int depth = GL30.glGenRenderbuffers();
    private final int drawFbo = GL30.glGenFramebuffers();
    private final int readFbo = GL30.glGenFramebuffers();
    private int front;
    private int nextFace = -1;
    private boolean restart;

    /**
     * Legt beide Cubemaps samt Mip-Kette an.
     *
     * @param size Kantenlänge (Zweierpotenz)
     */
    public ReflectionProbeBaker(int size) {
        if (size < 1 || Integer.bitCount(size) != 1) {
            throw new IllegalArgumentException("Zweierpotenz erwartet: " + size);
        }
        this.size = size;
        this.levels = Integer.numberOfTrailingZeros(size) + 1;
        for (int i = 0; i < 2; i++) {
            cubes[i] = GL11.glGenTextures();
            GL11.glBindTexture(GL13.GL_TEXTURE_CUBE_MAP, cubes[i]);
            for (int level = 0; level < levels; level++) {
                for (int face = 0; face < 6; face++) {
                    GL11.glTexImage2D(GL13.GL_TEXTURE_CUBE_MAP_POSITIVE_X + face, level, GL30.GL_RGBA16F,
                            size >> level, size >> level, 0, GL11.GL_RGBA, GL11.GL_FLOAT, 0L);
                }
            }
            GL11.glTexParameteri(GL13.GL_TEXTURE_CUBE_MAP, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
            GL11.glTexParameteri(GL13.GL_TEXTURE_CUBE_MAP, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL13.GL_TEXTURE_CUBE_MAP, GL12.GL_TEXTURE_MAX_LEVEL, levels - 1);
        }
        GL30.glBindRenderbuffer(GL30.GL_RENDERBUFFER, depth);
        GL30.glRenderbufferStorage(GL30.GL_RENDERBUFFER, GL14.GL_DEPTH_COMPONENT24, size, size);
    }

    /** Fordert eine Neuberechnung an (Tag/Nacht-Sprung, geänderte Architektur). */
    public void requestRebake() {
        if (nextFace < 0) {
            nextFace = 0;
        } else {
            restart = true;
        }
    }

    /**
     * Arbeitet höchstens eine Seite ab; einmal pro Frame aufrufen.
     *
     * @param renderer Szenen-Renderer
     * @return gerenderte Seite oder {@code -1} im Leerlauf
     */
    public int tick(FaceRenderer renderer) {
        if (nextFace < 0) {
            return -1;
        }
        int face = nextFace;
        int back = cubes[1 - front];
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, drawFbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0,
                GL13.GL_TEXTURE_CUBE_MAP_POSITIVE_X + face, back, 0);
        GL30.glFramebufferRenderbuffer(GL30.GL_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL30.GL_RENDERBUFFER, depth);
        GL11.glViewport(0, 0, size, size);
        renderer.render(face, size);
        for (int level = 1; level < levels; level++) {
            GL30.glBindFramebuffer(GL30.GL_READ_FRAMEBUFFER, readFbo);
            GL30.glFramebufferTexture2D(GL30.GL_READ_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0,
                    GL13.GL_TEXTURE_CUBE_MAP_POSITIVE_X + face, back, level - 1);
            GL30.glBindFramebuffer(GL30.GL_DRAW_FRAMEBUFFER, drawFbo);
            GL30.glFramebufferRenderbuffer(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_DEPTH_ATTACHMENT, GL30.GL_RENDERBUFFER,
                    0);
            GL30.glFramebufferTexture2D(GL30.GL_DRAW_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0,
                    GL13.GL_TEXTURE_CUBE_MAP_POSITIVE_X + face, back, level);
            int from = size >> (level - 1);
            GL30.glBlitFramebuffer(0, 0, from, from, 0, 0, from / 2, from / 2, GL11.GL_COLOR_BUFFER_BIT,
                    GL11.GL_LINEAR);
        }
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, 0);
        if (++nextFace == 6) {
            front = 1 - front;
            nextFace = restart ? 0 : -1;
            restart = false;
        }
        return face;
    }

    /**
     * Zuletzt vollständig gebackene Cubemap.
     *
     * @return Textur-ID
     */
    public int cubemap() {
        return cubes[front];
    }

    @Override
    public void close() {
        GL11.glDeleteTextures(cubes);
        GL30.glDeleteRenderbuffers(depth);
        GL30.glDeleteFramebuffers(drawFbo);
        GL30.glDeleteFramebuffers(readFbo);
    }
}
