package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.graphics.WeatherOverlayController.WeatherPreset;
import de.swfdtf.math.Rect2f;
import de.swfdtf.state.WorldClock;

import java.util.Objects;
import java.util.function.Supplier;

/**
 * Medaillon mit Spielzeit, Mondphase, Jahreszeit und Wetter ({@code #1968}). Die Himmelsscheibe folgt der
 * {@link WorldClock}: Die aktuelle Stunde steht oben. Springt die Uhr (Schlafen, Laden), dreht sich die Scheibe auf dem
 * kurzen Weg mit höchstens {@value #MAX_DEGREES_PER_SECOND} Grad je Sekunde nach.
 */
public final class ChronoWeatherDialWidget extends UiNode {

    /** Höchste Drehgeschwindigkeit. */
    public static final float MAX_DEGREES_PER_SECOND = 90.0f;

    private static final double SYNODIC_DAYS = 29.530588;
    private static final String[] SEASONS = {"Winter", "Frühling", "Sommer", "Herbst"};

    private final WorldClock clock;
    private final Supplier<WeatherPreset> weather;
    private float angle;

    /**
     * Erzeugt das Medaillon.
     *
     * @param clock   Spieluhr
     * @param weather aktuelles Wetter
     */
    public ChronoWeatherDialWidget(WorldClock clock, Supplier<WeatherPreset> weather) {
        this.clock = Objects.requireNonNull(clock, "clock");
        this.weather = Objects.requireNonNull(weather, "weather");
        this.angle = targetAngle();
        setPreferredSize(160.0f, 200.0f);
    }

    /**
     * Drehung, die der Uhrzeit entspricht.
     *
     * @return Grad, 0 um Mitternacht, 180 um Mittag
     */
    public float targetAngle() {
        return (clock.totalMinutes() % WorldClock.MINUTES_PER_DAY) * 360.0f / WorldClock.MINUTES_PER_DAY;
    }

    /**
     * Gezeigte Drehung der Himmelsscheibe.
     *
     * @return Grad in {@code [0, 360)}
     */
    public float angle() {
        return angle;
    }

    /**
     * Mondphase.
     *
     * @return 0 Neumond, 0.5 Vollmond
     */
    public double moonPhase() {
        return (clock.totalMinutes() / WorldClock.MINUTES_PER_DAY) % SYNODIC_DAYS / SYNODIC_DAYS;
    }

    /**
     * Jahreszeit auf der Nordhalbkugel.
     *
     * @return Name
     */
    public String season() {
        return SEASONS[clock.date().month() % 12 / 3];
    }

    /**
     * Beschriftung unter dem Medaillon.
     *
     * @return Uhrzeit, Jahreszeit und Wetter
     */
    public String caption() {
        WorldClock.CalendarDate date = clock.date();
        return (date.hour() < 10 ? "0" : "") + date.hour() + (date.minute() < 10 ? ":0" : ":") + date.minute()
                + " · " + season() + " · " + weather.get();
    }

    @Override
    public void update(double dt) {
        float diff = CompassBarWidget.shortestDelta(angle, targetAngle());
        float step = (float) (MAX_DEGREES_PER_SECOND * Math.max(0.0, dt));
        angle = Math.abs(diff) <= step ? targetAngle()
                : CompassBarWidget.normalize(angle + Math.signum(diff) * step);
        super.update(dt);
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures,
                              double elapsed) {
        Rect2f b = getBounds();
        float radius = Math.min(b.width(), b.height()) * 0.5f;
        float cx = b.x() + b.width() * 0.5f;
        float cy = b.y() + radius;
        // Scheibe: Taghälfte (06–18 Uhr) und Nachthälfte, um die Uhrzeit zurückgedreht.
        float day = CompassBarWidget.normalize(90.0f - angle);
        HudPaint.sector(pipeline, cx, cy, radius * 0.35f, radius, day, 180.0f, "#7cc4ff", getAlpha(), null);
        HudPaint.sector(pipeline, cx, cy, radius * 0.35f, radius, CompassBarWidget.normalize(day + 180.0f), 180.0f,
                "#1b2447", getAlpha(), null);
        OverlayPaint.fill(pipeline, new Rect2f(cx - 2.0f, cy - radius - 4.0f, 4.0f, 14.0f), ThemePalette.WARNING,
                getAlpha());
        // Mond in der Mitte: beleuchteter Anteil als Sektor.
        float lit = (float) (1.0 - Math.abs(1.0 - 2.0 * moonPhase()));
        HudPaint.sector(pipeline, cx, cy, 0.0f, radius * 0.3f, 0.0f, 360.0f, "#30363d", getAlpha(), null);
        HudPaint.sector(pipeline, cx, cy, 0.0f, radius * 0.3f, moonPhase() < 0.5 ? 0.0f : 360.0f - lit * 360.0f,
                lit * 360.0f, "#f0f6fc", getAlpha(), null);
        HudPaint.text(pipeline, fonts, textures, elapsed, caption(),
                new Rect2f(b.x(), cy + radius + 6.0f, b.width(), 22.0f), 14.0f, ThemePalette.TEXT_PRIMARY,
                getAlpha());
    }
}
