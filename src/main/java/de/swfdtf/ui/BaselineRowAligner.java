package de.swfdtf.ui;

import de.swfdtf.graphics.StyledTextLayout;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Flexbox-Zeile, die Texte, Icons, Tastensymbole und Badges an ihrer typografischen Grundlinie ausrichtet
 * ({@code #1910}). Die Grundlinie stammt aus den Font-Metriken des Textlayouts; Elemente ohne Text stehen mit
 * ihrer Unterkante auf der Linie, sofern sie nicht {@link Anchor} implementieren.
 */
public final class BaselineRowAligner extends FlexBox {

    /** Elemente mit eigener Grundlinie (z. B. Icons mit Unterlänge). */
    public interface Anchor {
        /**
         * Abstand der Grundlinie von der Oberkante.
         *
         * @param height Höhe des Elements
         * @return Abstand in logischen Pixeln
         */
        float baselineOffset(float height);
    }

    /** Erzeugt eine umbrechende Zeile. */
    public BaselineRowAligner() {
        getStyle().direction(FlexLayoutSolver.Direction.ROW).alignItems(FlexLayoutSolver.Align.FLEX_START);
    }

    /**
     * Liefert die Grundlinie eines bereits gelayouteten Elements.
     *
     * @param node Element
     * @return Abstand zur Oberkante des Elements
     */
    public static float baselineOf(UiNode node) {
        float text = textBaseline(node);
        if (!Float.isNaN(text)) {
            return text;
        }
        float height = node.getBounds().height();
        return node instanceof Anchor anchor ? anchor.baselineOffset(height) : height;
    }

    private static float textBaseline(UiNode node) {
        if (node instanceof TextWidget widget) {
            List<StyledTextLayout.TextLine> lines = widget.getLayout().getLines();
            return lines.isEmpty() ? Float.NaN : widget.getPaddingTop() + lines.get(0).baselineY();
        }
        if (node instanceof TextButton button) {
            return button.firstBaseline();
        }
        if (node instanceof Anchor) {
            return Float.NaN;
        }
        for (UiNode child : node.getChildren()) {
            float inner = child.isVisible() ? textBaseline(child) : Float.NaN;
            if (!Float.isNaN(inner)) {
                return child.getBounds().y() - node.getBounds().y() + inner;
            }
        }
        return Float.NaN;
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        super.layout(resolvedBounds);
        Map<Float, List<UiNode>> lines = new LinkedHashMap<>();
        for (UiNode child : getChildren()) {
            if (child.isVisible()) {
                lines.computeIfAbsent(child.getBounds().y(), y -> new ArrayList<>()).add(child);
            }
        }
        float shiftOfPreviousLines = 0.0f;
        for (List<UiNode> line : lines.values()) {
            float common = 0.0f;
            for (UiNode child : line) {
                common = Math.max(common, baselineOf(child));
            }
            float grow = 0.0f;
            float tallest = 0.0f;
            for (UiNode child : line) {
                Rect2f b = child.getBounds();
                float shift = common - baselineOf(child);
                tallest = Math.max(tallest, b.height());
                grow = Math.max(grow, shift + b.height());
                child.layout(new Rect2f(b.x(), b.y() + shiftOfPreviousLines + shift, b.width(), b.height()));
            }
            shiftOfPreviousLines += grow - tallest;
        }
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        Vec2f base = super.measure(availableWidth, availableHeight);
        if (getPreferredHeight() > 0.0f) {
            return base;
        }
        Rect2f before = getBounds();
        layout(new Rect2f(before.x(), before.y(), base.x(), base.y()));
        float bottom = before.y() + base.y();
        for (UiNode child : getChildren()) {
            if (child.isVisible()) {
                bottom = Math.max(bottom, child.getBounds().y() + child.getBounds().height() + getPaddingBottom());
            }
        }
        setBounds(before);
        return new Vec2f(base.x(), bottom - before.y());
    }
}
