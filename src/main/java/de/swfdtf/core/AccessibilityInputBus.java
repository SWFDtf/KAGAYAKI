package de.swfdtf.core;

import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Barrierefreiheits-Input-SPI ({@code #2427}): entkoppelt physische Eingabequellen ({@link VirtualActionSource})
 * vom Kern-{@link InputManager}.
 *
 * <p>Quellen liefern nur abstrakte {@link VirtualAction}s. Der Bus übersetzt sie pro Frame ({@link #pump}) in die
 * Eingaben, die Menüs und Spielszenen bereits verstehen — ein virtuelles Gamepad im Slot
 * {@link #virtualGamepadSlot()} (D-Pad, A/B, linker Stick) sowie die Standardtasten für Weiter, Menü und Interaktion.
 * Dadurch funktionieren alle bestehenden Screens, die {@code GamepadNavigationRouter}-Navigation und die
 * WASD-Arena ohne Sonderpfade. Mehrere Quellen dürfen dieselbe Aktion gleichzeitig halten (Copilot); sie bleibt
 * gedrückt, bis alle losgelassen haben.</p>
 *
 * <p>Einbindung: als Dienst {@code EngineAPI.registerService(AccessibilityInputBus.class, bus)} registrieren;
 * {@link EngineApplication#stepOnce(double)} ruft {@link #pump(InputManager)} nach dem Geräte-Polling auf.</p>
 */
public final class AccessibilityInputBus {

    /** Standard-Slot des virtuellen Gamepads (letzter GLFW-Joystick-Slot). */
    public static final int DEFAULT_VIRTUAL_GAMEPAD_SLOT = InputManager.MAX_JOYSTICKS - 1;

    /** Abstrakte Aktionen, auf die sich alle Standard-Menüs und Arena-Szenen bedienen lassen. */
    public enum VirtualAction {
        /** Fokus nach oben (D-Pad hoch). */
        NAV_UP,
        /** Fokus nach unten (D-Pad runter). */
        NAV_DOWN,
        /** Fokus nach links (D-Pad links). */
        NAV_LEFT,
        /** Fokus nach rechts (D-Pad rechts). */
        NAV_RIGHT,
        /** Bestätigen (Gamepad A). */
        CONFIRM,
        /** Abbrechen/Zurück (Gamepad B). */
        CANCEL,
        /** Dialog fortsetzen (Leertaste). */
        ADVANCE,
        /** Hauptmenü öffnen bzw. Modal schließen (Escape). */
        MENU,
        /** Interagieren (E). */
        INTERACT,
        /** Bewegung hoch (linker Stick). */
        MOVE_UP,
        /** Bewegung runter (linker Stick). */
        MOVE_DOWN,
        /** Bewegung links (linker Stick). */
        MOVE_LEFT,
        /** Bewegung rechts (linker Stick). */
        MOVE_RIGHT
    }

    /** Phase einer virtuellen Aktion. */
    public enum Phase {
        /** Drücken und halten. */
        PRESS,
        /** Loslassen. */
        RELEASE,
        /** Drücken in diesem Frame, Loslassen beim nächsten {@link #pump}. */
        TAP
    }

    /**
     * Protokolliertes Ereignis.
     *
     * @param frame    Bus-Frame
     * @param sourceId Quelle ({@code "direct"} bei {@link #publish})
     * @param action   Aktion
     * @param phase    Phase
     */
    public record Event(long frame, String sourceId, VirtualAction action, Phase phase) {
    }

    private record Pending(String sourceId, VirtualAction action, Phase phase) {
    }

    private static final int HISTORY_LIMIT = 4096;

    private final int virtualGamepadSlot;
    private final List<VirtualActionSource> sources = new ArrayList<>();
    private final List<Pending> queue = new ArrayList<>();
    private final Map<VirtualAction, Integer> holdCounts = new EnumMap<>(VirtualAction.class);
    private final List<VirtualAction> pendingTapReleases = new ArrayList<>();
    private final List<Event> history = new ArrayList<>();
    private final boolean[] padButtons = new boolean[InputManager.GAMEPAD_BUTTON_COUNT];
    private final float[] padAxes = new float[InputManager.GAMEPAD_AXIS_COUNT];
    private boolean padConnected;
    private InputFairnessGuard fairnessGuard;
    private long frame;
    private long totalEvents;

    /** Erzeugt einen Bus mit {@link #DEFAULT_VIRTUAL_GAMEPAD_SLOT}. */
    public AccessibilityInputBus() {
        this(DEFAULT_VIRTUAL_GAMEPAD_SLOT);
    }

    /**
     * Erzeugt einen Bus.
     *
     * @param virtualGamepadSlot Joystick-Slot des virtuellen Gamepads
     */
    public AccessibilityInputBus(int virtualGamepadSlot) {
        if (virtualGamepadSlot < 0 || virtualGamepadSlot >= InputManager.MAX_JOYSTICKS) {
            throw new IllegalArgumentException("Ungültiger Gamepad-Slot: " + virtualGamepadSlot);
        }
        this.virtualGamepadSlot = virtualGamepadSlot;
    }

    /**
     * Registriert eine Quelle (IDs müssen eindeutig sein).
     *
     * @param source Quelle
     * @return dieser Bus
     */
    public synchronized AccessibilityInputBus register(VirtualActionSource source) {
        Objects.requireNonNull(source, "source");
        if (fairnessGuard != null && !fairnessGuard.allows(source)) {
            throw new IllegalStateException("Im Turniermodus gesperrt: " + source.id());
        }
        for (VirtualActionSource s : sources) {
            if (s.id().equals(source.id())) {
                throw new IllegalArgumentException("Quelle bereits registriert: " + source.id());
            }
        }
        sources.add(source);
        return this;
    }

    /**
     * Setzt den Turnier-Regelsatz ({@code #2510}); bereits angemeldete verbotene Quellen werden entfernt.
     *
     * @param guard Regelsatz oder {@code null} für den normalen Betrieb
     */
    public synchronized void setFairnessGuard(InputFairnessGuard guard) {
        this.fairnessGuard = guard;
        if (guard != null) {
            sources.removeIf(source -> !guard.allows(source));
        }
    }

    /**
     * Entfernt eine Quelle.
     *
     * @param sourceId ID
     * @return {@code true}, wenn entfernt
     */
    public synchronized boolean unregister(String sourceId) {
        return sources.removeIf(s -> s.id().equals(sourceId));
    }

    /**
     * Registrierte Quellen.
     *
     * @return unveränderliche Liste
     */
    public synchronized List<VirtualActionSource> sources() {
        return List.copyOf(sources);
    }

    /**
     * Speist eine Aktion direkt ein (wirksam beim nächsten {@link #pump}).
     *
     * @param action Aktion
     * @param phase  Phase
     */
    public synchronized void publish(VirtualAction action, Phase phase) {
        queue.add(new Pending("direct", Objects.requireNonNull(action), Objects.requireNonNull(phase)));
    }

    /**
     * Ein Frame: löst Taps des Vorframes, fragt alle Quellen ab und überträgt die Ereignisse in den
     * {@link InputManager}. Muss nach {@link InputManager#beginFrame()} und dem Geräte-Polling laufen.
     *
     * @param input Ziel
     */
    public synchronized void pump(InputManager input) {
        Objects.requireNonNull(input, "input");
        for (VirtualAction a : pendingTapReleases) {
            release(input, a);
        }
        pendingTapReleases.clear();
        for (VirtualActionSource s : sources) {
            s.poll(frame, (action, phase) -> queue.add(new Pending(s.id(), action, phase)));
        }
        for (Pending p : queue) {
            switch (p.phase()) {
                case PRESS -> press(input, p.action());
                case RELEASE -> release(input, p.action());
                case TAP -> {
                    press(input, p.action());
                    pendingTapReleases.add(p.action());
                }
            }
            if (history.size() == HISTORY_LIMIT) {
                history.remove(0);
            }
            history.add(new Event(frame, p.sourceId(), p.action(), p.phase()));
            totalEvents++;
        }
        queue.clear();
        if (padConnected) {
            input.setVirtualGamepadSlot(virtualGamepadSlot, true);
            input.updateGamepadState(virtualGamepadSlot, true, padButtons, padAxes);
        }
        frame++;
    }

    /**
     * Lässt alle gehaltenen Aktionen los (z. B. beim Entfernen des Busses oder Fokusverlust).
     *
     * @param input Ziel
     */
    public synchronized void releaseAll(InputManager input) {
        for (VirtualAction a : VirtualAction.values()) {
            while (holdCount(a) > 0) {
                release(input, a);
            }
        }
        pendingTapReleases.clear();
        if (padConnected) {
            input.updateGamepadState(virtualGamepadSlot, true, padButtons, padAxes);
        }
    }

    /**
     * Ob eine Aktion aktuell gehalten wird.
     *
     * @param action Aktion
     * @return {@code true}, wenn mindestens eine Quelle sie hält
     */
    public synchronized boolean isHeld(VirtualAction action) {
        return holdCount(action) > 0;
    }

    /**
     * Die letzten (max. 4096) übertragenen Ereignisse.
     *
     * @return unveränderliche Kopie
     */
    public synchronized List<Event> history() {
        return Collections.unmodifiableList(new ArrayList<>(history));
    }

    /**
     * Gesamtzahl übertragener Ereignisse.
     *
     * @return Anzahl
     */
    public synchronized long totalEvents() {
        return totalEvents;
    }

    /**
     * Slot des virtuellen Gamepads.
     *
     * @return Slot
     */
    public int virtualGamepadSlot() {
        return virtualGamepadSlot;
    }

    /**
     * Aktuelle Bus-Frame-Nummer.
     *
     * @return Frame
     */
    public synchronized long frame() {
        return frame;
    }

    private int holdCount(VirtualAction a) {
        return holdCounts.getOrDefault(a, 0);
    }

    private void press(InputManager input, VirtualAction a) {
        int n = holdCount(a);
        holdCounts.put(a, n + 1);
        if (n == 0) {
            apply(input, a, true);
        }
    }

    private void release(InputManager input, VirtualAction a) {
        int n = holdCount(a);
        if (n == 0) {
            return;
        }
        holdCounts.put(a, n - 1);
        if (n == 1) {
            apply(input, a, false);
        }
    }

    private void apply(InputManager input, VirtualAction a, boolean down) {
        switch (a) {
            case NAV_UP -> pad(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_UP, down);
            case NAV_DOWN -> pad(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN, down);
            case NAV_LEFT -> pad(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_LEFT, down);
            case NAV_RIGHT -> pad(GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT, down);
            case CONFIRM -> pad(GLFW.GLFW_GAMEPAD_BUTTON_A, down);
            case CANCEL -> pad(GLFW.GLFW_GAMEPAD_BUTTON_B, down);
            case ADVANCE -> key(input, GLFW.GLFW_KEY_SPACE, down);
            case MENU -> key(input, GLFW.GLFW_KEY_ESCAPE, down);
            case INTERACT -> key(input, GLFW.GLFW_KEY_E, down);
            case MOVE_UP, MOVE_DOWN -> stick(GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y, VirtualAction.MOVE_DOWN,
                    VirtualAction.MOVE_UP);
            case MOVE_LEFT, MOVE_RIGHT -> stick(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X, VirtualAction.MOVE_RIGHT,
                    VirtualAction.MOVE_LEFT);
        }
    }

    private void pad(int button, boolean down) {
        padConnected = true;
        padButtons[button] = down;
    }

    private void stick(int axis, VirtualAction positive, VirtualAction negative) {
        padConnected = true;
        padAxes[axis] = (holdCount(positive) > 0 ? 1.0f : 0.0f) - (holdCount(negative) > 0 ? 1.0f : 0.0f);
    }

    private static void key(InputManager input, int key, boolean down) {
        input.onKey(key, 0, down ? GLFW.GLFW_PRESS : GLFW.GLFW_RELEASE, 0);
    }
}
