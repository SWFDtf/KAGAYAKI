package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.CubicBezierLut;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.function.Consumer;

/**
 * Editor für Cubic-Bezier-Kurven und Federparameter ({@code #1917}) mit Vorschaukugel und Kopierfunktion. Die
 * Kontrollpunkte sind auf drei Nachkommastellen gerastert, damit der exportierte Text exakt dem Zustand entspricht.
 */
public final class EasingCurveEditorWidget extends UiNode {

    private static final float PAD = 24.0f;
    private static final float FOOTER = 72.0f;
    private static final float HANDLE = 10.0f;
    private static final double DEMO_SECONDS = 1.2;

    /** Vorschauart. */
    public enum Mode {
        /** Bezierkurve. */
        BEZIER,
        /** Feder. */
        SPRING
    }

    private final float[] points = {0.25f, 0.1f, 0.25f, 1.0f};
    private final UiMeshBatch mesh = new UiMeshBatch();
    private CubicBezierLut lut = new CubicBezierLut(0.25, 0.1, 0.25, 1.0);
    private Mode mode = Mode.BEZIER;
    private double damping = 1.0;
    private double response = 0.4;
    private UiSpring spring = new UiSpring(1.0, 0.4, 0.0);
    private double time;
    private int dragged = -1;
    private Consumer<String> clipboard = s -> {
    };

    /** Erzeugt den Editor. */
    public EasingCurveEditorWidget() {
        setPreferredSize(360.0f, 432.0f);
        spring.retarget(1.0);
    }

    /**
     * Ziel der Kopierfunktion (z. B. {@code glfwSetClipboardString}).
     *
     * @param target Empfänger
     */
    public void setClipboard(Consumer<String> target) {
        this.clipboard = target;
    }

    /**
     * Setzt die Kontrollpunkte; x wird auf {@code [0, 1]}, y auf {@code [-1, 2]} begrenzt.
     *
     * @param x1 erster Punkt X
     * @param y1 erster Punkt Y
     * @param x2 zweiter Punkt X
     * @param y2 zweiter Punkt Y
     */
    public void setControlPoints(float x1, float y1, float x2, float y2) {
        points[0] = quantize(Math.clamp(x1, 0.0f, 1.0f));
        points[1] = quantize(Math.clamp(y1, -1.0f, 2.0f));
        points[2] = quantize(Math.clamp(x2, 0.0f, 1.0f));
        points[3] = quantize(Math.clamp(y2, -1.0f, 2.0f));
        lut = new CubicBezierLut(points[0], points[1], points[2], points[3]);
        mode = Mode.BEZIER;
        time = 0.0;
    }

    /**
     * Stellt die Feder ein.
     *
     * @param dampingRatio    Dämpfung (0,1 bis 2)
     * @param responseSeconds Reaktionszeit (0,05 bis 2)
     */
    public void setSpring(double dampingRatio, double responseSeconds) {
        damping = Math.clamp(dampingRatio, 0.1, 2.0);
        response = Math.clamp(responseSeconds, 0.05, 2.0);
        mode = Mode.SPRING;
        restart();
    }

    private void restart() {
        time = 0.0;
        spring = new UiSpring(damping, response, 0.0);
        spring.retarget(1.0);
    }

    private static float quantize(float v) {
        return new BigDecimal(Float.toString(v)).setScale(3, RoundingMode.HALF_UP).floatValue();
    }

    private static String number(float v) {
        BigDecimal d = new BigDecimal(Float.toString(v)).setScale(3, RoundingMode.HALF_UP).stripTrailingZeros();
        return d.signum() == 0 ? "0" : d.toPlainString();
    }

    /**
     * Aktuelle Kontrollpunkte.
     *
     * @return {@code {x1, y1, x2, y2}}
     */
    public float[] controlPoints() {
        return points.clone();
    }

    /**
     * Exportwert für {@code .vjava}.
     *
     * @return {@code cubic-bezier(x1, y1, x2, y2)} bzw. {@code spring(damping, response)}
     */
    public String export() {
        if (mode == Mode.SPRING) {
            return "spring(" + number((float) damping) + ", " + number((float) response) + ")";
        }
        return "cubic-bezier(" + number(points[0]) + ", " + number(points[1]) + ", " + number(points[2]) + ", "
                + number(points[3]) + ")";
    }

    /** Kopiert den Exportwert. */
    public void copy() {
        clipboard.accept(export());
    }

    /**
     * Fortschritt der Vorschaukugel.
     *
     * @return 0 am Start, 1 am Ziel (mit Überschwingen möglich)
     */
    public double previewProgress() {
        return mode == Mode.SPRING ? spring.value() : lut.evaluate(Math.min(1.0, time / DEMO_SECONDS));
    }

    private Rect2f plot() {
        Rect2f b = getBounds();
        float side = Math.min(b.width() - PAD * 2.0f, b.height() - FOOTER - PAD * 2.0f);
        return new Rect2f(b.x() + PAD, b.y() + PAD, side, side);
    }

