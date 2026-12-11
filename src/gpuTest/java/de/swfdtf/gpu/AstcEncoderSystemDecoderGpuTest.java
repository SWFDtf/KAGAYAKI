package de.swfdtf.gpu;

import de.swfdtf.graphics.AstcEncoder;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.stb.STBImage;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/**
 * Gegenprobe des ASTC-Encoders ({@code #5639}) mit einem fremden Decoder: macOS ImageIO über {@code sips}
 * (Apple-OpenGL 4.1 bietet keine ASTC-Texturen an).
 */
@Timeout(value = 60, unit = TimeUnit.SECONDS)
class AstcEncoderSystemDecoderGpuTest {

    private static final int W = 48;
    private static final int H = 36;

    @TempDir
    private Path temp;

    @Test
    void systemDecoderReadsOurBlocks() throws IOException, InterruptedException {
        Path sips = Path.of("/usr/bin/sips");
        assumeTrue(Files.isExecutable(sips), "sips nur unter macOS");
        byte[] rgba = new byte[W * H * 4];
        for (int y = 0; y < H; y++) {
            for (int x = 0; x < W; x++) {
                int i = (y * W + x) * 4;
                rgba[i] = (byte) (x * 5);
                rgba[i + 1] = (byte) (y * 7);
                rgba[i + 2] = (byte) (200 - x * 2);
                rgba[i + 3] = (byte) 255;
            }
        }
        for (int block : new int[] {4, 6}) {
            byte[] blocks = AstcEncoder.encode(W, H, rgba, block);
            ByteArrayOutputStream file = new ByteArrayOutputStream();
            file.write(new byte[] {0x13, (byte) 0xAB, (byte) 0xA1, 0x5C, (byte) block, (byte) block, 1,
                W, 0, 0, H, 0, 0, 1, 0, 0});
            file.write(blocks);
            Path astc = temp.resolve("t" + block + ".astc");
            Path png = temp.resolve("t" + block + ".png");
            Files.write(astc, file.toByteArray());
            Process process = new ProcessBuilder(sips.toString(), "-s", "format", "png", astc.toString(), "--out",
                    png.toString()).redirectErrorStream(true).redirectOutput(temp.resolve("sips.log").toFile())
                    .start();
            assertTrue(process.waitFor(30, TimeUnit.SECONDS), "sips Timeout");
            assertTrue(Files.exists(png), Files.readString(temp.resolve("sips.log")));

            int[] w = new int[1];
            int[] h = new int[1];
            int[] channels = new int[1];
            byte[] encodedPng = Files.readAllBytes(png);
            ByteBuffer input = ByteBuffer.allocateDirect(encodedPng.length);
            input.put(encodedPng).flip();
            ByteBuffer decoded = STBImage.stbi_load_from_memory(input, w, h, channels, 4);
            assertEquals(W, w[0]);
            assertEquals(H, h[0]);
            byte[] ours = AstcEncoder.decode(W, H, blocks, block);
            int worst = 0;
            for (int i = 0; i < ours.length; i++) {
                worst = Math.max(worst, Math.abs((ours[i] & 0xFF) - (decoded.get(i) & 0xFF)));
            }
            STBImage.stbi_image_free(decoded);
            System.out.println("ASTC " + block + "x" + block + ": max. Abweichung sips vs. eigener Decoder " + worst);
            assertTrue(worst <= 2, "Abweichung " + worst);
        }
    }
}
