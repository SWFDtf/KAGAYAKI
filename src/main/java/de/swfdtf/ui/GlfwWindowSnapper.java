package de.swfdtf.ui;

import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.MemoryStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * Wendet {@link WindowSnapGrid} auf echte GLFW-Fenster an ({@code #1339}); gerechnet wird mit dem Außenrahmen samt
 * Titelleiste, damit dekorierte Fenster ohne Lücke schließen. Nur auf dem Hauptthread aufrufen.
 */
public final class GlfwWindowSnapper {

    private final List<Long> windows = new ArrayList<>();

    /** Erzeugt einen Snapper ohne Fenster. */
    public GlfwWindowSnapper() {
    }

    /**
     * Nimmt ein Fenster in das magnetische Raster auf.
     *
     * @param window GLFW-Handle
     */
    public void register(long window) {
        windows.add(window);
    }

    /**
     * Liefert das Außenrechteck eines Fensters.
     *
     * @param window GLFW-Handle
     * @return Position und Größe inklusive Rahmen
     */
    public static DockLayoutEngine.PixelRect outerBounds(long window) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            int[] x = new int[1];
            int[] y = new int[1];
            int[] w = new int[1];
            int[] h = new int[1];
            GLFW.glfwGetWindowPos(window, x, y);
            GLFW.glfwGetWindowSize(window, w, h);
            int[] f = frame(window);
            return new DockLayoutEngine.PixelRect(x[0] - f[0], y[0] - f[1], w[0] + f[0] + f[2], h[0] + f[1] + f[3]);
        }
    }

    private static int[] frame(long window) {
        int[] l = new int[1];
        int[] t = new int[1];
        int[] r = new int[1];
        int[] b = new int[1];
        GLFW.glfwGetWindowFrameSize(window, l, t, r, b);
        return new int[] {l[0], t[0], r[0], b[0]};
    }

    /**
     * Rastet ein Fenster nach dem Verschieben ein.
     *
     * @param window   GLFW-Handle
     * @param workArea Arbeitsbereich des Monitors
     * @return Kanten, an denen das Fenster keinen eigenen Rahmen zeichnet
     */
    public Set<WindowSnapGrid.Edge> snap(long window, DockLayoutEngine.PixelRect workArea) {
        List<DockLayoutEngine.PixelRect> others = new ArrayList<>();
        for (long other : windows) {
            if (other != window) {
                others.add(outerBounds(other));
            }
        }
        WindowSnapGrid.Snap result = WindowSnapGrid.snap(outerBounds(window), others, workArea);
        int[] f = frame(window);
        GLFW.glfwSetWindowPos(window, result.rect().x() + f[0], result.rect().y() + f[1]);
        return result.hiddenBorders();
    }

    /**
     * Ein-Klick-Verteilung auf eine Bildschirmhälfte.
     *
     * @param window   GLFW-Handle
     * @param workArea Arbeitsbereich
     * @param side     {@link WindowSnapGrid.Edge#LEFT} oder {@link WindowSnapGrid.Edge#RIGHT}
     */
    public void tile(long window, DockLayoutEngine.PixelRect workArea, WindowSnapGrid.Edge side) {
        DockLayoutEngine.PixelRect rect = WindowSnapGrid.tile(workArea, side);
        int[] f = frame(window);
        GLFW.glfwSetWindowSize(window, rect.width() - f[0] - f[2], rect.height() - f[1] - f[3]);
        GLFW.glfwSetWindowPos(window, rect.x() + f[0], rect.y() + f[1]);
    }
}
