package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;

import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;

/**
 * Container, der Kinder nach {@link AnchorConstraints} innerhalb einer Safe-Zone platziert ({@code #1830}).
 * Die Safe-Zone ist die Inhaltsfläche abzüglich der konfigurierten Ränder. Geschwister-Anker werden in
 * Abhängigkeitsreihenfolge aufgelöst; Zyklen und unbekannte IDs sind Fehler.
 */
public final class AnchorLayout extends UiNode {

    private final Map<UiNode, AnchorConstraints> constraints = new IdentityHashMap<>();
    private AnchorConstraints.Offset safeLeft = AnchorConstraints.Offset.ZERO;
    private AnchorConstraints.Offset safeTop = AnchorConstraints.Offset.ZERO;
    private AnchorConstraints.Offset safeRight = AnchorConstraints.Offset.ZERO;
    private AnchorConstraints.Offset safeBottom = AnchorConstraints.Offset.ZERO;
    private float dpScale = 1.0f;
    private Rect2f safeZone = new Rect2f(0.0f, 0.0f, 0.0f, 0.0f);

    /** Erzeugt ein leeres Anker-Layout ohne Safe-Zone-Ränder. */
    public AnchorLayout() {
    }

    /**
     * Fügt ein verankertes Kind hinzu.
     *
     * @param child Kind
     * @param spec  Anker
     * @return {@code this}
     */
    public AnchorLayout add(UiNode child, AnchorConstraints spec) {
        addChild(child);
        constraints.put(child, spec);
        return this;
    }

    /**
     * Setzt die Ränder der Safe-Zone.
     *
     * @param left   links
     * @param top    oben
     * @param right  rechts
     * @param bottom unten
     * @return {@code this}
     */
    public AnchorLayout setSafeZone(AnchorConstraints.Offset left, AnchorConstraints.Offset top,
            AnchorConstraints.Offset right, AnchorConstraints.Offset bottom) {
        this.safeLeft = left;
        this.safeTop = top;
        this.safeRight = right;
        this.safeBottom = bottom;
        return this;
    }

    /**
     * Pixel je DP (z. B. {@link DisplayScaleContext#scale()}).
     *
     * @param scale Faktor ({@code > 0})
     * @return {@code this}
     */
    public AnchorLayout setDpScale(float scale) {
        if (!(scale > 0.0f)) {
            throw new IllegalArgumentException("dpScale muss positiv sein: " + scale);
        }
        this.dpScale = scale;
        return this;
    }

    /**
     * Safe-Zone des letzten Layouts.
     *
     * @return Rechteck in Canvas-Koordinaten
     */
    public Rect2f safeZone() {
        return safeZone;
    }

    @Override
    public boolean removeChild(UiNode child) {
        constraints.remove(child);
        return super.removeChild(child);
    }

    @Override
    public void clearChildren() {
        constraints.clear();
        super.clearChildren();
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        setBounds(resolvedBounds);
        Rect2f inner = getContentBounds();
        float left = safeLeft.resolve(inner.width(), dpScale);
        float top = safeTop.resolve(inner.height(), dpScale);
        float right = safeRight.resolve(inner.width(), dpScale);
        float bottom = safeBottom.resolve(inner.height(), dpScale);
        safeZone = new Rect2f(inner.x() + left, inner.y() + top,
                Math.max(0.0f, inner.width() - left - right), Math.max(0.0f, inner.height() - top - bottom));
        Map<String, UiNode> byId = new HashMap<>();
        for (UiNode child : children) {
            if (!child.getId().isBlank()) {
                byId.put(child.getId(), child);
            }
        }
        Set<UiNode> done = new HashSet<>();
        Set<UiNode> active = new HashSet<>();
        for (UiNode child : children) {
            place(child, byId, done, active);
        }
    }

    private void place(UiNode child, Map<String, UiNode> byId, Set<UiNode> done, Set<UiNode> active) {
        if (done.contains(child)) {
            return;
        }
        if (!active.add(child)) {
            throw new IllegalStateException("Zyklische Verankerung bei '" + child.getId() + "'");
        }
        AnchorConstraints spec = constraints.getOrDefault(child, new AnchorConstraints());
        for (AnchorConstraints.Anchor anchor : spec.anchors().values()) {
            if (anchor.siblingId() != null) {
                UiNode sibling = byId.get(anchor.siblingId());
                if (sibling == null) {
                    throw new IllegalStateException("Unbekanntes Anker-Ziel '" + anchor.siblingId() + "'");
                }
                place(sibling, byId, done, active);
            }
        }
        Vec2f measured = child.measure(safeZone.width(), safeZone.height());
        float[] x = solve(spec, byId, true, spec.width() != null
                ? spec.width().resolve(safeZone.width(), dpScale) : measured.x());
        float[] y = solve(spec, byId, false, spec.height() != null
                ? spec.height().resolve(safeZone.height(), dpScale) : measured.y());
        child.layout(new Rect2f(x[0], y[0], x[1], y[1]));
        active.remove(child);
        done.add(child);
    }

    /** Liefert {@code {position, ausdehnung}} einer Achse. */
    private float[] solve(AnchorConstraints spec, Map<String, UiNode> byId, boolean horizontal, float size) {
        Float start = resolve(spec, byId, horizontal ? AnchorConstraints.Edge.LEFT : AnchorConstraints.Edge.TOP);
        Float middle = resolve(spec, byId,
                horizontal ? AnchorConstraints.Edge.CENTER_X : AnchorConstraints.Edge.CENTER_Y);
        Float end = resolve(spec, byId, horizontal ? AnchorConstraints.Edge.RIGHT : AnchorConstraints.Edge.BOTTOM);
        if (start != null && end != null) {
            return new float[]{start, Math.max(0.0f, end - start)};
        }
        if (start != null) {
            return new float[]{start, size};
        }
        if (end != null) {
            return new float[]{end - size, size};
        }
        if (middle != null) {
            return new float[]{middle - size * 0.5f, size};
        }
        return new float[]{horizontal ? safeZone.x() : safeZone.y(), size};
    }

    private Float resolve(AnchorConstraints spec, Map<String, UiNode> byId, AnchorConstraints.Edge own) {
        AnchorConstraints.Anchor anchor = spec.anchors().get(own);
        if (anchor == null) {
            return null;
        }
        Rect2f t = anchor.siblingId() == null ? safeZone : byId.get(anchor.siblingId()).getBounds();
        float base = switch (anchor.targetEdge()) {
            case LEFT -> t.x();
            case CENTER_X -> t.centerX();
            case RIGHT -> t.right();
            case TOP -> t.y();
            case CENTER_Y -> t.centerY();
            case BOTTOM -> t.bottom();
        };
        return base + anchor.offset().resolve(own.horizontal() ? safeZone.width() : safeZone.height(), dpScale);
    }
}
