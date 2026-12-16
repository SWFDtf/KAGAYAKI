package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.glfw.GLFWPreeditCallback;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.nio.IntBuffer;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Bindet {@link RichCodeTextArea} an die GLFW-IME-Schnittstelle ({@code #1844}): Preedit-Callbacks füllen den
 * Preedit-Text des Feldes, und das Cursor-Rechteck des Feldes wird mit {@code glfwSetPreeditCursorRectangle} an das
 * Betriebssystem gemeldet, damit es das Kandidatenfenster dort platziert.
 *
 * <p>Die Umrechnung von logischen Koordinaten (Canvas, z. B. {@code 1920x1080}) in GLFW-Fensterkoordinaten
 * berücksichtigt Letterbox-Viewport und Retina-Skalierung ({@link #toWindowRect}).</p>
 */
public final class GlfwImeBridge implements RichCodeTextArea.ImeBridge, AutoCloseable {

    private final long window;
    private final Supplier<Rect2f> letterbox;
    private final float logicalWidth;
    private final float logicalHeight;
    private GLFWPreeditCallback preeditCallback;
    private int[] lastRect = new int[0];

    /**
     * Erzeugt die Anbindung.
     *
     * @param window        GLFW-Fenster
     * @param letterbox     Lieferant des Letterbox-Viewports in Framebuffer-Pixeln (z. B.
     *                      {@code RenderPipeline2D#getLastLetterboxViewport})
     * @param logicalWidth  Breite des logischen Canvas
     * @param logicalHeight Höhe des logischen Canvas
     */
    public GlfwImeBridge(long window, Supplier<Rect2f> letterbox, float logicalWidth, float logicalHeight) {
        this.window = window;
        this.letterbox = Objects.requireNonNull(letterbox, "letterbox");
        this.logicalWidth = logicalWidth;
        this.logicalHeight = logicalHeight;
    }

    /**
     * Rechnet ein logisches Rechteck in GLFW-Fensterkoordinaten (Bildschirmkoordinaten der Inhaltsfläche) um.
     *
     * @param logical     Rechteck im logischen Canvas
     * @param letterbox   Viewport des Canvas im Framebuffer (Pixel)
     * @param logicalW    Breite des Canvas
     * @param logicalH    Höhe des Canvas
     * @param framebuffer Framebuffer-Größe {@code {Breite, Höhe}} in Pixeln
     * @param windowSize  Fenstergröße {@code {Breite, Höhe}} in Bildschirmkoordinaten
     * @return {@code {x, y, Breite, Höhe}}; Breite und Höhe mindestens {@code 1}; die Unterkante entspricht der
     *         umgerechneten Unterkante des Eingaberechtecks
     */
    public static int[] toWindowRect(Rect2f logical, Rect2f letterbox, float logicalW, float logicalH,
            int[] framebuffer, int[] windowSize) {
        double sx = letterbox.width() / logicalW;
        double sy = letterbox.height() / logicalH;
        double toWindowX = framebuffer[0] > 0 ? windowSize[0] / (double) framebuffer[0] : 1.0;
        double toWindowY = framebuffer[1] > 0 ? windowSize[1] / (double) framebuffer[1] : 1.0;
        double left = (letterbox.x() + logical.x() * sx) * toWindowX;
        double top = (letterbox.y() + logical.y() * sy) * toWindowY;
        double right = (letterbox.x() + logical.right() * sx) * toWindowX;
        double bottom = (letterbox.y() + logical.bottom() * sy) * toWindowY;
        int x = (int) Math.round(left);
        int y = (int) Math.round(top);
        return new int[]{x, y, Math.max(1, (int) Math.round(right) - x), Math.max(1, (int) Math.round(bottom) - y)};
    }

    /**
     * Schaltet die IME für das Fenster ein, registriert den Preedit-Callback und meldet das aktuelle Rechteck.
     *
     * @param area Eingabefeld, das Preedit-Text und Cursor-Rechteck liefert
     */
    public void install(RichCodeTextArea area) {
        Objects.requireNonNull(area, "area");
        GLFW.glfwSetInputMode(window, GLFW.GLFW_IME, GLFW.GLFW_TRUE);
        preeditCallback = GLFWPreeditCallback.create((w, count, string, blocks, blockSizes, focusedBlock, caret) -> {
            String text = "";
            int caretChars = 0;
            if (count > 0 && string != 0L) {
                IntBuffer codePoints = MemoryUtil.memIntBuffer(string, count);
                StringBuilder sb = new StringBuilder(count);
                for (int i = 0; i < count; i++) {
                    if (i == caret) {
                        caretChars = sb.length();
                    }
                    sb.appendCodePoint(codePoints.get(i));
                }
                caretChars = caret >= count ? sb.length() : caretChars;
                text = sb.toString();
            }
            area.setPreedit(text, caretChars);
        });
        GLFW.glfwSetPreeditCallback(window, preeditCallback);
        area.attachIme(this);
    }

    @Override
    public void setPreeditCursorRectangle(Rect2f logicalRect) {
        int[] fb = new int[2];
        int[] win = new int[2];
        try (MemoryStack stack = MemoryStack.stackPush()) {
            IntBuffer fw = stack.mallocInt(1);
            IntBuffer fh = stack.mallocInt(1);
            IntBuffer ww = stack.mallocInt(1);
            IntBuffer wh = stack.mallocInt(1);
            GLFW.glfwGetFramebufferSize(window, fw, fh);
            GLFW.glfwGetWindowSize(window, ww, wh);
            fb[0] = fw.get(0);
            fb[1] = fh.get(0);
            win[0] = ww.get(0);
            win[1] = wh.get(0);
        }
        lastRect = toWindowRect(logicalRect, letterbox.get(), logicalWidth, logicalHeight, fb, win);
        GLFW.glfwSetPreeditCursorRectangle(window, lastRect[0], lastRect[1], lastRect[2], lastRect[3]);
    }

    /**
     * Liefert das zuletzt an GLFW gemeldete Rechteck.
     *
     * @return {@code {x, y, Breite, Höhe}} oder leeres Array vor der ersten Meldung
     */
    public int[] lastReportedRect() {
        return lastRect.clone();
    }

    @Override
    public void close() {
        GLFW.glfwSetPreeditCallback(window, null);
        if (preeditCallback != null) {
            preeditCallback.free();
            preeditCallback = null;
        }
    }
}
