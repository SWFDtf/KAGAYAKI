package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/**
 * Widget-Inspektor über einem {@link Screen} ({@code #1301}): Klick wählt ein Element, das Overlay zeigt Margin,
 * Padding, Anker und Pixelgrenzen; Padding-Änderungen layouten den Screen sofort neu.
 */
public final class WidgetInspector extends UiNode {

    /**
     * Berechnete Boxen eines Elements.
     *
     * @param bounds  Pixelgrenzen
     * @param margin  Abstände zum Inhaltsbereich des Elternknotens: links, oben, rechts, unten
     * @param content Inhaltsbereich innerhalb des Paddings
     * @param anchorX relative Lage im freien Platz des Elternknotens, {@code 0..1}
     * @param anchorY wie {@code anchorX}, vertikal
     */
    public record Boxes(Rect2f bounds, float[] margin, Rect2f content, float anchorX, float anchorY) {
    }

    private Screen screen;
    private float screenWidth;
    private float screenHeight;
    private UiNode selected;

    /** Erzeugt einen Inspektor ohne Screen. */
    public WidgetInspector() {
    }

    /**
     * Wählt den untersuchten Screen.
     *
     * @param target Screen
     * @param width  logische Breite
     * @param height logische Höhe
     */
    public void attach(Screen target, float width, float height) {
        screen = target;
        screenWidth = width;
        screenHeight = height;
        selected = null;
        screen.layout(width, height);
        layout(new Rect2f(0.0f, 0.0f, width, height));
    }

    /**
     * Liefert das gewählte Element.
     *
     * @return Knoten oder {@code null}
     */
    public UiNode selected() {
        return selected;
    }

    private static UiNode pick(UiNode node, float x, float y) {
        if (node == null || !node.isVisible() || !node.getBounds().contains(x, y)) {
            return null;
        }
        List<UiNode> children = node.getChildren();
        for (int i = children.size() - 1; i >= 0; i--) {
            UiNode hit = pick(children.get(i), x, y);
            if (hit != null) {
                return hit;
            }
        }
        return node;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || screen == null) {
            return false;
        }
        selected = pick(screen.getRoot(), lx, ly);
        return selected != null;
    }

    /**
     * Berechnet die Boxen des gewählten Elements.
     *
     * @return Boxen oder {@code null} ohne Auswahl
     */
    public Boxes boxes() {
        if (selected == null) {
            return null;
        }
        Rect2f b = selected.getBounds();
        Rect2f p = selected.getParent() == null ? new Rect2f(0, 0, screenWidth, screenHeight)
                : selected.getParent().getContentBounds();
        float freeX = p.width() - b.width();
        float freeY = p.height() - b.height();
        return new Boxes(b, new float[]{b.x() - p.x(), b.y() - p.y(), p.x() + p.width() - b.x() - b.width(),
                p.y() + p.height() - b.y() - b.height()}, selected.getContentBounds(),
                freeX == 0 ? 0 : (b.x() - p.x()) / freeX, freeY == 0 ? 0 : (b.y() - p.y()) / freeY);
    }

    /**
     * Setzt das Padding des gewählten Elements und layoutet den Screen sofort neu.
     *
     * @param left   links
     * @param top    oben
     * @param right  rechts
     * @param bottom unten
     */
    public void setSelectedPadding(float left, float top, float right, float bottom) {
        if (selected != null) {
            selected.setPadding(left, top, right, bottom);
            screen.layout(screenWidth, screenHeight);
        }
    }

    /**
     * Baut das Eingabefeld für ein gleichmäßiges Padding.
     *
     * @return Feld; Enter wendet den Wert an
     */
    public TextInput paddingField() {
        TextInput field = new TextInput("", value -> {
            if (value.matches("\\d{1,4}(\\.\\d+)?")) {
                float p = Float.parseFloat(value);
                setSelectedPadding(p, p, p, p);
            }
        });
        field.setId("inspector.padding");
        return field;
    }

    private static void outline(RenderPipeline2D pipeline, Rect2f r, String color) {
        UiRenderSupport.drawRect(pipeline, r.x(), r.y(), r.width(), 1, color, 1.0f);
        UiRenderSupport.drawRect(pipeline, r.x(), r.y() + r.height() - 1, r.width(), 1, color, 1.0f);
        UiRenderSupport.drawRect(pipeline, r.x(), r.y(), 1, r.height(), color, 1.0f);
        UiRenderSupport.drawRect(pipeline, r.x() + r.width() - 1, r.y(), 1, r.height(), color, 1.0f);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        Boxes x = boxes();
        if (x == null || !UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        Rect2f b = x.bounds;
        outline(pipeline, new Rect2f(b.x() - x.margin[0], b.y() - x.margin[1],
                b.width() + x.margin[0] + x.margin[2], b.height() + x.margin[1] + x.margin[3]), ThemePalette.WARNING);
        outline(pipeline, b, ThemePalette.ACCENT_HOVER);
        outline(pipeline, x.content, ThemePalette.SUCCESS);
        UiRenderSupport.drawRect(pipeline, b.x() + b.width() * x.anchorX - 4, b.y() + b.height() * x.anchorY - 4,
                8, 8, ThemePalette.ERROR, 1.0f);
        StudioWidgetPaint.text(pipeline, fontManager, textureManager,
                Math.round(b.x()) + "," + Math.round(b.y()) + " " + Math.round(b.width()) + "x"
                        + Math.round(b.height()), b.x(), b.y() - 16, 13.0f, ThemePalette.TEXT_PRIMARY, false);
    }
}
