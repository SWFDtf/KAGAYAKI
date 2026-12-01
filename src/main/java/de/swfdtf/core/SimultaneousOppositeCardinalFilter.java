package de.swfdtf.core;

import org.lwjgl.glfw.GLFW;

import java.util.Objects;

/**
 * SOCD-Cleaner (Simultaneous Opposite Cardinal Directions) für Tastatur-, D-Pad- und Hitbox-Eingaben ({@code #2434}).
 *
 * <p>Bereinigt gleichzeitige entgegengesetzte Richtungseingaben ({@code Left+Right}, {@code Up+Down}) deterministisch
 * und ohne steckende Achsen nach einem der vier umschaltbaren Modi ({@link Mode}). Nach dem Loslassen einer
 * priorisierten Richtung wird eine weiterhin gehaltene Gegentaste sofort wieder aktiv.</p>
 */
@Deterministic
public final class SimultaneousOppositeCardinalFilter {

    /**
     * Bereinigungsmodus für entgegengesetzte Kardinalrichtungen.
     */
    public enum Mode {
        /** {@code Left+Right → Neutral}, {@code Up+Down → Neutral}. */
        NEUTRAL,
        /** Zuletzt gedrückte Richtung gewinnt; exakt gleichzeitiger Druck ergibt Neutral. */
        LAST_INPUT_PRIORITY,
        /** Vertikal gewinnt {@code Up} immer über {@code Down}; horizontal neutral. */
        UP_PRIORITY,
        /** Zuerst gedrückte Richtung bleibt aktiv; exakt gleichzeitiger Druck ergibt Neutral. */
        FIRST_INPUT_PRIORITY
    }

    /**
     * Eingabegerätetyp zur Einordnung bzw. Simulation von Eingabequellen.
     */
    public enum DeviceKind {
        /** Tastatur-Eingabe (z. B. WASD oder Pfeiltasten). */
        KEYBOARD,
        /** Gamepad-Steuerkreuz (D-Pad). */
        DPAD,
        /** Leverless-/Hitbox-Controller. */
        HITBOX
    }

    /**
     * Bereinigter Richtungszustand eines Frames ohne widersprüchliche Achsen.
     *
     * @param left  bereinigtes Links
     * @param right bereinigtes Rechts
     * @param down  bereinigtes Unten
     * @param up    bereinigtes Oben
     */
    public record ResolvedInput(boolean left, boolean right, boolean down, boolean up) {

        /**
         * Validiert, dass keine entgegengesetzten Richtungen gleichzeitig aktiv sind.
         *
         * @param left  Links
         * @param right Rechts
         * @param down  Unten
         * @param up    Oben
         */
        public ResolvedInput {
            if ((left && right) || (down && up)) {
                throw new IllegalArgumentException("Widersprüchliche SOCD-Ausgabe");
            }
        }

        /**
         * Horizontale Achse in {@code {-1, 0, +1}}.
         *
         * @return {@code -1} (Links), {@code 0} (Neutral) oder {@code +1} (Rechts)
         */
        public int axisX() {
            return right ? 1 : (left ? -1 : 0);
        }

        /**
         * Vertikale Achse in {@code {-1, 0, +1}}.
         *
         * @return {@code -1} (Unten), {@code 0} (Neutral) oder {@code +1} (Oben)
         */
        public int axisY() {
            return up ? 1 : (down ? -1 : 0);
        }

        /**
         * Numpad-Richtung ({@code 1..9}, neutral {@code 5}).
         *
         * @return Numpad-Richtung
         */
        public int numpadDirection() {
            return (axisY() + 1) * 3 + (axisX() + 2);
        }

        /**
         * Ob keine Richtung aktiv ist.
         *
         * @return {@code true} bei Neutralstellung
         */
        public boolean isNeutral() {
            return !left && !right && !down && !up;
        }
    }

    private Mode mode;
    private boolean rawLeft;
    private boolean rawRight;
    private boolean rawDown;
    private boolean rawUp;
    private long sequence;
    private long leftSeq;
    private long rightSeq;
    private long downSeq;
    private long upSeq;
    private ResolvedInput current = new ResolvedInput(false, false, false, false);

    /**
     * Erzeugt einen Filter mit {@link Mode#NEUTRAL}.
     */
    public SimultaneousOppositeCardinalFilter() {
        this(Mode.NEUTRAL);
    }

    /**
     * Erzeugt einen Filter mit dem angegebenen Modus.
     *
     * @param mode SOCD-Modus
     */
    public SimultaneousOppositeCardinalFilter(Mode mode) {
        this.mode = Objects.requireNonNull(mode, "mode");
    }

    /**
     * Aktueller Bereinigungsmodus.
     *
     * @return Modus
     */
    public Mode mode() {
        return mode;
    }

    /**
     * Schaltet den Bereinigungsmodus im laufenden Betrieb um und wertet den aktuellen Rohzustand sofort neu aus.
     *
     * @param mode neuer SOCD-Modus
     */
    public void setMode(Mode mode) {
        this.mode = Objects.requireNonNull(mode, "mode");
        recompute();
    }

    /**
     * Zuletzt bereinigter Richtungszustand.
     *
     * @return aktueller {@link ResolvedInput}
     */
    public ResolvedInput current() {
        return current;
    }

    /**
     * Setzt alle gehaltenen Rohzustände und Sequenznummern auf Neutral zurück.
     */
    public void reset() {
        rawLeft = false;
        rawRight = false;
        rawDown = false;
        rawUp = false;
        leftSeq = 0L;
        rightSeq = 0L;
        downSeq = 0L;
        upSeq = 0L;
        current = new ResolvedInput(false, false, false, false);
    }

