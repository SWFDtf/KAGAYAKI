package de.swfdtf.gpu;

import de.swfdtf.graphics.ToneMappingPass;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1435} auf echter GPU: Der Fragment-Shader {@link ToneMappingPass#FRAGMENT_GLSL} liest einen
 * {@code GL_RGBA16F}-Framebuffer mit hochintensiven Primärlichtern (Intensität 16,0), stimmt mit der CPU-Referenz
 * überein und hält den Farbtonwinkel innerhalb von ±3°.
 */
class ToneMappingPassGpuTest {

    private static final float[][] COLORS = {
        {16, 0, 0}, {0, 16, 0}, {0, 0, 16}, {16, 16, 0}, {0, 16, 16}, {16, 0, 16},
        {0.18f, 0.18f, 0.18f}, {4, 2, 1}, {1, 0.2f, 0.05f}, {50, 3, 0}, {0.01f, 0.02f, 0.05f}, {16, 6, 0}};

    @Test
    void gpuToneMappingMatchesCpuAndPreservesPrimaryHue() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int w = COLORS.length;
            float[] data = new float[w * 4];
            for (int i = 0; i < w; i++) {
                data[i * 4] = COLORS[i][0];
                data[i * 4 + 1] = COLORS[i][1];
                data[i * 4 + 2] = COLORS[i][2];
                data[i * 4 + 3] = 1f;
            }
            int src = GlPassSupport.texture(GL30.GL_RGBA16F, w, 1, GL11.GL_RGBA, data);
            int dst = GlPassSupport.texture(GL30.GL_RGBA32F, w, 1, GL11.GL_RGBA, null);
            int fbo = GlPassSupport.framebuffer(dst, w, 1);
            int vao = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vao);
            int prog = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, ToneMappingPass.FRAGMENT_GLSL);
            GL20.glUseProgram(prog);
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, src);
            GL20.glUniform1i(GL20.glGetUniformLocation(prog, "uHdr"), 0);
            GL20.glUniform1f(GL20.glGetUniformLocation(prog, "uExposure"), 1f);
            GL20.glUniform1i(GL20.glGetUniformLocation(prog, "uEncodeSrgb"), 0);
            double worstDiff = 0;
            double worstHue = 0;
            for (ToneMappingPass.Operator op : ToneMappingPass.Operator.values()) {
                for (boolean restore : new boolean[]{true, false}) {
                    GL20.glUniform1i(GL20.glGetUniformLocation(prog, "uOperator"), op.ordinal());
                    GL20.glUniform1i(GL20.glGetUniformLocation(prog, "uHueRestore"), restore ? 1 : 0);
                    GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                    GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
                    float[] out = GlPassSupport.read(w, 1, GL11.GL_RGBA, 4);
                    ToneMappingPass cpu = new ToneMappingPass(op, restore);
                    for (int i = 0; i < w; i++) {
                        double[] ref = cpu.map(COLORS[i][0], COLORS[i][1], COLORS[i][2]);
                        for (int c = 0; c < 3; c++) {
                            float v = out[i * 4 + c];
                            assertFalse(Float.isNaN(v) || Float.isInfinite(v), "NaN/Inf-Pixel");
                            assertTrue(v >= -1e-5f && v <= 1.00001f, "Wertebereich " + v);
                            worstDiff = Math.max(worstDiff, Math.abs(v - ref[c]));
                            assertEquals(ref[c], v, 0.02, op + " restore=" + restore + " Farbe " + i + " Kanal " + c);
                        }
                        if (restore && i < 3) {
                            double hIn = ToneMappingPass.oklabHueDegrees(COLORS[i][0], COLORS[i][1], COLORS[i][2]);
                            double hOut = ToneMappingPass.oklabHueDegrees(out[i * 4], out[i * 4 + 1], out[i * 4 + 2]);
                            double err = ToneMappingPass.hueDistanceDegrees(hIn, hOut);
                            worstHue = Math.max(worstHue, err);
                            assertTrue(err <= 3.0, "GPU: " + op + " Primärlicht " + i + " Δ-Hue " + err);
                        }
                    }
                }
            }
            gl.assertNoGlError();
            System.out.printf("[#1435 GPU] %s: größte Abweichung GPU−CPU %.5f, größte Farbtonabweichung der "
                    + "Primärlichter bei Intensität 16: %.4f°%n", gl.renderer(), worstDiff, worstHue);
        }
    }
}
