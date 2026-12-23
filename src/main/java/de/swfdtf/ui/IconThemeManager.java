package de.swfdtf.ui;

import de.swfdtf.graphics.Texture;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;
import java.util.HashMap;
import java.util.Map;

/**
 * Icon- und Cursor-Theme des Studios für Skalierungen von 100 % bis 300 % ({@code #1357}): je physischer Größe eine
 * eigene Rasterung. Alle GL-/GLFW-Aufrufe gehören auf den Hauptthread.
 */
public final class IconThemeManager implements AutoCloseable {

    /** Kleinste Skalierung. */
    public static final float MIN_SCALE = 1.0f;

    /** Größte Skalierung. */
    public static final float MAX_SCALE = 3.0f;

    private final Map<String, Texture> textures = new HashMap<>();
    private int color = 0xF0F6FC;

    /** Erzeugt das helle Standard-Theme. */
    public IconThemeManager() {
    }

    /**
     * Wechselt die Theme-Farbe und verwirft die Rasterungen.
     *
     * @param rgb {@code 0xRRGGBB}
     */
    public void setColor(int rgb) {
        close();
        color = rgb;
    }

    /**
     * Physische Kantenlänge eines Icons.
     *
     * @param logical logische Größe
     * @param scale   Skalierung, wird auf 1 bis 3 begrenzt
     * @return Gerätepixel
     */
    public static int devicePixels(float logical, float scale) {
        return Math.round(logical * Math.clamp(scale, MIN_SCALE, MAX_SCALE));
    }

    /**
     * Liefert die Textur eines Icons in der Zielauflösung.
     *
     * @param icon   Icon
     * @param pixels Gerätepixel
     * @return Textur
     */
    public Texture texture(VectorIcon icon, int pixels) {
        return textures.computeIfAbsent(icon.name() + pixels, key -> Texture.createFromRgba(pixels, pixels,
                icon.rasterize(pixels, color), false, "icon-" + key));
    }

    /**
     * Erzeugt einen GLFW-Cursor des Themes mit Hotspot oben links ({@link VectorIcon#ARROW}) bzw. in der Mitte.
     *
     * @param icon  Cursor-Form
     * @param scale Skalierung
     * @return Cursor-Handle für {@code glfwSetCursor}
     */
    public long createCursor(VectorIcon icon, float scale) {
        int pixels = devicePixels(24.0f, scale);
        ByteBuffer data = MemoryUtil.memAlloc(pixels * pixels * 4);
        try (MemoryStack stack = MemoryStack.stackPush()) {
            data.put(icon.rasterize(pixels, color)).flip();
            GLFWImage image = GLFWImage.malloc(stack).set(pixels, pixels, data);
            int x = icon == VectorIcon.ARROW ? Math.round(pixels * 5 / 24.0f) : pixels / 2;
            int y = icon == VectorIcon.ARROW ? Math.round(pixels * 3 / 24.0f) : pixels / 2;
            return GLFW.glfwCreateCursor(image, x, y);
        } finally {
            MemoryUtil.memFree(data);
        }
    }

    @Override
    public void close() {
        textures.values().forEach(Texture::dispose);
        textures.clear();
    }
}
