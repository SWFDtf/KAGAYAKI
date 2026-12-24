package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;

/**
 * Snackbar-Warteschlange ({@code #1894}) mit Aktionsknopf, Ablaufzeit, Pause bei Hover und Wegwischen.
 */
public class ActionableSnackbarQueue extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "actionable_snackbar";
    /** Kartenbreite. */
    public static final float WIDTH = 520.0f;
    /** Kartenhöhe. */
    public static final float HEIGHT = 56.0f;
    private static final float SWIPE_DISTANCE = 160.0f;
    private static final float DECELERATION = 0.998f;

    /**
     * Eine Meldung.
     *
     * @param message Text
     * @param actionLabel Beschriftung des Knopfs
     * @param action Rückruf
     * @param seconds Anzeigedauer
     */
    public record Snackbar(String message, String actionLabel, Runnable action, double seconds) {

        /** Prüft die Werte. */
        public Snackbar {
            Objects.requireNonNull(message, "message");
            Objects.requireNonNull(actionLabel, "actionLabel");
            Objects.requireNonNull(action, "action");
        }
    }

    private final Deque<Snackbar> queue = new ArrayDeque<>();
    private final Card card = new Card();
    private final TextButton button = new TextButton("", this::triggerAction);
    private final UiSpring offset = new UiSpring(1.0, 0.3, 0.0);
    private Snackbar active;
    private double remaining;
    private boolean leaving;
    private boolean reduceMotion;

    /** Erzeugt die leere Warteschlange. */
    public ActionableSnackbarQueue() {
        super(SCREEN_NAME, SceneLayer.Z_SCREENS + 50, false);
        setRoot(new Fixed());
        card.addChild(button);
        card.setVisible(false);
        getRoot().addChild(card);
    }

    /**
     * Reiht eine Meldung ein.
     *
     * @param snackbar Meldung
     */
    public void push(Snackbar snackbar) {
        queue.add(Objects.requireNonNull(snackbar, "snackbar"));
        if (active == null) {
            showNext();
        }
    }

    /**
     * Sichtbare Meldung.
     *
     * @return Meldung oder {@code null}
     */
    public Snackbar active() {
        return active;
    }

    /**
     * Restzeit der sichtbaren Meldung.
     *
     * @return Sekunden
     */
    public double remainingSeconds() {
        return remaining;
    }

    /**
     * Aktionsknopf der sichtbaren Meldung.
     *
     * @return Knopf
     */
    public TextButton actionButton() {
        return button;
    }

    /**
     * Die Snackbar-Karte.
     *
     * @return Karte
     */
    public UiNode card() {
        return card;
    }

    /**
     * Bewegung reduzieren: Wegwischen entfernt ohne Flug.
     *
     * @param reduce Schalter
     */
    public void setReduceMotion(boolean reduce) {
        this.reduceMotion = reduce;
    }

    private void triggerAction() {
        if (active == null || leaving || remaining <= 0.0) {
            return;
        }
        Snackbar resolved = active;
        dismiss();
        resolved.action().run();
    }

    private void dismiss() {
        active = null;
        leaving = false;
        card.setVisible(false);
        showNext();
    }

    private void showNext() {
        active = queue.poll();
        if (active == null) {
            return;
        }
        remaining = active.seconds();
        offset.snap(0.0);
        button.setText(active.actionLabel());
        card.setVisible(true);
    }

    @Override
    public void layout(float logicalWidth, float logicalHeight) {
        getRoot().setBounds(new Rect2f(0.0f, 0.0f, logicalWidth, logicalHeight));
        float x = (logicalWidth - WIDTH) / 2.0f + (float) offset.value();
        float y = logicalHeight - HEIGHT - 32.0f;
        card.setBounds(new Rect2f(x, y, WIDTH, HEIGHT));
        button.layout(new Rect2f(x + WIDTH - 150.0f, y + 8.0f, 140.0f, HEIGHT - 16.0f));
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        if (active == null) {
            return;
        }
        card.sample(dt);
        if (leaving) {
            offset.advance(dt);
            if (Math.abs(offset.value()) >= WIDTH) {
                dismiss();
            }
            return;
        }
        if (!card.dragging) {
            offset.advance(dt);
        }
        if (!card.isHovered() && !button.isHovered() && !card.dragging && !button.isFocused()) {
            remaining -= dt;
            if (remaining <= 0.0) {
                dismiss();
            }
        }
    }

    private final class Card extends UiNode {
        private boolean dragging;
        private float grabX;
        private float pointerX;
        private float lastSample;
        private double velocity;

        void sample(double dt) {
            if (dragging && dt > 0.0) {
                velocity = (pointerX - lastSample) / dt;
                lastSample = pointerX;
            }
        }

        @Override
        protected boolean onMouseDown(float lx, float ly, int mouseButton) {
            if (mouseButton != GLFW.GLFW_MOUSE_BUTTON_LEFT || leaving) {
                return false;
            }
            dragging = true;
            grabX = lx - (float) offset.value();
            pointerX = lx;
            lastSample = lx;
            velocity = 0.0;
            return true;
        }

        @Override
        protected void onMouseMoved(float lx, float ly, boolean inside) {
            if (dragging) {
                pointerX = lx;
                offset.snap(lx - grabX);
            }
        }

        @Override
        protected boolean onMouseUp(float lx, float ly, int mouseButton) {
            if (!dragging) {
                return false;
            }
            dragging = false;
            double projected = offset.value() + velocity / 1000.0 * DECELERATION / (1.0 - DECELERATION);
            if (Math.abs(projected) > SWIPE_DISTANCE) {
                if (reduceMotion) {
                    dismiss();
                    return true;
                }
                leaving = true;
                offset.retarget(Math.signum(projected) * (WIDTH + 100.0));
                offset.kick(velocity);
            } else {
                offset.retarget(0.0);
                if (reduceMotion) {
                    offset.snap(0.0);
                }
            }
            return true;
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                                  double elapsedSeconds) {
            OverlayPaint.fill(pipeline, getBounds(), ThemePalette.ELEVATED, 0.95f);
            if (active != null) {
                OverlayPaint.label(pipeline, fontManager, textureManager, active.message(),
                        getBounds().x() + 16.0f, getBounds().y() + 18.0f, 18.0f);
            }
        }
    }
}
