package de.swfdtf.liveops;

import de.swfdtf.core.VirtualFileSystem;
import de.swfdtf.gpu.GlTestContext;
import de.swfdtf.graphics.Texture;
import de.swfdtf.graphics.TextureManager;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ModOverlayTextureGpuTest {

    @TempDir
    Path tmp;

    @Test
    void backgroundTextureIsReplacedAndRestoredImmediately() throws IOException {
        Path game = Files.createDirectories(tmp.resolve("game/assets")).getParent();
        Path mods = tmp.resolve("mods");
        Files.createDirectories(mods.resolve("night/assets"));
        Files.writeString(mods.resolve("night/mod.toml"), "id = \"night\"\nversion = \"1.0.0\"\n");
        TextureManager.writePng(game.resolve("assets/bg.png"), 1, 1, new byte[] {(byte) 255, 0, 0, (byte) 255});
        TextureManager.writePng(mods.resolve("night/assets/bg.png"), 1, 1,
                new byte[] {0, 0, (byte) 255, (byte) 255});
        try (GlTestContext gl = GlTestContext.create(16, 16)) {
            TextureManager textures = new TextureManager(game);
            ModOverlay overlay = new ModOverlay(new VirtualFileSystem(), VirtualFileSystem.RES);
            textures.setPathOverlay(overlay.pathOverlay(game));
            ModLibrary library = new ModLibrary(mods);

            assertEquals(0xFF0000, rgb(textures.loadTexture("assets/bg.png")));
            overlay.apply(library.loadOrder());
            assertEquals(0x0000FF, rgb(textures.loadTexture("assets/bg.png")));
            library.setEnabled("night", false);
            overlay.apply(library.loadOrder());
            assertEquals(0xFF0000, rgb(textures.loadTexture("assets/bg.png")));
            gl.assertNoGlError();
            textures.dispose();
        }
    }

    private static int rgb(Texture texture) {
        ByteBuffer pixel = BufferUtils.createByteBuffer(4);
        GL11.glBindTexture(GL11.GL_TEXTURE_2D, texture.getTextureId());
        GL11.glGetTexImage(GL11.GL_TEXTURE_2D, 0, GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, pixel);
        return (pixel.get(0) & 0xFF) << 16 | (pixel.get(1) & 0xFF) << 8 | pixel.get(2) & 0xFF;
    }
}