    /**
     * Verarbeitet rohe Kardinal-Eingaben (z. B. Hitbox-Taster) und liefert den bereinigten Zustand.
     *
     * @param left  Links gedrückt
     * @param right Rechts gedrückt
     * @param down  Unten gedrückt
     * @param up    Oben gedrückt
     * @return bereinigter {@link ResolvedInput}
     */
    public ResolvedInput filter(boolean left, boolean right, boolean down, boolean up) {
        long tickSeq = ++sequence;
        leftSeq = updateEdgeSeq(rawLeft, left, leftSeq, tickSeq);
        rightSeq = updateEdgeSeq(rawRight, right, rightSeq, tickSeq);
        downSeq = updateEdgeSeq(rawDown, down, downSeq, tickSeq);
        upSeq = updateEdgeSeq(rawUp, up, upSeq, tickSeq);
        rawLeft = left;
        rawRight = right;
        rawDown = down;
        rawUp = up;
        return recompute();
    }

    /**
     * Liest beliebige Tastaturcodes aus einem {@link InputManager} und bereinigt sie.
     *
     * @param input    Input-Manager
     * @param leftKey  GLFW-Taste für Links
     * @param rightKey GLFW-Taste für Rechts
     * @param downKey  GLFW-Taste für Unten
     * @param upKey    GLFW-Taste für Oben
     * @return bereinigter {@link ResolvedInput}
     */
    public ResolvedInput filterKeyboard(InputManager input, int leftKey, int rightKey, int downKey, int upKey) {
        Objects.requireNonNull(input, "input");
        return filter(
                input.isKeyDown(leftKey),
                input.isKeyDown(rightKey),
                input.isKeyDown(downKey),
                input.isKeyDown(upKey));
    }

    /**
     * Liest WASD-Tasten aus einem {@link InputManager} und bereinigt sie.
     *
     * @param input Input-Manager
     * @return bereinigter {@link ResolvedInput}
     */
    public ResolvedInput filterKeyboardWasd(InputManager input) {
        return filterKeyboard(input, GLFW.GLFW_KEY_A, GLFW.GLFW_KEY_D, GLFW.GLFW_KEY_S, GLFW.GLFW_KEY_W);
    }

    /**
     * Liest Pfeiltasten aus einem {@link InputManager} und bereinigt sie.
     *
     * @param input Input-Manager
     * @return bereinigter {@link ResolvedInput}
     */
    public ResolvedInput filterKeyboardArrows(InputManager input) {
        return filterKeyboard(input, GLFW.GLFW_KEY_LEFT, GLFW.GLFW_KEY_RIGHT, GLFW.GLFW_KEY_DOWN, GLFW.GLFW_KEY_UP);
    }

    /**
     * Liest die D-Pad-Tasten eines Gamepads aus einem {@link InputManager} und bereinigt sie.
     *
     * @param input      Input-Manager
     * @param joystickId Gamepad-Slot
     * @return bereinigter {@link ResolvedInput}
     */
    public ResolvedInput filterDpad(InputManager input, int joystickId) {
        Objects.requireNonNull(input, "input");
        return filter(
                input.isGamepadButtonDown(joystickId, GLFW.GLFW_GAMEPAD_BUTTON_DPAD_LEFT),
                input.isGamepadButtonDown(joystickId, GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT),
                input.isGamepadButtonDown(joystickId, GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN),
                input.isGamepadButtonDown(joystickId, GLFW.GLFW_GAMEPAD_BUTTON_DPAD_UP));
    }

    /**
     * Bereinigt direkte Hitbox-Signale (Alias für {@link #filter(boolean, boolean, boolean, boolean)}).
     *
     * @param left  Links gedrückt
     * @param right Rechts gedrückt
     * @param down  Unten gedrückt
     * @param up    Oben gedrückt
     * @return bereinigter {@link ResolvedInput}
     */
    public ResolvedInput filterHitbox(boolean left, boolean right, boolean down, boolean up) {
        return filter(left, right, down, up);
    }

    private static long updateEdgeSeq(boolean prev, boolean now, long currentSeq, long tickSeq) {
        if (!now) {
            return 0L;
        }
        return prev ? currentSeq : tickSeq;
    }

    private ResolvedInput recompute() {
        boolean outLeft = resolveNegative(rawLeft, rawRight, leftSeq, rightSeq, false);
        boolean outRight = resolvePositive(rawLeft, rawRight, leftSeq, rightSeq, false);
        boolean outDown = resolveNegative(rawDown, rawUp, downSeq, upSeq, mode == Mode.UP_PRIORITY);
        boolean outUp = resolvePositive(rawDown, rawUp, downSeq, upSeq, mode == Mode.UP_PRIORITY);
        current = new ResolvedInput(outLeft, outRight, outDown, outUp);
        return current;
    }

    private boolean resolveNegative(boolean neg, boolean pos, long negSeq, long posSeq, boolean positiveWinsAlways) {
        if (!neg) {
            return false;
        }
        if (!pos) {
            return true;
        }
        if (positiveWinsAlways) {
            return false;
        }
        return switch (mode) {
            case NEUTRAL, UP_PRIORITY -> false;
            case LAST_INPUT_PRIORITY -> negSeq > posSeq;
            case FIRST_INPUT_PRIORITY -> negSeq < posSeq;
        };
    }

    private boolean resolvePositive(boolean neg, boolean pos, long negSeq, long posSeq, boolean positiveWinsAlways) {
        if (!pos) {
            return false;
        }
        if (!neg) {
            return true;
        }
        if (positiveWinsAlways) {
            return true;
        }
        return switch (mode) {
            case NEUTRAL, UP_PRIORITY -> false;
            case LAST_INPUT_PRIORITY -> posSeq > negSeq;
            case FIRST_INPUT_PRIORITY -> posSeq < negSeq;
        };
    }
}
