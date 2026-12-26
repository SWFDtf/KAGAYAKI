package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.state.PreferencesState;

import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/**
 * Randfärbung für kritische Gesundheit, Frost und Gift ({@code #1995}). Die Werte kommen aus den Skriptvariablen
 * {@code status_health} (0 bis 100, kritisch ab 25), {@code status_frost} und {@code status_poison} (größer 0 oder
 * {@code true}). Bei reduzierter Bewegung oder „Ruhige Status-Anzeige“ steht die Färbung still.
 */
public final class StatusVignetteOverlay extends Screen {

    /** Name in der Screen-Registry (Unterstrich: kein Eintrag im Barrierefreiheits-Baum). */
    public static final String SCREEN_NAME = "_status_vignette";

    private static final float BAND = 90.0f;
    private static final int STEPS = 9;

    /** Zustand mit Farbe und Pulsfrequenz. */
    public enum Status {
        /** Kritische Gesundheit. */
        CRITICAL_HEALTH("#f85149", 1.5),
        /** Vergiftet. */
        POISON("#3fb950", 0.8),
        /** Frost. */
        FROST("#79c0ff", 0.5);

        private final String color;
        private final double hertz;

        Status(String color, double hertz) {
            this.color = color;
            this.hertz = hertz;
        }
    }

    private final PreferencesState preferences;
    private final Supplier<Map<String, Object>> variables;
    private Status status;
    private double time;

    /**
     * Erzeugt die Anzeige.
     *
     * @param preferences Einstellungen
     * @param variables   aktuelle Skriptvariablen
     */
    public StatusVignetteOverlay(PreferencesState preferences, Supplier<Map<String, Object>> variables) {
        super(SCREEN_NAME, SceneLayer.Z_SCREENS - 1, false);
        this.preferences = Objects.requireNonNull(preferences, "preferences");
        this.variables = Objects.requireNonNull(variables, "variables");
        setRoot(new Band());
    }

    /**
     * Gezeigter Zustand.
     *
     * @return Zustand oder {@code null} ohne Färbung
     */
    public Status status() {
        return status;
    }

    /**
     * Pulsfrequenz.
     *
     * @return Hertz, {@code 0} bei statischer Anzeige
     */
    public double pulseHertz() {
        boolean still = preferences.isReduceMotion() || preferences.isStaticStatusVignette();
        return status == null || still ? 0.0 : status.hertz;
    }

    /**
     * Deckkraft am äußersten Rand.
     *
     * @return {@code [0, 1]}
     */
    public float edgeAlpha() {
        return status == null ? 0.0f
                : (float) (0.35 + 0.15 * Math.sin(2.0 * Math.PI * pulseHertz() * time));
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        time += dt;
        Map<String, Object> vars = variables.get();
        if (vars.get("status_health") instanceof Number health && health.doubleValue() <= 25.0) {
            status = Status.CRITICAL_HEALTH;
        } else if (active(vars.get("status_poison"))) {
            status = Status.POISON;
        } else if (active(vars.get("status_frost"))) {
            status = Status.FROST;
        } else {
            status = null;
        }
    }

    private static boolean active(Object value) {
        return value instanceof Boolean b ? b : value instanceof Number n && n.doubleValue() > 0.0;
    }

    private final class Band extends UiNode {
        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                double elapsedSeconds) {
            if (status == null || !UiRenderSupport.isPipelineReady(pipeline)) {
                return;
            }
            Rect2f b = getBounds();
            float thick = BAND / STEPS;
            for (int i = 0; i < STEPS; i++) {
                float[] c = ThemePalette.premultipliedRgba(status.color, edgeAlpha() * (STEPS - i) / STEPS);
                float d = i * thick;
                pipeline.drawRect(b.x() + d, b.y() + d, b.width() - 2 * d, thick, c);
                pipeline.drawRect(b.x() + d, b.bottom() - d - thick, b.width() - 2 * d, thick, c);
                pipeline.drawRect(b.x() + d, b.y() + d + thick, thick, b.height() - 2 * d - 2 * thick, c);
                pipeline.drawRect(b.right() - d - thick, b.y() + d + thick, thick,
                        b.height() - 2 * d - 2 * thick, c);
            }
        }
    }
}
