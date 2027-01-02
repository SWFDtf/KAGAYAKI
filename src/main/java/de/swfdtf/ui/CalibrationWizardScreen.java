package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.state.PreferencesState;
import org.lwjgl.glfw.GLFW;

import java.util.Arrays;
import java.util.Objects;

/**
 * Kalibrierungs-Assistent für die Sticks ({@code #2458}): erst unberührt liegen lassen (innere Totzone), dann volle
 * Kreise ziehen (äußerer Anschlag), zuletzt beide Werte nachstellen und speichern. Ein Polarplot zeigt live die
 * Stellung und die erreichten Ausschläge.
 */
public final class CalibrationWizardScreen extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "stick_calibration";

    /** Schritte des Assistenten. */
    public enum Step {
        /** Controller ruht. */
        REST,
        /** Volle Kreise. */
        SWEEP,
        /** Nachstellen und speichern. */
        TUNE
    }

    static final int BINS = 36;
    private static final double REST_SECONDS = 1.5;
    private static final float SWEEP_MIN = 0.6f;

    private final InputManager input;
    private final PreferencesState preferences;
    private final Runnable onSaved;
    private final Runnable close;
    private final TextWidget instruction;
    private final TextWidget values;
    private final Slider inner;
    private final Slider outer;
    private final TextButton next;
    // Je Stick: weitester Ausschlag je 10°-Sektor.
    private final float[][] reach = new float[2][BINS];
    private Step step = Step.REST;
    private double rested;
    private float restNoise;

    /**
     * Erzeugt den Assistenten.
     *
     * @param input       Quelle der rohen Achsen
     * @param preferences Ziel der Messwerte
     * @param onSaved     läuft nach dem Speichern, etwa um die Werte anzuwenden
     * @param close       schließt den Screen
     */
    public CalibrationWizardScreen(InputManager input, PreferencesState preferences, Runnable onSaved,
                                   Runnable close) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL + 90, true);
        this.input = Objects.requireNonNull(input, "input");
        this.preferences = Objects.requireNonNull(preferences, "preferences");
        this.onSaved = Objects.requireNonNull(onSaved, "onSaved");
        this.close = Objects.requireNonNull(close, "close");

        VBox rows = new VBox();
        rows.setSpacing(12.0f);
        rows.addChild(UiMediaSupport.createTitleText("Sticks kalibrieren", 30.0f));
        instruction = UiMediaSupport.createMutedText("", 20.0f);
        instruction.setPreferredSize(760.0f, 34.0f);
        rows.addChild(instruction);
        Plot plot = new Plot();
        plot.setPreferredSize(760.0f, 320.0f);
        rows.addChild(plot);
        values = UiMediaSupport.createMutedText("", 18.0f);
        values.setPreferredSize(760.0f, 28.0f);
        rows.addChild(values);
        inner = new Slider(0.15f, 0.05f, 0.5f, v -> showValues());
        inner.setPreferredSize(760.0f, 30.0f);
        outer = new Slider(1.0f, 0.7f, 1.0f, v -> showValues());
        outer.setPreferredSize(760.0f, 30.0f);
        rows.addChild(inner);
        rows.addChild(outer);
        HBox actions = new HBox();
        actions.setSpacing(14.0f);
        next = UiMediaSupport.createActionButton("Weiter", 200.0f, 44.0f, this::advance);
        actions.addChild(next);
        actions.addChild(UiMediaSupport.createActionButton("Abbrechen", 200.0f, 44.0f, close));
        rows.addChild(actions);
        Frame backdrop = new Frame();
        UiMediaSupport.styleBackdrop(backdrop);
        backdrop.setPadding(540.0f, 120.0f);
        Frame card = new Frame();
        UiMediaSupport.styleModalCard(card);
        card.addChild(rows);
        backdrop.addChild(card);
        setRoot(backdrop);
        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, close);
        setVisible(false);
        enter(Step.REST);
    }

    @Override
    public void onShow() {
        for (float[] bins : reach) {
            Arrays.fill(bins, 0.0f);
        }
        restNoise = 0.0f;
        enter(Step.REST);
    }

    /**
     * Laufender Schritt.
     *
     * @return Schritt
     */
    public Step step() {
        return step;
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        int pad = input.getActiveGamepadId();
        if (pad < 0) {
            return;
        }
        if (step == Step.REST) {
            float now = Math.max(Math.max(Math.abs(axis(pad, 0)), Math.abs(axis(pad, 1))),
                    Math.max(Math.abs(axis(pad, 2)), Math.abs(axis(pad, 3))));
            if (now > 0.4f) {
                // Jemand fasst den Stick an: von vorn messen.
                rested = 0.0;
                restNoise = 0.0f;
                return;
            }
            restNoise = Math.max(restNoise, now);
            rested += dt;
            if (rested >= REST_SECONDS) {
                inner.setValue(Math.clamp(restNoise + 0.03f, 0.05f, 0.5f));
                enter(Step.SWEEP);
            }
        } else if (step == Step.SWEEP) {
            for (int stick = 0; stick < 2; stick++) {
                float x = axis(pad, stick * 2);
                float y = axis(pad, stick * 2 + 1);
                float radius = (float) Math.hypot(x, y);
                if (radius >= SWEEP_MIN) {
                    int bin = Math.floorMod((int) Math.floor(Math.atan2(y, x) / (2 * Math.PI) * BINS), BINS);
                    reach[stick][bin] = Math.max(reach[stick][bin], radius);
                }
            }
            if (complete(0) && complete(1)) {
                finishSweep();
            }
        }
    }

    // Weiter: bricht einen Messschritt ab bzw. speichert im letzten.
    private void advance() {
        if (step == Step.REST) {
            enter(Step.SWEEP);
        } else if (step == Step.SWEEP) {
            finishSweep();
        } else {
            preferences.setAxialDeadzone(inner.getValue());
            preferences.setStickOuterThreshold(outer.getValue());
            onSaved.run();
            close.run();
        }
    }

    private void finishSweep() {
        float smallest = 1.0f;
        for (int stick = 0; stick < 2; stick++) {
            if (complete(stick)) {
                for (float radius : reach[stick]) {
                    smallest = Math.min(smallest, radius);
                }
            }
        }
        // Ohne vollen Kreis bleibt der Anschlag bei 1.
        outer.setValue(complete(0) || complete(1) ? Math.clamp(smallest * 0.98f, 0.7f, 1.0f) : 1.0f);
        enter(Step.TUNE);
    }

    private boolean complete(int stick) {
        for (float radius : reach[stick]) {
            if (radius <= 0.0f) {
                return false;
            }
        }
        return true;
    }

    private float axis(int pad, int axis) {
        return input.getRawGamepadAxis(pad, axis);
    }

    private void enter(Step target) {
        step = target;
        rested = 0.0;
        instruction.setText(switch (target) {
            case REST -> "1/3: Controller flach hinlegen und die Sticks nicht berühren.";
            case SWEEP -> "2/3: Beide Sticks mehrmals in vollen Kreisen am Rand entlangführen.";
            case TUNE -> "3/3: Innere Totzone und äußeren Anschlag prüfen, dann speichern.";
        });
        next.setText(target == Step.TUNE ? "Speichern" : "Weiter");
        inner.setVisible(target == Step.TUNE);
        outer.setVisible(target == Step.TUNE);
        showValues();
    }

    private void showValues() {
        if (values != null && outer != null) {
            values.setText(step == Step.TUNE ? String.format(java.util.Locale.ROOT,
                    "Innere Totzone %.2f · Äußerer Anschlag %.2f", inner.getValue(), outer.getValue()) : "");
        }
    }

    Slider innerSlider() {
        return inner;
    }

    Slider outerSlider() {
        return outer;
    }

    TextButton nextButton() {
        return next;
    }

    private final class Plot extends UiNode {

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                                  double elapsedSeconds) {
            Rect2f b = getBounds();
            float r = Math.min(b.width() / 4.0f, b.height() / 2.0f) - 8.0f;
            int pad = input.getActiveGamepadId();
            for (int stick = 0; stick < 2; stick++) {
                float cx = b.x() + b.width() * (stick == 0 ? 0.25f : 0.75f);
                float cy = b.y() + b.height() / 2.0f;
                HudPaint.sector(pipeline, cx, cy, r - 2.0f, r, 0, 360, ThemePalette.BORDER, getAlpha(), null);
                float dead = r * inner.getValue();
                HudPaint.sector(pipeline, cx, cy, dead - 2.0f, dead, 0, 360, ThemePalette.ERROR, getAlpha(), null);
                for (int i = 0; i < BINS; i++) {
                    double angle = (i + 0.5) * 2 * Math.PI / BINS;
                    float length = r * Math.min(1.0f, reach[stick][i]);
                    if (length > 0.0f) {
                        dot(pipeline, cx + (float) Math.cos(angle) * length, cy + (float) Math.sin(angle) * length,
                                ThemePalette.ACCENT_HOVER);
                    }
                }
                if (pad >= 0) {
                    dot(pipeline, cx + r * axis(pad, stick * 2), cy + r * axis(pad, stick * 2 + 1),
                            ThemePalette.TEXT_PRIMARY);
                }
            }
        }

        private void dot(RenderPipeline2D pipeline, float x, float y, String color) {
            UiRenderSupport.drawRoundedRect(pipeline, x - 4.0f, y - 4.0f, 8.0f, 8.0f, 4.0f, color, 0.0f, null,
                    getAlpha());
        }
    }
}
