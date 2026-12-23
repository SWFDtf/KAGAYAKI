package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Kompositionsraster im Screenshot-Export {@code #1397}. */
class CompositionGuidesTest {

    private static final int W = 90;
    private static final int H = 60;

    @TempDir
    Path dir;

    private static byte[] gray() {
        byte[] img = new byte[W * H * 4];
        for (int i = 0; i < img.length; i += 4) {
            img[i] = 0x40;
            img[i + 1] = 0x40;
            img[i + 2] = 0x40;
            img[i + 3] = (byte) 0xFF;
        }
        return img;
    }

    @Test
    void exportWithIncludeGuidesOffIsByteIdenticalToPlainExport() throws IOException {
        ScreenshotCaptureService service = new ScreenshotCaptureService();
        byte[] img = gray();
        CompositionGuides.Options opts = new CompositionGuides.Options(true, 16.0f / 9.0f);

        Path plain = service.captureRgba(dir.resolve("plain"), "shot", W, H, img);
        Path off = service.captureRgbaWithGuides(dir.resolve("off"), "shot", W, H, img, false, opts);
        Path on = service.captureRgbaWithGuides(dir.resolve("on"), "shot", W, H, img, true, opts);

        byte[] plainBytes = Files.readAllBytes(plain);
        assertArrayEquals(plainBytes, Files.readAllBytes(off), "Toggle aus = unveränderter Export");
        assertFalse(Arrays.equals(plainBytes, Files.readAllBytes(on)), "Toggle an = Raster sichtbar");
    }

    @Test
    void overlayIsNonDestructiveAndDrawsThirdsLines() {
        byte[] img = gray();
        byte[] original = img.clone();
        byte[] out = CompositionGuides.overlay(img, W, H, new CompositionGuides.Options(true, 0.0f));

        assertArrayEquals(original, img, "Quellpuffer bleibt unverändert");
        int x = W / 3;
        int i = (10 * W + x) * 4;
        assertEquals((byte) 0xFF, out[i], "Drittellinie an x=" + x);
        assertEquals((byte) 0x40, img[i], "Original unverändert");
        assertThrows(IllegalArgumentException.class,
                () -> CompositionGuides.overlay(new byte[3], W, H, CompositionGuides.Options.NONE));
        assertThrows(IllegalArgumentException.class,
                () -> new CompositionGuides.Options(false, -1.0f));
    }
}
