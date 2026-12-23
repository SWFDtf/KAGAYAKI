package de.swfdtf.gpu;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

/** Kurzschreibweisen für die GPU-Tests zu Kapitel 3 (Paket graphics). */
final class Ch03A2Support {

    private Ch03A2Support() {
    }

    static int use(String fragment) {
        GL30.glBindVertexArray(GL30.glGenVertexArrays());
        int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, fragment);
        GL20.glUseProgram(program);
        return program;
    }

    static int at(int program, String name) {
        return GL20.glGetUniformLocation(program, name);
    }

    static void bind(int program, String name, int unit, int texture) {
        GL13.glActiveTexture(GL13.GL_TEXTURE0 + unit);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL20.glUniform1i(at(program, name), unit);
    }

    static float[] draw(int width, int height) {
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        return GlPassSupport.read(width, height, GL11.GL_RGBA, 4);
    }

    static void target(int width, int height) {
        GlPassSupport.framebuffer(GlPassSupport.texture(GL30.GL_RGBA32F, width, height, GL11.GL_RGBA, null), width,
                height);
    }
}
