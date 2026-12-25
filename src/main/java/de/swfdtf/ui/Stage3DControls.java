package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.core.KeybindingRemapper;
import de.swfdtf.graphics.SceneGraph;
import de.swfdtf.graphics.SceneLayer;
import de.swfdtf.graphics.SceneNode;
import de.swfdtf.graphics.stage3d.Stage3DInput;
import de.swfdtf.graphics.stage3d.Stage3DSimulation;
import de.swfdtf.parser.ScriptRuntime;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/**
 * Bildet Tastatur, Gamepad und Maus auf die Begeh-Eingaben der 3D-Buehne ab, entscheidet Lauf- oder
 * Menuemodus, faengt die Maus und zeichnet Fadenkreuz, Stick und Debug-Anzeige. Eingaben werden am Bildende
 * gelesen (dann steht fest, ob die Oberflaeche den Klick genommen hat) und wirken im naechsten Bild.
 */
final class Stage3DControls {

    private static final String STICK_TAG = "stage3d_stick";
    private static final String CROSSHAIR_TAG = "stage3d_crosshair";
    private static final float LOOK_DEGREES_PER_SECOND = 150;
    private static final float LOOK_DEGREES_PER_PIXEL = 0.12f;

    private Stage3DInput pending = Stage3DInput.NONE;
    private boolean pointerDown;
    private boolean keysArmed;
    private boolean padArmed;
    private boolean confirmTaken;
    private boolean menuMode;
    private boolean inDialogue;
    private boolean walking;
    private boolean crosshair;
    private boolean l3WasDown;
    private boolean bWasDown;
    private boolean aWasDown;
    private boolean xWasDown;
    private boolean clickWasDown;
    private final List<Stage3DInput.Pointer> fingers = new ArrayList<>();
    private boolean interactRequested;
    private final Screen debugScreen = new Screen("stage3d_debug", SceneLayer.Z_TOAST - 5, false);
    private final TextWidget debugText = UiMediaSupport.createMutedText("", 18.0f);

    Stage3DControls() {
        Fixed root = new Fixed();
        root.setPadding(16.0f, 48.0f);
        root.addChild(debugText);
        debugScreen.setRoot(root);
        debugScreen.setVisible(false);
    }

    Screen debugScreen() {
        return debugScreen;
    }

    /**
     * Uebergibt die gelesenen Eingaben vor {@code update}, entscheidet Lauf- oder Menuemodus und faengt die Maus.
     * Merkt, wem die Tasten zu Bildbeginn gehoeren: ein Druck, der gerade ein Menue schliesst oder den Dialog
     * weiterblaettert, interagiert nicht zugleich.
     *
     * @param menuOpen ein modaler Screen oder das Hauptmenue ist offen
     * @param mainMenu das Hauptmenue ist offen
     */
    void apply(ScriptRuntime runtime, InputManager input, ScreenManager screens, boolean menuOpen,
               boolean mainMenu) {
        Stage3DSimulation sim = runtime.getStage3dSimulation();
        boolean active = runtime.getStage3d().active();
        ScriptRuntime.Status status = runtime.getStatus();
        boolean asking = status == ScriptRuntime.Status.WAITING_MENU || status == ScriptRuntime.Status.WAITING_INPUT;
        // Stick und Steuerkreuz gehoeren der stehenden Buehne, auch in Dialogzeilen vor und nach dem Erkunden.
        boolean world = active && status != ScriptRuntime.Status.ENDED;
        boolean playable = world && !sim.debug() && !asking;
        // Eigene Flanken: ein Bild kann null oder mehrere Updates haben.
        boolean l3 = input != null && input.isGamepadButtonDown(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_THUMB);
        boolean b = input != null && input.isGamepadButtonDown(GLFW.GLFW_GAMEPAD_BUTTON_B);
        if (!world || mainMenu || input == null || !input.isGamepadConnected()) {
            menuMode = false;
        } else if (!menuOpen) {
            if (l3 && !l3WasDown && playable) {
                menuMode = !menuMode;
            } else if (b && !bWasDown) {
                menuMode = false;
            }
        }
        l3WasDown = l3;
        bWasDown = b;
        walking = playable && !menuOpen && !menuMode;
        // Die Maus wird nur beim Laufen gefangen.
        boolean lock = walking && sim.exploring() && sim.settings().mouseLock();
        if (input != null) {
            input.setCursorCaptured(lock);
        }
        crosshair = lock && input != null
                && (input.isCursorCaptured() || input.isGamepadConnected());
        screens.setStageNavigation(active, walking, menuMode);
        keysArmed = !menuOpen && !menuMode && capturesKeys(runtime);
        inDialogue = status == ScriptRuntime.Status.WAITING_DIALOGUE;
        padArmed = keysArmed && !asking && !inDialogue;
        runtime.setStage3dInput(menuOpen || menuMode ? Stage3DInput.NONE : pending, menuOpen || menuMode);
        pending = Stage3DInput.NONE;
    }

