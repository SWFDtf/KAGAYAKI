package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.List;

/**
 * Kartenebene mit beschrifteten Sammel-Badges aus {@link MapMarkerClusterSolver} ({@code #1930}); ein Klick auf ein
 * Badge zoomt unterbrechbar per Feder bis zu dessen Auflösung.
 */
public final class MapClusterLayer extends UiNode {

    private static final float RADIUS = 48.0f;

    private final MapMarkerClusterSolver solver;
    private final UiSpring zoom;
    private final UiSpring centerX;
    private final UiSpring centerY;
    private boolean reducedMotion;
    private float solvedZoom = -1.0f;
    private List<MapMarkerClusterSolver.Cluster> clusters = List.of();

    /**
     * Erzeugt die Ebene.
     *
     * @param solver      Cluster-Solver
     * @param startZoom   Pixel je Welteinheit
     * @param startX      Kartenmitte X
     * @param startY      Kartenmitte Y
     */
    public MapClusterLayer(MapMarkerClusterSolver solver, float startZoom, float startX, float startY) {
        this.solver = solver;
        this.zoom = new UiSpring(1.0, 0.4, startZoom);
        this.centerX = new UiSpring(1.0, 0.4, startX);
        this.centerY = new UiSpring(1.0, 0.4, startY);
    }

    /**
     * Reduzierte Bewegung: Zoom springt ohne Feder.
     *
     * @param reduced an oder aus
     */
    public void setReducedMotion(boolean reduced) {
        this.reducedMotion = reduced;
    }

    /**
     * Aktuelle Zoomstufe.
     *
     * @return Pixel je Welteinheit
     */
    public float zoom() {
        return (float) zoom.value();
    }

    /**
     * Aktuell sichtbare Badges.
     *
     * @return Cluster
     */
    public List<MapMarkerClusterSolver.Cluster> clusters() {
        if (solvedZoom != zoom()) {
            solvedZoom = zoom();
            clusters = solver.cluster(solvedZoom, RADIUS);
        }
        return clusters;
    }

    /**
     * Bildschirmposition eines Badges.
     *
     * @param c Badge
     * @return {@code {x, y}}
     */
    public float[] screenPosition(MapMarkerClusterSolver.Cluster c) {
        Rect2f b = getBounds();
        return new float[] {
            (float) (b.x() + b.width() / 2.0f + (c.x() - centerX.value()) * zoom.value()),
            (float) (b.y() + b.height() / 2.0f + (c.y() - centerY.value()) * zoom.value())};
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        for (MapMarkerClusterSolver.Cluster c : clusters()) {
            float[] p = screenPosition(c);
            if (c.count() > 1 && Math.hypot(lx - p[0], ly - p[1]) <= RADIUS / 2.0f) {
                float next = solver.expansionZoom(c, zoom(), RADIUS);
                if (reducedMotion) {
                    zoom.snap(next);
                    centerX.snap(c.x());
                    centerY.snap(c.y());
                } else {
                    zoom.retarget(next);
                    centerX.retarget(c.x());
                    centerY.retarget(c.y());
                }
                return true;
            }
        }
        return false;
    }

    @Override
    public void update(double dt) {
        zoom.advance(dt);
        centerX.advance(dt);
        centerY.advance(dt);
        super.update(dt);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        Rect2f b = getBounds();
        for (MapMarkerClusterSolver.Cluster c : clusters()) {
            float[] p = screenPosition(c);
            if (!b.contains(p[0], p[1])) {
                continue;
            }
            float r = c.count() > 1 ? RADIUS / 2.0f : 6.0f;
            UiRenderSupport.drawRoundedRect(pipeline, p[0] - r, p[1] - r, r * 2.0f, r * 2.0f, r,
                    ThemePalette.ACCENT_IDLE, 0.0f, null, getAlpha());
            if (c.count() > 1) {
                HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds, c.label(),
                        new Rect2f(p[0] - r, p[1] - 9.0f, r * 2.0f, 18.0f), 14.0f, ThemePalette.TEXT_PRIMARY,
                        getAlpha());
            }
        }
    }
}
