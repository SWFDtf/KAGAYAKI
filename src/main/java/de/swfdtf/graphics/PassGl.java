package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;

/** Gemeinsame GL-Hilfen der Render-Pässe aus Kapitel 3 (Texturen, FBOs, Uniforms). */
final class PassGl {

    private PassGl() {
    }

    /**
     * Legt eine 2D-Textur ohne Inhalt an (Clamp-to-Edge).
     *
     * @param internalFormat internes Format
     * @param width Breite
     * @param height Höhe
     * @param filter Min-/Mag-Filter
     * @return Textur-ID
     */
    static int texture(int internalFormat, int width, int height, int filter) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, tex);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, filter);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, internalFormat, width, height, 0, GL11.GL_RGBA,
                GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
        return tex;
    }

    /**
     * Erzeugt ein FBO mit einer Farbtextur.
     *
     * @param texture Farbtextur
     * @return FBO-ID
     * @throws IllegalStateException wenn das FBO unvollständig ist
     */
    static int framebuffer(int texture) {
        int fbo = GL30.glGenFramebuffers();
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL30.glFramebufferTexture2D(GL30.GL_FRAMEBUFFER, GL30.GL_COLOR_ATTACHMENT0, GL11.GL_TEXTURE_2D, texture, 0);
        if (GL30.glCheckFramebufferStatus(GL30.GL_FRAMEBUFFER) != GL30.GL_FRAMEBUFFER_COMPLETE) {
            throw new IllegalStateException("FBO unvollständig");
        }
        return fbo;
    }

    /**
     * Setzt einen Uniform-Vektor bzw. -Skalar am aktiven Programm (1 bis 4 Komponenten).
     *
     * @param program Programm
     * @param name Uniform-Name
     * @param v Werte
     */
    static void uniform(int program, String name, float... v) {
        int loc = GL20.glGetUniformLocation(program, name);
        switch (v.length) {
            case 1 -> GL20.glUniform1f(loc, v[0]);
            case 2 -> GL20.glUniform2f(loc, v[0], v[1]);
            case 3 -> GL20.glUniform3f(loc, v[0], v[1], v[2]);
            default -> GL20.glUniform4f(loc, v[0], v[1], v[2], v[3]);
        }
    }

    /**
     * Setzt einen Ganzzahl-Uniform (auch Sampler-Einheit).
     *
     * @param program Programm
     * @param name Uniform-Name
     * @param v Wert
     */
    static void uniformInt(int program, String name, int v) {
        GL20.glUniform1i(GL20.glGetUniformLocation(program, name), v);
    }

    /**
     * Bindet ein Ziel-FBO samt Viewport.
     *
     * @param fbo FBO
     * @param width Breite
     * @param height Höhe
     */
    static void target(int fbo, int width, int height) {
        GL30.glBindFramebuffer(GL30.GL_FRAMEBUFFER, fbo);
        GL11.glViewport(0, 0, width, height);
    }
}
