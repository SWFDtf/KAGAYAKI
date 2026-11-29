package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * CSS-Grid-Container ({@code #1823}, {@code .vjava}-Schlüsselwort {@code cssgrid}), der seine sichtbaren Kinder
 * über {@link GridLayoutSolver} in benannte Bereiche, Linien-Spans oder per Auto-Platzierung legt. Die
 * Inhaltsgröße eines Kindes stammt aus seiner bevorzugten Größe bzw. {@code measure(0, 0)}.
 */
public class CssGridBox extends UiNode {

    private final GridLayoutSolver solver = new GridLayoutSolver();
    private final GridLayoutSolver.Template template = new GridLayoutSolver.Template();
    private final Map<UiNode, GridLayoutSolver.Item> placements = new IdentityHashMap<>();
    private GridLayoutSolver.Result lastResult;

    /** Erzeugt einen leeren Grid-Container (eine {@code auto}-Spalte). */
    public CssGridBox() {
    }

    /**
     * Liefert die veränderbare Grid-Vorlage.
     *
     * @return Vorlage
     */
    public GridLayoutSolver.Template getTemplate() {
        return template;
    }

    /**
     * Liefert (und erzeugt bei Bedarf) die Platzierung eines Kindes.
     *
     * @param child Kind
     * @return veränderbare Platzierung
     */
    public GridLayoutSolver.Item placement(UiNode child) {
        Objects.requireNonNull(child, "child");
        return placements.computeIfAbsent(child, ignored -> new GridLayoutSolver.Item());
    }

    /**
     * Liefert das Ergebnis des letzten Layout-Laufs.
     *
     * @return Ergebnis oder {@code null}
     */
    public GridLayoutSolver.Result getLastResult() {
        return lastResult;
    }

    @Override
    public boolean removeChild(UiNode child) {
        placements.remove(child);
        return super.removeChild(child);
    }

    @Override
    public void clearChildren() {
        placements.clear();
        super.clearChildren();
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        float padW = getPaddingLeft() + getPaddingRight();
        float padH = getPaddingTop() + getPaddingBottom();
        float w = (getPreferredWidth() > 0.0f ? getPreferredWidth() : availableWidth) - padW;
        float h = getPreferredHeight() > 0.0f ? getPreferredHeight() - padH : Float.NaN;
        GridLayoutSolver.Result r = solver.solve(template, Math.max(0.0f, w), h, collect(visibleChildren()));
        return new Vec2f(r.width() + padW, r.height() + padH);
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        setBounds(resolvedBounds != null ? resolvedBounds : new Rect2f(0.0f, 0.0f, 0.0f, 0.0f));
        Rect2f inner = getContentBounds();
        List<UiNode> visible = visibleChildren();
        lastResult = solver.solve(template, inner.width(), inner.height(), collect(visible));
        for (int i = 0; i < visible.size(); i++) {
            Rect2f r = lastResult.items().get(i);
            visible.get(i).layout(new Rect2f(inner.x() + r.x(), inner.y() + r.y(), r.width(), r.height()));
        }
    }

    private List<UiNode> visibleChildren() {
        List<UiNode> visible = new ArrayList<>(children.size());
        for (UiNode child : children) {
            if (child.isVisible()) {
                visible.add(child);
            }
        }
        return visible;
    }

    private List<GridLayoutSolver.Item> collect(List<UiNode> visible) {
        List<GridLayoutSolver.Item> items = new ArrayList<>(visible.size());
        for (UiNode child : visible) {
            Vec2f content = child.measure(0.0f, 0.0f);
            float w = child.getPreferredWidth() > 0.0f ? child.getPreferredWidth() : content.x();
            float h = child.getPreferredHeight() > 0.0f ? child.getPreferredHeight() : content.y();
            items.add(placement(child).content(w, h));
        }
        return items;
    }
}
