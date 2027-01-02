package de.swfdtf.ui;

import de.swfdtf.graphics.FontManager;
import de.swfdtf.graphics.RenderPipeline2D;
import de.swfdtf.graphics.TextureManager;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.state.PreferencesState;

import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Verschiebbare Aktionsleiste für Spielen nur mit Maus oder Finger ({@code #2489}): Skip, Auto, Zurück, Speichern und
 * Pause als gewöhnliche Knöpfe, also auch für Verweil-Klick und Switch-Scan. Im Einhand-Layout stehen sie
 * untereinander am Rand. Gezogen wird am Griff; die Lage bleibt gespeichert.
 */
public final class ActionPillScreen extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "action_pill";

    /** Aus: die gewohnte Schnellleiste bleibt. */
    public static final String OFF = "off";
    /** Waagerechte Pille. */
    public static final String PILL = "pill";
    /** Senkrechte Pille für eine Hand. */
    public static final String ONE_HAND = "one_hand";

    private static final String LAYOUT_KEY = "action_pill";
    private static final float BUTTON_WIDTH = 120.0f;
    private static final float BUTTON_HEIGHT = 56.0f;

    private final ScriptSession session;
    private final ScreenManager screens;
    private final Fixed root = new Fixed();
    private final Handle handle = new Handle();
    private final TextButton skip;
    private final TextButton auto;
    private final TextButton back;
    private final TextButton save;
    private final TextButton pause;
    private FlexBox bar;
    private String mode = "";

    /**
     * Erzeugt die Leiste.
     *
     * @param session laufende Sitzung
     * @param screens Screen-Stack
     */
    public ActionPillScreen(ScriptSession session, ScreenManager screens) {
        super(SCREEN_NAME, QuickMenuScreen.Z_ORDER + 1, false);
        this.session = Objects.requireNonNull(session, "session");
        this.screens = Objects.requireNonNull(screens, "screens");
        skip = button("Skip", () -> dialogue().toggleSkip());
        auto = button("Auto", () -> dialogue().toggleAuto());
        back = button("Back", session::rollback);
        save = button("Save", this::openSave);
        pause = button("Pause", () -> screens.showScreen(MainMenuScreen.SCREEN_NAME));
        setRoot(root);
        apply(PILL);
        setVisible(false);
    }

    private static TextButton button(String label, Runnable action) {
        return UiMediaSupport.createActionButton(label, BUTTON_WIDTH, BUTTON_HEIGHT, action);
    }

    /**
     * Stellt das Layout um.
     *
     * @param newMode {@link #PILL} oder {@link #ONE_HAND}
     */
    public void apply(String newMode) {
        if (mode.equals(newMode)) {
            return;
        }
        mode = newMode;
        if (bar != null) {
            bar.clearChildren();
            root.removeChild(bar);
        }
        bar = new FlexBox();
        bar.getStyle()
                .direction(ONE_HAND.equals(mode) ? FlexLayoutSolver.Direction.COLUMN : FlexLayoutSolver.Direction.ROW)
                .gap(8.0f, 8.0f);
        bar.setBackgroundColorHex(ThemePalette.PANEL_GLASS)
                .setBorderColorHex(ThemePalette.BORDER)
                .setBorderThickness(1.0f)
                .setCornerRadius(28.0f)
                .setPadding(12.0f, 8.0f);
        handle.setPreferredSize(ONE_HAND.equals(mode) ? BUTTON_WIDTH : 40.0f,
                ONE_HAND.equals(mode) ? 32.0f : BUTTON_HEIGHT);
        for (UiNode node : List.of(handle, skip, auto, back, save, pause)) {
            bar.addChild(node);
        }
        root.addChild(bar);
        place(anchor());
    }

    // Gespeicherte Lage als Anteil der freien Fläche; ohne sie unten mittig bzw. rechts unten.
    private float[] anchor() {
        String stored = session.getPreferencesState().getHudLayout().get(LAYOUT_KEY + "." + mode);
        if (stored != null) {
            String[] parts = stored.split(",");
            try {
                return new float[] {Math.clamp(Float.parseFloat(parts[0]), 0.0f, 1.0f),
                        Math.clamp(Float.parseFloat(parts[1]), 0.0f, 1.0f)};
            } catch (NumberFormatException | ArrayIndexOutOfBoundsException broken) {
                // Unlesbar: Standardlage.
                return standardAnchor();
            }
        }
        return standardAnchor();
    }

    private float[] standardAnchor() {
        return ONE_HAND.equals(mode) ? new float[] {0.99f, 0.9f} : new float[] {0.5f, 0.99f};
    }

    private void place(float[] at) {
        root.setChildAlignment(bar, new Fixed.AlignmentSpec(0.0f, 0.0f, at[0], at[1], false, false, true, true));
    }

    private void store(float x, float y) {
        PreferencesState preferences = session.getPreferencesState();
        Map<String, String> layout = preferences.getHudLayout();
        layout.put(LAYOUT_KEY + "." + mode, x + "," + y);
        preferences.setHudLayout(layout);
        place(new float[] {x, y});
    }

    private AdvDialogueScreen dialogue() {
        return (AdvDialogueScreen) screens.getScreen(AdvDialogueScreen.SCREEN_NAME);
    }

    private void openSave() {
        if (screens.getScreen(SaveLoadScreen.SCREEN_NAME) instanceof SaveLoadScreen saveLoad) {
            saveLoad.setMode(SaveLoadScreen.Mode.SAVE);
        }
        screens.showScreen(SaveLoadScreen.SCREEN_NAME);
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        if (screens.getScreen(AdvDialogueScreen.SCREEN_NAME) instanceof AdvDialogueScreen adv) {
            skip.setSelected(adv.isSkipActive());
            auto.setSelected(adv.isAutoActive());
        }
        back.setEnabled(session.getStateStore().canRollback());
    }

    List<TextButton> buttons() {
        return List.of(skip, auto, back, save, pause);
    }

    UiNode handle() {
        return handle;
    }

    FlexBox bar() {
        return bar;
    }

    private final class Handle extends UiNode {

        private boolean dragging;
        private float grabX;
        private float grabY;

        @Override
        protected boolean isInteractive() {
            return true;
        }

        @Override
        protected boolean onMouseDown(float lx, float ly, int button) {
            if (button != 0 || !getBounds().contains(lx, ly)) {
                return false;
            }
            dragging = true;
            grabX = lx - bar.getBounds().x();
            grabY = ly - bar.getBounds().y();
            return true;
        }

        @Override
        protected void onMouseMoved(float lx, float ly, boolean inside) {
            if (!dragging) {
                return;
            }
            Rect2f area = root.getBounds();
            float freeX = Math.max(1.0f, area.width() - bar.getBounds().width());
            float freeY = Math.max(1.0f, area.height() - bar.getBounds().height());
            store(Math.clamp((lx - grabX - area.x()) / freeX, 0.0f, 1.0f),
                    Math.clamp((ly - grabY - area.y()) / freeY, 0.0f, 1.0f));
        }

        @Override
        protected boolean onMouseUp(float lx, float ly, int button) {
            boolean was = dragging;
            dragging = false;
            return was;
        }

        @Override
        protected void renderSelf(RenderPipeline2D pipeline, FontManager fontManager, TextureManager textureManager,
                                  double elapsedSeconds) {
            Rect2f b = getBounds();
            for (int i = 0; i < 6; i++) {
                UiRenderSupport.drawRoundedRect(pipeline, b.centerX() - 8.0f + (i % 2) * 10.0f,
                        b.centerY() - 13.0f + (i / 2) * 10.0f, 6.0f, 6.0f, 3.0f, ThemePalette.TEXT_PRIMARY, 0.0f,
                        null, getAlpha());
            }
        }
    }
}