    /** Ein Finger der Plattform (ids ab 1; 0 ist die Maus), in logischen Koordinaten. */
    void touch(Stage3DInput.Pointer pointer) {
        fingers.add(pointer);
    }

    /** Vergisst alle Finger, ohne dass das als Antippen zaehlt (Abbruch durch das System). */
    void releaseTouches(ScriptRuntime runtime) {
        fingers.clear();
        runtime.getStage3dSimulation().releasePointers();
    }

    /** Ein @Draw-Zeichner hat A bzw. Leertaste genommen: kein Interagieren und Springen damit. */
    void setConfirmTaken(boolean taken) {
        confirmTaken = taken;
    }

    /** Interagieren ueber einen Bildschirmknopf, wirkt wie {@code E}. */
    void requestInteract() {
        interactRequested = true;
    }

    /** Ob Stick und Steuerkreuz gerade der Buehne gehoeren (ab dem letzten {@code apply}). */
    boolean walking() {
        return walking;
    }

    /** Ob der Menuemodus offen ist. */
    boolean menuMode() {
        return menuMode;
    }

    /** Ob WASD und Maus gerade der Buehne gehoeren (Kurzbefehle wie S, A, D schweigen dann). */
    boolean capturesKeys(ScriptRuntime runtime) {
        Stage3DSimulation sim = runtime.getStage3dSimulation();
        if (!runtime.getStage3d().active()) {
            return false;
        }
        return sim.debug() || sim.exploring() && (sim.settings().together()
                || runtime.getStatus() == ScriptRuntime.Status.EXPLORING);
    }

