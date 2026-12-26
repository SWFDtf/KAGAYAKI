package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;
import org.lwjgl.glfw.GLFW;

import java.util.Objects;
import java.util.function.LongSupplier;

/**
 * Stufenloser Split-Pane-Container ({@code #1843}): teilt Arbeits- oder HUD-Bereiche in zwei Kind-Panels mit
 * verschiebbarem Divider, {@code minSize}-Klemmen und Doppelklick-Reset.
 *
 * <p>Das Teilungsverhältnis ({@link #getRatio()}) bezieht sich auf den Platz abzüglich Divider und bleibt beim
 * Verkleinern des Elternfensters erhalten; sichtbar geklemmt wird nur im Layout. Ein Kind-Panel unterschreitet
 * seine {@code minSize} nie: Reicht der Platz für beide Mindestgrößen nicht, behalten beide ihre Mindestgröße und das
 * zweite Panel ragt über den Rand hinaus ({@link #isOverflowing()}; beim Rendern wird auf die Bounds beschnitten).
 * Verschachtelte {@code SplitPaneWidget}s melden ihre Mindestgröße über {@link #minimumSize()} an das Elternpanel
 * weiter.</p>
 */
public class SplitPaneWidget extends UiNode {

    /** Teilungsrichtung. */
    public enum Orientation {
        /** Panels nebeneinander, vertikaler Divider. */
        HORIZONTAL,
        /** Panels übereinander, horizontaler Divider. */
        VERTICAL
    }

    /** Standarddicke des Dividers in logischen Pixeln. */
    public static final float DEFAULT_DIVIDER_THICKNESS = 6.0f;

    /** Maximaler Abstand zweier Klicks für den Doppelklick-Reset in Nanosekunden. */
    public static final long DOUBLE_CLICK_NANOS = 400_000_000L;

    private static final float GRAB_SLOP = 3.0f;

    private final Orientation orientation;
    private double ratio;
    private double defaultRatio;
    private float dividerThickness = DEFAULT_DIVIDER_THICKNESS;
    private final float[] minWidth = new float[2];
    private final float[] minHeight = new float[2];
    private UiNode first;
    private UiNode second;
    private boolean dragging;
    private float dragGrabOffset;
    private boolean overflowing;
    private long lastDividerClickNanos = Long.MIN_VALUE;
    private LongSupplier clock = System::nanoTime;
    private float lastHoverX = Float.NaN;
    private float lastHoverY = Float.NaN;

    /**
     * Erzeugt einen Split-Pane mit Teilungsverhältnis {@code 0.5}.
     *
     * @param orientation Richtung der Teilung
     */
    public SplitPaneWidget(Orientation orientation) {
        this(orientation, 0.5);
    }

    /**
     * Erzeugt einen Split-Pane.
     *
     * @param orientation  Richtung der Teilung
     * @param initialRatio Anteil des ersten Panels am verfügbaren Platz ({@code 0..1}); zugleich Reset-Wert
     */
    public SplitPaneWidget(Orientation orientation, double initialRatio) {
        this.orientation = Objects.requireNonNull(orientation, "orientation");
        this.ratio = checkRatio(initialRatio);
        this.defaultRatio = this.ratio;
    }

    private static double checkRatio(double value) {
        if (!(value >= 0.0 && value <= 1.0)) {
            throw new IllegalArgumentException("ratio muss in [0,1] liegen: " + value);
        }
        return value;
    }

    /**
     * Setzt beide Kind-Panels (ersetzt vorhandene).
     *
     * @param firstPane  linkes bzw. oberes Panel
     * @param secondPane rechtes bzw. unteres Panel
     * @return {@code this}
     */
    public SplitPaneWidget setPanes(UiNode firstPane, UiNode secondPane) {
        Objects.requireNonNull(firstPane, "firstPane");
        Objects.requireNonNull(secondPane, "secondPane");
        clearChildren();
        this.first = firstPane;
        this.second = secondPane;
        addChild(firstPane);
        addChild(secondPane);
        return this;
    }

