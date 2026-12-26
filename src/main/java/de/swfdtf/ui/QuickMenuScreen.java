package de.swfdtf.ui;

import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.parser.ScriptSession;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Floating Dark-Slate QuickMenu HUD bar ({@code Z = 210}) providing one-click access to
 * Rollback, History, Skip, Auto, Save, Quick-Save, Quick-Load, and Preferences.
 */
public class QuickMenuScreen extends Screen {

    /** Canonical screen registry name. */
    public static final String SCREEN_NAME = "quick_menu";

    /** vJava-Variable der unteren Leiste; {@code $ quick_menu = false} blendet sie aus. */
    public static final String VISIBLE_VARIABLE = "quick_menu";

    private static final float BUTTON_HEIGHT = 48.0f;

    /** Z-order immediately above dialogue screens ({@code 210}). */
    public static final int Z_ORDER = SceneLayer.Z_SCREENS + 10;

    private final ScriptSession session;
    private final ScreenManager screenManager;
    private final FlexBox barBox;

    private final TextButton backButton;
    private final TextButton historyButton;
    private final TextButton skipButton;
    private final TextButton skipChoiceButton;
    private final TextButton autoButton;
    private final TextButton saveButton;
    private final TextButton quickSaveButton;
    private final TextButton quickLoadButton;
    private final TextButton prefsButton;

    /**
     * Creates a {@code QuickMenuScreen} bound to {@code session} and {@code screenManager}.
     *
     * @param session       active script session
     * @param screenManager UI screen manager
     */
    public QuickMenuScreen(ScriptSession session, ScreenManager screenManager) {
        super(SCREEN_NAME, Z_ORDER, false);
        this.session = Objects.requireNonNull(session, "session must not be null");
        this.screenManager = screenManager;

        Fixed root = new Fixed();
        root.setPadding(16.0f, 0.0f);

        this.barBox = new FlexBox();
        this.barBox.getStyle()
                .direction(FlexLayoutSolver.Direction.ROW)
                .alignItems(FlexLayoutSolver.Align.FLEX_START)
                .gap(10.0f, 10.0f);
        this.barBox.setBackgroundColorHex(ThemePalette.PANEL_GLASS)
                .setBorderColorHex(ThemePalette.BORDER)
                .setBorderThickness(1.0f)
                .setCornerRadius(8.0f)
                .setPadding(12.0f, 4.0f);

        this.backButton = createHudButton("Back", () -> session.rollback());
        this.historyButton = createHudButton("History", () -> openScreen(HistoryLogScreen.SCREEN_NAME));
        this.skipButton = createHudButton("Skip", this::toggleSkip);
        this.skipChoiceButton = UiMediaSupport.createActionButton("Skip Choice", 140.0f, BUTTON_HEIGHT,
                this::skipToChoice);
        this.autoButton = createHudButton("Auto", this::toggleAuto);
        this.saveButton = createHudButton("Save", this::openSaveScreen);
        this.quickSaveButton = createHudButton("Q.Save", this::quickSave);
        this.quickLoadButton = createHudButton("Q.Load", this::quickLoad);
        this.prefsButton = createHudButton("Prefs", () -> openScreen(PreferencesScreen.SCREEN_NAME));

        this.saveButton.setId("quickmenu-save");
        this.prefsButton.setId("quickmenu-prefs");
        this.barBox.addChild(backButton);
        this.barBox.addChild(historyButton);
        this.barBox.addChild(skipButton);
        this.barBox.addChild(skipChoiceButton);
        this.barBox.addChild(autoButton);
        this.barBox.addChild(saveButton);
        this.barBox.addChild(quickSaveButton);
        this.barBox.addChild(quickLoadButton);
        this.barBox.addChild(prefsButton);

        // Querformat: unten mittig als Leiste; Hochformat (#1846): einspaltig am rechten unteren Rand.
        root.addChild(barBox);
        root.setChildAlignment(barBox, new Fixed.AlignmentSpec(0.0f, 0.0f, 0.5f, 1.0f, false, false, true, true));
        barBox.setResponsiveRules(List.of(UiResponsive.Rule.media("(orientation: portrait)",
                Map.of("direction", "column", "xalign", "1.0"))));
        setRoot(root);
    }

