package de.swfdtf.ui;

import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.state.PersistentAccess;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Consumer;

/**
 * Sticker-Auswahl für Chat- und Handy-Screens ({@code #1999}): Kategorien und zuletzt Benutzte; Pfeiltasten wählen im
 * Raster, Enter fügt ein, Tab wechselt die Kategorie. Eingefügt wird der animierte Text-Tag des Stickers. Im Skript
 * öffnet ihn die Screen-Aktion {@code StickerPicker("variable")}.
 */
public final class InlineStickerPickerPopup extends Screen {

    /** Name in der Screen-Registry. */
    public static final String SCREEN_NAME = "sticker_picker";
    /** Kategorie der zuletzt Benutzten. */
    public static final String RECENT = "Zuletzt";
    /** Spalten im Raster. */
    public static final int COLUMNS = 4;

    private static final String RECENT_KEY = "__stickers_recent";
    private static final int RECENT_MAX = 8;

    private final ScreenManager screens;
    private final PersistentAccess store;
    private final Map<String, List<String>> categories = new LinkedHashMap<>();
    private final HBox tabs = new HBox();
    private final Grid grid = new Grid(COLUMNS, 3);
    private Consumer<String> target = s -> { };
    private String category = "";
    private int selected;

    /**
     * Erzeugt die Auswahl mit den eingebauten Stickern.
     *
     * @param screens Screen-Stack
     * @param store   Profilspeicher für „Zuletzt“
     */
    public InlineStickerPickerPopup(ScreenManager screens, PersistentAccess store) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL + 90, true);
        this.screens = Objects.requireNonNull(screens, "screens");
        this.store = Objects.requireNonNull(store, "store");
        categories.put("Gefühle", List.of("{wave}:){/wave}", "{shake}:({/shake}", "{wave}:D{/wave}",
                "{shake}>:({/shake}", "{wave};){/wave}", "{wave}<3{/wave}", "{shake}:O{/shake}",
                "{wave}^_^{/wave}"));
        categories.put("Zeichen", List.of("{wave}♥{/wave}", "{wave}★{/wave}", "{shake}!{/shake}",
                "{wave}♪{/wave}", "{shake}?!{/shake}", "{wave}…{/wave}"));
        tabs.setSpacing(10.0f);
        grid.setSpacing(10.0f, 10.0f);
        VBox box = new VBox();
        box.setSpacing(12.0f);
        box.addChild(tabs);
        box.addChild(grid);
        grid.setPreferredSize(600.0f, 260.0f);
        tabs.setPreferredSize(600.0f, 40.0f);
        Frame card = new Frame();
        UiMediaSupport.styleModalCard(card);
        card.addChild(box);
        Fixed root = new Fixed();
        root.addChildAt(card, 640.0f, 420.0f, 660.0f, 380.0f);
        setRoot(root);
        addKeyBinding(GLFW.GLFW_KEY_LEFT, () -> move(-1));
        addKeyBinding(GLFW.GLFW_KEY_RIGHT, () -> move(1));
        addKeyBinding(GLFW.GLFW_KEY_UP, () -> move(-COLUMNS));
        addKeyBinding(GLFW.GLFW_KEY_DOWN, () -> move(COLUMNS));
        addKeyBinding(GLFW.GLFW_KEY_ENTER, this::pick);
        addKeyBinding(GLFW.GLFW_KEY_TAB, this::nextCategory);
        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, () -> screens.hideScreen(SCREEN_NAME));
        setVisible(false);
    }

    /**
     * Öffnet die Auswahl.
     *
     * @param onPick Empfänger des Sticker-Tags
     */
    public void open(Consumer<String> onPick) {
        this.target = Objects.requireNonNull(onPick, "onPick");
        category = recent().isEmpty() ? categories.keySet().iterator().next() : RECENT;
        selected = 0;
        rebuild();
        screens.showScreen(this);
    }

    /**
     * Zuletzt benutzte Sticker, neuester zuerst.
     *
     * @return Tags
     */
    public List<String> recent() {
        Object stored = store.get(RECENT_KEY);
        return stored instanceof String s && !s.isEmpty() ? List.of(s.split("\n")) : List.of();
    }

    /**
     * Gezeigte Kategorie.
     *
     * @return Name
     */
    public String category() {
        return category;
    }

    /**
     * Sticker der gezeigten Kategorie.
     *
     * @return Tags
     */
    public List<String> stickers() {
        return RECENT.equals(category) ? recent() : categories.get(category);
    }

    /**
     * Gewählte Rasterposition.
     *
     * @return Index
     */
    public int selectedIndex() {
        return selected;
    }

    private void move(int delta) {
        int next = selected + delta;
        if (next >= 0 && next < stickers().size()) {
            selected = next;
            rebuild();
        }
    }

    private void nextCategory() {
        List<String> names = new ArrayList<>();
        if (!recent().isEmpty()) {
            names.add(RECENT);
        }
        names.addAll(categories.keySet());
        category = names.get((names.indexOf(category) + 1) % names.size());
        selected = 0;
        rebuild();
    }

    private void pick() {
        String sticker = stickers().get(selected);
        List<String> recent = new ArrayList<>(recent());
        recent.remove(sticker);
        recent.add(0, sticker);
        store.set(RECENT_KEY, String.join("\n", recent.subList(0, Math.min(RECENT_MAX, recent.size()))));
        screens.hideScreenImmediate(SCREEN_NAME);
        target.accept(sticker);
    }

    private void rebuild() {
        tabs.clearChildren();
        List<String> names = new ArrayList<>(categories.keySet());
        if (!recent().isEmpty()) {
            names.add(0, RECENT);
        }
        for (String name : names) {
            TextButton tab = UiMediaSupport.createActionButton(name, 150.0f, 36.0f, () -> {
                category = name;
                selected = 0;
                rebuild();
            });
            tab.setSelected(name.equals(category));
            tabs.addChild(tab);
        }
        grid.clearChildren();
        List<String> stickers = stickers();
        for (int i = 0; i < stickers.size(); i++) {
            grid.addChild(new Cell(i, stickers.get(i)));
        }
    }

    private final class Cell extends Frame {
        private final int index;

        private Cell(int index, String sticker) {
            this.index = index;
            TextWidget text = new TextWidget(sticker);
            text.setFontSize(30.0f).setColorHex(ThemePalette.TEXT_PRIMARY);
            setPadding(16.0f);
            setBackgroundColorHex(ThemePalette.ELEVATED).setCornerRadius(8.0f);
            setBorderColorHex(index == selected ? ThemePalette.ACTIVE_SELECTED : ThemePalette.BORDER);
            setBorderThickness(index == selected ? 3.0f : 1.0f);
            addChild(text);
        }

        @Override
        protected boolean onMouseDown(float lx, float ly, int button) {
            selected = index;
            pick();
            return true;
        }
    }
}
