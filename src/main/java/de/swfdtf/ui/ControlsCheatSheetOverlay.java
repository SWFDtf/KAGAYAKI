package de.swfdtf.ui;

import de.swfdtf.core.InputActionContext;
import de.swfdtf.core.InputActionStack;
import de.swfdtf.core.KeybindingRemapper;
import de.swfdtf.graphics.SceneLayer;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;

/**
 * Steuerungs-Spickzettel ({@code #1977}): ein Tastatur- und ein Controller-Diagramm mit den aktuellen Belegungen.
 * Ändert sich eine Belegung, wird das Diagramm im nächsten Update neu aufgebaut. Kappen heißen
 * {@code kb-<GLFW-Code>} bzw. {@code pad-<Knopf>}.
 */
public final class ControlsCheatSheetOverlay extends Screen {

    /** Screen-Name. */
    public static final String SCREEN_NAME = "controls_cheat_sheet";

    private static final int[][] KEY_ROWS = {
        {GLFW.GLFW_KEY_ESCAPE, GLFW.GLFW_KEY_F1, GLFW.GLFW_KEY_F2, GLFW.GLFW_KEY_F3, GLFW.GLFW_KEY_F4,
            GLFW.GLFW_KEY_F5, GLFW.GLFW_KEY_F6, GLFW.GLFW_KEY_F7, GLFW.GLFW_KEY_F8, GLFW.GLFW_KEY_F9,
            GLFW.GLFW_KEY_F10, GLFW.GLFW_KEY_F11, GLFW.GLFW_KEY_F12, GLFW.GLFW_KEY_PAGE_UP},
        {GLFW.GLFW_KEY_1, GLFW.GLFW_KEY_2, GLFW.GLFW_KEY_3, GLFW.GLFW_KEY_4, GLFW.GLFW_KEY_5, GLFW.GLFW_KEY_6,
            GLFW.GLFW_KEY_7, GLFW.GLFW_KEY_8, GLFW.GLFW_KEY_9, GLFW.GLFW_KEY_0, GLFW.GLFW_KEY_BACKSPACE,
            GLFW.GLFW_KEY_PAGE_DOWN},
        {GLFW.GLFW_KEY_TAB, GLFW.GLFW_KEY_Q, GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_E, GLFW.GLFW_KEY_R, GLFW.GLFW_KEY_T,
            GLFW.GLFW_KEY_Y, GLFW.GLFW_KEY_U, GLFW.GLFW_KEY_I, GLFW.GLFW_KEY_O, GLFW.GLFW_KEY_P},
        {GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_F, GLFW.GLFW_KEY_G, GLFW.GLFW_KEY_H,
            GLFW.GLFW_KEY_J, GLFW.GLFW_KEY_K, GLFW.GLFW_KEY_L, GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_UP},
        {GLFW.GLFW_KEY_LEFT_SHIFT, GLFW.GLFW_KEY_Z, GLFW.GLFW_KEY_X, GLFW.GLFW_KEY_C, GLFW.GLFW_KEY_V,
            GLFW.GLFW_KEY_B, GLFW.GLFW_KEY_N, GLFW.GLFW_KEY_M, GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_DOWN,
            GLFW.GLFW_KEY_RIGHT},
        {GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_KEY_LEFT_ALT, GLFW.GLFW_KEY_SPACE, GLFW.GLFW_KEY_RIGHT_ALT,
            GLFW.GLFW_KEY_RIGHT_CONTROL}};

    /** Lage der Knöpfe im Controller-Bild: Knopf, x, y. */
    private static final int[][] PAD_LAYOUT = {
        {GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER, 60, 0}, {GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER, 1260, 0},
        {GLFW.GLFW_GAMEPAD_BUTTON_BACK, 520, 70}, {GLFW.GLFW_GAMEPAD_BUTTON_START, 800, 70},
        {GLFW.GLFW_GAMEPAD_BUTTON_LEFT_THUMB, 280, 150}, {GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_THUMB, 800, 150},
        {GLFW.GLFW_GAMEPAD_BUTTON_DPAD_UP, 60, 90}, {GLFW.GLFW_GAMEPAD_BUTTON_DPAD_LEFT, 0, 150},
        {GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT, 140, 210}, {GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN, 60, 270},
        {GLFW.GLFW_GAMEPAD_BUTTON_Y, 1260, 90}, {GLFW.GLFW_GAMEPAD_BUTTON_X, 1120, 150},
        {GLFW.GLFW_GAMEPAD_BUTTON_B, 1400, 150}, {GLFW.GLFW_GAMEPAD_BUTTON_A, 1260, 210}};

