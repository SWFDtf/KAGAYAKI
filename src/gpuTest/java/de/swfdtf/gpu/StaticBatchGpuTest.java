package de.swfdtf.gpu;

import de.swfdtf.graphics.StaticBatchCompiler;
import de.swfdtf.graphics.StaticBatchGpuMesh;
import org.joml.Matrix4f;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #1673}: 400 Kacheln, ein VBO und Draw-Call je Material, Culling je Subchunk. */
class StaticBatchGpuTest {

    @Test
    void fourHundredTilesBecomeOneDrawPerMaterialWithSubchunkCulling() {
        float[] quad = {0, 0, 0, 0, 0, 1, 0, 0, 1, 0, 0, 0, 0, 1, 1, 0, 1, 1, 0, 0, 0, 1, 1, 1,
            0, 1, 0, 0, 0, 1, 0, 1};
        int[] indices = {0, 1, 2, 0, 2, 3};
        List<StaticBatchCompiler.Source> sources = new ArrayList<>();
        for (int i = 0; i < 400; i++) {
            sources.add(new StaticBatchCompiler.Source(i % 2 == 0 ? "stone" : "wood", quad, indices,
                    new Matrix4f().translation(i % 20, i / 20, 0)));
        }
        var batches = StaticBatchCompiler.compile(sources);
        assertEquals(2, batches.size());
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int program = GlPassSupport.program("#version 330 core\nlayout(location=0) in vec3 p;\n"
                    + "void main(){ gl_Position = vec4(p.xy / 10.0 - 1.0, 0.0, 1.0);}",
                    "#version 330 core\nout vec4 c;\nvoid main(){ c = vec4(1);}");
            GlPassSupport.framebuffer(GlPassSupport.texture(GL30.GL_RGBA8, 80, 80, GL11.GL_RGBA, null), 80, 80);
            GL20.glUseProgram(program);
            for (boolean culled : new boolean[] {false, true}) {
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                int calls = 0;
                int chunks = 0;
                for (var batch : batches) {
                    assertEquals(200, batch.subchunks().size());
                    var visible = batch.visible(c -> !culled || c.min().x < 10);
                    chunks += visible.size();
                    try (StaticBatchGpuMesh mesh = new StaticBatchGpuMesh(batch)) {
                        calls += mesh.draw(visible);
                    }
                }
                assertEquals(2, calls);
                assertEquals(culled ? 200 : 400, chunks);
                float[] px = GlPassSupport.read(80, 80, GL11.GL_RGBA, 4);
                int lit = 0;
                for (int i = 0; i < 6400; i++) {
                    lit += px[i * 4] > 0.5f ? 1 : 0;
                }
                assertEquals(culled ? 3200 : 6400, lit);
            }
            gl.assertNoGlError();
        }
    }
}
