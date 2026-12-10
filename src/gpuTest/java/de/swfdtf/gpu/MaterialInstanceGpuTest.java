package de.swfdtf.gpu;

import de.swfdtf.graphics.MaterialInstance;
import de.swfdtf.graphics.MaterialInstance.Param;
import de.swfdtf.graphics.MaterialInstance.ParamKind;
import de.swfdtf.graphics.MaterialInstance.Store;
import de.swfdtf.graphics.MaterialInstance.Template;
import de.swfdtf.graphics.ShaderGraphCompiler;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL15;

import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/**
 * Ziel {@code #4638} mit echtem GL-Puffer: Jeder Upload ist genau ein {@code glBufferSubData} in einen
 * {@code 20 000 × 64}-Byte-Puffer. OpenGL 4.1 (Apple M3) kennt keine Shader-Storage-Buffer (ab 4.3); der Puffer
 * steht stellvertretend für den Material-SSBO, die Upload-Zählung und der Inhalt sind davon unabhängig.
 */
class MaterialInstanceGpuTest {

    @Test
    void oneBufferSubDataCallPerChangedInstanceAndGpuBufferEqualsCpuMirror() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int stride = 64;
            int slots = 10_001;
            int buffer = GL15.glGenBuffers();
            GL15.glBindBuffer(GL15.GL_ARRAY_BUFFER, buffer);
            GL15.glBufferData(GL15.GL_ARRAY_BUFFER, (long) slots * stride, GL15.GL_DYNAMIC_DRAW);
            int[] glCalls = {0};
            Store store = new Store(slots, stride, (offset, data) -> {
                GL15.glBufferSubData(GL15.GL_ARRAY_BUFFER, offset, data);
                glCalls[0]++;
            });
            Template template = new Template("pbr",
                    ShaderGraphCompiler.compile(ShaderGraphCompiler.pbrStandardGraph()), List.of(
                    new Param("metallic", ParamKind.FLOAT, new float[]{0.0f}),
                    new Param("roughness", ParamKind.FLOAT, new float[]{0.5f}),
                    new Param("tint", ParamKind.COLOR, new float[]{1, 1, 1, 1}),
                    new Param("baseColor", ParamKind.TEXTURE, new float[]{0})));
            store.register(template);
            List<MaterialInstance> all = new ArrayList<>();
            for (int i = 0; i < 10_000; i++) {
                all.add(store.instantiate(template));
            }
            store.flush();
            assertEquals(1, glCalls[0], "10 000 unveränderte Instanzen: nur der Template-Standard");
            List<MaterialInstance> changed = new ArrayList<>();
            long start = System.nanoTime();
            for (int i = 0; i < 500; i++) {
                MaterialInstance m = all.get(i * 19);
                m.set("metallic", i / 500f).set("tint", 0.1f, 0.2f, 0.3f, 1f).setTexture("baseColor", 1000 + i);
                changed.add(m);
            }
            int before = glCalls[0];
            store.flush();
            long nanos = System.nanoTime() - start;
            assertEquals(500, glCalls[0] - before, "genau ein glBufferSubData je geänderter Instanz");
            gl.assertNoGlError();

            for (MaterialInstance m : changed) {
                ByteBuffer gpu = ByteBuffer.allocateDirect(stride).order(ByteOrder.nativeOrder());
                GL15.glGetBufferSubData(GL15.GL_ARRAY_BUFFER, (long) m.recordIndex() * stride, gpu);
                ByteBuffer cpu = store.record(m);
                for (int i = 0; i < stride; i++) {
                    assertEquals(cpu.get(i), gpu.get(i), "Datensatz " + m.recordIndex() + " Byte " + i);
                }
            }
            System.out.printf("[#4638 GPU] %s: 10000 Instanzen = %d Pipeline; 500 Änderungen = %d "
                    + "glBufferSubData-Aufrufe in %.2f ms%n", gl.renderer(), store.pipelineCount(),
                    glCalls[0] - before, nanos / 1e6);
            GL15.glDeleteBuffers(buffer);
        }
    }
}
