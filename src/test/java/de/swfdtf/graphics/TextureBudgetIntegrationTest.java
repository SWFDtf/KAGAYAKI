package de.swfdtf.graphics;

import de.swfdtf.core.EngineLogger;
import de.swfdtf.core.TextureBudgetPolicy;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft die Anbindung von {@link TextureBudgetPolicy} in {@link TextureManager} ohne OpenGL-Kontext
 * ({@code #5483}).
 */
class TextureBudgetIntegrationTest {

    @Test
    void eightKTextureIsDownscaledToFourKAndLoggedInManager() {
        EngineLogger logger = new EngineLogger();
        TextureManager manager = new TextureManager(logger);
        try {
            manager.setMaxTextureDimension(4096);
            assertEquals(4096, manager.getMaxTextureDimension());

            byte[] pixels = new byte[8192 * 4 * 4];
            for (int i = 0; i < pixels.length; i += 4) {
                pixels[i] = (byte) 100;
                pixels[i + 1] = (byte) 150;
                pixels[i + 2] = (byte) 200;
                pixels[i + 3] = (byte) 255;
            }

            TextureManager.DecodedImage sized = manager.downscaleToBudget("bg/8k_panorama.png", 8192, 4, pixels);

            assertEquals(4096, sized.width());
            assertEquals(2, sized.height());
            List<TextureBudgetPolicy.Decision> downscaled = manager.getDownscaledAssets();
            assertEquals(1, downscaled.size());
            assertEquals("bg/8k_panorama.png", downscaled.get(0).assetId());
            assertEquals(8192, downscaled.get(0).sourceWidth());
            assertEquals(4096, downscaled.get(0).targetWidth());
            assertEquals(1, downscaled.get(0).mipSkip());
            assertTrue(logger.getRecentEntries(10).stream()
                    .anyMatch(e -> e.message().contains("bg/8k_panorama.png")
                            && e.message().contains("8192x4")
                            && e.message().contains("4096x2")));
        } finally {
            manager.dispose();
        }
    }

    @Test
    void pixelAveragingProducesExpectedRgbaWithoutLoggingAssetsWithinLimit() {
        EngineLogger logger = new EngineLogger();
        TextureManager manager = new TextureManager(logger);
        try {
            manager.setMaxTextureDimension(8);
            byte[] within = new byte[8 * 4 * 4];
            TextureManager.DecodedImage unchanged = manager.downscaleToBudget("ui/ok.png", 8, 4, within);
            assertEquals(8, unchanged.width());
            assertEquals(4, unchanged.height());
            assertTrue(manager.getDownscaledAssets().isEmpty());
            assertTrue(logger.getRecentEntries(10).isEmpty());

            byte[] sixteen = new byte[16 * 8 * 4];
            for (int i = 0; i < sixteen.length; i += 4) {
                sixteen[i] = (byte) 64;
                sixteen[i + 1] = (byte) 128;
                sixteen[i + 2] = (byte) 192;
                sixteen[i + 3] = (byte) 255;
            }
            TextureManager.DecodedImage halved = manager.downscaleToBudget("bg/16x8.png", 16, 8, sixteen);
            assertEquals(8, halved.width());
            assertEquals(4, halved.height());
            byte[] out = halved.straightRgba();
            assertEquals(64, out[0] & 0xFF);
            assertEquals(128, out[1] & 0xFF);
            assertEquals(192, out[2] & 0xFF);
            assertEquals(255, out[3] & 0xFF);
        } finally {
            manager.dispose();
        }
    }

    @Test
    void invalidLimitIsRejected() {
        TextureManager manager = new TextureManager();
        try {
            assertThrows(IllegalArgumentException.class, () -> manager.setMaxTextureDimension(0));
        } finally {
            manager.dispose();
        }
    }
}
