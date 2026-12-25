package io.github.swfdtf.androidprobe;

import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.MotionEvent;

import de.swfdtf.core.InputManager;

import org.lwjgl.glfw.GLFW;

import java.util.ArrayDeque;
import java.util.Queue;

/**
 * Android-Controller als GLFW-Gamepad im Slot 0 des {@link InputManager}. Ereignisse kommen aus dem UI-Thread und
 * werden im GL-Thread je Bild angewendet: Achsen sofort, je Knopf hoechstens ein Wechsel, damit ein kurzer Druck
 * nicht zwischen zwei Bildern verloren geht.
 */
final class AndroidGamepad {

    // Reihenfolge und Werte wie GLFW_GAMEPAD_BUTTON_*: A B X Y LB RB BACK START GUIDE L3 R3, Kreuz O R U L.
    private static final int[] KEYS = {
        KeyEvent.KEYCODE_BUTTON_A, KeyEvent.KEYCODE_BUTTON_B, KeyEvent.KEYCODE_BUTTON_X,
        KeyEvent.KEYCODE_BUTTON_Y, KeyEvent.KEYCODE_BUTTON_L1, KeyEvent.KEYCODE_BUTTON_R1,
        KeyEvent.KEYCODE_BUTTON_SELECT, KeyEvent.KEYCODE_BUTTON_START, KeyEvent.KEYCODE_BUTTON_MODE,
        KeyEvent.KEYCODE_BUTTON_THUMBL, KeyEvent.KEYCODE_BUTTON_THUMBR, KeyEvent.KEYCODE_DPAD_UP,
        KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_DPAD_DOWN, KeyEvent.KEYCODE_DPAD_LEFT
    };
    private static final int DPAD_UP = 11;
    private static final int DPAD_RIGHT = 12;
    private static final int DPAD_DOWN = 13;
    private static final int DPAD_LEFT = 14;

    private final Queue<int[]> edges = new ArrayDeque<>();
    private final boolean[] buttons = new boolean[KEYS.length];
    /** Linker Stick x/y, rechter x/y, Trigger von -1 (los) bis 1. */
    private float[] axes = {0, 0, 0, 0, -1, -1};
    private boolean connected;
    private int hatX;
    private int hatY;
    private int device = -1;

    static boolean isPad(InputDevice device, int source) {
        return (source & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
                || (source & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK
                || device != null && (device.getSources() & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD;
    }

    static int button(int keyCode) {
        for (int i = 0; i < KEYS.length; i++) {
            if (KEYS[i] == keyCode) {
                return i;
            }
        }
        return -1;
    }

    /** GL-Thread: ein Knopf wurde gedrueckt oder losgelassen. */
    void key(int button, boolean down, int deviceId, String name) {
        connect(deviceId, name);
        edges.add(new int[] {button, down ? 1 : 0});
    }

    /** GL-Thread: Achsen und Hutschalter einer Bewegung. */
    void motion(float[] values, float x, float y, int deviceId, String name) {
        connect(deviceId, name);
        axes = values;
        hat(hatX, Math.round(x), DPAD_LEFT, DPAD_RIGHT);
        hat(hatY, Math.round(y), DPAD_UP, DPAD_DOWN);
        hatX = Math.round(x);
        hatY = Math.round(y);
    }

    /** UI-Thread: Werte sofort auslesen, das Ereignis wird wiederverwendet. */
    static float[] axes(MotionEvent e) {
        float left = Math.max(e.getAxisValue(MotionEvent.AXIS_LTRIGGER), e.getAxisValue(MotionEvent.AXIS_BRAKE));
        float right = Math.max(e.getAxisValue(MotionEvent.AXIS_RTRIGGER), e.getAxisValue(MotionEvent.AXIS_GAS));
        return new float[] {e.getAxisValue(MotionEvent.AXIS_X), e.getAxisValue(MotionEvent.AXIS_Y),
            e.getAxisValue(MotionEvent.AXIS_Z), e.getAxisValue(MotionEvent.AXIS_RZ), left * 2 - 1, right * 2 - 1};
    }

    /** GL-Thread: der Controller {@code deviceId} wurde getrennt. */
    void removed(int deviceId, InputManager input) {
        if (connected && deviceId == device) {
            connected = false;
            edges.clear();
            java.util.Arrays.fill(buttons, false);
            axes = new float[] {0, 0, 0, 0, -1, -1};
            input.updateGamepadState(0, false, null, null);
        }
    }

    /** GL-Thread, vor dem Spielschritt. */
    void apply(InputManager input) {
        if (!connected) {
            return;
        }
        int changed = 0;
        for (int[] edge = edges.peek(); edge != null && (changed & 1 << edge[0]) == 0; edge = edges.peek()) {
            buttons[edge[0]] = edge[1] == 1;
            changed |= 1 << edge[0];
            edges.remove();
        }
        input.setVirtualGamepadSlot(0, true);
        input.updateGamepadState(0, true, buttons.clone(), axes.clone());
    }

    private void connect(int deviceId, String name) {
        connected = true;
        device = deviceId;
        GLFW.setGamepadName(name);
    }

    private void hat(int before, int now, int negative, int positive) {
        if (before == now) {
            return;
        }
        if (before != 0) {
            edges.add(new int[] {before < 0 ? negative : positive, 0});
        }
        if (now != 0) {
            edges.add(new int[] {now < 0 ? negative : positive, 1});
        }
    }
}