    /**
     * Liefert das erste Panel.
     *
     * @return Panel oder {@code null}
     */
    public UiNode getFirstPane() {
        return first;
    }

    /**
     * Liefert das zweite Panel.
     *
     * @return Panel oder {@code null}
     */
    public UiNode getSecondPane() {
        return second;
    }

    /**
     * Liefert die Teilungsrichtung.
     *
     * @return Richtung
     */
    public Orientation getOrientation() {
        return orientation;
    }

    /**
     * Setzt die Mindestgrößen der Panels entlang der Teilungsachse (die Querachse bleibt unbeschränkt).
     *
     * @param firstMin  Mindestgröße des ersten Panels ({@code >= 0})
     * @param secondMin Mindestgröße des zweiten Panels ({@code >= 0})
     * @return {@code this}
     */
    public SplitPaneWidget setMinSizes(float firstMin, float secondMin) {
        if (orientation == Orientation.HORIZONTAL) {
            return setMinSize(0, firstMin, 0.0f).setMinSize(1, secondMin, 0.0f);
        }
        return setMinSize(0, 0.0f, firstMin).setMinSize(1, 0.0f, secondMin);
    }

    /**
     * Setzt die Mindestgröße eines Panels in beiden Achsen.
     *
     * @param pane   {@code 0} für das erste, {@code 1} für das zweite Panel
     * @param width  Mindestbreite ({@code >= 0})
     * @param height Mindesthöhe ({@code >= 0})
     * @return {@code this}
     */
    public SplitPaneWidget setMinSize(int pane, float width, float height) {
        if (pane < 0 || pane > 1 || width < 0.0f || height < 0.0f) {
            throw new IllegalArgumentException("Ungültige Mindestgröße: pane=" + pane + " " + width + "x" + height);
        }
        minWidth[pane] = width;
        minHeight[pane] = height;
        return this;
    }

    /**
     * Liefert das Teilungsverhältnis.
     *
     * @return Anteil des ersten Panels am Platz ohne Divider ({@code 0..1})
     */
    public double getRatio() {
        return ratio;
    }

    /**
     * Setzt das Teilungsverhältnis (wird beim Layout an die Mindestgrößen geklemmt).
     *
     * @param newRatio Anteil {@code 0..1}
     * @return {@code this}
     */
    public SplitPaneWidget setRatio(double newRatio) {
        this.ratio = checkRatio(newRatio);
        return this;
    }

    /**
     * Setzt den Wert, auf den ein Doppelklick auf den Divider zurücksetzt.
     *
     * @param value Anteil {@code 0..1}
     * @return {@code this}
     */
    public SplitPaneWidget setDefaultRatio(double value) {
        this.defaultRatio = checkRatio(value);
        return this;
    }

    /**
     * Setzt das Teilungsverhältnis auf den Standardwert zurück.
     *
     * @return {@code this}
     */
    public SplitPaneWidget resetRatio() {
        this.ratio = defaultRatio;
        return this;
    }

    /**
     * Setzt die Dicke des Dividers.
     *
     * @param thickness Dicke in logischen Pixeln ({@code >= 1})
     * @return {@code this}
     */
    public SplitPaneWidget setDividerThickness(float thickness) {
        this.dividerThickness = Math.max(1.0f, thickness);
        return this;
    }

    /**
     * Liefert die Dicke des Dividers.
     *
     * @return Dicke in logischen Pixeln
     */
    public float getDividerThickness() {
        return dividerThickness;
    }

    /**
     * Ersetzt die Zeitquelle für die Doppelklick-Erkennung (Tests).
     *
     * @param nanoClock Zeitquelle in Nanosekunden
     * @return {@code this}
     */
    public SplitPaneWidget setClock(LongSupplier nanoClock) {
        this.clock = Objects.requireNonNull(nanoClock, "nanoClock");
        return this;
    }

