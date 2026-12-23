package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Objects;

/**
 * Editor über der Bühnenvorschau ({@code #1324}): Stützpunkte und Bezier-Anfasser direkt ziehen (Koordinaten relativ
 * zur linken oberen Ecke), darunter der Geschwindigkeits-Graph über der Fahrzeit.
 */
public class CameraRailEditor extends UiNode {

    /** Höhe des Geschwindigkeits-Graphen. */
    public static final float GRAPH_HEIGHT = 80.0f;

    private static final float HANDLE = 10.0f;
    private static final int CURVE_STEPS = 200;
    private static final int GRAPH_STEPS = 120;

    private final CameraRail rail;
    private int dragAnchor = -1;
    private int dragPart;
    private double speed = 200.0;

    /**
     * Erzeugt den Editor.
     *
     * @param rail bearbeitete Fahrt
     */
    public CameraRailEditor(CameraRail rail) {
        this.rail = Objects.requireNonNull(rail, "rail");
    }

    /**
     * Setzt die Zielgeschwindigkeit.
     *
     * @param value Einheiten je Sekunde, größer 0
     */
    public void setSpeed(double value) {
        if (!(value > 0.0)) {
            throw new IllegalArgumentException("Geschwindigkeit muss positiv sein");
        }
        speed = value;
    }

    /**
     * Gemessene Geschwindigkeit der Vorschaufahrt in gleichen Zeitschritten (Daten des Graphen).
     *
     * @param steps Anzahl Schritte
     * @return Einheiten je Sekunde je Schritt
     */
    public double[] speedGraph(int steps) {
        double duration = rail.length() / speed;
        double dt = duration / steps;
        double[] result = new double[steps];
        double[] previous = rail.positionAtTime(0.0, speed);
        for (int i = 0; i < steps; i++) {
            double[] next = rail.positionAtTime((i + 1) * dt, speed);
            double x = next[0] - previous[0];
            double y = next[1] - previous[1];
            double z = next[2] - previous[2];
            result[i] = Math.sqrt(x * x + y * y + z * z) / dt;
            previous = next;
        }
        return result;
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT) {
            return false;
        }
        float px = lx - getBounds().x();
        float py = ly - getBounds().y();
        List<CameraRail.Anchor> anchors = rail.anchors();
        for (int i = 0; i < anchors.size(); i++) {
            CameraRail.Anchor a = anchors.get(i);
            double[][] parts = {{a.x(), a.y()}, {a.x() + a.inX(), a.y() + a.inY()},
                {a.x() + a.outX(), a.y() + a.outY()}};
            for (int part = 0; part < parts.length; part++) {
                if (Math.abs(parts[part][0] - px) <= HANDLE && Math.abs(parts[part][1] - py) <= HANDLE) {
                    dragAnchor = i;
                    dragPart = part;
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (dragAnchor < 0) {
            return;
        }
        CameraRail.Anchor a = rail.anchors().get(dragAnchor);
        double x = lx - getBounds().x();
        double y = ly - getBounds().y();
        CameraRail.Anchor moved = switch (dragPart) {
            case 1 -> new CameraRail.Anchor(a.x(), a.y(), a.z(), x - a.x(), y - a.y(), a.outX(), a.outY());
            case 2 -> new CameraRail.Anchor(a.x(), a.y(), a.z(), a.inX(), a.inY(), x - a.x(), y - a.y());
            default -> new CameraRail.Anchor(x, y, a.z(), a.inX(), a.inY(), a.outX(), a.outY());
        };
        try {
            rail.setAnchor(dragAnchor, moved);
        } catch (IllegalArgumentException ex) {
            // Kurve ohne Länge (alle Punkte aufeinander): letzte gültige Lage behalten.
        }
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        boolean was = dragAnchor >= 0;
        dragAnchor = -1;
        return was;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        Rect2f b = getBounds();
        for (int i = 0; i <= CURVE_STEPS; i++) {
            double[] p = rail.positionAtDistance(rail.length() * i / CURVE_STEPS);
            dot(pipeline, b.x() + (float) p[0], b.y() + (float) p[1], 3.0f, ThemePalette.ACCENT_IDLE);
        }
        for (CameraRail.Anchor a : rail.anchors()) {
            dot(pipeline, b.x() + (float) a.x(), b.y() + (float) a.y(), HANDLE, ThemePalette.ACTIVE_SELECTED);
            dot(pipeline, b.x() + (float) (a.x() + a.inX()), b.y() + (float) (a.y() + a.inY()), 6.0f,
                    ThemePalette.TEXT_MUTED);
            dot(pipeline, b.x() + (float) (a.x() + a.outX()), b.y() + (float) (a.y() + a.outY()), 6.0f,
                    ThemePalette.TEXT_MUTED);
        }
        double[] graph = speedGraph(GRAPH_STEPS);
        float bottom = b.y() + b.height();
        for (int i = 0; i < graph.length; i++) {
            float height = (float) Math.min(GRAPH_HEIGHT, graph[i] / speed * GRAPH_HEIGHT * 0.75);
            UiRenderSupport.drawRect(pipeline, b.x() + i * b.width() / graph.length, bottom - height, 2.0f, 2.0f,
                    ThemePalette.SUCCESS, getAlpha());
        }
        StudioWidgetPaint.text(pipeline, fontManager, textureManager, "Geschwindigkeit", b.x() + 4.0f,
                bottom - GRAPH_HEIGHT, 12.0f, ThemePalette.TEXT_MUTED, false);
    }

    private void dot(RenderPipeline2D pipeline, float x, float y, float size, String color) {
        UiRenderSupport.drawRect(pipeline, x - size / 2.0f, y - size / 2.0f, size, size, color, getAlpha());
    }
}