    private static TextButton createHudButton(String label, Runnable action) {
        return UiMediaSupport.createActionButton(label, 120.0f, BUTTON_HEIGHT, action);
    }

    @Override
    public void update(double dt) {
        super.update(dt);
        if (screenManager != null
                && screenManager.getScreen(AdvDialogueScreen.SCREEN_NAME) instanceof AdvDialogueScreen adv) {
            skipButton.setSelected(adv.isSkipActive());
            skipChoiceButton.setSelected(adv.isSkipToChoiceActive());
            autoButton.setSelected(adv.isAutoActive());
        }
        backButton.setEnabled(session.getStateStore().canRollback());
    }

    private void skipToChoice() {
        if (screenManager != null
                && screenManager.getScreen(AdvDialogueScreen.SCREEN_NAME) instanceof AdvDialogueScreen adv) {
            adv.startSkipToNextChoice();
            skipChoiceButton.setSelected(adv.isSkipToChoiceActive());
        }
    }

    /**
     * Returns the Skip-to-Choice action button.
     *
     * @return skip-to-choice button
     */
    public TextButton getSkipChoiceButton() {
        return skipChoiceButton;
    }

    private void toggleSkip() {
        if (screenManager != null
                && screenManager.getScreen(AdvDialogueScreen.SCREEN_NAME) instanceof AdvDialogueScreen adv) {
            adv.toggleSkip();
            skipButton.setSelected(adv.isSkipActive());
        } else {
            skipButton.setSelected(!skipButton.isSelected());
        }
    }

    private void toggleAuto() {
        if (screenManager != null
                && screenManager.getScreen(AdvDialogueScreen.SCREEN_NAME) instanceof AdvDialogueScreen adv) {
            adv.toggleAuto();
            autoButton.setSelected(adv.isAutoActive());
        } else {
            autoButton.setSelected(!autoButton.isSelected());
        }
    }

    private void openSaveScreen() {
        if (screenManager == null) {
            return;
        }
        if (screenManager.getScreen(SaveLoadScreen.SCREEN_NAME) instanceof SaveLoadScreen saveLoad) {
            saveLoad.setMode(SaveLoadScreen.Mode.SAVE);
        }
        screenManager.showScreen(SaveLoadScreen.SCREEN_NAME);
    }

    private void openScreen(String name) {
        if (screenManager != null) {
            screenManager.showScreen(name);
        }
    }

    private void quickSave() {
        try {
            session.quickSave();
        } catch (IOException ex) {
            session.getEngineApi().logError("Quick save failed: " + ex.getMessage(), ex);
        }
    }

    private void quickLoad() {
        try {
            session.quickLoad();
        } catch (IOException ex) {
            session.getEngineApi().logError("Quick load failed: " + ex.getMessage(), ex);
        }
    }

    /**
     * Returns the button bar container (Flexbox: row in landscape, single column in portrait, {@code #1846}).
     *
     * @return the button bar
     */
    public FlexBox getBarBox() {
        return barBox;
    }

    /**
     * Returns the backButton value.
     *
     * @return the resulting value
     */
    public TextButton getBackButton() {
        return backButton;
    }

    /**
     * Returns the historyButton value.
     *
     * @return the resulting value
     */
    public TextButton getHistoryButton() {
        return historyButton;
    }

    /**
     * Returns the skipButton value.
     *
     * @return the resulting value
     */
    public TextButton getSkipButton() {
        return skipButton;
    }

    /**
     * Returns the autoButton value.
     *
     * @return the resulting value
     */
    public TextButton getAutoButton() {
        return autoButton;
    }

    /**
     * Returns the saveButton value.
     *
     * @return the resulting value
     */
    public TextButton getSaveButton() {
        return saveButton;
    }

    /**
     * Returns the quickSaveButton value.
     *
     * @return the resulting value
     */
    public TextButton getQuickSaveButton() {
        return quickSaveButton;
    }

    /**
     * Returns the quickLoadButton value.
     *
     * @return the resulting value
     */
    public TextButton getQuickLoadButton() {
        return quickLoadButton;
    }

    /**
     * Returns the prefsButton value.
     *
     * @return the resulting value
     */
    public TextButton getPrefsButton() {
        return prefsButton;
    }
}
