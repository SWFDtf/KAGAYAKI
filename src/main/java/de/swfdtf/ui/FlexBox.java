package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * CSS-Flexbox-Container ({@code #1822}, {@code .vjava}-Schlüsselwort {@code flexbox}), der seine sichtbaren Kinder
 * über {@link FlexLayoutSolver} anordnet. Ohne expliziten {@link FlexLayoutSolver.ItemStyle} wird ein Kind mit
 * {@code flex: 0 1 auto} behandelt; gesetzte bevorzugte Größen ({@link UiNode#getPreferredWidth()}) gelten als
 * {@code width}/{@code height}, sonst liefert {@code measure(0, 0)} die Inhaltsgröße.
 */
public class FlexBox extends UiNode {

    private final FlexLayoutSolver solver = new FlexLayoutSolver();
    private final FlexLayoutSolver.ContainerStyle style = new FlexLayoutSolver.ContainerStyle();
    private final Map<UiNode, FlexLayoutSolver.ItemStyle> itemStyles = new IdentityHashMap<>();
    private FlexLayoutSolver.Result lastResult;

    /** Erzeugt einen Flex-Container ({@code flex-direction: row}). */
    public FlexBox() {
    }

    /**
     * Liefert den veränderbaren Container-Stil (Größe wird bei {@link #layout(Rect2f)} aus den Bounds gesetzt).
     *
     * @return Container-Stil
     */
    public FlexLayoutSolver.ContainerStyle getStyle() {
        return style;
    }

    /**
     * Liefert (und erzeugt bei Bedarf) den Element-Stil eines Kindes.
     *
     * @param child Kind
     * @return veränderbarer Element-Stil
     */
    public FlexLayoutSolver.ItemStyle itemStyle(UiNode child) {
        Objects.requireNonNull(child, "child");
        return itemStyles.computeIfAbsent(child, ignored -> new FlexLayoutSolver.ItemStyle());
    }

    /**
     * Liefert das Ergebnis des letzten Layout-Laufs.
     *
     * @return Ergebnis oder {@code null} vor dem ersten Layout
     */
    public FlexLayoutSolver.Result getLastResult() {
        return lastResult;
    }

    @Override
    public boolean removeChild(UiNode child) {
        itemStyles.remove(child);
        return super.removeChild(child);
    }

    @Override
    public void clearChildren() {
        itemStyles.clear();
        super.clearChildren();
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        float padW = getPaddingLeft() + getPaddingRight();
        float padH = getPaddingTop() + getPaddingBottom();
        boolean rowWrap = style.wrap() != FlexLayoutSolver.Wrap.NOWRAP
                && (style.direction() == FlexLayoutSolver.Direction.ROW
                || style.direction() == FlexLayoutSolver.Direction.ROW_REVERSE);
        // Mehrzeilige Container füllen die verfügbare Breite (#1846), sonst wäre die Höhe nur eine Zeile.
        float probeWidth = getPreferredWidth() > 0.0f ? getPreferredWidth() - padW
                : rowWrap && availableWidth > 0.0f ? Math.max(0.0f, availableWidth - padW)
                : FlexLayoutSolver.AUTO;
        FlexLayoutSolver.ContainerStyle probe = copyStyle(
                probeWidth,
                getPreferredHeight() > 0.0f ? getPreferredHeight() - padH : FlexLayoutSolver.AUTO
        );
        FlexLayoutSolver.Result result = solver.solve(probe, collectItems(visibleChildren()));
        return new Vec2f(result.width() + padW, result.height() + padH);
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        setBounds(resolvedBounds != null ? resolvedBounds : new Rect2f(0.0f, 0.0f, 0.0f, 0.0f));
        Rect2f inner = getContentBounds();
        style.size(inner.width(), inner.height());
        List<UiNode> visible = visibleChildren();
        lastResult = solver.solve(style, collectItems(visible));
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

    private List<FlexLayoutSolver.ItemStyle> collectItems(List<UiNode> visible) {
        List<FlexLayoutSolver.ItemStyle> result = new ArrayList<>(visible.size());
        for (UiNode child : visible) {
            FlexLayoutSolver.ItemStyle s = itemStyle(child);
            Vec2f content = child.measure(0.0f, 0.0f);
            s.contentSize(content.x(), content.y());
            // Lesbarkeitsprofil (#1835): feste Maße sind Mindestmaße, der Inhalt darf nicht überlaufen.
            boolean reading = UiRenderSupport.readingTypographyActive();
            float width = child.getPreferredWidth();
            float height = child.getPreferredHeight();
            s.size(
                    width > 0.0f ? (reading ? Math.max(width, content.x()) : width) : FlexLayoutSolver.AUTO,
                    height > 0.0f ? (reading ? Math.max(height, content.y()) : height) : FlexLayoutSolver.AUTO
            );
            result.add(s);
        }
        return result;
    }

    private FlexLayoutSolver.ContainerStyle copyStyle(float width, float height) {
        return new FlexLayoutSolver.ContainerStyle()
                .direction(style.direction())
                .wrap(style.wrap())
                .justifyContent(style.justifyContent())
                .alignItems(style.alignItems())
                .alignContent(style.alignContent())
                .gap(style.rowGap(), style.columnGap())
                .size(width, height);
    }
}
