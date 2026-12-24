package io.github.swfdtf.androidprobe;

import de.swfdtf.state.StateStore;
import de.swfdtf.ui.AdvDialogueScreen;
import de.swfdtf.ui.FlexBox;
import de.swfdtf.ui.Fixed;
import de.swfdtf.ui.HBox;
import de.swfdtf.ui.MainMenuScreen;
import de.swfdtf.ui.QuickMenuScreen;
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

    private final MainMenuScreen menu;
    private final QuickMenuScreen quick;
    private final UiNode textboxRow;
    private final StateStore state;
    private final List<TextButton> items;
    private final UiNode column;
    private final TextButton up = arrow("\u25B2", -1);
    private final TextButton down = arrow("\u25BC", 1);
    private int page;
    private boolean shown;

    MobileLayout(MainMenuScreen menu, ScreenManager screens, AdvDialogueScreen dialogue, StateStore state, float width,
            float height) {
        QuickMenuScreen quick = (QuickMenuScreen) screens.getScreen(QuickMenuScreen.SCREEN_NAME);
        this.menu = menu;
        this.quick = quick;
        this.state = state;
        textboxRow = find(dialogue.getRoot(), "Rollback");
        items = List.of(menu.getStartButton(), menu.getContinueButton(), menu.getLoadButton(),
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
        enlarge(quick, height > width);
    }

    /** Nach jedem Oeffnen beginnt das Startmenue wieder auf der ersten Seite. */
    void update() {
        // Dieselben vJava-Schalter wie am Desktop: untere Leiste an, Zweitleiste im Dialogkasten aus.
        quick.getBarBox().setVisible(state.getBoolean("quick_menu", true));
        if (textboxRow != null) {
            textboxRow.setVisible(state.getBoolean("textbox_quick_menu", false));
        }
        if (menu.isVisible() && !shown) {
            show(0);
        }
        shown = menu.isVisible();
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

    /** Querformat: eine Reihe; Hochformat: zwei Reihen. */
    private static void enlarge(QuickMenuScreen quick, boolean portrait) {
        List<TextButton> buttons = List.of(quick.getBackButton(), quick.getHistoryButton(), quick.getSkipButton(),
                quick.getSkipChoiceButton(), quick.getAutoButton(), quick.getSaveButton(),
                quick.getQuickSaveButton(), quick.getQuickLoadButton(), quick.getPrefsButton());
        for (TextButton button : buttons) {
            button.setFontSize(30.0f);
            button.setPreferredSize(196.0f, 100.0f);
        }
        if (!portrait) {
            return;
        }
        FlexBox bar = quick.getBarBox();
        bar.setResponsiveRules(List.of());
        bar.clearChildren();
        bar.getStyle().direction(de.swfdtf.ui.FlexLayoutSolver.Direction.COLUMN);
        for (int start = 0; start < buttons.size(); start += 5) {
            HBox row = new HBox();
            row.setSpacing(8.0f);
            buttons.subList(start, Math.min(start + 5, buttons.size())).forEach(row::addChild);
            bar.addChild(row);
        }
    }
}
