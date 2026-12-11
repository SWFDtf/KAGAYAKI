package de.swfdtf.graphics;

import de.swfdtf.core.EngineLogger;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests der Texturkompressions-Voreinstellungen ({@code #5639}). */
class TextureCompressionPresetTest {

    private static final int W = 96;
    private static final int H = 48;

    private static byte[] gradient() {
        byte[] rgba = new byte[W * H * 4];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int i = (y * W + x) * 4;
                rgba[i] = (byte) (x * 255 / (W - 1));
                rgba[i + 1] = (byte) (x * 200 / (W - 1) + 20);
                rgba[i + 2] = (byte) (40 + y);
                rgba[i + 3] = (byte) 255;
            }
        }
        return rgba;
    }

    @Test
    void presetSwitchOfBackgroundChangesSizeAndFormatInImportLog() {
        for (TextureCompressionPreset.TargetPlatform platform : TextureCompressionPreset.TargetPlatform.values()) {
            EngineLogger logger = new EngineLogger();
            TextureImporter importer = new TextureImporter(logger);
            TextureImporter.ImportedTexture compressed = importer.importTexture("bg/forest.png", W, H, gradient(),
                    TextureCompressionPreset.BACKGROUND, platform);
            TextureImporter.ImportedTexture lossless = importer.importTexture("bg/forest.png", W, H, gradient(),
                    TextureCompressionPreset.UI, platform);

            List<String> log = logger.getRecentEntries(10).stream()
                    .filter(e -> TextureImporter.LOG_CATEGORY.equals(e.category()))
                    .map(EngineLogger.LogEntry::message).toList();
            assertEquals(2, log.size());
            assertTrue(log.get(0).contains("preset=BACKGROUND"), log.get(0));
            assertTrue(log.get(0).contains("format=" + compressed.format() + " "), log.get(0));
            assertTrue(log.get(0).endsWith("bytes=" + compressed.ktx2().length), log.get(0));
            assertTrue(log.get(1).contains("format=RGBA8 "), log.get(1));
            assertTrue(log.get(1).endsWith("bytes=" + lossless.ktx2().length), log.get(1));
            assertNotEquals(compressed.format(), lossless.format());
            assertNotEquals(compressed.ktx2().length, lossless.ktx2().length);
            log.forEach(System.out::println);
        }
    }

    @Test
    void platformSelectsFormatAndLevelSizes() {
        assertEquals(TextureCompressionPreset.Format.BC7,
                TextureCompressionPreset.BACKGROUND.formatFor(TextureCompressionPreset.TargetPlatform.DESKTOP));
        assertEquals(TextureCompressionPreset.Format.ASTC_6X6,
                TextureCompressionPreset.BACKGROUND.formatFor(TextureCompressionPreset.TargetPlatform.MOBILE));
        assertEquals(TextureCompressionPreset.Format.ASTC_4X4,
                TextureCompressionPreset.SPRITE.formatFor(TextureCompressionPreset.TargetPlatform.MOBILE));
        for (TextureCompressionPreset.Format format : TextureCompressionPreset.Format.values()) {
            assertEquals(format.levelBytes(W, H), format.encode(W, H, gradient()).length, format.name());
        }
    }

    @Test
    void uiPresetIsLosslessAndMipChainIsReadable() {
        TextureImporter importer = new TextureImporter(new EngineLogger());
        byte[] source = gradient();
        source[3] = 0;
        TextureImporter.ImportedTexture ui = importer.importTexture("ui/button.png", W, H, source,
                TextureCompressionPreset.UI, TextureCompressionPreset.TargetPlatform.DESKTOP);
        assertArrayEquals(source, CompressedTextureLoader.readKtx2(ui.ktx2()).levelData());

        TextureImporter.ImportedTexture sprite = importer.importTexture("sprite/a.png", W, H, gradient(),
                TextureCompressionPreset.SPRITE, TextureCompressionPreset.TargetPlatform.DESKTOP);
        assertEquals(7, sprite.levelCount());
        CompressedTextureLoader.Ktx2Image level0 = CompressedTextureLoader.readKtx2(sprite.ktx2());
        assertEquals(CompressedTextureLoader.bc7Bytes(W, H), level0.levelData().length);
        assertTrue(CompressedTextureLoader.psnr(gradient(),
                CompressedTextureLoader.decodeBc7(W, H, level0.levelData())) > 35.0);
    }

    @Test
    void astcRoundTripKeepsQuality() {
        for (int block : new int[] {4, 6}) {
            byte[] blocks = AstcEncoder.encode(W, H, gradient(), block);
            double psnr = CompressedTextureLoader.psnr(gradient(), AstcEncoder.decode(W, H, blocks, block));
            System.out.println("ASTC " + block + "x" + block + " PSNR=" + psnr);
            assertTrue(psnr > 30.0, "PSNR " + psnr);
        }
    }
}
