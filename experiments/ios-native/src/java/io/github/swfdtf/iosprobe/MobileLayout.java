package io.github.swfdtf.iosprobe;

import de.swfdtf.ui.Fixed;
import de.swfdtf.ui.FlexBox;
import de.swfdtf.ui.FlexLayoutSolver;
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
    private int page;

    MobileLayout(MainMenuScreen menu, int width, int height) {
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

    /**
     * Vergroessert die untere Schnellleiste auf Fingermass. Im Hochformat stellt der Desktop sie als Spalte an den
     * rechten Rand (ueber den Dialogkasten); mobil bleibt sie unten mittig und bricht in zwei Zeilen um.
     */
    static void enlarge(QuickMenuScreen quickMenu, boolean portrait) {
        List<TextButton> buttons = new ArrayList<>();
        collect(quickMenu.getRoot(), buttons);
        for (TextButton button : buttons) {
            button.setFontSize(portrait ? 26.0f : 30.0f);
            button.setPreferredSize(portrait ? 124.0f : 180.0f, portrait ? 90.0f : 112.0f);
        }
        if (portrait && quickMenu.getRoot().getChildren().get(0) instanceof FlexBox bar) {
            bar.setResponsiveRules(List.of());
            bar.getStyle().wrap(FlexLayoutSolver.Wrap.WRAP).justifyContent(FlexLayoutSolver.Justify.CENTER);
        }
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
        TextButton button = new TextButton(label, () -> {
            page += direction;
            show();
        });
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
