package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;

import java.util.Objects;

/**
 * Halten-zum-Bestätigen-Button für kritische Aktionen ({@code #1878}). Die Aktion löst erst nach
 * {@value #HOLD_SECONDS} s ununterbrochenem Halten genau einmal aus. Loslassen oder Verlassen bricht ab, der Ring
 * läuft weich zurück. Maus über die Ereignisse des Knotens; andere Geräte rufen {@link #press()} und
 * {@link #release()} selbst, weil das UI kein Loslassen von Tasten zustellt.
 */
public final class HoldConfirmButton extends UiNode {

    /** Haltedauer in Sekunden. */
    public static final double HOLD_SECONDS = 0.8;

    private static final double MAX_FRAME = 0.1;
    private static final double RETRACT_PER_SECOND = 4.0;

    private final String label;
    private final Runnable action;
    private double held;
    private double ring;
    private boolean holding;

    /**
     * Erzeugt den Button.
     *
     * @param label  Beschriftung
     * @param action kritische Aktion
     */
    public HoldConfirmButton(String label, Runnable action) {
        this.label = Objects.requireNonNull(label, "label");
        this.action = Objects.requireNonNull(action, "action");
        setPreferredSize(96.0f, 96.0f);
    }

    /** Beginnt das Halten. */
    public void press() {
        if (isEnabled() && !holding) {
            holding = true;
            held = 0.0;
        }
    }

    /** Bricht das Halten ab. */
    public void release() {
        holding = false;
        held = 0.0;
    }

    /**
     * Sichtbarer Ringfortschritt.
     *
     * @return {@code [0, 1]}
     */
    public double progress() {
        return ring;
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        if (holding && isEnabled()) {
            // Ein einzelner Ruckler darf die Aktion nicht auslösen.
            held += Math.min(dt, MAX_FRAME);
            double hold = de.swfdtf.core.InputTiming.longPressSeconds(HOLD_SECONDS);
            ring = Math.max(ring - dt * RETRACT_PER_SECOND, Math.min(1.0, held / hold));
            if (held >= hold - 1.0e-9) {
                holding = false;
                ring = 1.0;
                action.run();
            }
        } else {
            holding = false;
            ring = Math.max(0.0, ring - dt * RETRACT_PER_SECOND);
        }
    }

    @Override
    protected boolean isInteractive() {
        return true;
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != 0) {
            return false;
        }
        press();
        return true;
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        if (button != 0) {
            return false;
        }
        release();
        return true;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        if (!inside && holding) {
            release();
        }
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        Rect2f b = getBounds();
        float r = Math.min(b.width(), b.height()) / 2;
        float cx = b.x() + b.width() / 2;
        float cy = b.y() + b.height() / 2;
        // Rückmeldung schon beim Drücken.
        HudPaint.sector(pipeline, cx, cy, 0, r - 10, 0, 360,
                holding ? ThemePalette.ELEVATED : ThemePalette.PANEL_SURFACE, getAlpha(), null);
        HudPaint.sector(pipeline, cx, cy, r - 7, r, 0, 360, ThemePalette.BORDER, getAlpha(), null);
        HudPaint.sector(pipeline, cx, cy, r - 7, r, 0, (float) (360.0 * ring), ThemePalette.ERROR, getAlpha(), null);
        HudPaint.text(pipeline, fontManager, textureManager, elapsedSeconds, label,
                new Rect2f(b.x() + 14, cy - 10, b.width() - 28, 20), 14, ThemePalette.TEXT_PRIMARY, getAlpha());
    }
}
