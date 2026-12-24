package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;

import java.util.List;

/**
 * Lade-Platzhalter mit Lichtverlauf ({@code #1895}). Die reservierte Höhe {@code Zeilen * Zeilenhöhe} bleibt nach
 * dem Laden exakt gleich, so dass nachfolgende Elemente nicht springen.
 */
public class SkeletonShimmerNode extends UiNode {

    private static final double PERIOD = 1.4;

    private final int rows;
    private final float rowHeight;
    private boolean loaded;
    private boolean reduceMotion;
    private double time;

    /**
     * Erzeugt den Platzhalter.
     *
     * @param rows reservierte Zeilen
     * @param rowHeight Zeilenhöhe
     */
    public SkeletonShimmerNode(int rows, float rowHeight) {
        if (rows < 1 || rowHeight <= 0.0f) {
            throw new IllegalArgumentException("rows und rowHeight müssen positiv sein");
        }
        this.rows = rows;
        this.rowHeight = rowHeight;
        setPreferredHeight(rows * rowHeight);
    }

    /**
     * Ersetzt die Platzhalter durch Inhalt.
     *
     * @param content höchstens so viele Zeilen wie reserviert
     */
    public void load(List<? extends UiNode> content) {
        if (content.size() > rows) {
            throw new IllegalArgumentException("Mehr Zeilen als reserviert: " + content.size());
        }
        clearChildren();
        content.forEach(this::addChild);
        loaded = true;
        if (getBounds().width() > 0.0f) {
            layout(getBounds());
        }
    }

    /**
     * Ob Inhalt geladen ist.
     *
     * @return Zustand
     */
    public boolean isLoaded() {
        return loaded;
    }

    /**
     * Bewegung reduzieren: statischer Platzhalter.
     *
     * @param reduce Schalter
     */
    public void setReduceMotion(boolean reduce) {
        this.reduceMotion = reduce;
    }

    /**
     * Lage des Lichtstreifens.
     *
     * @return 0..1, bei reduzierter Bewegung 0
     */
    public float shimmerPhase() {
        return reduceMotion ? 0.0f : (float) (time % PERIOD / PERIOD);
    }

    @Override
    public Vec2f measure(float availableWidth, float availableHeight) {
        return new Vec2f(getPreferredWidth() > 0.0f ? getPreferredWidth() : availableWidth, rows * rowHeight);
    }

    @Override
    public void layout(Rect2f resolvedBounds) {
        setBounds(resolvedBounds);
        for (int i = 0; i < children.size(); i++) {
            children.get(i).layout(new Rect2f(getBounds().x(), getBounds().y() + i * rowHeight,
                    getBounds().width(), rowHeight));
        }
    }

    @Override
    public void update(double dt) {
        time += Math.max(0.0, dt);
        super.update(dt);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        if (loaded) {
            return;
        }
        Rect2f b = getBounds();
        for (int i = 0; i < rows; i++) {
            Rect2f bar = new Rect2f(b.x(), b.y() + i * rowHeight + rowHeight * 0.2f,
                    b.width() * (i % 3 == 2 ? 0.6f : 1.0f), rowHeight * 0.6f);
            OverlayPaint.fill(pipeline, bar, ThemePalette.ELEVATED, 1.0f);
            if (!reduceMotion) {
                float band = b.width() * 0.2f;
                float x = b.x() - band + shimmerPhase() * (b.width() + band);
                for (int step = 0; step < 8; step++) {
                    float left = Math.max(bar.x(), x + step * band / 8.0f);
                    float right = Math.min(bar.x() + bar.width(), x + (step + 1) * band / 8.0f);
                    OverlayPaint.fill(pipeline, new Rect2f(left, bar.y(), Math.max(0.0f, right - left), bar.height()),
                            ThemePalette.BORDER, 1.0f - Math.abs(step - 3.5f) / 4.0f);
                }
            }
        }
    }
}