    /**
     * Bildschirmposition eines Griffs.
     *
     * @param index 0 oder 1
     * @return {@code {x, y}}
     */
    public float[] handlePosition(int index) {
        Rect2f p = plot();
        return new float[] {p.x() + points[index * 2] * p.width(),
            p.y() + p.height() - points[index * 2 + 1] * p.height()};
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button == GLFW.GLFW_MOUSE_BUTTON_RIGHT && getBounds().contains(lx, ly)) {
            copy();
            return true;
        }
        for (int i = 0; i < 2; i++) {
            float[] h = handlePosition(i);
            if (Math.hypot(lx - h[0], ly - h[1]) <= HANDLE * 1.5) {
                dragged = i;
                return true;
            }
        }
        Rect2f b = getBounds();
        if (ly >= b.y() + b.height() - 24.0f && ly <= b.y() + b.height()) {
            // Federregler: links Dämpfung, rechts Reaktionszeit
            float f = (lx - b.x()) / (b.width() / 2.0f);
            if (f < 1.0f) {
                setSpring(0.1 + 1.9 * f, response);
            } else {
                setSpring(damping, 0.05 + 1.95 * (f - 1.0f));
            }
            return true;
        }
        return false;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (dragged < 0) {
            return;
        }
        Rect2f p = plot();
        float[] next = points.clone();
        next[dragged * 2] = (lx - p.x()) / p.width();
        next[dragged * 2 + 1] = (p.y() + p.height() - ly) / p.height();
        setControlPoints(next[0], next[1], next[2], next[3]);
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        boolean was = dragged >= 0;
        dragged = -1;
        return was;
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        if (key == GLFW.GLFW_KEY_C && (mods & (GLFW.GLFW_MOD_CONTROL | GLFW.GLFW_MOD_SUPER)) != 0) {
            copy();
            return true;
        }
        return false;
    }

    @Override
    public void update(double dt) {
        time += dt;
        spring.advance(dt);
        if (time > DEMO_SECONDS + 0.5) {
            restart();
        }
        super.update(dt);
    }

    /** Gibt GL-Ressourcen frei. */
    public void dispose() {
        mesh.dispose();
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        Rect2f b = getBounds();
        Rect2f p = plot();
        float[] bg = ThemePalette.premultipliedRgba(ThemePalette.PANEL_SURFACE, 1.0f);
        float[] line = ThemePalette.premultipliedRgba(ThemePalette.BORDER, 1.0f);
        float[] curve = ThemePalette.premultipliedRgba(ThemePalette.ACCENT_HOVER, 1.0f);
        float[] knob = ThemePalette.premultipliedRgba(ThemePalette.ACTIVE_SELECTED, 1.0f);
        mesh.rect(b.x(), b.y(), b.width(), b.height(), bg);
        mesh.line(p.x(), p.y() + p.height(), p.x() + p.width(), p.y() + p.height(), 1.0f, line);
        mesh.line(p.x(), p.y(), p.x(), p.y() + p.height(), 1.0f, line);
        UiSpring trace = new UiSpring(damping, response, 0.0);
        trace.retarget(1.0);
        float px = p.x();
        float py = p.y() + p.height();
        for (int i = 1; i <= 48; i++) {
            float f = i / 48.0f;
            double v;
            if (mode == Mode.SPRING) {
                trace.advance(DEMO_SECONDS / 48.0);
                v = trace.value();
            } else {
                v = lut.evaluate(f);
            }
            float x = p.x() + f * p.width();
            float y = (float) (p.y() + p.height() - v * p.height());
            mesh.line(px, py, x, y, 2.0f, curve);
            px = x;
            py = y;
        }
        if (mode == Mode.BEZIER) {
            float[] h1 = handlePosition(0);
            float[] h2 = handlePosition(1);
            mesh.line(p.x(), p.y() + p.height(), h1[0], h1[1], 1.0f, line);
            mesh.line(p.x() + p.width(), p.y(), h2[0], h2[1], 1.0f, line);
            mesh.circle(h1[0], h1[1], HANDLE * (dragged == 0 ? 1.3f : 1.0f), 20, knob);
            mesh.circle(h2[0], h2[1], HANDLE * (dragged == 1 ? 1.3f : 1.0f), 20, knob);
        }
        float trackY = b.y() + b.height() - 48.0f;
        mesh.line(p.x(), trackY, p.x() + p.width(), trackY, 2.0f, line);
        mesh.circle((float) (p.x() + previewProgress() * p.width()), trackY, 10.0f, 24, knob);
        mesh.flush(pipeline);
        HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds, export(),
                new Rect2f(b.x() + PAD, b.y() + b.height() - 22.0f, b.width() - PAD, 18.0f), 14.0f,
                ThemePalette.TEXT_PRIMARY, getAlpha());
    }
}
