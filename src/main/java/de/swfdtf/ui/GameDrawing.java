package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.core.KeybindingRemapper;
import de.swfdtf.math.Rect2f;
import de.swfdtf.parser.GameDrawList;
import de.swfdtf.parser.ScriptRuntime;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * Laesst die {@code @Draw}-Methoden im Spiel-Takt zeichnen, bevor Kurzbefehle und Oberflaeche dieselbe Eingabe
 * lesen, und merkt sich, welche Tasten ein Zeichner genommen hat (solange sie gehalten werden).
 */
final class GameDrawing {

    private static final String SCREEN_NAME = "_game_draw";

    private final ScreenManager screens;
    private final KeybindingRemapper keys;
    private final Screen overlay = new Screen(SCREEN_NAME, de.swfdtf.graphics.SceneLayer.Z_SCREENS + 50, false)
            .keepUnscaled();
    private final GameDrawWidget surface = new GameDrawWidget("");
    private final Set<String> taken = new HashSet<>();
    private final Set<String> downBefore = new HashSet<>();
    private Set<Integer> consumedKeys = Set.of();
    private boolean buttonBefore;
    private boolean clickStarted;

    GameDrawing(ScreenManager screens, KeybindingRemapper keys) {
        this.screens = screens;
        this.keys = keys;
        overlay.setRoot(surface);
        overlay.setVisible(false);
    }

    /** Ob in diesem Bild die linke Maustaste (oder ein Finger) neu gedrueckt wurde. */
    boolean clickStarted() {
        return clickStarted;
    }

    /** GLFW-Tasten, die gerade einem Zeichner gehoeren. */
    Set<Integer> consumedKeys() {
        return consumedKeys;
    }

    /** Aktionen, die gerade einem Zeichner gehoeren (auch fuer das Gamepad). */
    Set<String> consumedActions() {
        return taken;
    }

    /**
     * Zeichnet ein Bild.
     *
     * @param playing ob gespielt wird (nicht Hauptmenue, nicht zu Ende)
     */
    void update(ScriptRuntime runtime, InputManager input, boolean playing, float width, float height) {
        boolean button = input != null && !input.isCursorCaptured() && input.isMouseButtonDown(0);
        clickStarted = button && !buttonBefore;
        buttonBefore = button;
        Map<String, List<Integer>> bindings = bindings();
        Set<String> down = new HashSet<>();
        if (input != null) {
            bindings.forEach((action, codes) -> {
                if (codes.stream().anyMatch(input::isKeyDown) || padDown(input, action)) {
                    down.add(action);
                }
            });
        }
        Set<String> pressed = new HashSet<>(down);
        pressed.removeAll(downBefore);
        downBefore.clear();
        downBefore.addAll(down);
        taken.retainAll(down);

        List<ScriptRuntime.Drawer> drawers = runtime.hasGameCode() ? runtime.gameDrawers() : List.of();
        boolean overlaid = playing && !screens.isModalActive() && drawers.stream().anyMatch(d -> d.name().isEmpty());
        if (overlaid && !overlay.isVisible()) {
            screens.showScreen(overlay);
        } else if (!overlaid && overlay.isVisible()) {
            screens.hideScreenImmediate(SCREEN_NAME);
        }
        if (!drawers.isEmpty() && playing) {
            List<Screen> eligible = screens.getInputEligibleScreensTopDown();
            for (Screen screen : screens.getVisibleScreensSorted()) {
                List<GameDrawWidget> widgets = new ArrayList<>();
                collect(screen.getRoot(), widgets);
                for (GameDrawWidget widget : widgets) {
                    run(runtime, widget, screen == overlay ? new Rect2f(0, 0, width, height) : widget.getBounds(),
                            input != null && eligible.contains(screen) ? input : null, pressed);
                }
            }
        } else {
            forget(screens.getVisibleScreensSorted());
        }
        Set<Integer> codes = new HashSet<>();
        taken.forEach(action -> codes.addAll(bindings.get(action)));
        consumedKeys = codes;
    }

    private void run(ScriptRuntime runtime, GameDrawWidget widget, Rect2f area, InputManager input,
                     Set<String> pressed) {
        // Vor dem ersten Layout ist die Flaeche noch unbekannt.
        if (area.width() <= 0 || area.height() <= 0) {
            return;
        }
        GameDrawList.Input frame = GameDrawList.Input.NONE;
        if (input != null) {
            double x = input.getLogicalMouseX() - area.x();
            double y = input.getLogicalMouseY() - area.y();
            boolean inside = x >= 0 && y >= 0 && x < area.width() && y < area.height();
            frame = new GameDrawList.Input(x, y, clickStarted && inside, pressed);
        }
        GameDrawList list = new GameDrawList(area.width(), area.height(), frame);
        runtime.drawGame(widget.name(), list);
        widget.show(list, runtime.getSceneController()::imagePath);
        taken.addAll(list.usedActions());
    }

    private void forget(List<Screen> visible) {
        for (Screen screen : visible) {
            List<GameDrawWidget> widgets = new ArrayList<>();
            collect(screen.getRoot(), widgets);
            widgets.forEach(widget -> widget.show(null, java.util.function.UnaryOperator.identity()));
        }
    }

    private static void collect(UiNode node, List<GameDrawWidget> found) {
        if (node == null || !node.isVisible()) {
            return;
        }
        if (node instanceof GameDrawWidget widget) {
            found.add(widget);
        }
        node.getChildren().forEach(child -> collect(child, found));
    }

    private Map<String, List<Integer>> bindings() {
        Map<String, List<Integer>> map = new LinkedHashMap<>();
        map.put("left", List.of(GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_A));
        map.put("right", List.of(GLFW.GLFW_KEY_RIGHT, keys.getKeyCode("Right").orElse(GLFW.GLFW_KEY_D)));
        map.put("up", List.of(GLFW.GLFW_KEY_UP, keys.getKeyCode("Up").orElse(GLFW.GLFW_KEY_W)));
        map.put("down", List.of(GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_S));
        map.put("confirm", List.of(keys.getKeyCode("Advance").orElse(GLFW.GLFW_KEY_SPACE), GLFW.GLFW_KEY_ENTER,
                GLFW.GLFW_KEY_KP_ENTER));
        map.put("cancel", List.of(GLFW.GLFW_KEY_ESCAPE));
        return map;
    }

    private static boolean padDown(InputManager input, String action) {
        return switch (action) {
            case "left" -> input.isGamepadButtonDown(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_LEFT)
                    || input.getGamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X) < -0.5f;
            case "right" -> input.isGamepadButtonDown(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT)
                    || input.getGamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X) > 0.5f;
            case "up" -> input.isGamepadButtonDown(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_UP)
                    || input.getGamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y) < -0.5f;
            case "down" -> input.isGamepadButtonDown(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN)
                    || input.getGamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y) > 0.5f;
            case "confirm" -> input.isGamepadButtonDown(GLFW.GLFW_GAMEPAD_BUTTON_A);
            default -> input.isGamepadButtonDown(GLFW.GLFW_GAMEPAD_BUTTON_B);
        };
    }
}
