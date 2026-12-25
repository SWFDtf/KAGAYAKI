package io.github.swfdtf.androidprobe;

import de.swfdtf.core.PortraitLayout;
import de.swfdtf.core.ScreenOrientation;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.math.Rect2f;
import de.swfdtf.state.StateStore;
import de.swfdtf.ui.AdvDialogueScreen;
import de.swfdtf.ui.Fixed;
import de.swfdtf.ui.GameRuntimeCoordinator;
import de.swfdtf.ui.MainMenuScreen;
import de.swfdtf.ui.QuickMenuScreen;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.ScreenManager;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.UiNode;

import java.util.ArrayList;
import java.util.List;

/**
 * Ordnet die Knoepfe des Desktop-Spiels fuer Finger an: im Startmenue drei grosse Eintraege je Seite mit
 * Pfeil-Knoepfen, darunter die Schnellleiste gross und unten mittig. Inhalte, Beschriftungen und Verhalten bleiben
 * die der Desktop-Screens.
 */
final class MobileLayout {

    private static final int PER_PAGE = 3;
    private static final float WIDTH = 760.0f;
    private static final float HEIGHT = 150.0f;
    private static final float ARROW_HEIGHT = 110.0f;
    private static final float GAP = 20.0f;
    private static final float BAR_WIDTH = 174.0f;
    private static final float BAR_HEIGHT = 100.0f;

    private final MainMenuScreen menu;
    private final QuickMenuScreen quick;
    private final UiNode textboxRow;
    private final StateStore state;
    private final AdvDialogueScreen dialogue;
    private final float height;
    private Boolean barShown;
    private final List<TextButton> items;
    private final UiNode column;
    private final TextButton up = arrow("\u25B2", -1);
    private final TextButton down = arrow("\u25BC", 1);
    private int page;
    private boolean shown;
    private final TextButton resume;
    private final java.util.function.BooleanSupplier running;
    private final float width;
    private GameRuntimeCoordinator game;
    private static final float STAGE_BUTTON = 220.0f;
    private final Screen stageScreen = new Screen("mobile_stage3d", SceneLayer.Z_SCREENS + 60, false);
    private final TextButton menuKey;
    private final TextButton saveKey;
    private final TextButton cameraKey = stageButton("Kamera",
            () -> game.getSession().getRuntime().getStage3dSimulation().toggleCamera());
    private final TextButton actionKey = stageButton("Aktion [E]", () -> game.stageInteract());

    MobileLayout(MainMenuScreen menu, ScreenManager screens, AdvDialogueScreen dialogue, StateStore state, float width,
            float height, java.util.function.BooleanSupplier running) {
        QuickMenuScreen quick = (QuickMenuScreen) screens.getScreen(QuickMenuScreen.SCREEN_NAME);
        this.menu = menu;
        this.quick = quick;
        this.state = state;
        this.dialogue = dialogue;
        this.height = height;
        this.width = width;
        menuKey = stageButton("Men\u00fc", () -> screens.showScreen(menu));
        saveKey = stageButton("Speichern", () -> quick.getSaveButton().click());
        textboxRow = find(dialogue.getRoot(), "Rollback");
        this.running = running;
        // Am Desktop fuehrt Esc ins Hauptmenue ohne Weg zurueck; mit Fingern braucht es Knopf und Rueckweg.
        resume = new TextButton("Weiterspielen", () -> screens.hideScreen(MainMenuScreen.SCREEN_NAME));
        resume.setVisible(false);
        TextButton menuButton = new TextButton("Men\u00fc", () -> screens.showScreen(menu));
        menuButton.setFontSize(30.0f);
        menuButton.setPreferredSize(BAR_WIDTH, BAR_HEIGHT);
        quick.getBarBox().addChild(menuButton);
        items = List.of(resume, menu.getStartButton(), menu.getContinueButton(), menu.getLoadButton(),
                menu.getGalleryButton(), menu.getMusicRoomButton(), menu.getEndingsButton(),
                menu.getAchievementsButton(), menu.getPreferencesButton(), menu.getControlsButton(),
                menu.getAboutButton(), menu.getQuitButton());
        for (TextButton button : items) {
            button.setFontSize(48.0f);
            button.setPreferredSize(WIDTH, HEIGHT);
        }
        column = menu.getStartButton().getParent();
        UiNode panel = column.getParent();
        Fixed layout = (Fixed) panel.getParent();
        UiNode banner = layout.getChildren().get(0);

        float panelHeight = 3 * HEIGHT + 2 * ARROW_HEIGHT + 4 * GAP + 60.0f;
        float panelWidth = WIDTH + 60.0f;
        float left = (width - panelWidth) / 2;
        float bannerHeight = 190.0f;
        float top = Math.max(20.0f, (height - bannerHeight - GAP - panelHeight) / 2);
        layout.clearChildren();
        layout.addChildAt(banner, left, top, panelWidth, bannerHeight);
        layout.addChildAt(panel, left, top + bannerHeight + GAP, panelWidth, panelHeight);
        show(0);
        enlarge(quick);
    }

