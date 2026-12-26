package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;

import java.util.ArrayList;
import java.util.List;

/**
 * Ringe um Klicks und eine Spur bei schnellen Zeigerbewegungen ({@code #1979}). Die Ebene nimmt keine Eingaben: sie
 * verhält sich wie {@code pointerEvents: none}. Linksklick gelb, Rechtsklick blau, je mit dunklem Gegenring.
 */
public final class CursorClickRippleEffect extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "cursor_ripples";

    private static final double CLICK_SECONDS = 0.5;
    private static final double TRAIL_SECONDS = 0.25;
    /** Ab dieser Geschwindigkeit (Canvas-Pixel je Sekunde) erscheint die Spur. */
    private static final double TRAIL_SPEED = 1500.0;

    /**
     * Ein Ring.
     *
     * @param x     Mitte
     * @param y     Mitte
     * @param color Farbe
     * @param life  Lebensdauer in Sekunden
     * @param age   Alter in Sekunden
     */
    public record Ripple(float x, float y, String color, double life, double age) {
    }

    private final List<Ripple> ripples = new ArrayList<>();
    private float lastX = Float.NaN;
    private float lastY;

    /** Erzeugt die Ebene. */
    public CursorClickRippleEffect() {
        super(SCREEN_NAME, SceneLayer.Z_INSPECTOR + 10, false);
        keepUnscaled();
        setRoot(new Rings());
    }

    /**
     * Nimmt Klicks und Bewegung dieses Frames auf, ohne sie zu verbrauchen.
     *
     * @param input Eingabe
     * @param dt    Zeitschritt
     */
    public void observe(InputManager input, double dt) {
        float x = (float) input.getLogicalMouseX();
        float y = (float) input.getLogicalMouseY();
        if (input.wasMouseButtonJustPressed(0)) {
            ripples.add(new Ripple(x, y, "#ffd60a", CLICK_SECONDS, 0.0));
        }
        if (input.wasMouseButtonJustPressed(1)) {
            ripples.add(new Ripple(x, y, "#40c4ff", CLICK_SECONDS, 0.0));
        }
        if (dt > 0.0 && !Float.isNaN(lastX) && Math.hypot(x - lastX, y - lastY) / dt > TRAIL_SPEED) {
            ripples.add(new Ripple(x, y, "#ffffff", TRAIL_SECONDS, 0.0));
        }
        lastX = x;
        lastY = y;
    }

    @Override
    public void update(double dt) {
        ripples.replaceAll(r -> new Ripple(r.x(), r.y(), r.color(), r.life(), r.age() + dt));
        ripples.removeIf(r -> r.age() >= r.life());
    }

    /**
     * Sichtbare Ringe.
     *
     * @return Kopie
     */
    public List<Ripple> ripples() {
        return List.copyOf(ripples);
    }

    private final class Rings extends UiNode {
        @Override
        public boolean dispatchMouseDown(float lx, float ly, int button) {
            return false;
        }

        @Override
        public boolean dispatchMouseUp(float lx, float ly, int button) {
            return false;
        }

        @Override
        public boolean dispatchMouseScroll(float lx, float ly, double scrollY) {
            return false;
        }

        @Override
        public UiNode dispatchMouseMove(float lx, float ly) {
            return null;
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures,
                                  double elapsed) {
            for (Ripple r : ripples) {
                float t = (float) (r.age() / r.life());
                float radius = r.life() == CLICK_SECONDS ? 14.0f + 40.0f * t : 10.0f;
                HudPaint.sector(pipeline, r.x(), r.y(), radius - 6.0f, radius - 3.0f, 0.0f, 360.0f,
                        "#000000", 1.0f - t, null);
                HudPaint.sector(pipeline, r.x(), r.y(), radius - 3.0f, radius + 2.0f, 0.0f, 360.0f,
                        r.color(), 1.0f - t, null);
            }
        }
    }
}
