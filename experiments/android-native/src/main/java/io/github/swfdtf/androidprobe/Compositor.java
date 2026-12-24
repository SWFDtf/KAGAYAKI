package io.github.swfdtf.androidprobe;

import android.opengl.GLES30;

import java.nio.FloatBuffer;

/**
 * Ueberblendet zwischen dem zuletzt gezeigten und dem neuen Buehnenbild mit dem Shader der Desktop-Engine. Die
 * Buehne wird immer in eine Textur gezeichnet; bei einem neuen Uebergang bleibt das zuletzt gezeigte Bild als
 * Ausgangsbild stehen. Nur im GL-Thread.
 */
final class Compositor {

    private static final int FROM = 0;
    private static final int TO = 1;
    private static final int OUT = 2;

    private final int[] textures = new int[3];
    private final int[] buffers = new int[3];
    private int program;
    private int width;
    private int height;
    private int shown = TO;
    private int from = FROM;
    private int out = OUT;
    private int seen;

    /** Neuer GL-Kontext: alte Namen sind ungueltig. */
    void create(int linked) {
        program = linked;
        textures[0] = 0;
    }

    void resize(int newWidth, int newHeight) {
        if (textures[0] != 0) {
            GLES30.glDeleteFramebuffers(3, buffers, 0);
            GLES30.glDeleteTextures(3, textures, 0);
        }
        width = newWidth;
        height = newHeight;
        GLES30.glGenTextures(3, textures, 0);
        GLES30.glGenFramebuffers(3, buffers, 0);
        for (int i = 0; i < 3; i++) {
            GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, textures[i]);
            GLES30.glTexImage2D(GLES30.GL_TEXTURE_2D, 0, GLES30.GL_RGBA8, width, height, 0, GLES30.GL_RGBA,
                    GLES30.GL_UNSIGNED_BYTE, null);
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_MIN_FILTER, GLES30.GL_LINEAR);
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_S, GLES30.GL_CLAMP_TO_EDGE);
            GLES30.glTexParameteri(GLES30.GL_TEXTURE_2D, GLES30.GL_TEXTURE_WRAP_T, GLES30.GL_CLAMP_TO_EDGE);
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, buffers[i]);
            GLES30.glFramebufferTexture2D(GLES30.GL_FRAMEBUFFER, GLES30.GL_COLOR_ATTACHMENT0,
                    GLES30.GL_TEXTURE_2D, textures[i], 0);
        }
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0);
    }

    /** Das alte Bild ist weg (Groessenaenderung, Laden): der naechste Uebergang beginnt frisch. */
    void reset() {
        shown = TO;
        from = FROM;
        out = OUT;
    }

    /** Danach gezeichnetes landet im neuen Buehnenbild. */
    void begin(Game.Fade fade) {
        if (fade != null && fade.id() != seen) {
            seen = fade.id();
            if (shown == out) {
                out = from;
                from = shown;
            } else {
                int free = from;
                from = shown;
                shown = free;
            }
        }
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, buffers[to()]);
        GLES30.glClear(GLES30.GL_COLOR_BUFFER_BIT);
    }

    private int to() {
        for (int i = 0; i < 3; i++) {
            if (i != from && i != out) {
                return i;
            }
        }
        throw new IllegalStateException("Kein freier Puffer");
    }

    /** Blendet bei Bedarf und bringt das Ergebnis auf den Schirm. */
    void end(Game.Fade fade, int mask, FloatBuffer quad) {
        shown = to();
        if (fade != null && fade.active()) {
            GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, buffers[out]);
            GLES30.glDisable(GLES30.GL_BLEND);
            GLES30.glUseProgram(program);
            GLES30.glVertexAttribPointer(0, 2, GLES30.GL_FLOAT, false, 0, quad);
            GLES30.glEnableVertexAttribArray(0);
            bind(0, "uFromTex", textures[from]);
            bind(1, "uToTex", textures[shown]);
            bind(2, "uMaskTex", mask);
            GLES30.glActiveTexture(GLES30.GL_TEXTURE0);
            float[] color = fade.color();
            GLES30.glUniform1i(at("uMode"), fade.mode());
            GLES30.glUniform1f(at("uProgress"), fade.progress());
            GLES30.glUniform4f(at("uFadeColor"), color[0], color[1], color[2], color[3]);
            GLES30.glUniform2f(at("uResolution"), width, height);
            GLES30.glUniform1f(at("uRampLength"), fade.ramp());
            GLES30.glUniform1i(at("uReverseMask"), fade.reverse() ? 1 : 0);
            GLES30.glUniform1i(at("uSliceCount"), fade.slices());
            GLES30.glUniform1i(at("uHasMask"), mask != 0 ? 1 : 0);
            GLES30.glUniform2f(at("uIrisCenter"), fade.focusX(), fade.focusY());
            GLES30.glUniform1f(at("uCurveBias"), fade.curve());
            GLES30.glDrawArrays(GLES30.GL_TRIANGLE_STRIP, 0, 4);
            shown = out;
        }
        GLES30.glBindFramebuffer(GLES30.GL_READ_FRAMEBUFFER, buffers[shown]);
        GLES30.glBindFramebuffer(GLES30.GL_DRAW_FRAMEBUFFER, 0);
        GLES30.glBlitFramebuffer(0, 0, width, height, 0, 0, width, height, GLES30.GL_COLOR_BUFFER_BIT,
                GLES30.GL_NEAREST);
        GLES30.glBindFramebuffer(GLES30.GL_FRAMEBUFFER, 0);
    }

    private int at(String name) {
        return GLES30.glGetUniformLocation(program, name);
    }

    private void bind(int unit, String name, int texture) {
        GLES30.glActiveTexture(GLES30.GL_TEXTURE0 + unit);
        GLES30.glBindTexture(GLES30.GL_TEXTURE_2D, texture);
        GLES30.glUniform1i(at(name), unit);
    }
}
