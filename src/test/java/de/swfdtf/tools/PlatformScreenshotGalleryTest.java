package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** Plattformvergleichs-Galerie ({@code #5570}): vier Plattformen, Umschalter und Differenzbild. */
class PlatformScreenshotGalleryTest {

    private static PngImageCodec.Image solid(int width, int height, byte value) {
        byte[] rgba = new byte[width * height * 4];
        for (int i = 0; i < rgba.length; i += 4) {
            rgba[i] = value;
            rgba[i + 1] = value;
            rgba[i + 2] = value;
            rgba[i + 3] = (byte) 0xFF;
        }
        return new PngImageCodec.Image(width, height, rgba);
    }

    private static PlatformScreenshotGallery fourPlatforms() {
        return new PlatformScreenshotGallery("intro", List.of(
                new PlatformScreenshotGallery.Shot("android", solid(2, 2, (byte) 10)),
                new PlatformScreenshotGallery.Shot("desktop", solid(2, 2, (byte) 10)),
                new PlatformScreenshotGallery.Shot("ios", solid(2, 2, (byte) 40)),
                new PlatformScreenshotGallery.Shot("web", solid(2, 2, (byte) 10))));
    }

    @Test
    void showsAtLeastFourPlatformsAndSwitchesBetweenThem() {
        PlatformScreenshotGallery gallery = fourPlatforms();

        assertEquals(4, gallery.platforms().size());
        assertEquals("android", gallery.selected().platform());
        assertEquals("desktop", gallery.next().platform());
        assertEquals("ios", gallery.select("ios").platform());
        assertEquals("web", gallery.next().platform());
        assertEquals("android", gallery.next().platform());
    }

    @Test
    void differenceImageMarksOnlyPixelsThatDiffer() {
        PlatformScreenshotGallery gallery = fourPlatforms();

        assertEquals(0, gallery.differingPixels("android", "desktop"));
        assertEquals(4, gallery.differingPixels("android", "ios"));
        byte[] diff = gallery.difference("android", "ios").rgba();
        assertEquals((byte) 0xFF, diff[0]);
        assertEquals((byte) 0xFF, diff[3]);
    }

    @Test
    void rejectsUnknownPlatformsDuplicatesAndMismatchedSizes() {
        PlatformScreenshotGallery gallery = fourPlatforms();
        assertThrows(IllegalArgumentException.class, () -> gallery.select("switch"));
        assertThrows(IllegalArgumentException.class, () -> new PlatformScreenshotGallery("s", List.of(
                new PlatformScreenshotGallery.Shot("web", solid(2, 2, (byte) 1)),
                new PlatformScreenshotGallery.Shot("web", solid(2, 2, (byte) 1)))));
        assertThrows(IllegalArgumentException.class, () -> new PlatformScreenshotGallery("s", List.of(
                new PlatformScreenshotGallery.Shot("web", solid(2, 2, (byte) 1)),
                new PlatformScreenshotGallery.Shot("ios", solid(3, 2, (byte) 1)))));
    }

    @Test
    void loadsOnePngPerPlatformFromSceneFolder(@TempDir Path root) throws IOException {
        Path scene = Files.createDirectories(root.resolve("intro"));
        for (String platform : List.of("desktop", "web", "android", "ios")) {
            Files.write(scene.resolve(platform + ".png"), PngImageCodec.encode(solid(2, 2, (byte) 7)));
        }
        Files.writeString(scene.resolve("notes.txt"), "kein Screenshot");

        PlatformScreenshotGallery gallery = PlatformScreenshotGallery.load(scene);

        assertEquals("intro", gallery.scene());
        assertEquals(List.of("android", "desktop", "ios", "web"), gallery.platforms());
        assertEquals(2 * 2 * 4, gallery.difference("web", "ios").rgba().length);
    }
}
