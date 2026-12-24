package io.github.swfdtf.iosprobe;

import de.swfdtf.core.PortraitLayout;
import de.swfdtf.core.ScreenOrientation;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.AdvDialogueScreen;
import de.swfdtf.ui.Fixed;
import de.swfdtf.ui.Frame;
import de.swfdtf.ui.MainMenuScreen;
import de.swfdtf.ui.QuickMenuScreen;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.ThemePalette;
import de.swfdtf.ui.UiNode;
import de.swfdtf.ui.VBox;

import java.util.ArrayList;
import java.util.List;

/**
 * Fingergerechte Anordnung der Desktop-Widgets: Inhalte, Beschriftungen und Aktionen bleiben die der Engine.
 * Das Hauptmenue zeigt je Seite drei grosse Knoepfe mit Pfeilen zum Blaettern.
 */
final class MobileLayout {

    private static final int PER_PAGE = 3;
    private static final float BUTTON_HEIGHT = 140.0f;
    private static final float SPACING = 18.0f;

    private final List<TextButton> entries = new ArrayList<>();
    private final VBox column = new VBox();
    private final TextButton up = arrow("▲", -1);
    private final TextButton down = arrow("▼", 1);
    private final TextButton resume;
    private int page;

    MobileLayout(MainMenuScreen menu, int width, int height, Runnable resumeGame) {
        resume = button("Weiterspielen", resumeGame);
        collect(menu.getRoot(), entries);
        for (TextButton entry : entries) {
            entry.setFontSize(52.0f);
        }
        float buttonWidth = Math.min(900.0f, width - 80.0f);
        for (TextButton button : entries) {
            button.setPreferredSize(buttonWidth, BUTTON_HEIGHT);
        }
        up.setPreferredSize(buttonWidth, BUTTON_HEIGHT);
        down.setPreferredSize(buttonWidth, BUTTON_HEIGHT);
        resume.setPreferredSize(buttonWidth, BUTTON_HEIGHT);
        column.setSpacing(SPACING);
        column.setFillWidth(true);

        Frame root = new Frame();
        root.setBackgroundColorHex(ThemePalette.CANVAS_BG);
        Fixed layout = new Fixed();
        float left = (width - buttonWidth) / 2;
        float columnHeight = 5 * BUTTON_HEIGHT + 4 * SPACING;
        float top = Math.max(120.0f, (height - columnHeight + 100.0f) / 2);
        layout.addChildAt(menu.getTitleBanner(), left, Math.max(16.0f, top - 90.0f), buttonWidth, 70.0f);
        layout.addChildAt(column, left, top, buttonWidth, columnHeight);
        root.addChild(layout);
        show();
        menu.setRoot(root);
    }

    /** Vergroessert die untere Schnellleiste auf Fingermass und haengt den Menue-Knopf an. */
    static void enlarge(QuickMenuScreen quickMenu, Runnable openMenu) {
        List<TextButton> buttons = new ArrayList<>();
        collect(quickMenu.getRoot(), buttons);
        TextButton menu = button("Menü", openMenu);
        buttons.get(0).getParent().addChild(menu);
        buttons.add(menu);
        for (TextButton button : buttons) {
            button.setFontSize(28.0f);
            button.setPreferredSize(166.0f, 112.0f);
        }
    }

    /** Solange ein Spiel laeuft, steht "Weiterspielen" zuerst im Hauptmenue. */
    void running(boolean running) {
        if (running != entries.contains(resume)) {
            if (running) {
                entries.add(0, resume);
            } else {
                entries.remove(resume);
            }
            page = 0;
            show();
        }
    }

    /** Hebt die Textbox ueber die grosse Leiste. */
    static void liftTextbox(AdvDialogueScreen adv) {
        Rect2f box = new Rect2f(AdvDialogueScreen.PANEL_X, AdvDialogueScreen.PANEL_Y - 80.0f,
                AdvDialogueScreen.PANEL_W, AdvDialogueScreen.PANEL_H);
        // Nur diese Methode setzt die Textbox frei; "Hochformat" heisst hier lediglich: an diese Stelle.
        adv.applyOrientation(ScreenOrientation.PORTRAIT, new PortraitLayout(box, box));
    }

    /** Beim naechsten Oeffnen wieder Seite 1. */
    void reset() {
        if (page != 0) {
            page = 0;
            show();
        }
    }

    private static void collect(UiNode node, List<TextButton> into) {
        if (node instanceof TextButton button) {
            into.add(button);
        }
        for (UiNode child : node.getChildren()) {
            collect(child, into);
        }
    }

    private TextButton arrow(String label, int direction) {
        return button(label, () -> {
            page += direction;
            show();
        });
    }

    private static TextButton button(String label, Runnable action) {
        TextButton button = new TextButton(label, action);
        button.setFontSize(52.0f);
        button.setBackgroundColorHex(ThemePalette.ELEVATED);
        button.setBorderColorHex(ThemePalette.BORDER);
        button.setBorderThickness(1.0f);
        button.setCornerRadius(6.0f);
        return button;
    }

    private void show() {
        column.clearChildren();
        if (page > 0) {
            column.addChild(up);
        }
        int end = Math.min(entries.size(), (page + 1) * PER_PAGE);
        for (TextButton entry : entries.subList(page * PER_PAGE, end)) {
            column.addChild(entry);
        }
        if (end < entries.size()) {
            column.addChild(down);
        }
    }
}