    /**
     * Liefert, ob der Platz für beide Mindestgrößen fehlt und das zweite Panel überragt.
     *
     * @return {@code true} bei Überlauf
     */
    public boolean isOverflowing() {
        return overflowing;
    }

    /**
     * Liefert, ob der Divider gerade gezogen wird.
     *
     * @return {@code true} beim Ziehen
     */
    public boolean isDragging() {
        return dragging;
    }

    /**
     * Liefert die kleinste Größe, bei der beide Panels (samt verschachtelter Split-Panes) ihre Mindestgröße halten.
     *
     * @return Mindestbreite und -höhe inklusive Padding
     */
    public Vec2f minimumSize() {
        Vec2f a = paneMinimum(0);
        Vec2f b = paneMinimum(1);
        float w;
        float h;
        if (orientation == Orientation.HORIZONTAL) {
            w = a.x() + dividerThickness + b.x();
            h = Math.max(a.y(), b.y());
        } else {
            w = Math.max(a.x(), b.x());
            h = a.y() + dividerThickness + b.y();
        }
        return new Vec2f(w + getPaddingLeft() + getPaddingRight(), h + getPaddingTop() + getPaddingBottom());
    }

    private Vec2f paneMinimum(int index) {
        UiNode pane = index == 0 ? first : second;
        float w = minWidth[index];
        float h = minHeight[index];
        if (pane instanceof SplitPaneWidget nested) {
            Vec2f inner = nested.minimumSize();
            w = Math.max(w, inner.x());
            h = Math.max(h, inner.y());
        }
        return new Vec2f(w, h);
    }

    private float paneMainMin(int index) {
        Vec2f m = paneMinimum(index);
        return orientation == Orientation.HORIZONTAL ? m.x() : m.y();
    }

    private float paneCrossMin(int index) {
        Vec2f m = paneMinimum(index);
        return orientation == Orientation.HORIZONTAL ? m.y() : m.x();
    }

    /**
     * Liefert die geklemmte Größe des ersten Panels entlang der Teilungsachse für die gegebene Gesamtlänge.
     *
     * @param mainLength Länge des Inhaltsbereichs entlang der Teilungsachse
     * @return Größe des ersten Panels (mindestens dessen {@code minSize})
     */
    public float firstPaneSize(float mainLength) {
        float available = Math.max(0.0f, mainLength - dividerThickness);
        float min1 = paneMainMin(0);
        float min2 = paneMainMin(1);
        if (available <= min1 + min2) {
            return min1;
        }
        return (float) Math.clamp(ratio * available, min1, available - min2);
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        Vec2f min = minimumSize();
        float w = getPreferredWidth() > 0.0f ? getPreferredWidth() : availableWidth;
        float h = getPreferredHeight() > 0.0f ? getPreferredHeight() : availableHeight;
        return new Vec2f(Math.max(w, min.x()), Math.max(h, min.y()));
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        setBounds(resolvedBounds != null ? resolvedBounds : new Rect2f(0.0f, 0.0f, 0.0f, 0.0f));
        if (first == null || second == null) {
            overflowing = false;
            return;
        }
        Rect2f inner = getContentBounds();
        boolean horizontal = orientation == Orientation.HORIZONTAL;
        float mainLength = horizontal ? inner.width() : inner.height();
        float firstSize = firstPaneSize(mainLength);
        float available = Math.max(0.0f, mainLength - dividerThickness);
        float secondSize = Math.max(paneMainMin(1), available - firstSize);
        overflowing = firstSize + dividerThickness + secondSize > mainLength + 1.0e-3f;
        float cross1 = Math.max(horizontal ? inner.height() : inner.width(), paneCrossMin(0));
        float cross2 = Math.max(horizontal ? inner.height() : inner.width(), paneCrossMin(1));
        if (horizontal) {
            first.layout(new Rect2f(inner.x(), inner.y(), firstSize, cross1));
            second.layout(new Rect2f(inner.x() + firstSize + dividerThickness, inner.y(), secondSize, cross2));
        } else {
            first.layout(new Rect2f(inner.x(), inner.y(), cross1, firstSize));
            second.layout(new Rect2f(inner.x(), inner.y() + firstSize + dividerThickness, cross2, secondSize));
        }
    }

