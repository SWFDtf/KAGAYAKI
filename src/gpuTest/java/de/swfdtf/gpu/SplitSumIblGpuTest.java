package de.swfdtf.gpu;

import de.swfdtf.graphics.SplitSumIbl;
import de.swfdtf.graphics.SplitSumIbl.PrefilteredCube;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1636} auf echter GPU: Die {@code RG16F}-DFG-Tabelle und die vorgefilterte Cubemap (echte
 * {@code GL_RGB16F}-Textur mit Mip-Kette) liefern im White-Furnace-Test bei {@code metallic = 1.0} für
 * {@code roughness = 0.0..1.0} eine Energierückgabe innerhalb von ±2 % von {@code 1.0}.
 */
class SplitSumIblGpuTest {

    private static final int LUT_SIZE = 64;
    private static final int ROUGHNESS_STEPS = 21;
    private static final int VIEW_STEPS = 20;

    private static final String FURNACE_MAIN = """
            out vec4 fragColor;
            void main() {
                float rough = (gl_FragCoord.x - 0.5) / 20.0;
                float nov = (gl_FragCoord.y + 0.5) / 20.0;
                float sinV = sqrt(1.0 - nov * nov);
                vec3 r = vec3(-sinV, nov, 0.0);
                fragColor = vec4(splitSumSpecular(r, nov, rough, vec3(1.0)), 1.0);
            }
            """;

    @Test
    void whiteFurnaceOnTheRealRg16fLutAndPrefilteredCubeStaysWithinTwoPercent() {
        float[] lut = SplitSumIbl.buildDfgLut(LUT_SIZE, 512);
        PrefilteredCube cube = SplitSumIbl.prefilter((x, y, z) -> new double[]{1.0, 1.0, 1.0}, 16, 6, 64);
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int lutTex = SplitSumIbl.GlUpload.uploadDfgLut(lut, LUT_SIZE);
            int cubeTex = SplitSumIbl.GlUpload.uploadCube(cube);
            int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX,
                    SplitSumIbl.FRAGMENT_SHADER_GLSL + FURNACE_MAIN);
            int target = GlPassSupport.texture(GL30.GL_RGBA32F, ROUGHNESS_STEPS, VIEW_STEPS, GL11.GL_RGBA, null);
            int fbo = GlPassSupport.framebuffer(target, ROUGHNESS_STEPS, VIEW_STEPS);
            GL20.glUseProgram(program);
            GL20.glUniform1i(GL20.glGetUniformLocation(program, "uEnv"), 0);
            GL20.glUniform1i(GL20.glGetUniformLocation(program, "uDfg"), 1);
            GL20.glUniform1f(GL20.glGetUniformLocation(program, "uMipCount"), cube.mipCount());
            GL13.glActiveTexture(GL13.GL_TEXTURE0);
            GL11.glBindTexture(GL13.GL_TEXTURE_CUBE_MAP, cubeTex);
            GL13.glActiveTexture(GL13.GL_TEXTURE1);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, lutTex);
            int vao = GL30.glGenVertexArrays();
            GL30.glBindVertexArray(vao);
            GL11.glDisable(GL11.GL_DEPTH_TEST);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
            gl.assertNoGlError();
            float[] out = GlPassSupport.read(ROUGHNESS_STEPS, VIEW_STEPS, GL11.GL_RGBA, 4);
            double worst = 0.0;
            for (int y = 0; y < VIEW_STEPS; y++) {
                for (int x = 0; x < ROUGHNESS_STEPS; x++) {
                    for (int c = 0; c < 3; c++) {
                        worst = Math.max(worst, Math.abs(out[(y * ROUGHNESS_STEPS + x) * 4 + c] - 1.0));
                    }
                }
            }
            System.out.printf("[#1636 GPU] %s: White-Furnace auf echter RG16F-LUT (%dx%d) + RGB16F-Cubemap (%d Mips), "
                            + "%d Punkte (Rauheit 0..1 x N.V): maximale Abweichung von 1.0 = %.5f%n", gl.renderer(),
                    LUT_SIZE, LUT_SIZE, cube.mipCount(), ROUGHNESS_STEPS * VIEW_STEPS, worst);
            assertTrue(worst <= 0.02, "Energierückgabe innerhalb ±2 %: " + worst);
            // Die Texturen sind wirklich RG16F bzw. RGB16F.
            GL13.glActiveTexture(GL13.GL_TEXTURE1);
            assertEquals(GL30.GL_RG16F, GL11.glGetTexLevelParameteri(GL11.GL_TEXTURE_2D, 0,
                    GL11.GL_TEXTURE_INTERNAL_FORMAT));
            GL30.glDeleteVertexArrays(vao);
            GL20.glDeleteProgram(program);
            GL11.glDeleteTextures(new int[]{lutTex, cubeTex, target});
            GL30.glDeleteFramebuffers(fbo);
        }
    }
}