    /**
     * Liest die Eingaben des Bildes.
     *
     * @param pointerTaken die Oberflaeche hat den Mausdruck verarbeitet
     * @return {@code true}, wenn ein Klick der gefangenen Maus den Dialog weiterblaettern soll
     */
    boolean read(ScriptRuntime runtime, InputManager input, KeybindingRemapper keys, double dt, boolean menuOpen,
              boolean pointerTaken, float viewWidth, float viewHeight) {
        boolean a = input != null && input.isGamepadButtonDown(GLFW.GLFW_GAMEPAD_BUTTON_A);
        boolean west = input != null && input.isGamepadButtonDown(GLFW.GLFW_GAMEPAD_BUTTON_X);
        boolean click = input != null && input.isMouseButtonDown(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        boolean padPressed = a && !aWasDown || west && !xWasDown;
        boolean clicked = click && !clickWasDown;
        aWasDown = a;
        xWasDown = west;
        clickWasDown = click;
        // Bei flow = together bleibt die Maus im Dialog gefangen, der Klick blaettert weiter.
        boolean advance = clicked && inDialogue && !menuOpen && input != null && input.isCursorCaptured();
        if (menuOpen || menuMode || input == null || !capturesKeys(runtime)) {
            pointerDown = false;
            fingers.clear();
            interactRequested = false;
            pending = Stage3DInput.NONE;
            if (input != null) {
                input.consumeLookDelta();
            }
            return advance;
        }
        boolean captured = input.isCursorCaptured();
        // Dieselben Belegungen wie bei den 2D-Figuren.
        float forward = axis(keys.isActionDown("Up", input) || input.isKeyDown(GLFW.GLFW_KEY_UP),
                keys.isActionDown("Down", input) || input.isKeyDown(GLFW.GLFW_KEY_S))
                - input.getGamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y)
                + axis(input.isGamepadButtonDown(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_UP),
                input.isGamepadButtonDown(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN));
        float right = axis(keys.isActionDown("Right", input) || input.isKeyDown(GLFW.GLFW_KEY_RIGHT),
                keys.isActionDown("Left", input) || input.isKeyDown(GLFW.GLFW_KEY_A))
                + input.getGamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X)
                + axis(input.isGamepadButtonDown(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT),
                input.isGamepadButtonDown(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_LEFT));
        float turn = (float) (LOOK_DEGREES_PER_SECOND * dt);
        float yaw = -input.getGamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X) * turn;
        float pitch = -input.getGamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y) * turn;
        double[] mouse = input.consumeLookDelta();
        yaw -= (float) mouse[0] * LOOK_DEGREES_PER_PIXEL;
        pitch -= (float) mouse[1] * LOOK_DEGREES_PER_PIXEL;
        int interactKey = keys.getKeyCode("Interact").orElse(GLFW.GLFW_KEY_E);
        boolean requested = interactRequested;
        interactRequested = false;
        boolean interact = keysArmed && (requested || input.wasKeyJustPressed(interactKey))
                || padArmed && (padPressed && !confirmTaken || captured && clicked);
        float x = (float) input.getLogicalMouseX();
        float y = (float) input.getLogicalMouseY();
        List<Stage3DInput.Pointer> pointers = new ArrayList<>(2 + fingers.size());
        int cameraKey = keys.getKeyCode("Camera").orElse(GLFW.GLFW_KEY_T);
        if (keysArmed && input.wasKeyJustPressed(cameraKey)) {
            runtime.getStage3dSimulation().toggleCamera();
        }
        boolean jump = padArmed && !confirmTaken && input.wasKeyJustPressed(GLFW.GLFW_KEY_SPACE);
        boolean down = input.isMouseButtonDown(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        boolean pressed = input.wasMouseButtonJustPressed(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        if (captured) {
            // Kein Zeiger zum Ziehen oder Antippen: der Klick wirkt unter dem Fadenkreuz.
            pointerDown = false;
        } else {
            if (!pointerDown && pressed && !pointerTaken) {
                pointers.add(new Stage3DInput.Pointer(0, Stage3DInput.Phase.DOWN, x, y));
                pointerDown = true;
            } else if (pointerDown && down) {
                pointers.add(new Stage3DInput.Pointer(0, Stage3DInput.Phase.MOVE, x, y));
            }
            if (pointerDown && !down) {
                pointers.add(new Stage3DInput.Pointer(0, Stage3DInput.Phase.UP, x, y));
                pointerDown = false;
            }
        }
        pointers.addAll(fingers);
        fingers.clear();
        pending = new Stage3DInput(clamp(forward), clamp(right),
                axis(input.isKeyDown(GLFW.GLFW_KEY_E),
                input.isKeyDown(GLFW.GLFW_KEY_Q)), yaw, pitch, interact, pointers, viewWidth,
                viewHeight, input.isShiftDown(), jump);
        return advance;
    }

    /** Fadenkreuz, Stick und Koordinaten anzeigen. */
    void draw(ScriptRuntime runtime, SceneGraph graph, float viewWidth, float viewHeight) {
        Stage3DSimulation sim = runtime.getStage3dSimulation();
        boolean debug = sim.debug() && runtime.getStage3d().active();
        debugScreen.setVisible(debug);
        if (debug) {
            debugText.setText(sim.debugText() + "\nF4 Ende   C kopieren");
        }
        if (graph == null) {
            return;
        }
        graph.removeByTag(SceneGraph.LAYER_INSPECTOR, STICK_TAG);
        graph.removeByTag(SceneGraph.LAYER_INSPECTOR, CROSSHAIR_TAG);
        if (crosshair) {
            float cx = viewWidth / 2;
            float cy = viewHeight / 2;
            graph.addNode(SceneGraph.LAYER_INSPECTOR, bar("stage3d_crosshair:h", cx, cy, 22, 2));
            graph.addNode(SceneGraph.LAYER_INSPECTOR, bar("stage3d_crosshair:v", cx, cy, 2, 22));
        }
        float[] stick = sim.stick();
        if (stick.length == 4) {
            graph.addNode(SceneGraph.LAYER_INSPECTOR, square("stage3d_stick:base", stick[0], stick[1], 96, 0.25f));
            graph.addNode(SceneGraph.LAYER_INSPECTOR, square("stage3d_stick:knob", stick[2], stick[3], 40, 0.6f));
        }
    }

    private static SceneNode square(String name, float x, float y, float size, float alpha) {
        SceneNode node = new SceneNode(name, STICK_TAG);
        node.getTransform().setXpos(x - size / 2).setYpos(y - size / 2);
        node.setSize(size, size);
        node.setFillColorRgba(new float[] {1, 1, 1, alpha});
        return node;
    }

    private static SceneNode bar(String name, float x, float y, float width, float height) {
        SceneNode node = new SceneNode(name, CROSSHAIR_TAG);
        node.getTransform().setXpos(x - width / 2).setYpos(y - height / 2);
        node.setSize(width, height);
        node.setFillColorRgba(new float[] {1, 1, 1, 0.85f});
        return node;
    }

    private static float axis(boolean positive, boolean negative) {
        return (positive ? 1 : 0) - (negative ? 1 : 0);
    }

    private static float clamp(float value) {
        return Math.max(-1, Math.min(1, value));
    }
}
