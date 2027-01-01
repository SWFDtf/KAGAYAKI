package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;

import java.util.Objects;

/**
 * Blick in die unteren oder oberen 12 % einer Liste scrollt mit 180 px/s ({@code #2475}).
 */
public final class GazeEdgeScroller {

    private static final float EDGE_FRACTION = 0.12f;
    private static final double PIXELS_PER_SECOND = 180.0;

    private final VirtualScrollView view;

    /**
     * Erzeugt die Instanz.
     *
     * @param view gesteuerte Liste
     */
    public GazeEdgeScroller(VirtualScrollView view) {
        this.view = Objects.requireNonNull(view, "view");
    }

    /**
     * Einmal pro Frame aufrufen.
     *
     * @param gazeX     Blick X
     * @param gazeY     Blick Y
     * @param dtSeconds Frame-Dauer
     */
    public void update(float gazeX, float gazeY, double dtSeconds) {
        Rect2f b = view.getBounds();
        if (!b.contains(gazeX, gazeY) || !(dtSeconds > 0.0)) {
            return;
        }
        float edge = b.height() * EDGE_FRACTION;
        if (gazeY >= b.y() + b.height() - edge) {
            view.scrollBy(PIXELS_PER_SECOND * dtSeconds);
        } else if (gazeY <= b.y() + edge) {
            view.scrollBy(-PIXELS_PER_SECOND * dtSeconds);
        }
    }
}
