package de.swfdtf.ui;

import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.math.Rect2f;

/**
 * Weiche Schlagschatten nach Höhenstufe 1 bis 5 ({@code #1994}): Breite, Versatz und Deckkraft wachsen mit der Stufe,
 * der Verlauf wird zugleich flacher. Gezeichnet als gestapelte, größer werdende Rechtecke.
 */
public final class ModalElevationShadowPass {

    /** Höchste Stufe. */
    public static final int MAX_ELEVATION = 5;

    /**
     * Form eines Schattens.
     *
     * @param blur    Breite des Verlaufs in Pixeln
     * @param offsetY Versatz nach unten
     * @param opacity Deckkraft im Kern
     */
    public record Shadow(float blur, float offsetY, float opacity) {
    }

    private ModalElevationShadowPass() {
    }

    /**
     * Schatten einer Stufe.
     *
     * @param elevation Stufe {@code 1..5}
     * @return Form
     */
    public static Shadow shadow(int elevation) {
        int level = Math.clamp(elevation, 1, MAX_ELEVATION);
        return new Shadow(2.0f + 8.0f * level, 2.0f * level, 0.30f + 0.03f * level);
    }

    /**
     * Zeichnet den Schatten unter eine Fläche.
     *
     * @param pipeline  2D-Pipeline
     * @param bounds    Fläche
     * @param radius    Eckenradius der Fläche
     * @param elevation Stufe
     * @param alpha     Deckkraft des Knotens
     */
    public static void draw(RenderPipeline2D pipeline, Rect2f bounds, float radius, int elevation, float alpha) {
        if (!UiRenderSupport.isPipelineReady(pipeline) || elevation <= 0 || bounds.width() <= 0.0f) {
            return;
        }
        Shadow s = shadow(elevation);
        int layers = Math.round(s.blur() / 2.0f);
        // So gewählt, dass alle Schichten zusammen die Kern-Deckkraft ergeben.
        float each = (float) (1.0 - Math.pow(1.0 - s.opacity() * alpha, 1.0 / layers));
        for (int i = 0; i < layers; i++) {
            float grow = s.blur() / 2.0f - s.blur() * i / layers;
            pipeline.drawRoundedRect(bounds.x() - grow, bounds.y() + s.offsetY() - grow,
                    bounds.width() + 2.0f * grow, bounds.height() + 2.0f * grow, Math.max(0.0f, radius + grow),
                    0.0f, 0.0f, 0.0f, each);
        }
    }
}
