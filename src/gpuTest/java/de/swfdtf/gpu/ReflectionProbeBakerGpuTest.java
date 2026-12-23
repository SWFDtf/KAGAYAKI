package de.swfdtf.gpu;

import de.swfdtf.graphics.ReflectionProbeBaker;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL13;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** {@code #1678}: Sechs Frames, eine Seite je Frame, kein Frame über 1,5 ms. */
class ReflectionProbeBakerGpuTest {

    @Test
    void rebakeSpreadsOverSixFramesWithoutSpike() {
        try (GlTestContext gl = GlTestContext.create(64, 64);
                ReflectionProbeBaker baker = new ReflectionProbeBaker(128)) {
            ReflectionProbeBaker.FaceRenderer scene = (face, size) -> {
                GL11.glClearColor(face / 5f, 1, 0, 1);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT | GL11.GL_DEPTH_BUFFER_BIT);
            };
            baker.requestRebake();
            for (int i = 0; i < 12; i++) {
                if (baker.tick(scene) < 0) {
                    baker.requestRebake();
                }
            }
            GL11.glFinish();
            while (baker.tick(scene) >= 0) {
                GL11.glFinish();
            }
            int before = baker.cubemap();
            baker.requestRebake();
            long worst = 0;
            for (int face = 0; face < 6; face++) {
                assertEquals(before, baker.cubemap(), "Tausch erst nach Seite 6");
                long start = System.nanoTime();
                assertEquals(face, baker.tick(scene));
                GL11.glFinish();
                worst = Math.max(worst, System.nanoTime() - start);
            }
            assertEquals(-1, baker.tick(scene));
            assertNotEquals(before, baker.cubemap());
            GL11.glBindTexture(GL13.GL_TEXTURE_CUBE_MAP, baker.cubemap());
            float[] texel = new float[4];
            GL11.glGetTexImage(GL13.GL_TEXTURE_CUBE_MAP_POSITIVE_X + 3, 7, GL11.GL_RGBA, GL11.GL_FLOAT, texel);
            assertEquals(0.6f, texel[0], 0.01f);
            System.out.printf("Probe-Bake: längster Frame (CPU+GPU) %.3f ms%n", worst / 1e6);
            assertTrue(worst < 1_500_000, "Spike: " + worst);
            gl.assertNoGlError();
        }
    }
}
