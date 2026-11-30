package de.swfdtf.gpu;

import de.swfdtf.core.Gl33RenderDevice;
import de.swfdtf.core.NativeGlRenderDevice;
import de.swfdtf.tools.ImageRegressionHarness;
import de.swfdtf.tools.PngImageCodec;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * GPU-Frame-Capture und SSIM-Bildregression auf echter GPU ({@code #3226}).
 *
 * <p>Die Referenzszenen werden über {@link NativeGlRenderDevice} offscreen in einen GL-Framebuffer gerendert und per
 * {@code glReadPixels} ausgelesen. GPU-Goldens liegen unter {@code src/gpuTest/resources/golden/ssim-gpu}; mit der
 * Umgebungsvariable {@code KAGAYAKI_UPDATE_GOLDENS=true} werden sie neu geschrieben.</p>
 */
class GpuImageRegressionTest {

    private static final Path GPU_GOLDENS = Path.of("src/gpuTest/resources/golden/ssim-gpu");
    private static final Path SOFTWARE_GOLDENS = Path.of("src/test/resources/golden/ssim");

    @TempDir
    Path out;

    private ImageRegressionHarness harness(NativeGlRenderDevice device) {
        return new ImageRegressionHarness(device, GPU_GOLDENS, out,
                "true".equals(System.getenv("KAGAYAKI_UPDATE_GOLDENS")), ImageRegressionHarness.DEFAULT_SSIM_THRESHOLD);
    }

    @Test
    void gpuCapturedReferenceScenesMatchGoldensAndSoftwareRasterizer() throws Exception {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            NativeGlRenderDevice device = new NativeGlRenderDevice();
            ImageRegressionHarness gpu = harness(device);
            ImageRegressionHarness software = new ImageRegressionHarness(new Gl33RenderDevice(), SOFTWARE_GOLDENS, out,
                    false, ImageRegressionHarness.DEFAULT_SSIM_THRESHOLD);
            for (ImageRegressionHarness.ReferenceScene scene : ImageRegressionHarness.referenceScenes()) {
                ImageRegressionHarness.Comparison result = gpu.verify(scene);
                assertTrue(Files.isRegularFile(GPU_GOLDENS.resolve(scene.name() + ".png")), "Golden fehlt: "
                        + scene.name());
                PngImageCodec.Image first = gpu.capture(scene);
                PngImageCodec.Image second = gpu.capture(scene);
                assertEquals(first, second, scene.name() + ": GPU-Capture deterministisch");
                double crossBackend = ImageRegressionHarness.ssim(first, software.capture(scene));
                System.out.printf("GPU-Capture (%s) '%s': SSIM gegen GPU-Golden %.6f, gegen Software-Rasterizer "
                        + "%.6f%n", gl.renderer(), scene.name(), result.ssim(), crossBackend);
                assertEquals(1.0, result.ssim(), 1e-9, scene.name());
                assertTrue(crossBackend >= ImageRegressionHarness.DEFAULT_SSIM_THRESHOLD,
                        scene.name() + ": GPU weicht vom Software-Rasterizer ab: " + crossBackend);
            }
            device.dispose();
            gl.assertNoGlError();
        }
    }

    @Test
    void gpuRegressionBelowThresholdFailsReproduciblyWithHeatmap() throws Exception {
        try (GlTestContext gl = GlTestContext.create(64, 64)) {
            NativeGlRenderDevice device = new NativeGlRenderDevice();
            ImageRegressionHarness gpu = new ImageRegressionHarness(device, GPU_GOLDENS, out, false,
                    ImageRegressionHarness.DEFAULT_SSIM_THRESHOLD);
            ImageRegressionHarness.ReferenceScene shifted = new ImageRegressionHarness.ReferenceScene(
                    "opaque-gradients", 128, 96, ImageRegressionHarness.sceneOpaque(0.04f).commands());
            double firstSsim = Double.NaN;
            for (int run = 0; run < 5; run++) {
                ImageRegressionHarness.Comparison result = gpu.check(shifted);
                assertFalse(result.passed(), "Lauf " + run);
                assertTrue(result.ssim() < ImageRegressionHarness.DEFAULT_SSIM_THRESHOLD, "SSIM " + result.ssim());
                assertNotNull(result.heatmapFile());
                if (run == 0) {
                    firstSsim = result.ssim();
                } else {
                    assertEquals(firstSsim, result.ssim(), 0.0, "Fehlschlag muss reproduzierbar sein");
                }
            }
            AssertionError error = assertThrows(AssertionError.class, () -> gpu.verify(shifted));
            assertTrue(error.getMessage().contains("SSIM"), error.getMessage());
            PngImageCodec.Image heatmap = PngImageCodec.decode(Files.readAllBytes(out.resolve(
                    "opaque-gradients.ssim-diff.png")));
            assertEquals(128, heatmap.width());
            System.out.printf("GPU-Regression: um 0,04 NDC verschobene Szene SSIM %.5f < %.3f (5/5 Läufe identisch)%n",
                    firstSsim, ImageRegressionHarness.DEFAULT_SSIM_THRESHOLD);
            device.dispose();
            gl.assertNoGlError();
        }
    }
}