    private final KeybindingRemapper keys;
    private final InputActionStack pad;
    private final ActionGlyphResolver glyphs;
    private String signature = "";

    /**
     * Erzeugt das Overlay.
     *
     * @param keys    Tastaturbelegung
     * @param pad     Controller-Belegung
     * @param glyphs  liefert die Gerätefamilie für die Beschriftung
     * @param screens Screen-Stapel
     */
    public ControlsCheatSheetOverlay(KeybindingRemapper keys, InputActionStack pad, ActionGlyphResolver glyphs,
                                     ScreenManager screens) {
        super(SCREEN_NAME, SceneLayer.Z_MODAL, true);
        this.keys = Objects.requireNonNull(keys, "keys");
        this.pad = Objects.requireNonNull(pad, "pad");
        this.glyphs = Objects.requireNonNull(glyphs, "glyphs");
        addKeyBinding(GLFW.GLFW_KEY_ESCAPE, () -> screens.hideScreen(SCREEN_NAME));
        refresh();
        setVisible(false);
    }

    @Override
    public void onShow() {
        refresh();
    }

    @Override
    public void update(double dt) {
        refresh();
        super.update(dt);
    }

    /** Baut die Diagramme neu auf, wenn sich Belegungen oder Gerät geändert haben. */
    public void refresh() {
        Map<Integer, String> keyboard = new TreeMap<>();
        keys.snapshotBindings().forEach((action, key) -> keyboard.merge(key, action, (a, b) -> a + ", " + b));
        Map<Integer, String> buttons = new LinkedHashMap<>();
        Set<String> resolved = new HashSet<>();
        for (InputActionContext context : pad.effectiveContexts()) {
            context.bindings().forEach((action, controls) -> {
                // Wie beim Auslösen: der oberste Kontext, der die Aktion nennt, gewinnt.
                if (!resolved.add(action)) {
                    return;
                }
                for (String control : controls) {
                    if (control.startsWith("pad:")) {
                        buttons.merge(Integer.parseInt(control.substring(4)), action,
                                (a, b) -> a.contains(b) ? a : a + ", " + b);
                    }
                }
            });
        }
        ActionGlyphResolver.DeviceFamily family = glyphs.activeDevice().isGamepad()
                ? glyphs.activeDevice() : ActionGlyphResolver.DeviceFamily.XBOX;
        String next = keyboard + "|" + buttons + "|" + family;
        if (next.equals(signature)) {
            return;
        }
        signature = next;

        Fixed root = new Fixed();
        root.setBackgroundColorHex(ThemePalette.CANVAS_BG);
        root.addChildAt(UiMediaSupport.createTitleText("Tastatur", 28.0f), 100.0f, 40.0f, 600.0f, 40.0f);
        List<Integer> shown = new ArrayList<>();
        for (int row = 0; row < KEY_ROWS.length; row++) {
            float x = 100.0f;
            for (int key : KEY_ROWS[row]) {
                float width = key == GLFW.GLFW_KEY_SPACE ? 560.0f : 116.0f;
                root.addChildAt(cap("kb-" + key, ControlsScreen.formatKeyName(key), keyboard.get(key)),
                        x, 90.0f + row * 80.0f, width, 74.0f);
                shown.add(key);
                x += width + 6.0f;
            }
        }
        // Belegte Tasten außerhalb des Bilds stehen darunter.
        float x = 100.0f;
        for (Map.Entry<Integer, String> extra : keyboard.entrySet()) {
            if (!shown.contains(extra.getKey())) {
                root.addChildAt(cap("kb-" + extra.getKey(), ControlsScreen.formatKeyName(extra.getKey()),
                        extra.getValue()), x, 570.0f, 180.0f, 60.0f);
                x += 188.0f;
            }
        }
        root.addChildAt(UiMediaSupport.createTitleText("Controller", 28.0f), 100.0f, 650.0f, 600.0f, 40.0f);
        for (int[] spot : PAD_LAYOUT) {
            String label = ActionGlyphResolver.glyphFor("pad", InputActionStack.gamepadButton(spot[0]), family)
                    .map(ActionGlyphResolver.Glyph::label).orElse(Integer.toString(spot[0]));
            root.addChildAt(cap("pad-" + spot[0], label, buttons.get(spot[0])),
                    220.0f + spot[1], 700.0f + spot[2], 130.0f, 56.0f);
        }
        setRoot(root);
    }

    private static UiNode cap(String id, String key, String actions) {
        TextButton cap = UiMediaSupport.createActionButton(actions == null ? key : key + "\n" + actions,
                116.0f, 74.0f, () -> { });
        cap.setSelected(actions != null);
        cap.setFocusable(false);
        cap.setId(id);
        return cap;
    }
}
