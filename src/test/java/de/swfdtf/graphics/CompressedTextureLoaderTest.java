package de.swfdtf.graphics;

import org.junit.jupiter.api.Test;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft {@link CompressedTextureLoader} gegen das Akzeptanzkriterium von {@code #1429} (BC7-Teil). */
class CompressedTextureLoaderTest {

    private static final Path IMAGES = Path.of("demo/project/assets/images");
    private static final int SCENES = 20;

    private record Image(int width, int height, byte[] rgba) {
    }

    private static Image load(Path file) throws IOException {
        byte[] bytes = Files.readAllBytes(file);
        ByteBuffer raw = ByteBuffer.allocateDirect(bytes.length).put(bytes).flip();
        try (MemoryStack stack = MemoryStack.stackPush()) {
            var w = stack.mallocInt(1);
            var h = stack.mallocInt(1);
            var c = stack.mallocInt(1);
            ByteBuffer px = STBImage.stbi_load_from_memory(raw, w, h, c, 4);
            if (px == null) {
                throw new IOException("PNG nicht lesbar: " + file);
            }
            try {
                byte[] out = new byte[w.get(0) * h.get(0) * 4];
                px.get(0, out);
                return new Image(w.get(0), h.get(0), out);
            } finally {
                STBImage.stbi_image_free(px);
            }
        }
    }

    private static List<Path> pngs(String dir) throws IOException {
        try (Stream<Path> s = Files.list(IMAGES.resolve(dir))) {
            return s.filter(p -> p.toString().endsWith(".png")).sorted().toList();
        }
    }

    /** Komponiert eine opake Szene: Hintergrund plus Figur (Alpha-Blending) an wechselnder Position. */
    private static Image scene(Image bg, Image fig, int index) {
        byte[] out = bg.rgba().clone();
        int ox = 20 + (index * 53) % (bg.width() - fig.width() - 40);
        int oy = Math.max(0, bg.height() - fig.height());
        for (int y = 0; y < fig.height() && oy + y < bg.height(); y++) {
            for (int x = 0; x < fig.width(); x++) {
                int s = (y * fig.width() + x) * 4;
                int d = ((oy + y) * bg.width() + ox + x) * 4;
                int a = fig.rgba()[s + 3] & 0xFF;
                for (int c = 0; c < 3; c++) {
                    int v = ((fig.rgba()[s + c] & 0xFF) * a + (out[d + c] & 0xFF) * (255 - a) + 127) / 255;
                    out[d + c] = (byte) v;
                }
                out[d + 3] = (byte) 0xFF;
            }
        }
        return new Image(bg.width(), bg.height(), out);
    }

    @Test
    void twentySceneSuiteSavesAtLeast70PercentVramAtPsnrAbove40Db() throws IOException {
        List<Path> bgs = pngs("bg");
        List<Path> figs = pngs("char");
        long rgbaBytes = 0;
        long bc7Bytes = 0;
        double minPsnr = Double.MAX_VALUE;
        double sumPsnr = 0.0;
        StringBuilder log = new StringBuilder();
        for (int i = 0; i < SCENES; i++) {
            Image s = scene(load(bgs.get(i % bgs.size())), load(figs.get(i % figs.size())), i);
            byte[] blocks = CompressedTextureLoader.encodeBc7(s.width(), s.height(), s.rgba());
            byte[] decoded = CompressedTextureLoader.decodeBc7(s.width(), s.height(), blocks);
            double psnr = CompressedTextureLoader.psnr(s.rgba(), decoded);
            log.append(String.format(" %.2f", psnr));
            minPsnr = Math.min(minPsnr, psnr);
            sumPsnr += psnr;
            rgbaBytes += (long) s.width() * s.height() * 4;
            bc7Bytes += blocks.length;
            assertEquals(CompressedTextureLoader.bc7Bytes(s.width(), s.height()), blocks.length);
        }
        double saving = 1.0 - (double) bc7Bytes / rgbaBytes;
        System.out.printf("BC7-Suite: %d Szenen, VRAM -%.1f %%, PSNR min %.2f dB, Mittel %.2f dB, je Szene:%s%n",
                SCENES, saving * 100.0, minPsnr, sumPsnr / SCENES, log);
        assertTrue(saving >= 0.70, "VRAM-Ersparnis " + saving);
        assertTrue(minPsnr >= 40.0, "PSNR min " + minPsnr + " je Szene:" + log);
    }

    @Test
    void ktx2ContainerRoundTripsAndRejectsUnsupportedInput() {
        byte[] rgba = new byte[8 * 8 * 4];
        for (int i = 0; i < rgba.length; i++) {
            rgba[i] = (byte) (i * 7);
        }
        byte[] blocks = CompressedTextureLoader.encodeBc7(8, 8, rgba);
        byte[] ktx = CompressedTextureLoader.writeKtx2(8, 8, blocks);
        CompressedTextureLoader.Ktx2Image img = CompressedTextureLoader.readKtx2(ktx);
        assertEquals(CompressedTextureLoader.VK_FORMAT_BC7_UNORM_BLOCK, img.vkFormat());
        assertEquals(8, img.width());
        assertEquals(8, img.height());
        assertArrayEquals(blocks, img.levelData());
        assertThrows(IllegalArgumentException.class, () -> CompressedTextureLoader.readKtx2(new byte[200]));
        ktx[44] = 2;
        assertThrows(IllegalArgumentException.class, () -> CompressedTextureLoader.readKtx2(ktx));
        byte[] other = blocks.clone();
        other[0] = 0x01;
        assertThrows(IllegalArgumentException.class, () -> CompressedTextureLoader.decodeBc7(8, 8, other));
    }

    @Test
    void flatBlocksAndNonMultipleOfFourSizesDecodeCloseToSource() {
        int w = 6;
        int h = 5;
        byte[] rgba = new byte[w * h * 4];
        for (int i = 0; i < w * h; i++) {
            rgba[i * 4] = (byte) 200;
            rgba[i * 4 + 1] = (byte) 100;
            rgba[i * 4 + 2] = (byte) 50;
            rgba[i * 4 + 3] = (byte) 255;
        }
        byte[] decoded = CompressedTextureLoader.decodeBc7(w, h, CompressedTextureLoader.encodeBc7(w, h, rgba));
        assertTrue(CompressedTextureLoader.psnr(rgba, decoded) > 45.0);
    }
}
