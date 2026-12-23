package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.math.Vec2f;

import java.util.List;

/**
 * Tarn- und Entdeckungsbogen um das Fadenkreuz ({@code #1877}). Mehrere Gegner werden auf die höchste
 * Wahrnehmung aggregiert; deren Richtung liefert den Richtungsvektor. Ein optionaler Puls meldet sich ab
 * {@link Level#SEARCHING} in kürzeren Abständen, je höher die Stufe ist.
 */
public final class StealthAwarenessArcWidget extends UiNode {

    /** Wahrnehmungsstufe. */
    public enum Level {
        /** Nichts bemerkt. */
        UNAWARE,
        /** Misstrauisch. */
        SUSPICIOUS,
        /** Sucht. */
        SEARCHING,
        /** Alarmiert. */
        ALERTED
    }

    /**
     * Wahrnehmung eines Gegners.
     *
     * @param awareness      {@code 0} bis {@code 1} (alarmiert)
     * @param bearingDegrees Richtung relativ zum Blick, im Uhrzeigersinn, {@code 0} = vorn
     */
    public record Threat(double awareness, double bearingDegrees) {
    }

    private static final float RADIUS = 72.0f;

    private double awareness;
    private double bearing;
    private Runnable pulse;
    private double pulseClock;

    /** Erzeugt das Widget ohne Inhalt. */
    public StealthAwarenessArcWidget() {
    }

    /**
     * Übernimmt alle Gegner eines Frames.
     *
     * @param threats Gegner
     */
    public void setThreats(List<Threat> threats) {
        awareness = 0.0;
        for (Threat t : threats) {
            if (t.awareness() > awareness) {
                awareness = Math.min(1.0, t.awareness());
                bearing = t.bearingDegrees();
            }
        }
    }

    /**
     * Setzt den akustischen Puls ({@code null} = aus).
     *
     * @param sound spielt den Ton
     */
    public void setPulse(Runnable sound) {
        this.pulse = sound;
    }

    /**
     * Höchste Wahrnehmung.
     *
     * @return {@code [0, 1]}
     */
    public double awareness() {
        return awareness;
    }

    /**
     * Stufe zur höchsten Wahrnehmung.
     *
     * @return Stufe
     */
    public Level level() {
        if (awareness >= 1.0) {
            return Level.ALERTED;
        }
        if (awareness >= 0.5) {
            return Level.SEARCHING;
        }
        return awareness > 0.0 ? Level.SUSPICIOUS : Level.UNAWARE;
    }

    /**
     * Richtungsvektor zur stärksten Bedrohung (Bildschirmkoordinaten, vorn = oben).
     *
     * @return Einheitsvektor oder Nullvektor
     */
    public Vec2f direction() {
        if (awareness <= 0.0) {
            return new Vec2f(0.0f, 0.0f);
        }
        double r = Math.toRadians(bearing);
        return new Vec2f((float) Math.sin(r), (float) -Math.cos(r));
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        if (pulse == null || level().compareTo(Level.SEARCHING) < 0) {
            pulseClock = 0.0;
            return;
        }
        double interval = level() == Level.ALERTED ? 0.4 : 0.9;
        if (pulseClock <= 0.0) {
            pulse.run();
            pulseClock += interval;
        }
        pulseClock -= dt;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        if (awareness <= 0.0) {
            return;
        }
        Rect2f b = getBounds();
        float cx = b.x() + b.width() / 2;
        float cy = b.y() + b.height() / 2;
        String hex = switch (level()) {
            case ALERTED -> ThemePalette.ERROR;
            case SEARCHING -> ThemePalette.WARNING;
            default -> ThemePalette.TEXT_PRIMARY;
        };
        HudPaint.sector(pipeline, cx, cy, RADIUS - 8, RADIUS, -90, 180, ThemePalette.PANEL_SURFACE,
                getAlpha() * 0.6f, null);
        float sweep = (float) (180.0 * awareness);
        HudPaint.sector(pipeline, cx, cy, RADIUS - 8, RADIUS, -sweep / 2, sweep, hex, getAlpha(), null);
        HudPaint.sector(pipeline, cx, cy, RADIUS + 4, RADIUS + 16, (float) bearing - 6, 12, hex, getAlpha(), null);
    }
}
