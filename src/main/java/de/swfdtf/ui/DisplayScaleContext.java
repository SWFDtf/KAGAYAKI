package de.swfdtf.ui;

import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.system.MemoryStack;

import java.nio.FloatBuffer;

/**
 * HiDPI-Skalierung mit Pixel-Snapping ({@code #1828}): rundet Layout-Kanten und Strichstärken (logische Einheiten)
 * auf physische Pixelgrenzen.
 *
 * <p>Verwendung auf dem Render-Thread: {@link #configure(RenderPipeline2D)} vor {@code pipeline.init}, damit die
 * Zeichenfläche in physischer Auflösung entsteht, und je Frame {@code try (var s = context.activate()) { … }}.
 * Solange ein Kontext aktiv ist, zeichnet {@link UiNode} eckige Rahmen (Eckradius 0) als vier harte Rechtecke
 * statt über den weichgezeichneten Rundrechteck-Shader. Abgerundete Rahmen bleiben absichtlich geglättet.</p>
 */
public final class DisplayScaleContext {

    private static DisplayScaleContext current;

    /** Rücknahme einer Aktivierung. */
    public interface Activation extends AutoCloseable {
        @Override
        void close();
    }

    private final float scale;

    private DisplayScaleContext(float scale) {
        if (!(scale > 0.0f)) {
            throw new IllegalArgumentException("scale muss positiv sein: " + scale);
        }
        this.scale = scale;
    }

    /**
     * Kontext für eine feste Skalierung.
     *
     * @param scale 1,0 = 100 %
     * @return Kontext
     */
    public static DisplayScaleContext of(float scale) {
        return new DisplayScaleContext(scale);
    }

    /**
     * Liest die Content-Skalierung eines Fensters per {@code glfwGetWindowContentScale} (maßgeblich ist der
     * größere der beiden Achsenwerte).
     *
     * @param window GLFW-Fensterhandle
     * @return Kontext
     */
    public static DisplayScaleContext fromWindow(long window) {
        try (MemoryStack stack = MemoryStack.stackPush()) {
            FloatBuffer x = stack.mallocFloat(1);
            FloatBuffer y = stack.mallocFloat(1);
            GLFW.glfwGetWindowContentScale(window, x, y);
            float found = Math.max(x.get(0), y.get(0));
            return new DisplayScaleContext(found > 0.0f ? found : 1.0f);
        }
    }

    /**
     * Skalierung.
     *
     * @return physische Pixel je logischer Einheit
     */
    public float scale() {
        return scale;
    }

    /**
     * Rundet eine Koordinate auf die nächste physische Pixelgrenze.
     *
     * @param logical logische Koordinate
     * @return logische Koordinate auf Pixelgrenze
     */
    public float snap(float logical) {
        return Math.round(logical * scale) / scale;
    }

    /**
     * Rundet alle vier Kanten (nicht Position und Größe getrennt, damit Nachbarn bündig bleiben).
     *
     * @param rect logisches Rechteck
     * @return gesnapptes Rechteck
     */
    public Rect2f snap(Rect2f rect) {
        float x = snap(rect.x());
        float y = snap(rect.y());
        return new Rect2f(x, y, snap(rect.x() + rect.width()) - x, snap(rect.y() + rect.height()) - y);
    }

    /**
     * Strichstärke als ganze Zahl physischer Pixel (mindestens eines, wenn überhaupt ein Strich verlangt ist).
     *
     * @param logical logische Stärke
     * @return logische Stärke auf Pixelraster, 0 für keinen Strich
     */
    public float strokeWidth(float logical) {
        return logical > 0.0f ? Math.max(1, Math.round(logical * scale)) / scale : 0.0f;
    }

    /**
     * Richtet die Pipeline auf physische Auflösung ein (vor {@code init} aufrufen).
     *
     * @param pipeline Pipeline
     */
    public void configure(RenderPipeline2D pipeline) {
        pipeline.setPixelDensity(scale);
    }

    /**
     * Aktiviert den Kontext bis zum Schließen der Aktivierung.
     *
     * @return Aktivierung
     */
    public Activation activate() {
        DisplayScaleContext previous = current;
        current = this;
        return () -> current = previous;
    }

    static DisplayScaleContext current() {
        return current;
    }

    /** Zeichnet Füllung und Rahmen deckungsfrei aus harten Rechtecken auf Pixelgrenzen. */
    void drawBox(RenderPipeline2D pipeline, Rect2f bounds, float[] fill, float thickness, float[] border) {
        Rect2f r = snap(bounds);
        float t = Math.min(strokeWidth(thickness), Math.min(r.width(), r.height()) / 2.0f);
        pipeline.drawRect(r.x() + t, r.y() + t, r.width() - 2 * t, r.height() - 2 * t, fill);
        pipeline.drawRect(r.x(), r.y(), r.width(), t, border);
        pipeline.drawRect(r.x(), r.y() + r.height() - t, r.width(), t, border);
        pipeline.drawRect(r.x(), r.y() + t, t, r.height() - 2 * t, border);
        pipeline.drawRect(r.x() + r.width() - t, r.y() + t, t, r.height() - 2 * t, border);
    }
}
