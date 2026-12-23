package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt {@code #1390}: pixelgenaue Zielformate ohne Seitenverhältnis-Verzerrung. */
@Timeout(60)
class StoreCapsuleComposerTest {

    /** Quelle mit linker Hälfte rot und rechter Hälfte blau. */
    private static PngImageCodec.Image halves(int w, int h) {
        byte[] rgba = new byte[w * h * 4];
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                int idx = (y * w + x) * 4;
                boolean left = x < w / 2;
                rgba[idx] = (byte) (left ? 255 : 0);
                rgba[idx + 2] = (byte) (left ? 0 : 255);
                rgba[idx + 3] = (byte) 255;
            }
        }
        return new PngImageCodec.Image(w, h, rgba);
    }

    @Test
    void outputHasExactStorefrontDimensions() {
        PngImageCodec.Image source = halves(1920, 1080);
        PngImageCodec.Image steam = StoreCapsuleComposer.render(List.of(source), 616, 353);
        PngImageCodec.Image itch = StoreCapsuleComposer.render(List.of(source), 460, 215);
        assertEquals(616, steam.width());
        assertEquals(353, steam.height());
        assertEquals(460, itch.width());
        assertEquals(215, itch.height());
    }

    @Test
    void sameScaleOnBothAxesKeepsAspectRatio() {
        double scale = StoreCapsuleComposer.coverScale(200, 100, 616, 353);
        double scaledW = 200 * scale;
        double scaledH = 100 * scale;
        assertEquals(2.0, scaledW / scaledH, 1e-9, "Seitenverhältnis verzerrt");
        assertTrue(scaledW >= 616 && scaledH >= 353, "Ziel nicht vollständig bedeckt");
    }

    @Test
    void centeredCropKeepsLeftAndRightEdgeFromSourceHalves() {
        PngImageCodec.Image source = halves(200, 100);
        PngImageCodec.Image out = StoreCapsuleComposer.render(List.of(source), 616, 353);
        assertEquals(255, out.channel(0, 176, 0) & 0xFF, "linke Kante muss rot sein");
        assertEquals(0, out.channel(0, 176, 2) & 0xFF);
        assertEquals(255, out.channel(615, 176, 2) & 0xFF, "rechte Kante muss blau sein");
        assertEquals(0, out.channel(615, 176, 0) & 0xFF);
    }

    @Test
    void transparentOverlayLeavesBackgroundUnchanged() {
        PngImageCodec.Image background = halves(200, 100);
        byte[] clear = new byte[200 * 100 * 4];
        PngImageCodec.Image overlay = new PngImageCodec.Image(200, 100, clear);
        PngImageCodec.Image out = StoreCapsuleComposer.render(List.of(background, overlay), 460, 215);
        PngImageCodec.Image only = StoreCapsuleComposer.render(List.of(background), 460, 215);
        assertEquals(only, out);
    }
}
