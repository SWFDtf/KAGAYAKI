package de.swfdtf.ui;

import de.swfdtf.graphics.NineSliceDrawable;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.math.Rect2f;

/**
 * Hochkontrast-Skin aus reinen Konturen ({@code #1956}): Jede Hintergrundfläche und jede
 * {@link NineSliceDrawable}-Textur wird zu einer schwarzen Fläche mit {@code 2 px} Konturlinie (SDF). Fokus, Hover
 * und Auswahl zeichnen die Kontur gelb.
 */
public final class WireframeAccessibilitySkin {

    private static final float[] FILL = {0.0f, 0.0f, 0.0f, 1.0f};
    private static final float[] LINE = {1.0f, 1.0f, 1.0f, 1.0f};
    private static final float[] ACTIVE_LINE = {1.0f, 0.9f, 0.0f, 1.0f};

    private static boolean active;

    private WireframeAccessibilitySkin() {
    }

    /**
     * Schaltet den Skin für die gesamte Oberfläche.
     *
     * @param value aktiv
     */
    public static void setActive(boolean value) {
        active = value;
        NineSliceDrawable.setWireframe(value);
    }

    /**
     * Liefert, ob der Skin aktiv ist.
     *
     * @return aktiv
     */
    public static boolean active() {
        return active;
    }

    static void drawBox(RenderPipeline2D pipeline, UiNode node, float alpha) {
        boolean boxed = node.getBackgroundColorHex() != null
                || node.getBorderColorHex() != null && node.getBorderThickness() > 0.0f
                || node instanceof TextButton || node instanceof TextInput || node instanceof SegmentedControl
                || node instanceof WindowBox || node instanceof Frame frame && frame.getNineSlice() != null;
        Rect2f b = node.getBounds();
        if (!boxed || !UiRenderSupport.isPipelineReady(pipeline) || b.width() <= 0.0f || b.height() <= 0.0f) {
            return;
        }
        boolean marked = node.isFocused() || node.isHovered() || node instanceof TextButton t && t.isSelected();
        float[] line = marked ? ACTIVE_LINE : LINE;
        pipeline.drawRoundedRect(b.x(), b.y(), b.width(), b.height(), node.getCornerRadius(),
                new float[] {FILL[0], FILL[1], FILL[2], alpha}, 2.0f, new float[] {line[0], line[1], line[2], alpha});
    }
}