    /**
     * Knoepfe fuer die begehbare 3D-Welt: dort steht keine Schnellleiste, und eine Tastatur gibt es nicht. Oben
     * rechts Menue und Speichern ({@code $ quick_menu = false} blendet sie aus), unten rechts Kamera und, wenn
     * etwas in Reichweite ist, Aktion.
     */
    void addStageControls(GameRuntimeCoordinator coordinator) {
        this.game = coordinator;
        ScreenManager screens = coordinator.getScreenManager();
        Fixed root = new Fixed();
        float right = width - STAGE_BUTTON - 30.0f;
        root.addChildAt(menuKey, right, 30.0f, STAGE_BUTTON, 100.0f);
        root.addChildAt(saveKey, right - STAGE_BUTTON - GAP, 30.0f, STAGE_BUTTON, 100.0f);
        root.addChildAt(cameraKey, right, height - 370.0f, STAGE_BUTTON, 120.0f);
        root.addChildAt(actionKey, right, height - 220.0f, STAGE_BUTTON, 180.0f);
        stageScreen.setRoot(root);
        stageScreen.setVisible(false);
        screens.registerScreen(stageScreen);
    }

    /** Mit Controller verschwinden die Knoepfe der 3D-Welt. */
    void hideStageControls() {
        stageScreen.setVisible(false);
    }

    private void updateStageControls(boolean bar, boolean pad) {
        // Mit Controller sind die Knoepfe nur im Weg.
        boolean shown = game.stageWalking() && !pad;
        stageScreen.setVisible(shown);
        if (shown) {
            menuKey.setVisible(bar);
            saveKey.setVisible(bar);
            actionKey.setVisible(!game.getSession().getRuntime().getStage3dSimulation().target().isEmpty());
        }
    }

    private TextButton stageButton(String label, Runnable action) {
        TextButton button = new TextButton(label, action);
        button.setFontSize(34.0f);
        return button;
    }

    /** Nach jedem Oeffnen beginnt das Startmenue wieder auf der ersten Seite. */
    void update(boolean pad) {
        // Dieselben vJava-Schalter wie am Desktop: untere Leiste an, Zweitleiste im Dialogkasten aus.
        boolean bar = state.getBoolean("quick_menu", true);
        quick.getBarBox().setVisible(bar);
        if (barShown == null || barShown != bar) {
            barShown = bar;
            placeTextbox(bar);
        }
        if (textboxRow != null) {
            textboxRow.setVisible(state.getBoolean("textbox_quick_menu", false));
        }
        if (menu.isVisible() && !shown) {
            resume.setVisible(running.getAsBoolean());
            show(0);
        }
        shown = menu.isVisible();
        updateStageControls(bar, pad);
    }

    /** Ob das Menue ueber einem laufenden Spiel liegt. */
    boolean resumable() {
        return menu.isVisible() && resume.isVisible();
    }

    /** Die Zeile mit dem Knopf {@code label}; die Zweitleiste des Dialogkastens hat keinen eigenen Getter. */
    private static UiNode find(UiNode node, String label) {
        for (UiNode child : node.getChildren()) {
            if (child instanceof TextButton button && label.equals(button.getText())) {
                return node;
            }
            UiNode row = find(child, label);
            if (row != null) {
                return row;
            }
        }
        return null;
    }

    /** Die grosse Leiste darf den Dialog nicht verdecken: die Textbox rueckt ueber sie. */
    private void placeTextbox(boolean bar) {
        float top = height - AdvDialogueScreen.PANEL_H - (bar ? 130.0f : 40.0f);
        // applyOrientation setzt nur fuer PORTRAIT ein frei gewaehltes Rechteck, deshalb auch im Querformat.
        dialogue.applyOrientation(ScreenOrientation.PORTRAIT,
                new PortraitLayout(new Rect2f(0, 0, 1, 1), new Rect2f(AdvDialogueScreen.PANEL_X, top,
                        AdvDialogueScreen.PANEL_W, AdvDialogueScreen.PANEL_H)));
    }

    private void show(int newPage) {
        List<TextButton> visible = new ArrayList<>();
        for (TextButton button : items) {
            if (button.isVisible()) {
                visible.add(button);
            }
        }
        int pages = Math.max(1, (visible.size() + PER_PAGE - 1) / PER_PAGE);
        page = Math.max(0, Math.min(newPage, pages - 1));
        column.clearChildren();
        if (page > 0) {
            column.addChild(up);
        }
        for (int i = page * PER_PAGE; i < Math.min(visible.size(), (page + 1) * PER_PAGE); i++) {
            column.addChild(visible.get(i));
        }
        if (page < pages - 1) {
            column.addChild(down);
        }
        ((de.swfdtf.ui.VBox) column).setSpacing(GAP);
    }

    private TextButton arrow(String label, int step) {
        TextButton button = new TextButton(label, () -> show(page + step));
        button.setFontSize(56.0f);
        button.setPreferredSize(WIDTH, ARROW_HEIGHT);
        return button;
    }

    private static void enlarge(QuickMenuScreen quick) {
        for (TextButton button : List.of(quick.getBackButton(), quick.getHistoryButton(), quick.getSkipButton(),
                quick.getSkipChoiceButton(), quick.getAutoButton(), quick.getSaveButton(),
                quick.getQuickSaveButton(), quick.getQuickLoadButton(), quick.getPrefsButton())) {
            button.setFontSize(30.0f);
            button.setPreferredSize(BAR_WIDTH, BAR_HEIGHT);
        }
    }
}
