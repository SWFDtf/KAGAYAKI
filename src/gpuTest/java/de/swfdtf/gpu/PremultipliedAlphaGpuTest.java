package de.swfdtf.gpu;

import de.swfdtf.graphics.MipmapGenerator;
import de.swfdtf.graphics.PremultipliedAlpha;
import de.swfdtf.graphics.Texture;
import de.swfdtf.graphics.TextureManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL20;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Screenshot-Test gegen dunkle Säume an skalierten Sprites ({@code #5650}). */
@Timeout(value = 60, unit = TimeUnit.SECONDS)
class PremultipliedAlphaGpuTest {

    private static final int SPRITE = 64;
    private static final int SCREEN = 256;
    private static final String FRAGMENT = """
            #version 330 core
            in vec2 vUv;
            out vec4 color;
            uniform sampler2D tex;
            void main() { color = texture(tex, vUv); }
            """;

    /** Sprite mit harter Kante und Löchern; transparente Quelltexel sind schwarz. */
    private static byte[] sprite(int r, int g, int b) {
        byte[] rgba = new byte[SPRITE * SPRITE * 4];
        for (int y = 0; y < SPRITE; y++) {
            for (int x = 0; x < SPRITE; x++) {
                double d = Math.hypot(x - 31.5, y - 31.5);
                if (d < 26 && !(x % 11 < 2 && y > 20 && y < 44)) {
                    int i = (y * SPRITE + x) * 4;
                    rgba[i] = (byte) r;
                    rgba[i + 1] = (byte) g;
                    rgba[i + 2] = (byte) b;
                    rgba[i + 3] = (byte) 255;
                }
            }
        }
        return rgba;
    }

    @Test
    void scaledSpritesShowNoDarkFringes() {
        try (GlTestContext gl = GlTestContext.create(SCREEN, SCREEN)) {
            int program = GlPassSupport.program(GlPassSupport.FULLSCREEN_VERTEX, FRAGMENT);
            GL30.glBindVertexArray(GL30.glGenVertexArrays());
            GL20.glUseProgram(program);
            int target = GL11.glGenTextures();
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, target);
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA8, SCREEN, SCREEN, 0, GL11.GL_RGBA,
                    GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
            GlPassSupport.framebuffer(target, SCREEN, SCREEN);

            int[][] colours = {{255, 255, 255}, {255, 128, 0}};
            int[] sizes = {237, 117, 43, 23};
            for (int[] colour : colours) {
                byte[] source = sprite(colour[0], colour[1], colour[2]);
                int premultiplied = upload(MipmapGenerator.generate(SPRITE, SPRITE,
                        PremultipliedAlpha.bleedEdges(SPRITE, SPRITE, source), true), true);
                int bled = upload(MipmapGenerator.generate(SPRITE, SPRITE,
                        PremultipliedAlpha.bleedEdges(SPRITE, SPRITE, source), true), false);
                int raw = upload(List.of(new MipmapGenerator.Level(SPRITE, SPRITE, source)), false);
                for (int size : sizes) {
                    // Hintergrund = Spritefarbe: jede Abdunkelung ist ein Saum
                    int darkest = render(premultiplied, size, colour, GL11.GL_ONE, "pma-" + size + "-" + colour[1]);
                    assertTrue(darkest >= -2, "premultipliziert, Größe " + size + ": " + darkest);
                    int straight = render(bled, size, colour, GL11.GL_SRC_ALPHA, null);
                    assertTrue(straight >= -2, "ausgeblutet, Größe " + size + ": " + straight);
                }
                int control = render(raw, 237, colour, GL11.GL_SRC_ALPHA, "control-" + colour[1]);
                assertTrue(control < -30, "Kontrolle ohne Ausblutung muss Säume zeigen: " + control);
                System.out.println("Saum-Kontrolle (ohne Ausblutung): " + control);
            }
            gl.assertNoGlError();
        }
    }

    private static int upload(List<MipmapGenerator.Level> levels, boolean premultiply) {
        int texture = GL11.glGenTextures();
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        List<MipmapGenerator.Level> chain = new ArrayList<>(levels);
        for (int i = 0; i < chain.size(); i++) {
            MipmapGenerator.Level level = chain.get(i);
            byte[] data = premultiply ? Texture.premultiplyRgba(level.rgba()) : level.rgba();
            ByteBuffer buffer = ByteBuffer.allocateDirect(data.length);
            buffer.put(data).flip();
            GL11.glTexImage2D(GL11.GL_TEXTURE_2D, i, GL11.GL_RGBA8, level.width(), level.height(), 0,
                    GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, buffer);
        }
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL12.GL_TEXTURE_MAX_LEVEL, chain.size() - 1);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MIN_FILTER,
                chain.size() > 1 ? GL11.GL_LINEAR_MIPMAP_LINEAR : GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_S, GL12.GL_CLAMP_TO_EDGE);
        GL11.glTexParameteri(GL11.GL_TEXTURE_2D, GL11.GL_TEXTURE_WRAP_T, GL12.GL_CLAMP_TO_EDGE);
        return texture;
    }

    /** Zeichnet das Sprite skaliert und liefert die größte Unterschreitung der Sollfarbe (&lt;= 0). */
    private static int render(int texture, int size, int[] colour, int sourceFactor, String screenshot) {
        GL11.glViewport(0, 0, SCREEN, SCREEN);
        GL11.glClearColor(colour[0] / 255f, colour[1] / 255f, colour[2] / 255f, 1f);
        GL11.glClear(GL11.GL_COLOR_BUFFER_BIT);
        GL11.glEnable(GL11.GL_BLEND);
        GL11.glBlendFunc(sourceFactor, GL11.GL_ONE_MINUS_SRC_ALPHA);
        GL11.glViewport(7, 7, size, size);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture);
        GL11.glDrawArrays(GL11.GL_TRIANGLES, 0, 3);
        ByteBuffer read = ByteBuffer.allocateDirect(SCREEN * SCREEN * 4);
        GL11.glReadPixels(0, 0, SCREEN, SCREEN, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, read);
        byte[] pixels = new byte[read.capacity()];
        read.get(pixels);
        int darkest = 0;
        for (int i = 0; i < pixels.length; i += 4) {
            for (int c = 0; c < 3; c++) {
                darkest = Math.min(darkest, (pixels[i + c] & 0xFF) - colour[c]);
            }
            pixels[i + 3] = (byte) 255;
        }
        if (screenshot != null) {
            Path path = Path.of("build/gpu-screenshots/premultiplied-" + screenshot + ".png");
            TextureManager.writePng(path, SCREEN, SCREEN, pixels);
        }
        assertEquals(GL11.GL_NO_ERROR, GL11.glGetError());
        return darkest;
    }
}
