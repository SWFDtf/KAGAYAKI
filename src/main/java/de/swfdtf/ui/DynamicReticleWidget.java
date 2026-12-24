package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.List;

/**
 * Vektor-Fadenkreuz aus vier Linien um die Mitte ({@code #1901}). Bewegung, Rückstoß, Interaktions-Fokus und Zielen
 * bestimmen eine Soll-Spreizung, der die Anzeige exponentiell und damit bildratenunabhängig folgt.
 */
public final class DynamicReticleWidget extends UiNode {

    private static final float REST = 8.0f;
    private static final float MOVING = 18.0f;
    private static final float FOCUSED = 3.0f;
    private static final float AIM_FACTOR = 0.4f;
    private static final float LENGTH = 10.0f;
    private static final float THICKNESS = 2.0f;
    private static final double TAU_SECONDS = 0.08;
    private static final double RECOIL_TAU_SECONDS = 0.15;

    private float speed;
    private float recoil;
    private boolean interaction;
    private boolean aiming;
    private float spread = REST;

    /** Erzeugt ein ruhendes Fadenkreuz. */
    public DynamicReticleWidget() {
    }

    /**
     * Setzt die Bewegungsgeschwindigkeit.
     *
     * @param normalized Anteil der Höchstgeschwindigkeit {@code [0, 1]}
     */
    public void setMovementSpeed(float normalized) {
        speed = Math.clamp(normalized, 0.0f, 1.0f);
    }

    /**
     * Setzt den Interaktions-Fokus.
     *
     * @param value {@code true} auf einem Interaktionspunkt
     */
    public void setInteractionFocus(boolean value) {
        interaction = value;
    }

    /**
     * Setzt den Zielmodus.
     *
     * @param value {@code true} beim Zielen
     */
    public void setAiming(boolean value) {
        aiming = value;
    }

    /**
     * Fügt einen abklingenden Rückstoß hinzu.
     *
     * @param pixels zusätzliche Spreizung
     */
    public void addRecoil(float pixels) {
        recoil += Math.max(0.0f, pixels);
    }

    /**
     * Soll-Spreizung ohne Rückstoß.
     *
     * @return Abstand zur Mitte
     */
    public float targetSpread() {
        float target = interaction ? FOCUSED : REST + speed * MOVING;
        return aiming ? target * AIM_FACTOR : target;
    }

    /**
     * Angezeigte Spreizung.
     *
     * @return Abstand zur Mitte
     */
    public float spread() {
        return spread + recoil;
    }

    @Override
    public void update(double dt) {
        if (dt > 0.0) {
            spread += (float) ((targetSpread() - spread) * (1.0 - Math.exp(-dt / TAU_SECONDS)));
            recoil *= (float) Math.exp(-dt / RECOIL_TAU_SECONDS);
        }
        super.update(dt);
    }

    /**
     * Die vier Linien (links, rechts, oben, unten).
     *
     * @return Rechtecke
     */
    public List<Rect2f> lines() {
        Rect2f b = getBounds();
        float cx = b.x() + b.width() * 0.5f;
        float cy = b.y() + b.height() * 0.5f;
        float d = spread();
        float half = THICKNESS * 0.5f;
        return List.of(new Rect2f(cx - d - LENGTH, cy - half, LENGTH, THICKNESS),
                new Rect2f(cx + d, cy - half, LENGTH, THICKNESS),
                new Rect2f(cx - half, cy - d - LENGTH, THICKNESS, LENGTH),
                new Rect2f(cx - half, cy + d, THICKNESS, LENGTH));
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        for (Rect2f line : lines()) {
            UiRenderSupport.drawRect(pipeline, line.x(), line.y(), line.width(), line.height(),
                    ThemePalette.TEXT_PRIMARY, getAlpha());
        }
    }
}
