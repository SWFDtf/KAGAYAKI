package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.core.InputTiming;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

/**
 * Textknopf mit Bestätigungsbalken für unwiderrufliche Aktionen ({@code #2592}): Maus, Finger, Taste oder
 * Gamepad-A müssen so lange halten, wie {@link InputTiming} vorgibt. {@link #click()} löst sofort aus; so
 * bedienen Verweil-Klick und Switch-Scan den Knopf, die nicht halten können.
 */
public final class HoldDeleteButton extends TextButton {

    private static final double MAX_FRAME = 0.1;
    private static final float BAR_HEIGHT = 4.0f;

    private double held;
    private boolean holding;
    private boolean byKey;

    /**
     * Erzeugt den Knopf.
     *
     * @param label  Beschriftung
     * @param action Aktion nach vollem Halten
     */
    public HoldDeleteButton(String label, Runnable action) {
        super(label, action);
    }

    /**
     * Nötige Haltedauer.
     *
     * @return Sekunden
     */
    public static double holdSeconds() {
        return InputTiming.longPressSeconds(HoldConfirmButton.HOLD_SECONDS);
    }

    /**
     * Füllstand des Balkens.
     *
     * @return {@code [0, 1]}
     */
    public double progress() {
        return Math.min(1.0, held / holdSeconds());
    }

    /** Bricht das Halten ab. */
    public void release() {
        holding = false;
        held = 0.0;
    }

    // Wird je Frame vom ScreenManager gerufen: Widgets bekommen kein Loslassen von Tasten zugestellt.
    void releaseUnlessKeyDown(InputManager input) {
        if (holding && byKey && !(isFocused() && (input.isKeyDown(GLFW.GLFW_KEY_ENTER)
                || input.isKeyDown(GLFW.GLFW_KEY_KP_ENTER) || input.isKeyDown(GLFW.GLFW_KEY_SPACE)
                || input.isGamepadButtonDown(GLFW.GLFW_GAMEPAD_BUTTON_A)))) {
            release();
        }
    }

    private void press(boolean key) {
        if (!holding) {
            holding = true;
            byKey = key;
            held = 0.0;
        }
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        if (!holding) {
            return;
        }
        if (!isEnabled()) {
            release();
            return;
        }
        // Ein einzelner Ruckler darf nicht löschen.
        held += Math.min(dt, MAX_FRAME);
        if (held >= holdSeconds() - 1.0e-9) {
            release();
            click();
        }
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        if (button != 0 || !isEnabled() || !getBounds().contains(lx, ly)) {
            return false;
        }
        press(false);
        return true;
    }

    @Override
    protected boolean onMouseUp(float lx, float ly, int button) {
        if (button != 0 || !holding) {
            return false;
        }
        release();
        return true;
    }

    @Override
    protected void onMouseMoved(float lx, float ly, boolean inside) {
        super.onMouseMoved(lx, ly, inside);
        if (!inside && holding && !byKey) {
            release();
        }
    }

    @Override
    protected boolean onKeyPressed(int key, int mods) {
        if (!isEnabled() || !isFocused()) {
            return false;
        }
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER || key == GLFW.GLFW_KEY_SPACE) {
            press(true);
            return true;
        }
        return false;
    }

    @Override
    protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                              double elapsedSeconds) {
        super.renderSelf(pipeline, fontManager, textureManager, elapsedSeconds);
        if (holding) {
            Rect2f b = getBounds();
            UiRenderSupport.drawRoundedRect(pipeline, b.x(), b.y() + b.height() - BAR_HEIGHT,
                    (float) (b.width() * progress()), BAR_HEIGHT, 2.0f, ThemePalette.ERROR, 0.0f, null, getAlpha());
        }
    }
}
