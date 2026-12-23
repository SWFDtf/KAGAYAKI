package de.swfdtf.gpu;

import de.swfdtf.graphics.MeshIndirectDrawer;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;

/** {@code #1672}: Fallback-Schleife bzw. Indirect-Pfad liefern das Bild der Einzelaufrufe. */
class MeshIndirectDrawerGpuTest {

    @Test
    void availablePathDrawsTheSameImageAsDirectCalls() {
        try (GlTestContext gl = GlTestContext.create(32, 32)) {
            int program = GlPassSupport.program("#version 330 core\nlayout(location=0) in vec2 p;\n"
                    + "void main(){ gl_Position = vec4(p, 0, 1);}",
                    "#version 330 core\nout vec4 c;\nvoid main(){ c = vec4(1);}");
            GlPassSupport.framebuffer(GlPassSupport.texture(GL30.GL_RGBA8, 32, 32, GL11.GL_RGBA, null), 32, 32);
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, GL15.glGenBuffers());
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, new float[] {-1, -1, 0, -1, -1, 0, 0, 0, 1, 0, 0, 1},
                    GL15.GL_STATIC_DRAW);
            GL20.glEnableVertexAttribArray(0);
            GL20.glVertexAttribPointer(0, 2, GL11.GL_FLOAT, false, 8, 0L);
            GL15.glBindBuffer(GL15.GL_ELEMENT_ARRAY_BUFFER, GL15.glGenBuffers());
            GL15.glBufferData(GL15.GL_ELEMENT_ARRAY_BUFFER, new int[] {0, 1, 2}, GL15.GL_STATIC_DRAW);
            GL20.glUseProgram(program);
            GL11.glDrawElements(GL11.GL_TRIANGLES, 3, GL11.GL_UNSIGNED_INT, 0L);
            GL11.glDrawArrays(GL11.GL_TRIANGLES, 3, 3);
            float[] expected = GlPassSupport.read(32, 32, GL11.GL_RGBA, 4);
            GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
            MeshIndirectDrawer drawer = new MeshIndirectDrawer();
            var draws = List.of(new MeshIndirectDrawer.Draw(3, 0, 0), new MeshIndirectDrawer.Draw(3, 0, 3));
            assertEquals(drawer.usesIndirect() ? 1 : 2, drawer.draw(draws));
            assertArrayEquals(expected, GlPassSupport.read(32, 32, GL11.GL_RGBA, 4));
            assertArrayEquals(new int[] {3, 1, 0, 0, 0, 3, 1, 0, 3, 0}, MeshIndirectDrawer.commands(draws));
            System.out.println("MeshIndirectDrawer: indirect=" + drawer.usesIndirect());
            gl.assertNoGlError();
        }
    }
}
