package de.swfdtf.gpu;

import de.swfdtf.graphics.Deferred2DGlRenderer;
import de.swfdtf.graphics.Deferred2DRenderer;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Ziel {@code #1423} auf echter GPU: Der Geometrie-Pass füllt alle 4 Color-Attachments ({@code RGBA8},
 * {@code RGBA16}, {@code RGBA8}, {@code RGBA16F}) eines echten GL-FBOs in einem Pass (ein Draw, MRT), und die
 * 16-Bit-Normalen zeigen über einen flachen Gradienten kein Banding (streng monoton, keine Plateaus), während
 * 8 Bit an fast jedem Pixel Plateaus hätte. Die GPU-Werte stimmen mit der CPU-Referenz überein.
 */
class Deferred2DGlRendererGpuTest {

    private static final int W = 1024;
    private static final int H = 64;

    /** Wie {@code Deferred2DRendererTest.subtleBump}: Normale X läuft von -0,05 bis +0,05. */
    private static void subtleBump(float u, float v, float[] out) {
        out[Deferred2DRenderer.S_ALBEDO_R] = 0.8f;
        out[Deferred2DRenderer.S_ALBEDO_G] = 0.6f;
        out[Deferred2DRenderer.S_ALBEDO_B] = 0.4f;
        out[Deferred2DRenderer.S_ALPHA] = 1.0f;
        float nx = (u * 2.0f - 1.0f) * 0.05f;
        out[Deferred2DRenderer.S_NORMAL_X] = nx;
        out[Deferred2DRenderer.S_NORMAL_Y] = 0.0f;
        out[Deferred2DRenderer.S_NORMAL_Z] = (float) Math.sqrt(1.0 - nx * nx);
        out[Deferred2DRenderer.S_HEIGHT] = v;
        out[Deferred2DRenderer.S_ROUGHNESS] = 0.5f;
        out[Deferred2DRenderer.S_METALLIC] = 0.25f;
        out[Deferred2DRenderer.S_SPECULAR] = 0.75f;
        out[Deferred2DRenderer.S_EMISSION_R] = 2.5f;
        out[Deferred2DRenderer.S_EMISSION_G] = 0.125f;
        out[Deferred2DRenderer.S_EMISSION_B] = 0.0f;
    }

    @Test
    void realMrtFboFillsAllFourAttachmentsInOnePassWithoutNormalBanding() {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            Deferred2DGlRenderer.GlMaterial material = Deferred2DGlRenderer.bakeMaterial(W, H,
                    Deferred2DGlRendererGpuTest::subtleBump);
            try (Deferred2DGlRenderer renderer = new Deferred2DGlRenderer(W, H)) {
                long gpuNanos = gl.gpuTimeNanos(() -> renderer.geometryPass(List.of(
                        new Deferred2DGlRenderer.GlSprite(0, 0, W, H, 1.0f, material))));
                gl.assertNoGlError();
                assertEquals(1, renderer.lastPasses(), "genau ein Geometrie-Pass");
                assertEquals(1, renderer.lastDrawCalls(), "ein Draw-Call schreibt alle 4 Attachments");

                float[] albedo = renderer.readAttachment(0);
                float[] normalHeight = renderer.readAttachment(1);
                int[] normalRaw = renderer.readAttachmentUnorm16(1);
                float[] mat = renderer.readAttachment(2);
                float[] emission = renderer.readAttachment(3);
                gl.assertNoGlError();

                // CPU-Referenz mit identischem Sampler.
                Deferred2DRenderer cpu = new Deferred2DRenderer(W, H);
                cpu.geometryPass(List.of(new Deferred2DRenderer.MaterialSprite(0, 0, W, H, 1.0f,
                        Deferred2DGlRendererGpuTest::subtleBump)));
                Deferred2DRenderer.GBuffer ref = cpu.gBuffer();

                long[] filled = new long[4];
                int maxNormalDelta = 0;
                for (int y = 0; y < H; y++) {
                    for (int x = 0; x < W; x++) {
                        int i = (y * W + x) * 4;
                        if (albedo[i + 3] > 0) {
                            filled[0]++;
                        }
                        if (normalHeight[i + 2] > 0) {
                            filled[1]++;
                        }
                        if (mat[i] > 0) {
                            filled[2]++;
                        }
                        if (emission[i] > 0) {
                            filled[3]++;
                        }
                        assertEquals(ref.value(0, x, y, 0), albedo[i], 1.0f / 255.0f, "Albedo");
                        assertEquals(ref.value(1, x, y, 3), normalHeight[i + 3], 2.0f / 65535.0f, "Höhe");
                        assertEquals(0.5f, mat[i], 1.0f / 255.0f, "Roughness");
                        assertEquals(0.25f, mat[i + 1], 1.0f / 255.0f, "Metallic");
                        assertEquals(0.75f, mat[i + 2], 1.0f / 255.0f, "Specular");
                        assertEquals(2.5f, emission[i], 0.0f, "HDR-Emission im Halbfloat");
                        assertEquals(0.125f, emission[i + 1], 0.0f);
                        assertEquals(1.0f, emission[i + 3], 0.0f, "Tiefe");
                        for (int c = 0; c < 3; c++) {
                            maxNormalDelta = Math.max(maxNormalDelta,
                                    Math.abs(normalRaw[i + c] - ref.rawNormal16(x, y, c)));
                        }
                    }
                }
                long pixels = (long) W * H;
                for (int a = 0; a < 4; a++) {
                    assertEquals(pixels, filled[a], "Attachment " + a + " vollständig beschrieben");
                }

                int row = H / 2;
                int plateaus16 = 0;
                int plateaus8 = 0;
                int minStep = Integer.MAX_VALUE;
                for (int x = 1; x < W; x++) {
                    int prev = normalRaw[(row * W + x - 1) * 4];
                    int cur = normalRaw[(row * W + x) * 4];
                    minStep = Math.min(minStep, cur - prev);
                    if (cur <= prev) {
                        plateaus16++;
                    }
                    if (Math.round(prev / 65535.0f * 255.0f) == Math.round(cur / 65535.0f * 255.0f)) {
                        plateaus8++;
                    }
                }
                System.out.printf("[#1423 GPU] %s: 4 Attachments x %d px in 1 Pass/1 Draw, GPU %.3f ms; "
                                + "16-Bit-Plateaus = %d (min. Schritt %d LSB), 8-Bit-Plateaus = %d, "
                                + "max. |GPU-CPU| Normale = %d LSB%n", gl.renderer(), pixels, gpuNanos / 1e6,
                        plateaus16, minStep, plateaus8, maxNormalDelta);
                assertEquals(0, plateaus16, "16-Bit-Normalen ohne Banding");
                assertTrue(plateaus8 > W * 9 / 10, "Kontrollfall: 8 Bit würde banden");
                assertTrue(maxNormalDelta <= 2, "GPU-Normalen = CPU-Referenz ±2 LSB, war " + maxNormalDelta);
            } finally {
                Deferred2DGlRenderer.deleteMaterial(material);
            }
            gl.assertNoGlError();
        }
    }
}
