package de.swfdtf.core;

import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.BitSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;

/**
 * Headless-Fuzzer ({@code #2507}): deterministische Folgen aus Tasten, Akkorden, Fokusverlust und Trennen des
 * Controllers. Nach jedem Tick wird geprüft, ob der {@link InputManager} eine Taste meldet, die nicht gehalten wird.
 */
public final class InputFuzzer {

    private static final int[] KEYS = {
        GLFW.GLFW_KEY_W, GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_SPACE,
        GLFW.GLFW_KEY_ENTER, GLFW.GLFW_KEY_ESCAPE, GLFW.GLFW_KEY_TAB, GLFW.GLFW_KEY_LEFT_SHIFT,
        GLFW.GLFW_KEY_LEFT_CONTROL, GLFW.GLFW_KEY_UP, GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_LEFT,
        GLFW.GLFW_KEY_RIGHT
    };

    /**
     * Ergebnis eines Laufs.
     *
     * @param ticks    ausgeführte Ticks
     * @param stuck    Ticks mit klemmender Taste
     * @param failures ungefangene Ausnahmen des geprüften Systems
     */
    public record Report(int ticks, List<String> stuck, List<String> failures) {
    }

    private final InputManager input;
    private final Random random;
    private final BitSet held = new BitSet();

    /**
     * Erzeugt die Instanz.
     *
     * @param input geprüfter Eingabezustand
     * @param seed  Startwert der Folge
     */
    public InputFuzzer(InputManager input, long seed) {
        this.input = Objects.requireNonNull(input, "input");
        this.random = new Random(seed);
    }

    /**
     * Liefert: Bericht; der Lauf bricht nach der ersten Ausnahme ab.
     *
     * @param ticks  Anzahl Ticks
     * @param system Aufruf des geprüften Systems in jedem Tick
     * @return Bericht; der Lauf bricht nach der ersten Ausnahme ab
     */
    public Report run(int ticks, Runnable system) {
        Objects.requireNonNull(system, "system");
        List<String> stuck = new ArrayList<>();
        List<String> failures = new ArrayList<>();
        int tick = 0;
        for (; tick < ticks; tick++) {
            try {
                input.beginFrame();
                step();
                system.run();
                input.endFrame();
            } catch (RuntimeException e) {
                failures.add("Tick " + tick + ": " + e);
                break;
            }
            for (int key : KEYS) {
                if (input.isKeyDown(key) && !held.get(key)) {
                    stuck.add("Tick " + tick + ": Taste " + key);
                }
            }
        }
        return new Report(tick, List.copyOf(stuck), List.copyOf(failures));
    }

    private void step() {
        int events = random.nextInt(4);
        for (int i = 0; i < events; i++) {
            int roll = random.nextInt(100);
            if (roll < 90) {
                int key = KEYS[random.nextInt(KEYS.length)];
                boolean down = !held.get(key);
                held.set(key, down);
                input.onKey(key, 0, down ? GLFW.GLFW_PRESS : GLFW.GLFW_RELEASE, 0);
            } else if (roll < 93) {
                input.onWindowFocus(false);
                held.clear();
                input.onWindowFocus(true);
            } else if (roll < 97) {
                input.updateGamepadState(0, false, null, null);
            } else {
                boolean[] buttons = new boolean[GLFW.GLFW_GAMEPAD_BUTTON_LAST + 1];
                float[] axes = new float[GLFW.GLFW_GAMEPAD_AXIS_LAST + 1];
                for (int b = 0; b < buttons.length; b++) {
                    buttons[b] = random.nextBoolean();
                }
                for (int a = 0; a < axes.length; a++) {
                    axes[a] = random.nextFloat() * 2.0f - 1.0f;
                }
                input.updateGamepadState(0, true, buttons, axes);
            }
        }
    }
}
