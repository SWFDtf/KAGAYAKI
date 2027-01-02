package de.swfdtf.core;

import org.lwjgl.glfw.GLFW;

import java.util.Objects;
import java.util.function.IntPredicate;

/**
 * Nicht überschreibbarer Akkord Select+Start+L1+R1: drei Sekunden halten setzt den Messestand zurück
 * ({@code #2560}). Direkt am Gerätezustand lesen, damit kein Modal ihn verschlucken kann.
 */
public final class KioskResetCombo {

    private static final int[] BUTTONS = {GLFW.GLFW_GAMEPAD_BUTTON_BACK, GLFW.GLFW_GAMEPAD_BUTTON_START,
        GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER, GLFW.GLFW_GAMEPAD_BUTTON_RIGHT_BUMPER};

    private final EngineEventBus bus;
    private final boolean kioskMode;
    private final HoldToTrigger hold = new HoldToTrigger(3000L);

    /**
     * Erstellt den Akkord.
     *
     * @param bus       Ziel für {@link KioskResetEvent}
     * @param kioskMode nur dann wirksam
     */
    public KioskResetCombo(EngineEventBus bus, boolean kioskMode) {
        this.bus = Objects.requireNonNull(bus, "bus");
        this.kioskMode = kioskMode;
    }

    /**
     * Einmal je Frame aufrufen.
     *
     * @param buttonDown Zustand der Gamepad-Tasten, z. B. {@code input::isGamepadButtonDown}
     * @param timeMs     monotone Zeit
     */
    public void update(IntPredicate buttonDown, long timeMs) {
        boolean all = kioskMode && java.util.Arrays.stream(BUTTONS).allMatch(buttonDown);
        if (hold.update(all, timeMs)) {
            bus.publish(new KioskResetEvent());
        }
    }
}
