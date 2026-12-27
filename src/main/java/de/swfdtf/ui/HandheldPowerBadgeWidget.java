package de.swfdtf.ui;

import de.swfdtf.core.PowerState;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.BiConsumer;

/**
 * Akkustand und Lade-Symbol in der unteren linken Ecke ({@code #1978}). Ohne Akku bleibt die Ecke leer. Fällt der
 * Stand im Akkubetrieb unter {@value #WARN_BELOW_PERCENT} %, kommt einmal je Sitzung ein Hinweis zum Speichern.
 */
public final class HandheldPowerBadgeWidget extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "power_badge";

    /** Grenze des Speicher-Hinweises in Prozent. */
    public static final int WARN_BELOW_PERCENT = 15;

    private static final double POLL_SECONDS = 30.0;

    private final PowerState.Probe probe;
    private final Executor executor;
    private final BiConsumer<String, String> toast;
    private CompletableFuture<PowerState.Snapshot> pending;
    private PowerState.Snapshot snapshot;
    private double untilPoll;
    private boolean warned;

    /**
     * Erzeugt die Anzeige.
     *
     * @param probe    Energiezustand
     * @param executor führt die Abfrage aus; sie kann ein Fremdprogramm starten
     * @param toast    Empfänger des Hinweises (Titel, Text)
     */
    public HandheldPowerBadgeWidget(PowerState.Probe probe, Executor executor, BiConsumer<String, String> toast) {
        super(SCREEN_NAME, SceneLayer.Z_TOAST - 5, false);
        this.probe = Objects.requireNonNull(probe, "probe");
        this.executor = Objects.requireNonNull(executor, "executor");
        this.toast = Objects.requireNonNull(toast, "toast");
        Fixed root = new Fixed();
        root.addChildAt(new Badge(), 16.0f, 1036.0f, 150.0f, 30.0f);
        setRoot(root);
    }

    @Override
    public void update(double dt) {
        untilPoll -= dt;
        if (pending == null && untilPoll <= 0.0) {
            untilPoll = POLL_SECONDS;
            pending = CompletableFuture.supplyAsync(probe::sample, executor);
        }
        if (pending != null && pending.isDone()) {
            CompletableFuture<PowerState.Snapshot> done = pending;
            pending = null;
            if (!done.isCompletedExceptionally()) {
                apply(done.join());
            }
        }
        super.update(dt);
    }

    /**
     * Angezeigter Text.
     *
     * @return z. B. {@code "42 %"}; leer ohne Akku
     */
    public String badgeText() {
        return snapshot == null || snapshot.chargePercent() < 0 ? "" : snapshot.chargePercent() + " %";
    }

    /**
     * Ob das Lade-Symbol gezeigt wird.
     *
     * @return ob der Akku lädt
     */
    public boolean chargingShown() {
        return !badgeText().isEmpty() && snapshot.charging();
    }

    private void apply(PowerState.Snapshot next) {
        snapshot = next;
        if (!warned && next.source() == PowerState.PowerSource.BATTERY && next.chargePercent() >= 0
                && next.chargePercent() < WARN_BELOW_PERCENT) {
            warned = true;
            toast.accept("Akku schwach", "Noch " + next.chargePercent() + " %. Jetzt speichern.");
        }
    }

    private final class Badge extends UiNode {
        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fonts, TextureManager textures,
                                  double elapsed) {
            if (badgeText().isEmpty()) {
                return;
            }
            Rect2f b = getBounds();
            OverlayPaint.fill(pipeline, b, ThemePalette.PANEL_SURFACE, 0.6f);
            String fill = snapshot.chargePercent() < WARN_BELOW_PERCENT ? ThemePalette.ERROR
                    : ThemePalette.TEXT_MUTED;
            OverlayPaint.fill(pipeline, new Rect2f(b.x() + 6, b.y() + 8, 34, 14), ThemePalette.BORDER, 0.8f);
            OverlayPaint.fill(pipeline, new Rect2f(b.x() + 40, b.y() + 12, 3, 6), ThemePalette.BORDER, 0.8f);
            OverlayPaint.fill(pipeline, new Rect2f(b.x() + 8, b.y() + 10,
                    30 * Math.min(100, snapshot.chargePercent()) / 100.0f, 10), fill, 0.9f);
            if (snapshot.charging()) {
                HudPaint.line(pipeline, b.x() + 26, b.y() + 3, b.x() + 18, b.y() + 16, 3.0f,
                        ThemePalette.WARNING, 1.0f);
                HudPaint.line(pipeline, b.x() + 18, b.y() + 16, b.x() + 28, b.y() + 14, 3.0f,
                        ThemePalette.WARNING, 1.0f);
                HudPaint.line(pipeline, b.x() + 28, b.y() + 14, b.x() + 20, b.y() + 27, 3.0f,
                        ThemePalette.WARNING, 1.0f);
            }
            OverlayPaint.label(pipeline, fonts, textures, badgeText(), b.x() + 52, b.y() + 4, 18.0f);
        }
    }
}
