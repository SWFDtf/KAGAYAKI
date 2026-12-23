package de.swfdtf.graphics;

import org.lwjgl.opengl.ARBBindlessTexture;
import org.lwjgl.opengl.GL;
import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL12;
import org.lwjgl.opengl.GL30;

import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;

/**
 * Bindless-Texture-Registry ({@code #1504}): nutzt {@code GL_ARB_bindless_texture}, sonst (z. B. Apple Silicon)
 * automatisch {@code GL_TEXTURE_2D_ARRAY}-Seiten je Bildgröße. Verlangt einen aktuellen GL-Kontext.
 */
public final class BindlessTexturePool implements AutoCloseable {

    /** Gewählter Pfad. */
    public enum Path {
        /** Bindless-Handles. */
        BINDLESS,
        /** Texture-Arrays. */
        TEXTURE_2D_ARRAY
    }

    /**
     * Verweis auf eine registrierte Textur.
     *
     * @param texture GL-Textur
     * @param layer Array-Layer ({@code 0} beim Bindless-Pfad)
     * @param handle Bindless-Handle ({@code 0} beim Array-Pfad)
     */
    public record Ref(int texture, int layer, long handle) {
    }

    private static final class Page {
        private final int texture;
        private final int width;
        private final int height;
        private int used;

        private Page(int texture, int width, int height) {
            this.texture = texture;
            this.width = width;
            this.height = height;
        }
    }

    private final Path path;
    private final int layersPerPage;
    private final List<Page> pages = new ArrayList<>();
    private final List<Ref> bindless = new ArrayList<>();

    /**
     * Erzeugt den Pool mit dem per Feature-Probe gewählten Pfad.
     *
     * @param layersPerPage Layer je Array-Seite
     */
    public BindlessTexturePool(int layersPerPage) {
        this.path = choose(GL.getCapabilities().GL_ARB_bindless_texture);
        this.layersPerPage = Math.min(layersPerPage, GL11.glGetInteger(GL30.GL_MAX_ARRAY_TEXTURE_LAYERS));
    }

    /**
     * Pfadwahl aus dem Probe-Ergebnis.
     *
     * @param bindlessSupported ob die Extension vorhanden ist
     * @return Pfad
     */
    public static Path choose(boolean bindlessSupported) {
        return bindlessSupported ? Path.BINDLESS : Path.TEXTURE_2D_ARRAY;
    }

    /**
     * Gewählter Pfad.
     *
     * @return Pfad
     */
    public Path path() {
        return path;
    }

    /**
     * Lädt ein RGBA8-Bild und registriert es.
     *
     * @param width Breite
     * @param height Höhe
     * @param rgba direkter Puffer mit {@code width·height·4} Bytes
     * @return Verweis
     */
    public Ref register(int width, int height, ByteBuffer rgba) {
        if (path == Path.BINDLESS) {
            int tex = PassGl.texture(GL11.GL_RGBA8, width, height, GL11.GL_LINEAR);
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, 0, 0, width, height, GL11.GL_RGBA,
                    GL11.GL_UNSIGNED_BYTE, rgba);
            long handle = ARBBindlessTexture.glGetTextureHandleARB(tex);
            ARBBindlessTexture.glMakeTextureHandleResidentARB(handle);
            Ref ref = new Ref(tex, 0, handle);
            bindless.add(ref);
            return ref;
        }
        Page page = null;
        for (Page p : pages) {
            if (p.width == width && p.height == height && p.used < layersPerPage) {
                page = p;
                break;
            }
        }
        if (page == null) {
            page = newPage(width, height);
        }
        GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, page.texture);
        GL12.glTexSubImage3D(GL30.GL_TEXTURE_2D_ARRAY, 0, 0, 0, page.used, width, height, 1, GL11.GL_RGBA,
                GL11.GL_UNSIGNED_BYTE, rgba);
        return new Ref(page.texture, page.used++, 0L);
    }

    private Page newPage(int width, int height) {
        int tex = GL11.glGenTextures();
        GL11.glBindTexture(GL30.GL_TEXTURE_2D_ARRAY, tex);
        GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_MIN_FILTER, GL11.GL_LINEAR);
        GL11.glTexParameteri(GL30.GL_TEXTURE_2D_ARRAY, GL11.GL_TEXTURE_MAG_FILTER, GL11.GL_LINEAR);
        GL12.glTexImage3D(GL30.GL_TEXTURE_2D_ARRAY, 0, GL11.GL_RGBA8, width, height, layersPerPage, 0,
                GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, (ByteBuffer) null);
        Page page = new Page(tex, width, height);
        pages.add(page);
        return page;
    }

    /**
     * Anzahl der Array-Seiten.
     *
     * @return Seiten
     */
    public int pageCount() {
        return pages.size();
    }

    @Override
    public void close() {
        for (Ref r : bindless) {
            ARBBindlessTexture.glMakeTextureHandleNonResidentARB(r.handle());
            GL11.glDeleteTextures(r.texture());
        }
        for (Page p : pages) {
            GL11.glDeleteTextures(p.texture);
        }
        bindless.clear();
        pages.clear();
    }
}
