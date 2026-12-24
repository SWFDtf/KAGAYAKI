package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.Objects;

/**
 * Untertitel-Plakette für Musik- und Stimmungswechsel mit gezeichnetem Noten-Icon am oberen oder unteren Rand
 * ({@code #1908}). Wiederholte Meldungen desselben Tracks innerhalb von {@value #DEBOUNCE_SECONDS} s entfallen.
 */
public final class MusicMoodCaptionBadge extends UiNode {

    /** Entprell-Fenster in Sekunden. */
    public static final double DEBOUNCE_SECONDS = 3.0;
    private static final double SHOW_SECONDS = 4.0;
    private static final float HEIGHT = 34.0f;
    private static final float FONT_SIZE = 18.0f;
    private static final float ICON = 28.0f;
    private static final float MARGIN = 24.0f;

    /** Bildschirmrand. */
    public enum Edge {
        /** Oben. */
        TOP,
        /** Unten. */
        BOTTOM
    }

    private Edge edge = Edge.TOP;
    private double clock;
    private double acceptedAt;
    private String track;
    private String text = "";
    private int accepted;

    /** Erzeugt eine leere Plakette. */
    public MusicMoodCaptionBadge() {
    }

    /**
     * Wählt den Rand.
     *
     * @param value Rand
     */
    public void setEdge(Edge value) {
        edge = Objects.requireNonNull(value, "value");
    }

    /**
     * Meldet einen Musikwechsel.
     *
     * @param trackId Track
     * @param mood    Beschreibung, z. B. „Bedrohliche Streicher setzen ein“
     * @return {@code false}, wenn entprellt
     */
    public boolean report(String trackId, String mood) {
        Objects.requireNonNull(trackId, "trackId");
        if (trackId.equals(track) && clock - acceptedAt < DEBOUNCE_SECONDS) {
            return false;
        }
        track = trackId;
        text = Objects.requireNonNull(mood, "mood");
        acceptedAt = clock;
        accepted++;
        return true;
    }

    /**
     * Angezeigter Text.
     *
     * @return Text oder leer nach Ablauf
     */
    public String caption() {
        return track != null && clock - acceptedAt < SHOW_SECONDS ? text : "";
    }

    /**
     * Anzahl angenommener Meldungen.
     *
     * @return Anzahl
     */
    public int acceptedCount() {
        return accepted;
    }

    /**
     * Rechteck der Plakette.
     *
     * @return am gewählten Rand zentriert
     */
    public Rect2f badgeBounds() {
        Rect2f b = getBounds();
        float w = ICON + 24.0f + UiRenderSupport.measureText(text, FONT_SIZE, 1.1f, Float.POSITIVE_INFINITY).x();
        float y = edge == Edge.TOP ? b.y() + MARGIN : b.bottom() - MARGIN - HEIGHT;
        return new Rect2f(b.x() + (b.width() - w) * 0.5f, y, w, HEIGHT);
    }

    @Override
    public void update(double dt) {
        clock += Math.max(0.0, dt);
        super.update(dt);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
            double elapsedSeconds) {
        if (!UiRenderSupport.isPipelineReady(pipeline)) {
            return;
        }
        if (caption().isEmpty()) {
            return;
        }
        Rect2f r = badgeBounds();
        UiRenderSupport.drawRect(pipeline, r.x(), r.y(), r.width(), r.height(), ThemePalette.ELEVATED, getAlpha());
        String color = ThemePalette.ACCENT_HOVER;
        UiRenderSupport.drawRect(pipeline, r.x() + 9.0f, r.y() + 21.0f, 8.0f, 6.0f, color, getAlpha());
        UiRenderSupport.drawRect(pipeline, r.x() + 15.0f, r.y() + 7.0f, 2.0f, 18.0f, color, getAlpha());
        UiRenderSupport.drawRect(pipeline, r.x() + 17.0f, r.y() + 7.0f, 6.0f, 4.0f, color, getAlpha());
        CodeTextPainter.draw(pipeline, fontManager, textureManager, caption(), r.x() + ICON + 8.0f, r.y() + 7.0f,
                FONT_SIZE, ThemePalette.TEXT_PRIMARY, getAlpha());
    }
}
