package de.swfdtf.tools;

import de.swfdtf.core.Gl33RenderDevice;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Headless Frame-Capture und SSIM-Bildregression gegen Golden-PNGs ({@code #3226}).
 *
 * <p>Goldens liegen unter {@code src/test/resources/golden/ssim}; mit {@code -Dkagayaki.updateGoldens=true}
 * werden sie neu geschrieben.</p>
 */
class ImageRegressionHarnessTest {

    private static final Path GOLDENS = Path.of("src/test/resources/golden/ssim");

    @TempDir
    Path out;

    private ImageRegressionHarness harness() {
        return new ImageRegressionHarness(new Gl33RenderDevice(), GOLDENS, out,
                Boolean.getBoolean("kagayaki.updateGoldens"), ImageRegressionHarness.DEFAULT_SSIM_THRESHOLD);
    }

    @Test
    void allReferenceScenesMatchTheirGoldens() throws Exception {
        ImageRegressionHarness harness = harness();
        for (ImageRegressionHarness.ReferenceScene scene : ImageRegressionHarness.referenceScenes()) {
            assertTrue(Files.isRegularFile(GOLDENS.resolve(scene.name() + ".png")), "Golden fehlt: " + scene.name());
            ImageRegressionHarness.Comparison result = harness.verify(scene);
            assertEquals(1.0, result.ssim(), 1e-9, scene.name() + " ist deterministisch");
        }
    }

    @Test
    void deviationBelowThresholdFailsReproduciblyAndWritesHeatmap() throws Exception {
        ImageRegressionHarness harness = harness();
        ImageRegressionHarness.ReferenceScene shifted = new ImageRegressionHarness.ReferenceScene(
                "opaque-gradients", 128, 96, ImageRegressionHarness.sceneOpaque(0.04f).commands());
        ImageRegressionHarness.Comparison first = harness.check(shifted);
        ImageRegressionHarness.Comparison second = harness.check(shifted);
        assertFalse(first.passed());
        assertTrue(first.ssim() < ImageRegressionHarness.DEFAULT_SSIM_THRESHOLD, "SSIM " + first.ssim());
        assertEquals(first.ssim(), second.ssim(), 0.0, "Ergebnis muss reproduzierbar sein");
        assertNotNull(first.heatmapFile());
        PngImageCodec.Image heatmap = PngImageCodec.decode(Files.readAllBytes(first.heatmapFile()));
        assertEquals(128, heatmap.width());
        assertTrue(maxRed(heatmap) > 100, "Heatmap zeigt die Abweichung");
        AssertionError error = assertThrows(AssertionError.class, () -> harness.verify(shifted));
        assertTrue(error.getMessage().contains("SSIM"), error.getMessage());
    }

    @Test
    void ssimToleratesInvisibleNoiseButRejectsVisibleChanges() {
        PngImageCodec.Image base = harness().capture(ImageRegressionHarness.sceneOpaque(0f));
        assertEquals(1.0, ImageRegressionHarness.ssim(base, base), 1e-12);

        byte[] noisy = base.rgba();
        Random random = new Random(3226);
        for (int i = 0; i < noisy.length; i += 4) {
            int v = (noisy[i] & 0xFF) + random.nextInt(3) - 1;
            noisy[i] = (byte) Math.max(0, Math.min(255, v));
        }
        double noise = ImageRegressionHarness.ssim(base, new PngImageCodec.Image(base.width(), base.height(), noisy));
        assertTrue(noise >= ImageRegressionHarness.DEFAULT_SSIM_THRESHOLD, "±1-Rauschen muss bestehen: " + noise);

        byte[] tinted = base.rgba();
        for (int i = 0; i < tinted.length; i += 4) {
            tinted[i + 1] = (byte) Math.min(255, (tinted[i + 1] & 0xFF) + 24);
        }
        double tint = ImageRegressionHarness.ssim(base, new PngImageCodec.Image(base.width(), base.height(), tinted));
        assertTrue(tint < ImageRegressionHarness.DEFAULT_SSIM_THRESHOLD, "Farbstich muss scheitern: " + tint);
    }

    @Test
    void pngCodecRoundTripsAndEncodesDeterministically() throws Exception {
        PngImageCodec.Image image = harness().capture(ImageRegressionHarness.referenceScenes().get(1));
        byte[] png = PngImageCodec.encode(image);
        assertArrayEquals(png, PngImageCodec.encode(image));
        assertEquals(image, PngImageCodec.decode(png));
        byte[] corrupt = png.clone();
        corrupt[40] ^= 0x01;
        assertThrows(IOException.class, () -> PngImageCodec.decode(corrupt));
    }

    private static int maxRed(PngImageCodec.Image image) {
        int max = 0;
        for (int y = 0; y < image.height(); y++) {
            for (int x = 0; x < image.width(); x++) {
                max = Math.max(max, image.channel(x, y, 0));
            }
        }
        return max;
    }
}
