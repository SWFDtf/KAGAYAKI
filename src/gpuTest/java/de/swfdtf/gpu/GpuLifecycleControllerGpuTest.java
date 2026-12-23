package de.swfdtf.gpu;

import de.swfdtf.core.GpuLifecycleController;
import de.swfdtf.core.GpuLifecycleMachine;
import de.swfdtf.core.GpuRecipeRegistry;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** Zufällige Lebenszyklus-Folgen mit echtem Zerstören und Neuanlegen des GL-Kontexts ({@code #5607}). */
class GpuLifecycleControllerGpuTest {

    private GlTestContext gl;
    private int texture;

    @Test
    void randomEventSequencesNeverTouchDeadContext() {
        GpuRecipeRegistry registry = new GpuRecipeRegistry();
        gl = GlTestContext.create(8, 8);
        texture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        registry.register("tex", () -> texture = 0, () -> {
            texture = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        });
        GpuLifecycleController controller = new GpuLifecycleController(registry);
        Random random = new Random(5607);
        int draws = 0;
        int losses = 0;
        GpuLifecycleMachine.Event[] events = GpuLifecycleMachine.Event.values();
        // Gewichtung je Ereignis in Deklarationsreihenfolge: Frames häufig, Unterbrechungen selten.
        int[] weights = {1, 4, 1, 4, 8, 12, 2};
        int total = java.util.Arrays.stream(weights).sum();
        for (int i = 0; i < 600; i++) {
            int pick = random.nextInt(total);
            int index = 0;
            while (pick >= weights[index]) {
                pick -= weights[index++];
            }
            GpuLifecycleMachine.Event event = events[index];
            if (event == GpuLifecycleMachine.Event.CONTEXT_LOST && gl != null) {
                gl.close();
                gl = null;
                losses++;
            } else if (event == GpuLifecycleMachine.Event.CONTEXT_RESTORED && gl == null) {
                gl = GlTestContext.create(8, 8);
            }
            if (event == GpuLifecycleMachine.Event.DRAW) {
                draws += controller.draw(() -> {
                    assertTrue(gl != null && GL11.glIsTexture(texture), "Ressource ohne Kontext genutzt");
                    GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
                    gl.assertNoGlError();
                }) ? 1 : 0;
            } else {
                controller.signal(event);
            }
        }
        if (gl != null) {
            gl.close();
        }
        System.out.println("Lebenszyklus: " + draws + " Draws, " + losses + " echte Kontextverluste");
        assertTrue(draws > 20 && losses > 5);
    }
}
