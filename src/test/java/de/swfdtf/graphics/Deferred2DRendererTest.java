package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link Deferred2DRenderer} ({@code #1423}).
 */
class Deferred2DRendererTest {

    private static final int W = 1024;
    private static final int H = 64;

    /** Sanft gewölbte Oberfläche: Normale X läuft über die Spritebreite von -0,05 bis +0,05. */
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
    void geometryPassFillsAllFourColorAttachmentsInOnePass() {
        Deferred2DRenderer renderer = new Deferred2DRenderer(W, H);
        Deferred2DRenderer.GeometryPassStats stats = renderer.geometryPass(List.of(
                new Deferred2DRenderer.MaterialSprite(0, 0, W, H, 1.0f, Deferred2DRendererTest::subtleBump)));

        assertEquals(1, stats.passes(), "genau ein Geometrie-Pass");
        assertEquals((long) W * H, stats.fragments());
        assertArrayEquals(new long[]{W * H, W * H, W * H, W * H}, stats.attachmentWrites(),
                "jedes Fragment schreibt alle 4 MRT-Attachments");
        assertEquals(List.of(GpuTextureFormat.RGBA8, GpuTextureFormat.RGBA16, GpuTextureFormat.RGBA8,
                GpuTextureFormat.RGBA16F), Deferred2DRenderer.ATTACHMENT_FORMATS);
        assertTrue(Deferred2DRenderer.GEOMETRY_FRAGMENT_SHADER_GLSL.contains("layout(location = 3) out vec4"));

        Deferred2DRenderer.GBuffer g = renderer.gBuffer();
        for (int y = 0; y < H; y += 7) {
            for (int x = 0; x < W; x += 31) {
                assertEquals(0.8f, g.value(0, x, y, 0), 1.0f / 255.0f);
                assertEquals(1.0f, g.value(0, x, y, 3), 0.0f);
                assertEquals((y + 0.5f) / H, g.value(1, x, y, 3), 1.0f / 65535.0f, "Höhe");
                assertEquals(0.5f, g.value(2, x, y, 0), 1.0f / 255.0f, "Roughness");
                assertEquals(0.25f, g.value(2, x, y, 1), 1.0f / 255.0f, "Metallic");
                assertEquals(0.75f, g.value(2, x, y, 2), 1.0f / 255.0f, "Specular");
                assertEquals(2.5f, g.value(3, x, y, 0), 0.0f, "HDR-Emission > 1 im Halbfloat");
                assertEquals(0.125f, g.value(3, x, y, 1), 0.0f);
                assertEquals(1.0f, g.value(3, x, y, 3), 0.0f, "Tiefe");
            }
        }
    }

    @Test
    void sixteenBitNormalsShowNoBandingWhereEightBitWouldBand() {
        Deferred2DRenderer renderer = new Deferred2DRenderer(W, H);
        renderer.geometryPass(List.of(
                new Deferred2DRenderer.MaterialSprite(0, 0, W, H, 1.0f, Deferred2DRendererTest::subtleBump)));
        Deferred2DRenderer.GBuffer g = renderer.gBuffer();
        int row = H / 2;
        int plateaus16 = 0;
        int plateaus8 = 0;
        double maxError = 0.0;
        float[] n = new float[3];
        float[] expected = new float[Deferred2DRenderer.SAMPLE_FLOATS];
        for (int x = 0; x < W; x++) {
            subtleBump((x + 0.5f) / W, 0.5f, expected);
            g.normal(x, row, n);
            maxError = Math.max(maxError, Math.abs(n[0] - expected[Deferred2DRenderer.S_NORMAL_X]));
            if (x > 0) {
                int prev = g.rawNormal16(x - 1, row, 0);
                int cur = g.rawNormal16(x, row, 0);
                assertTrue(cur > prev, "16-Bit-Normale muss streng monoton steigen (x=" + x + ")");
                if (cur == prev) {
                    plateaus16++;
                }
                float prevNx = ((x - 0.5f) / W * 2.0f - 1.0f) * 0.05f;
                float curNx = ((x + 0.5f) / W * 2.0f - 1.0f) * 0.05f;
                if (Deferred2DRenderer.encodeUnorm8(prevNx * 0.5f + 0.5f)
                        == Deferred2DRenderer.encodeUnorm8(curNx * 0.5f + 0.5f)) {
                    plateaus8++;
                }
            }
        }
        System.out.printf("[#1423] Normalen-Gradient über %d px: Plateaus 16 Bit = %d, 8 Bit = %d, "
                + "max. Fehler = %.2e%n", W, plateaus16, plateaus8, maxError);
        assertEquals(0, plateaus16);
        assertTrue(plateaus8 > W * 9 / 10, "Kontrollfall: 8 Bit zeigt Banding");
        assertTrue(maxError < 3.0 / 65535.0, "Quantisierungsfehler " + maxError);

        // Auch die beleuchtete Ausgabe bleibt bandingfrei: Licht von rechts → Helligkeit steigt streng monoton.
        float[] lit = renderer.lightingPass(List.of(
                new Deferred2DRenderer.Light2D(W * 4.0f, row, 2000.0f, W * 16.0f, 1, 1, 1, 1.0f)), 0, 0, 0);
        int bands = 0;
        for (int x = 1; x < W; x++) {
            float prev = lit[(row * W + x - 1) * 3 + 1];
            float cur = lit[(row * W + x) * 3 + 1];
            if (!(cur > prev)) {
                bands++;
            }
        }
        assertEquals(0, bands, "beleuchtete Normalen ohne Treppenstufen");
    }

    @Test
    void depthTestAlphaDiscardAndLightingBehaveLikeTheShader() {
        Deferred2DRenderer renderer = new Deferred2DRenderer(64, 64);
        Deferred2DRenderer.SurfaceSampler red = (u, v, out) -> {
            out[Deferred2DRenderer.S_ALBEDO_R] = 1.0f;
            out[Deferred2DRenderer.S_ALPHA] = 1.0f;
            out[Deferred2DRenderer.S_NORMAL_Z] = 1.0f;
            out[Deferred2DRenderer.S_ROUGHNESS] = 1.0f;
        };
        Deferred2DRenderer.SurfaceSampler holeyBlue = (u, v, out) -> {
            out[Deferred2DRenderer.S_ALBEDO_B] = 1.0f;
            out[Deferred2DRenderer.S_ALPHA] = u < 0.5f ? 1.0f : 0.0f;
            out[Deferred2DRenderer.S_NORMAL_Z] = 1.0f;
            out[Deferred2DRenderer.S_EMISSION_B] = 0.5f;
        };
        Deferred2DRenderer.GeometryPassStats stats = renderer.geometryPass(List.of(
                new Deferred2DRenderer.MaterialSprite(0, 0, 64, 64, 2.0f, red),
                new Deferred2DRenderer.MaterialSprite(0, 0, 64, 64, 3.0f, holeyBlue),
                new Deferred2DRenderer.MaterialSprite(0, 0, 32, 32, 1.0f, holeyBlue)));
        assertEquals(64 * 64 + 32 * 64, stats.fragments(), "hinteres Sprite fällt durch den Tiefentest");
        Deferred2DRenderer.GBuffer g = renderer.gBuffer();
        assertEquals(1.0f, g.value(0, 10, 10, 2), 0.0f, "linke Hälfte blau (vorn)");
        assertEquals(1.0f, g.value(0, 50, 10, 0), 0.0f, "rechte Hälfte: blau verworfen → rot");
        assertEquals(3.0f, g.value(3, 10, 10, 3), 0.0f);

        float[] lit = renderer.lightingPass(List.of(
                new Deferred2DRenderer.Light2D(48, 32, 40, 200, 1, 1, 1, 2.0f)), 0.1f, 0.1f, 0.1f);
        int left = (32 * 64 + 10) * 3;
        int right = (32 * 64 + 50) * 3;
        assertTrue(lit[left + 2] > 0.5f, "Emission + Licht auf Blau");
        assertTrue(lit[right] > lit[right + 1] && lit[right] > 0.2f, "rote Fläche beleuchtet");
        assertEquals(0.0f, lit[right + 2], 1e-6f);
    }
}
