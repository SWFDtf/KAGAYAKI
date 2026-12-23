package de.swfdtf.gpu;

import de.swfdtf.core.InputLatencyTracker;
import org.junit.jupiter.api.Test;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Latenzmessung über einen echten Buffer-Swap {@code #1393}.
 *
 * <p>GLFW kann keine Tastendrücke synthetisieren. Der Poll-Zeitpunkt wird daher im Test gesetzt; Frame-Start,
 * Simulationsende und der {@code glfwSwapBuffers}-Aufruf werden mit der echten Systemuhr gemessen.</p>
 */
class InputLatencySwapGpuTest {

    @Test
    void hundredFramesWithRealSwapYieldMedianAndP95() {
        try (GlTestContext gl = GlTestContext.create(128, 128)) {
            InputLatencyTracker tracker = new InputLatencyTracker(InputLatencyTracker.DEFAULT_WINDOW_CAPACITY);
            long window = GLFW.glfwGetCurrentContext();
            for (int frame = 0; frame < 100; frame++) {
                long poll = System.nanoTime();
                long tickStart = System.nanoTime();
                GL11.glClearColor(0.1f, 0.2f, 0.3f, 1.0f);
                GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                long simEnd = System.nanoTime();
                GLFW.glfwSwapBuffers(window);
                long swap = System.nanoTime();
                tracker.recordSample(poll, tickStart, simEnd, swap);
            }
            InputLatencyTracker.LatencySnapshot snapshot = tracker.snapshot();
            assertEquals(100, snapshot.sampleCount());
            assertTrue(snapshot.p50Ms() >= 0.0, "Median in ms");
            assertTrue(snapshot.p95Ms() >= snapshot.p50Ms(), "p95 >= Median");
            gl.assertNoGlError();
        }
    }
}
