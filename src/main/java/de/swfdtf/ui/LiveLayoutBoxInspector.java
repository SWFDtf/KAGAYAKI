package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;

/**
 * Debug-Overlay ({@code #1886}) über dem laufenden Spiel: Margin, Padding, Gaps, Grid-Linien und Flex-Achsen des
 * Widgets unter dem Zeiger samt exakten Maßen. Werte werden je Zugriff neu aus dem Layout gelesen.
 */
public class LiveLayoutBoxInspector extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "layout_inspector";

    /**
     * Maße eines Widgets.
     *
     * @param node Widget
     * @param bounds Rechteck
     * @param margin links, oben, rechts, unten
     * @param padding links, oben, rechts, unten
     */
    public record Measurement(UiNode node, Rect2f bounds, float[] margin, float[] padding) {

        /**
         * Anzeigetext.
         *
         * @return Maße, Margin und Padding
         */
        public String label() {
            return String.format(Locale.ROOT, "%.1f x %.1f | margin %.1f %.1f %.1f %.1f | padding %.1f %.1f %.1f %.1f",
                    bounds.width(), bounds.height(), margin[0], margin[1], margin[2], margin[3],
                    padding[0], padding[1], padding[2], padding[3]);
        }
    }

    private final ScreenManager screens;
    private float pointerX = -1.0f;
    private float pointerY = -1.0f;

    /**
     * Erzeugt das zunächst verborgene Overlay.
     *
     * @param screens beobachteter Screen-Stack
     */
    public LiveLayoutBoxInspector(ScreenManager screens) {
        super(SCREEN_NAME, SceneLayer.Z_SCREENS + 100, false);
        this.screens = Objects.requireNonNull(screens, "screens");
        setRoot(new Overlay());
        setVisible(false);
    }

    /**
     * Widget unter dem Zeiger.
     *
     * @return Maße oder {@code null}
     */
    public Measurement hovered() {
        for (Screen s : screens.getInputEligibleScreensTopDown()) {
            if (s != this && s.getRoot() != null) {
                UiNode hit = pick(s.getRoot());
                if (hit != null) {
                    return measure(hit);
                }
            }
        }
        return null;
    }

    private UiNode pick(UiNode node) {
        if (!node.isVisible() || !node.getBounds().contains(pointerX, pointerY)) {
            return null;
        }
        List<UiNode> children = node.getChildren();
        for (int i = children.size() - 1; i >= 0; i--) {
            UiNode hit = pick(children.get(i));
            if (hit != null) {
                return hit;
            }
        }
        return node;
    }

    private static Measurement measure(UiNode node) {
        float[] margin = node.getParent() instanceof FlexBox flex ? flex.itemStyle(node).margins() : new float[4];
        float[] padding = {node.getPaddingLeft(), node.getPaddingTop(), node.getPaddingRight(),
            node.getPaddingBottom()};
        return new Measurement(node, node.getBounds(), margin, padding);
    }

    /**
     * Lücken zwischen aufeinanderfolgenden Kindern.
     *
     * @param container Container
     * @return Rechtecke der Gaps
     */
    public static List<Rect2f> gaps(UiNode container) {
        List<Rect2f> out = new ArrayList<>();
        Rect2f previous = null;
        for (UiNode child : container.getChildren()) {
            if (!child.isVisible()) {
                continue;
            }
            Rect2f r = child.getBounds();
            if (previous != null) {
                float right = previous.x() + previous.width();
                float bottom = previous.y() + previous.height();
                if (r.x() > right && r.y() < bottom) {
                    out.add(new Rect2f(right, r.y(), r.x() - right, r.height()));
                } else if (r.y() > bottom) {
                    out.add(new Rect2f(r.x(), bottom, r.width(), r.y() - bottom));
                }
            }
            previous = r;
        }
        return out;
    }

    /**
     * Grid-Linien (als 1 Pixel breite Rechtecke) eines Grid-Containers.
     *
     * @param container Container
     * @return Linien, leer außerhalb von Grids
     */
    public static List<Rect2f> gridLines(UiNode container) {
        if (!(container instanceof CssGridBox || container instanceof Grid || container instanceof GridBox)) {
            return List.of();
        }
        Rect2f c = container.getContentBounds();
        List<Rect2f> lines = new ArrayList<>();
        container.getChildren().stream().map(UiNode::getBounds)
                .flatMap(r -> java.util.stream.Stream.of(r.x(), r.x() + r.width())).distinct()
                .forEach(x -> lines.add(new Rect2f(x, c.y(), 1.0f, c.height())));
        container.getChildren().stream().map(UiNode::getBounds)
                .flatMap(r -> java.util.stream.Stream.of(r.y(), r.y() + r.height())).distinct()
                .forEach(y -> lines.add(new Rect2f(c.x(), y, c.width(), 1.0f)));
        return lines;
    }

    /**
     * Haupt- und Querachse eines Flex-Containers.
     *
     * @param container Container
     * @return Hauptachse, Querachse; leer außerhalb von Flexboxen
     */
    public static List<Rect2f> flexAxes(UiNode container) {
        if (!(container instanceof FlexBox flex)) {
            return List.of();
        }
        Rect2f c = container.getContentBounds();
        Rect2f horizontal = new Rect2f(c.x(), c.y() + c.height() / 2.0f, c.width(), 2.0f);
        Rect2f vertical = new Rect2f(c.x() + c.width() / 2.0f, c.y(), 2.0f, c.height());
        boolean row = flex.getStyle().direction() == FlexLayoutSolver.Direction.ROW
                || flex.getStyle().direction() == FlexLayoutSolver.Direction.ROW_REVERSE;
        return row ? List.of(horizontal, vertical) : List.of(vertical, horizontal);
    }

    private final class Overlay extends Fixed {
        @Override
        protected void onMouseMoved(float lx, float ly, boolean inside) {
            pointerX = lx;
            pointerY = ly;
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                                  double elapsedSeconds) {
            Measurement m = hovered();
            if (m == null) {
                return;
            }
            Rect2f b = m.bounds();
            float[] mg = m.margin();
            float[] pd = m.padding();
            ring(pipeline, new Rect2f(b.x() - mg[0], b.y() - mg[1], b.width() + mg[0] + mg[2],
                    b.height() + mg[1] + mg[3]), b, ThemePalette.WARNING);
            ring(pipeline, b, m.node().getContentBounds(), ThemePalette.SUCCESS);
            UiNode container = m.node().getChildren().isEmpty() && m.node().getParent() != null
                    ? m.node().getParent() : m.node();
            gaps(container).forEach(r -> OverlayPaint.fill(pipeline, r, ThemePalette.ACTIVE_SELECTED, 0.35f));
            gridLines(container).forEach(r -> OverlayPaint.fill(pipeline, r, ThemePalette.ACCENT_HOVER, 0.6f));
            flexAxes(container).forEach(r -> OverlayPaint.fill(pipeline, r, ThemePalette.ERROR, 0.5f));
            Rect2f tag = new Rect2f(pointerX + 12.0f, pointerY + 16.0f,
                    OverlayPaint.textWidth(m.label(), 15.0f) + 12.0f, 24.0f);
            OverlayPaint.fill(pipeline, tag, ThemePalette.PANEL_SURFACE, 0.95f);
            OverlayPaint.label(pipeline, fontManager, textureManager, m.label(), tag.x() + 6.0f, tag.y() + 4.0f, 15.0f);
        }

        private void ring(RenderPipeline2D pipeline, Rect2f outer, Rect2f inner, String color) {
            float top = inner.y() - outer.y();
            float bottom = outer.y() + outer.height() - inner.y() - inner.height();
            OverlayPaint.fill(pipeline, new Rect2f(outer.x(), outer.y(), outer.width(), top), color, 0.35f);
            OverlayPaint.fill(pipeline, new Rect2f(outer.x(), inner.y() + inner.height(), outer.width(), bottom),
                    color, 0.35f);
            OverlayPaint.fill(pipeline, new Rect2f(outer.x(), inner.y(), inner.x() - outer.x(), inner.height()),
                    color, 0.35f);
            OverlayPaint.fill(pipeline, new Rect2f(inner.x() + inner.width(), inner.y(),
                    outer.x() + outer.width() - inner.x() - inner.width(), inner.height()), color, 0.35f);
        }
    }
}
