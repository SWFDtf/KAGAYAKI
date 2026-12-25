package io.github.swfdtf.iosprobe;

import de.swfdtf.core.PortraitLayout;
import de.swfdtf.core.ScreenOrientation;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.TextTagParser;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.ScriptSession;
import de.swfdtf.ui.AdvDialogueScreen;
import de.swfdtf.ui.ChoiceMenuScreen;
import de.swfdtf.ui.Fixed;
import de.swfdtf.ui.Frame;
import de.swfdtf.ui.MainMenuScreen;
import de.swfdtf.ui.NvlDialogueScreen;
import de.swfdtf.ui.QuickMenuScreen;
import de.swfdtf.ui.Screen;
import de.swfdtf.ui.ScreenManager;
import de.swfdtf.ui.TextButton;
import de.swfdtf.ui.TextWidget;
import de.swfdtf.ui.ThemePalette;
import de.swfdtf.ui.UiNode;
import de.swfdtf.ui.UiStage;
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
    // Groesser passen fuenf Zeilen samt Titel nicht in 1080.
    private static final float MAX_BUTTON_HEIGHT = 160.0f;
    private static final float BAR_WIDTH = 166.0f;
    private static final float BAR_HEIGHT = 112.0f;
    // 1920 abzueglich der Raender des NVL-Screens (2 x 240 und 2 x 20).
    private static final float NVL_TEXT_WIDTH = 1400.0f;
    private static final float SPACING = 18.0f;
    private static final float STAGE_BUTTON = 220.0f;

    private final List<TextButton> entries = new ArrayList<>();
    private final VBox column = new VBox();
    private final TextButton up = arrow("▲", -1);
    private final TextButton down = arrow("▼", 1);
    private final TextButton resume;
    private int page;
    private final float width;
    private final float height;
    private final Screen stageScreen = new Screen("mobile_stage3d", SceneLayer.Z_SCREENS + 60, false);
    private UiStage stage;
    private ScriptSession session;
    private TextButton menuKey;
    private TextButton saveKey;
    private TextButton actionKey;

    MobileLayout(MainMenuScreen menu, int width, int height, Runnable resumeGame) {
        this.width = width;
        this.height = height;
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
        float columnHeight = 5 * MAX_BUTTON_HEIGHT + 4 * SPACING;
        float top = Math.max(120.0f, (height - columnHeight + 100.0f) / 2);
        layout.addChildAt(menu.getTitleBanner(), left, Math.max(16.0f, top - 90.0f), buttonWidth, 70.0f);
        layout.addChildAt(column, left, top, buttonWidth, columnHeight);
        root.addChild(layout);
        show();
        menu.setRoot(root);
    }

    /**
     * Knoepfe fuer die begehbare 3D-Welt wie in der Android-App: oben rechts Menue und Speichern
     * ({@code $ quick_menu = false} blendet sie aus), unten rechts Kamera und, wenn etwas in Reichweite ist, Aktion.
     */
    void addStageControls(ScreenManager screens, UiStage walk, QuickMenuScreen quickMenu, ScriptSession game,
            Runnable openMenu) {
        stage = walk;
        session = game;
        menuKey = stageButton("Menü", openMenu);
        saveKey = stageButton("Speichern", () -> quickMenu.getSaveButton().click());
        actionKey = stageButton("Aktion [E]", walk::interact);
        TextButton cameraKey = stageButton("Kamera",
                () -> game.getRuntime().getStage3dSimulation().toggleCamera());
        Fixed root = new Fixed();
        float right = width - STAGE_BUTTON - 30.0f;
        root.addChildAt(menuKey, right, 30.0f, STAGE_BUTTON, 100.0f);
        root.addChildAt(saveKey, right - STAGE_BUTTON - 20.0f, 30.0f, STAGE_BUTTON, 100.0f);
        root.addChildAt(cameraKey, right, height - 370.0f, STAGE_BUTTON, 120.0f);
        root.addChildAt(actionKey, right, height - 220.0f, STAGE_BUTTON, 180.0f);
        stageScreen.setRoot(root);
        stageScreen.setVisible(false);
        screens.registerScreen(stageScreen);
    }

    /** Je Bild: Knoepfe nur beim Laufen. */
    void updateStageControls(boolean playing, boolean bar) {
        boolean shown = playing && stage.walking();
        stageScreen.setVisible(shown);
        if (shown) {
            menuKey.setVisible(bar);
            saveKey.setVisible(bar);
            actionKey.setVisible(!session.getRuntime().getStage3dSimulation().target().isEmpty());
        }
    }

    /** {@return ob der Menue-Knopf der 3D-Welt steht (dann braucht es den des Hosts nicht)} */
    boolean stageMenuKey() {
        return stageScreen.isVisible() && menuKey.isVisible();
    }

    private static TextButton stageButton(String label, Runnable action) {
        TextButton button = button(label, action);
        button.setFontSize(34.0f);
        return button;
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
            button.setPreferredSize(BAR_WIDTH, BAR_HEIGHT);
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

    /**
     * Passt Knopfhoehen und Textbox an "UI Text Scale" an; kleiner als fingergross wird nichts. Die Textbox liegt
     * immer ueber der Leiste.
     */
    static void scale(MobileLayout menu, QuickMenuScreen quickMenu, AdvDialogueScreen adv, float textScale) {
        float grow = Math.max(1.0f, textScale);
        List<TextButton> entries = new ArrayList<>(menu.entries);
        entries.add(menu.resume);
        entries.add(menu.up);
        entries.add(menu.down);
        for (TextButton button : entries) {
            button.setPreferredSize(button.getPreferredWidth(), Math.min(BUTTON_HEIGHT * grow, MAX_BUTTON_HEIGHT));
        }
        float barHeight = BAR_HEIGHT * Math.min(grow, 1.4f);
        List<TextButton> bar = new ArrayList<>();
        collect(quickMenu.getRoot(), bar);
        for (TextButton button : bar) {
            button.setPreferredSize(BAR_WIDTH, barHeight);
        }
        float boxBottom = AdvDialogueScreen.PANEL_Y + AdvDialogueScreen.PANEL_H - 80.0f - (barHeight - BAR_HEIGHT);
        float boxHeight = AdvDialogueScreen.PANEL_H * grow;
        Rect2f box = new Rect2f(AdvDialogueScreen.PANEL_X, boxBottom - boxHeight, AdvDialogueScreen.PANEL_W, boxHeight);
        // Nur diese Methode setzt die Textbox frei; "Hochformat" heisst hier lediglich: an diese Stelle.
        adv.applyOrientation(ScreenOrientation.PORTRAIT, new PortraitLayout(box, box));
    }

    /** Die Auswahlknoepfe entstehen je Menue neu und werden deshalb nach jedem Abgleich angepasst. */
    static void scaleChoices(ChoiceMenuScreen choice, float textScale) {
        List<TextButton> buttons = new ArrayList<>();
        collect(choice.getRoot(), buttons);
        float height = 54.0f * Math.clamp(textScale, 1.0f, 1.4f);
        for (TextButton button : buttons) {
            button.setPreferredSize(button.getPreferredWidth(), height);
        }
    }

    /**
     * Gibt NVL-Absaetzen Platz fuer ihren Umbruch: ohne Schriftmessung sind sie am Desktop-Widget nur eine Zeile
     * hoch. Die Zeilenzahl ist aus der Zeichenzahl geschaetzt (eher zu grosszuegig).
     *
     * @return ob sich eine Hoehe geaendert hat (dann ans Ende blaettern)
     */
    static boolean wrapNvl(NvlDialogueScreen nvl, float textScale) {
        boolean changed = false;
        for (UiNode child : nvl.getParagraphContainer().getChildren()) {
            if (child instanceof TextWidget entry) {
                float size = entry.getFontSize() * textScale;
                int chars = TextTagParser.parse(entry.getText()).plainText().length();
                double lines = Math.max(1.0, Math.ceil(chars * size * 0.52 / NVL_TEXT_WIDTH));
                float height = (float) lines * size * 1.3f;
                if (entry.getPreferredHeight() != height) {
                    entry.setPreferredSize(entry.getPreferredWidth(), height);
                    changed = true;
                }
            }
        }
        return changed;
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