    /**
     * Liefert das Rechteck des Dividers im aktuellen Layout.
     *
     * @return Divider-Bounds in logischen Koordinaten
     */
    public Rect2f dividerBounds() {
        Rect2f inner = getContentBounds();
        if (orientation == Orientation.HORIZONTAL) {
            float size = firstPaneSize(inner.width());
            return new Rect2f(inner.x() + size, inner.y(), dividerThickness, inner.height());
        }
        float size = firstPaneSize(inner.height());
        return new Rect2f(inner.x(), inner.y() + size, inner.width(), dividerThickness);
    }

    private boolean onDivider(float lx, float ly) {
        Rect2f d = dividerBounds();
        return orientation == Orientation.HORIZONTAL
                ? lx >= d.x() - GRAB_SLOP && lx <= d.right() + GRAB_SLOP && ly >= d.y() && ly <= d.bottom()
                : ly >= d.y() - GRAB_SLOP && ly <= d.bottom() + GRAB_SLOP && lx >= d.x() && lx <= d.right();
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != GLFW.GLFW_MOUSE_BUTTON_LEFT || first == null || !onDivider(lx, ly)) {
            return false;
        }
        long now = clock.getAsLong();
        boolean doubleClick = lastDividerClickNanos != Long.MIN_VALUE
                && now - lastDividerClickNanos <= de.swfdtf.core.InputTiming.doubleClickNanos(DOUBLE_CLICK_NANOS);
        lastDividerClickNanos = doubleClick ? Long.MIN_VALUE : now;
        if (doubleClick) {
            resetRatio();
            dragging = false;
            return true;
        }
        Rect2f d = dividerBounds();
        dragGrabOffset = orientation == Orientation.HORIZONTAL ? lx - d.x() : ly - d.y();
        dragging = true;
        return true;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (!dragging) {
            return;
        }
        Rect2f inner = getContentBounds();
        boolean horizontal = orientation == Orientation.HORIZONTAL;
        float mainLength = horizontal ? inner.width() : inner.height();
        float available = mainLength - dividerThickness;
        if (available <= 0.0f) {
            return;
        }
        float origin = horizontal ? inner.x() : inner.y();
        float wanted = (horizontal ? lx : ly) - dragGrabOffset - origin;
        float min1 = paneMainMin(0);
        float max1 = Math.max(min1, available - paneMainMin(1));
        ratio = Math.clamp(Math.clamp(wanted, min1, max1) / available, 0.0f, 1.0f);
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        boolean wasDragging = dragging;
        dragging = false;
        return wasDragging;
    }

    @Override
    public void render(
            RenderPipeline2D pipeline,
            FontManager fontManager,
            TextureManager textureManager,
            double elapsedSeconds
    ) {
        if (!isVisible() || getAlpha() <= 0.0f) {
            return;
        }
        UiRenderSupport.ScissorState scissor = overflowing ? UiRenderSupport.pushScissor(pipeline, getBounds()) : null;
        try {
            super.render(pipeline, fontManager, textureManager, elapsedSeconds);
            Rect2f d = dividerBounds();
            String color = dragging ? ThemePalette.ACCENT_HOVER
                    : (isHovered() && onDivider(lastHoverX, lastHoverY)) ? ThemePalette.ACCENT_IDLE
                    : ThemePalette.BORDER;
            UiRenderSupport.drawRect(pipeline, d.x(), d.y(), d.width(), d.height(), color, getAlpha());
        } finally {
            UiRenderSupport.popScissor(pipeline, scissor);
        }
    }

    @Override
    public UiNode dispatchMouseMove(float lx, float ly) {
        lastHoverX = lx;
        lastHoverY = ly;
        return super.dispatchMouseMove(lx, ly);
    }
}
