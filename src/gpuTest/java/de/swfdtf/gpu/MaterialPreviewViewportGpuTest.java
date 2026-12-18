package de.swfdtf.gpu;

import de.swfdtf.tools.MaterialPreviewModel.Environment;
import de.swfdtf.tools.MaterialPreviewModel.Shape;
import de.swfdtf.tools.MaterialPreviewModel.Update;
import de.swfdtf.tools.MaterialPreviewViewport;
import de.swfdtf.tools.ShaderGraphDocument;
import de.swfdtf.tools.ShaderGraphDocument.PortType;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #4639} auf echter OpenGL-3.3-Hardware: Eine Farbänderung erscheint im Vorschaubild in unter
 * 100 ms (best-of-N, Set bis Pixel-Readback), ohne dass das GL-Programm neu gelinkt wird.
 */
class MaterialPreviewViewportGpuTest {

    private static final int SIZE = 64;
    private static final int WARMUP = 5;
    private static final int ROUNDS = 20;
    private static final long BUDGET_NANOS = 100_000_000L;
    private static final float[] BACKGROUND = {0.08f, 0.08f, 0.10f};
    private static final double LAMBERT_QUAD = 0.35 + 0.65 * (0.8 / Math.sqrt(1.16));
    private static final float TOLERANCE = 3 / 255f;

    private static ShaderGraphDocument colorGraph(float r, float g, float b) {
        ShaderGraphDocument doc = new ShaderGraphDocument();
        int color = doc.addNode("constant", PortType.FLOAT4, List.of(), List.of(r, g, b, 1f));
        int out = doc.addNode("output", PortType.FLOAT4, List.of(PortType.FLOAT4), List.of());
        doc.connect(color, out, 0);
        return doc;
    }

    private static void assertRgbNear(float[] actual, float[] expectedRgb, double factor, String label) {
        for (int i = 0; i < 3; i++) {
            float expected = (float) (expectedRgb[i] * factor);
            assertTrue(Math.abs(actual[i] - expected) <= TOLERANCE,
                    label + " Kanal " + i + ": ist " + actual[i] + ", erwartet " + expected);
        }
    }

    @Test
    void colorChangeAppearsWithinBudgetWithoutRelinking() {
        try (GlTestContext gl = GlTestContext.create(SIZE, SIZE);
             MaterialPreviewViewport viewport = new MaterialPreviewViewport(Shape.SPRITE_QUAD)) {
            ShaderGraphDocument doc = colorGraph(0.8f, 0.2f, 0.1f);
            assertEquals(Update.RECOMPILED, viewport.setDocument(doc));
            viewport.render(SIZE, SIZE);
            assertRgbNear(viewport.centerPixel(SIZE, SIZE), new float[] {0.8f, 0.2f, 0.1f}, LAMBERT_QUAD,
                    "Start");
            int program = viewport.programHandle();

            long best = Long.MAX_VALUE;
            long worst = 0;
            for (int round = 0; round < WARMUP + ROUNDS; round++) {
                float g = 0.1f + 0.8f * round / (WARMUP + ROUNDS);
                doc.setValues(0, List.of(0.1f, g, 0.3f, 1f));
                long start = System.nanoTime();
                Update update = viewport.setDocument(doc);
                viewport.render(SIZE, SIZE);
                float[] pixel = viewport.centerPixel(SIZE, SIZE);
                long elapsed = System.nanoTime() - start;
                assertEquals(Update.UNIFORMS_ONLY, update);
                assertRgbNear(pixel, new float[] {0.1f, g, 0.3f}, LAMBERT_QUAD, "Runde " + round);
                if (round >= WARMUP) {
                    best = Math.min(best, elapsed);
                    worst = Math.max(worst, elapsed);
                }
            }
            gl.assertNoGlError();

            assertEquals(program, viewport.programHandle(), "Programm bleibt bei Farbänderungen gleich");
            assertEquals(1, viewport.linkCount(), "kein Neulinken bei Farbänderungen");
            assertEquals(1, viewport.recompileCount(), "keine Neuübersetzung bei Farbänderungen");
            System.out.println("[MaterialPreviewViewport] Farbänderung best-of-" + ROUNDS + " = " + best
                    + " ns, max = " + worst + " ns");
            assertTrue(best < BUDGET_NANOS, "best " + best + " ns überschreitet 100 ms");
        }
    }

    @Test
    void environmentSwitchChangesTintWithoutRelinking() {
        try (GlTestContext gl = GlTestContext.create(SIZE, SIZE);
             MaterialPreviewViewport viewport = new MaterialPreviewViewport(Shape.SPRITE_QUAD)) {
            ShaderGraphDocument doc = colorGraph(1f, 1f, 1f);
            viewport.setDocument(doc);
            viewport.render(SIZE, SIZE);
            float[] studio = viewport.centerPixel(SIZE, SIZE);
            int program = viewport.programHandle();

            viewport.setEnvironment(Environment.NIGHT);
            viewport.setDocument(doc);
            viewport.render(SIZE, SIZE);
            float[] night = viewport.centerPixel(SIZE, SIZE);

            assertEquals(program, viewport.programHandle());
            assertEquals(1, viewport.linkCount());
            gl.assertNoGlError();
            assertNotEquals(studio[0], night[0], "Nachtlicht ändert den Rotkanal nicht");
            assertRgbNear(night, Environment.NIGHT.tint(), LAMBERT_QUAD, "NIGHT");
        }
    }

    @Test
    void allThreeShapesCoverTheCenterPixel() {
        for (Shape shape : Shape.values()) {
            try (GlTestContext gl = GlTestContext.create(SIZE, SIZE);
                 MaterialPreviewViewport viewport = new MaterialPreviewViewport(shape)) {
                viewport.setDocument(colorGraph(0.9f, 0.6f, 0.2f));
                viewport.render(SIZE, SIZE);
                float[] pixel = viewport.centerPixel(SIZE, SIZE);
                gl.assertNoGlError();
                assertTrue(pixel[0] - BACKGROUND[0] > 0.2f, shape + " deckt die Bildmitte nicht ab");
            }
        }
    }
}
