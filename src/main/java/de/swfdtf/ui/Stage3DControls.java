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
 * Bildet Tastatur, Gamepad und Maus auf die Begeh-Eingaben der 3D-Buehne ab und zeichnet Stick und
 * Debug-Anzeige. Eingaben werden am Bildende gelesen (dann steht fest, ob die Oberflaeche den Klick genommen hat)
 * und wirken im naechsten Bild.
 */
final class Stage3DControls {

    private static final String STICK_TAG = "stage3d_stick";
    private static final float LOOK_DEGREES_PER_SECOND = 150;

    private Stage3DInput pending = Stage3DInput.NONE;
    private boolean pointerDown;
    private boolean keysArmed;
    private boolean padArmed;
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
     * Uebergibt die gelesenen Eingaben vor {@code update} und merkt, wem die Tasten zu Bildbeginn gehoeren: ein
     * Druck, der gerade ein Menue schliesst oder den Dialog weiterblaettert, interagiert nicht zugleich.
     */
    void apply(ScriptRuntime runtime, boolean menuOpen) {
        keysArmed = !menuOpen && capturesKeys(runtime);
        padArmed = keysArmed && runtime.getStatus() != ScriptRuntime.Status.WAITING_DIALOGUE;
        runtime.setStage3dInput(menuOpen ? Stage3DInput.NONE : pending, menuOpen);
        pending = Stage3DInput.NONE;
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
     */
    void read(ScriptRuntime runtime, InputManager input, KeybindingRemapper keys, double dt, boolean menuOpen,
              boolean pointerTaken, float viewWidth, float viewHeight) {
        if (menuOpen || input == null || !capturesKeys(runtime)) {
            pointerDown = false;
            pending = Stage3DInput.NONE;
            return;
        }
        // Dieselben Belegungen wie bei den 2D-Figuren.
        float forward = axis(keys.isActionDown("Up", input) || input.isKeyDown(GLFW.GLFW_KEY_UP),
                keys.isActionDown("Down", input) || input.isKeyDown(GLFW.GLFW_KEY_S))
                - input.getGamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y);
        float right = axis(keys.isActionDown("Right", input) || input.isKeyDown(GLFW.GLFW_KEY_RIGHT),
                keys.isActionDown("Left", input) || input.isKeyDown(GLFW.GLFW_KEY_A))
                + input.getGamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X);
        float turn = (float) (LOOK_DEGREES_PER_SECOND * dt);
        float yaw = -input.getGamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X) * turn;
        float pitch = -input.getGamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y) * turn;
        int interactKey = keys.getKeyCode("Interact").orElse(GLFW.GLFW_KEY_E);
        boolean interact = keysArmed && input.wasKeyJustPressed(interactKey)
                || padArmed && input.wasGamepadButtonJustPressed(GLFW.GLFW_GAMEPAD_BUTTON_A);
        float x = (float) input.getLogicalMouseX();
        float y = (float) input.getLogicalMouseY();
        List<Stage3DInput.Pointer> pointers = new ArrayList<>(2);
        int cameraKey = keys.getKeyCode("Camera").orElse(GLFW.GLFW_KEY_T);
        if (keysArmed && input.wasKeyJustPressed(cameraKey)) {
            runtime.getStage3dSimulation().toggleCamera();
        }
        boolean jump = padArmed && input.wasKeyJustPressed(GLFW.GLFW_KEY_SPACE);
        boolean down = input.isMouseButtonDown(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        boolean pressed = input.wasMouseButtonJustPressed(GLFW.GLFW_MOUSE_BUTTON_LEFT);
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
        pending = new Stage3DInput(clamp(forward), clamp(right),
                axis(input.isKeyDown(GLFW.GLFW_KEY_E),
                input.isKeyDown(GLFW.GLFW_KEY_Q)), yaw, pitch, interact, pointers, viewWidth,
                viewHeight, input.isShiftDown(), jump);
    }

    /** Stick und Koordinaten anzeigen. */
    void draw(ScriptRuntime runtime, SceneGraph graph) {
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

    private static float axis(boolean positive, boolean negative) {
        return (positive ? 1 : 0) - (negative ? 1 : 0);
    }

    private static float clamp(float value) {
        return Math.max(-1, Math.min(1, value));
    }
}
