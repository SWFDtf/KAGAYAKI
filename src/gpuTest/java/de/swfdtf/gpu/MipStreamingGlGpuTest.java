package de.swfdtf.gpu;

import de.swfdtf.core.MipStreamingController;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.Test;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;

import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1708} auf echter GPU: eine 4096²-RGBA8-Textur wird mit dem {@link MipStreamingController} gestreamt.
 * Zunächst liegen nur die Stufen ab dem Basislevel (64 Pixel), {@code GL_TEXTURE_BASE_LEVEL} zeigt darauf; danach
 * werden die höheren Stufen je Schritt nachgeladen und das Basislevel gesenkt. Geprüft werden keine GL-Fehler, der
 * Residenz-Anteil beim Szeneneintritt und die Zeit bis zur vollen Auflösung (Schwelle 250 ms, nur auf ruhigen
 * Rechnern).
 */
class MipStreamingGlGpuTest {

    private static final int SIZE = 4096;
    private static final long BUDGET = 32L * 1024 * 1024;

    @Test
    void streamsFullMipChainWithBaseLevelWithinBudgetAndNoGlError() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            int texture = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR_MIPMAP_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, 12);

            MipStreamingController controller = new MipStreamingController(BUDGET);
            controller.register("tex", SIZE, SIZE);
            int base = controller.baseLevel("tex");
            // Bis zur Basis sind die Stufen ab 64 Pixel vollständig; sie bilden die lauffähige Startkette.
            for (int level = base; level < controller.levelCount("tex"); level++) {
                upload(level, SIZE >> level);
            }
            GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_BASE_LEVEL, base);
            gl.assertNoGlError();
            long entryBytes = controller.residentBytes();
            assertTrue(entryBytes * 2 <= controller.fullBytes(), "Residenz beim Eintritt zu groß");

            controller.request("tex", 1.0, (double) SIZE * SIZE, true);
            long start = System.nanoTime();
            int steps = 0;
            while (controller.baseLevel("tex") != 0 && steps < 100) {
                List<MipStreamingController.Upload> uploads = controller.step();
                for (MipStreamingController.Upload upload : uploads) {
                    upload(upload.level(), SIZE >> upload.level());
                }
                GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_BASE_LEVEL, controller.baseLevel("tex"));
                steps++;
                if (controller.baseLevel("tex") != 0) {
                    controller.request("tex", 1.0, (double) SIZE * SIZE, true);
                }
            }
            GL11.glFinish();
            long elapsedMs = (System.nanoTime() - start) / 1_000_000L;

            assertEquals(0, controller.baseLevel("tex"));
            assertEquals(controller.fullBytes(), controller.residentBytes());
            gl.assertNoGlError();
            System.out.printf("MipStreaming: %d Schritte, %d ms bis volle Auflösung, Residenz %d -> %d Byte%n",
                    steps, elapsedMs, entryBytes, controller.residentBytes());
            int cores = Runtime.getRuntime().availableProcessors();
            double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
            Assumptions.assumeTrue(cores >= 8 && load >= 0 && load < 0.75 * cores, "Zeitgrenze nur ruhig");
            assertTrue(elapsedMs < 250, elapsedMs + " ms");
            GL11.glDeleteTextures(texture);
        }
    }

    /** Lädt eine Stufe mit einem Muster, das je Stufe anders ist. */
    private static void upload(int level, int edge) {
        ByteBuffer pixels = ByteBuffer.allocateDirect(edge * edge * 4).order(ByteOrder.nativeOrder());
        byte shade = (byte) (level * 17);
        for (int i = 0; i < edge * edge; i++) {
            pixels.put((byte) shade).put((byte) (shade + 1)).put((byte) (shade + 2)).put((byte) 255);
        }
        pixels.flip();
        GL11.glTexImage2D(GL11.GL_TEXTURE_2D, level, GL11.GL_RGBA8, edge, edge, 0, GL11.GL_RGBA,
                GL11.GL_UNSIGNED_BYTE, pixels);
    }
}
