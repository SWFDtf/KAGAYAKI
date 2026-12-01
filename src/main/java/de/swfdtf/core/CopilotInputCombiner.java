package de.swfdtf.core;

import org.lwjgl.glfw.GLFW;

import java.util.Arrays;
import java.util.Objects;

/**
 * Copilot-Controller-Merger für assistiertes oder einhändiges Spielen ({@code #2448}).
 *
 * <p>Verschmilzt zwei physische Eingabequellen (zwei Gamepads oder Tastatur + Gamepad) deterministisch
 * zu einem einzigen logischen {@code Player1}-Eingabestrom: analoge Stick-Achsen werden additiv
 * summiert und komponentenweise sowie radial auf {@code [-1, 1]} geclampt; Tasten werden per
 * logischem ODER inklusive sauberer Flankenerkennung zusammengeführt.</p>
 */
public final class CopilotInputCombiner {

    /** Standard-Zielspieler-ID. */
    public static final String DEFAULT_PLAYER_ID = "Player1";

    /**
     * Art einer Eingabequelle.
     */
    public enum SourceKind {
        /** Physischer oder virtueller Gamepad-Slot im {@link InputManager}. */
        GAMEPAD,
        /** Tastaturprofil über {@link InputManager}-Tastenstatus. */
        KEYBOARD
    }

    /**
     * Tastenbelegung für eine Tastaturquelle im Copilot-Verbund.
     *
     * @param upKey        Taste für Hoch / D-Pad-Up
     * @param downKey      Taste für Runter / D-Pad-Down
     * @param leftKey      Taste für Links / D-Pad-Left
     * @param rightKey     Taste für Rechts / D-Pad-Right
     * @param jumpKey      Taste für Sprung ({@code A})
     * @param dashKey      Taste für Dash / Zurück ({@code B})
     * @param interactKey  Taste für Interaktion ({@code X})
     * @param startKey     Taste für Start/Menü
     * @param includeArrows ob Pfeiltasten zusätzlich als Richtungseingabe zählen
     */
    public record KeyboardProfile(
            int upKey,
            int downKey,
            int leftKey,
            int rightKey,
            int jumpKey,
            int dashKey,
            int interactKey,
            int startKey,
            boolean includeArrows
    ) {
        /** Standard-WASD-Profil plus Leertaste (Sprung), Shift (Dash), E (Interaktion), Escape (Start). */
        public static final KeyboardProfile DEFAULT = new KeyboardProfile(
                GLFW.GLFW_KEY_W,
                GLFW.GLFW_KEY_S,
                GLFW.GLFW_KEY_A,
                GLFW.GLFW_KEY_D,
                GLFW.GLFW_KEY_SPACE,
                GLFW.GLFW_KEY_LEFT_SHIFT,
                GLFW.GLFW_KEY_E,
                GLFW.GLFW_KEY_ESCAPE,
                true
        );
    }

    /**
     * Konfiguration einer der beiden gekoppelten Eingabequellen.
     *
     * @param kind            Quellentyp
     * @param gamepadSlot     Gamepad-Index ({@code 0..15}) bei {@link SourceKind#GAMEPAD}
     * @param keyboardProfile Tastaturbelegung bei {@link SourceKind#KEYBOARD}
     */
    public record InputSource(SourceKind kind, int gamepadSlot, KeyboardProfile keyboardProfile) {

        /** Validiert die Quellenkonfiguration. */
        public InputSource {
            Objects.requireNonNull(kind, "kind");
            if (kind == SourceKind.GAMEPAD && (gamepadSlot < 0 || gamepadSlot >= InputManager.MAX_JOYSTICKS)) {
                throw new IllegalArgumentException("Ungültiger gamepadSlot: " + gamepadSlot);
            }
            if (kind == SourceKind.KEYBOARD && keyboardProfile == null) {
                keyboardProfile = KeyboardProfile.DEFAULT;
            }
        }

        /**
         * Erzeugt eine Gamepad-Quelle für den angegebenen Slot.
         *
         * @param gamepadSlot Slot-Index ({@code 0..15})
         * @return Gamepad-Quelle
         */
        public static InputSource gamepad(int gamepadSlot) {
            return new InputSource(SourceKind.GAMEPAD, gamepadSlot, null);
        }

        /**
         * Erzeugt eine Tastatur-Quelle mit {@link KeyboardProfile#DEFAULT}.
         *
         * @return Tastatur-Quelle
         */
        public static InputSource keyboard() {
            return new InputSource(SourceKind.KEYBOARD, -1, KeyboardProfile.DEFAULT);
        }

        /**
         * Erzeugt eine Tastatur-Quelle mit eigenem {@link KeyboardProfile}.
         *
         * @param profile Tastenbelegung
         * @return Tastatur-Quelle
         */
        public static InputSource keyboard(KeyboardProfile profile) {
            return new InputSource(SourceKind.KEYBOARD, -1, Objects.requireNonNull(profile, "profile"));
        }
    }

    /**
     * Verschmolzener Eingabezustand für einen Frame.
     *
     * @param playerId            logische Spieler-ID (Standard {@value #DEFAULT_PLAYER_ID})
     * @param axes                kombinierte und geclampte Achsenwerte ({@link InputManager#GAMEPAD_AXIS_COUNT})
     * @param buttonsDown         kombinierter Halte-Status ({@link InputManager#GAMEPAD_BUTTON_COUNT})
     * @param buttonsJustPressed  kombinierte steigende Flanken
     * @param buttonsJustReleased kombinierte fallende Flanken
     * @param jumpButton          zugeordneter Gamepad-Button für Sprung
     * @param dashButton          zugeordneter Gamepad-Button für Dash
     * @param interactButton      zugeordneter Gamepad-Button für Interaktion
     */
    public record MergedState(
            String playerId,
            float[] axes,
            boolean[] buttonsDown,
            boolean[] buttonsJustPressed,
            boolean[] buttonsJustReleased,
            int jumpButton,
            int dashButton,
            int interactButton
    ) {
        /** Kopiert alle Arrays defensiv. */
        public MergedState {
            Objects.requireNonNull(playerId, "playerId");
            axes = axes.clone();
            buttonsDown = buttonsDown.clone();
            buttonsJustPressed = buttonsJustPressed.clone();
            buttonsJustReleased = buttonsJustReleased.clone();
        }

        /**
         * Kombinierte horizontale Links-Stick-Achse in {@code [-1, 1]}.
         *
         * @return X-Auslenkung
         */
        public float leftStickX() {
            return axis(GLFW.GLFW_GAMEPAD_AXIS_LEFT_X);
        }

        /**
         * Kombinierte vertikale Links-Stick-Achse in {@code [-1, 1]}.
         *
         * @return Y-Auslenkung
         */
        public float leftStickY() {
            return axis(GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y);
        }

        /**
         * Kombinierte horizontale Rechts-Stick-Achse in {@code [-1, 1]}.
         *
         * @return X-Auslenkung
         */
        public float rightStickX() {
            return axis(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X);
        }

        /**
         * Kombinierte vertikale Rechts-Stick-Achse in {@code [-1, 1]}.
         *
         * @return Y-Auslenkung
         */
        public float rightStickY() {
            return axis(GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y);
        }

        /**
         * Liefert den kombinierten Wert einer GLFW-Gamepad-Achse.
         *
         * @param glfwAxis Achsencode
         * @return Wert in {@code [-1, 1]}
         */
        public float axis(int glfwAxis) {
            return (glfwAxis >= 0 && glfwAxis < axes.length) ? axes[glfwAxis] : 0.0f;
        }

        /**
         * Ob eine kombinierte Gamepad-Taste gehalten wird.
         *
         * @param button GLFW-Gamepad-Button
         * @return {@code true}, wenn gedrückt
         */
        public boolean isButtonDown(int button) {
            return button >= 0 && button < buttonsDown.length && buttonsDown[button];
        }

        /**
         * Ob eine kombinierte Gamepad-Taste in diesem Frame neu gedrückt wurde.
         *
         * @param button GLFW-Gamepad-Button
         * @return {@code true} bei steigender Flanke
         */
        public boolean wasButtonJustPressed(int button) {
            return button >= 0 && button < buttonsJustPressed.length && buttonsJustPressed[button];
        }

        /**
         * Ob eine kombinierte Gamepad-Taste in diesem Frame losgelassen wurde.
         *
         * @param button GLFW-Gamepad-Button
         * @return {@code true} bei fallender Flanke
         */
        public boolean wasButtonJustReleased(int button) {
            return button >= 0 && button < buttonsJustReleased.length && buttonsJustReleased[button];
        }

        /**
         * Ob die kombinierte Sprungtaste gehalten wird.
         *
         * @return {@code true}, wenn Sprung gedrückt
         */
        public boolean jumpDown() {
            return isButtonDown(jumpButton);
        }

        /**
         * Ob die kombinierte Sprungtaste in diesem Frame neu gedrückt wurde.
         *
         * @return {@code true} bei steigender Flanke
         */
        public boolean jumpJustPressed() {
            return wasButtonJustPressed(jumpButton);
        }

        /**
         * Ob die kombinierte Dash-Taste in diesem Frame neu gedrückt wurde.
         *
         * @return {@code true} bei steigender Flanke
         */
        public boolean dashJustPressed() {
            return wasButtonJustPressed(dashButton);
        }

        /**
         * Ob die kombinierte Interaktionstaste in diesem Frame neu gedrückt wurde.
         *
         * @return {@code true} bei steigender Flanke
         */
        public boolean interactJustPressed() {
            return wasButtonJustPressed(interactButton);
        }

        /**
         * Stellt den verschmolzenen Zustand als {@link InputActionStack.ControlReader} bereit
         * ({@code pad:*}, {@code axis:*}, {@code axis+:*}, {@code axis-:*}).
         *
         * @return ControlReader über den kombinierten Zustand
         */
        public InputActionStack.ControlReader toControlReader() {
            return id -> {
                int colon = id.indexOf(':');
                if (colon < 0) {
                    return 0.0f;
                }
                int code;
                try {
                    code = Integer.parseInt(id.substring(colon + 1));
                } catch (NumberFormatException ex) {
                    return 0.0f;
                }
                return switch (id.substring(0, colon)) {
                    case "pad" -> isButtonDown(code) ? 1.0f : 0.0f;
                    case "axis" -> axis(code);
                    case "axis+" -> Math.max(0.0f, axis(code));
                    case "axis-" -> Math.max(0.0f, -axis(code));
                    default -> 0.0f;
                };
            };
        }
    }

    private final String playerId;
    private final InputSource primary;
    private final InputSource secondary;
    private final int jumpButton;
    private final int dashButton;
    private final int interactButton;
    private final boolean[] previousButtonsDown = new boolean[InputManager.GAMEPAD_BUTTON_COUNT];

    /**
     * Erzeugt einen Combiner für zwei physische Gamepad-Slots als {@value #DEFAULT_PLAYER_ID}.
     *
     * @param slotA erster Gamepad-Slot
     * @param slotB zweiter Gamepad-Slot
     * @return konfigurierter Combiner
     */
    public static CopilotInputCombiner twoGamepads(int slotA, int slotB) {
        return new CopilotInputCombiner(DEFAULT_PLAYER_ID, InputSource.gamepad(slotA), InputSource.gamepad(slotB));
    }

    /**
     * Erzeugt einen Combiner aus Standard-Tastatur und einem Gamepad-Slot als {@value #DEFAULT_PLAYER_ID}.
     *
     * @param gamepadSlot Gamepad-Slot
     * @return konfigurierter Combiner
     */
    public static CopilotInputCombiner keyboardAndGamepad(int gamepadSlot) {
        return new CopilotInputCombiner(DEFAULT_PLAYER_ID, InputSource.keyboard(), InputSource.gamepad(gamepadSlot));
    }

    /**
     * Erzeugt einen Copilot-Combiner mit wählbarer Spieler-ID und zwei Eingabequellen.
     *
     * @param playerId  logische Spieler-ID
     * @param primary   erste Eingabequelle
     * @param secondary zweite Eingabequelle
     */
    public CopilotInputCombiner(String playerId, InputSource primary, InputSource secondary) {
        this(playerId, primary, secondary,
                GLFW.GLFW_GAMEPAD_BUTTON_A,
                GLFW.GLFW_GAMEPAD_BUTTON_B,
                GLFW.GLFW_GAMEPAD_BUTTON_X);
    }

    /**
     * Erzeugt einen Copilot-Combiner mit konfigurierbaren Aktions-Button-Zuordnungen.
     *
     * @param playerId       logische Spieler-ID
     * @param primary        erste Eingabequelle
     * @param secondary      zweite Eingabequelle
     * @param jumpButton     Gamepad-Button für Sprung
     * @param dashButton     Gamepad-Button für Dash
     * @param interactButton Gamepad-Button für Interaktion
     */
    public CopilotInputCombiner(
            String playerId,
            InputSource primary,
            InputSource secondary,
            int jumpButton,
            int dashButton,
            int interactButton
    ) {
        if (playerId == null || playerId.isBlank()) {
            throw new IllegalArgumentException("playerId darf nicht leer sein");
        }
        this.playerId = playerId;
        this.primary = Objects.requireNonNull(primary, "primary");
        this.secondary = Objects.requireNonNull(secondary, "secondary");
        this.jumpButton = jumpButton;
        this.dashButton = dashButton;
        this.interactButton = interactButton;
    }

    /**
     * Liest beide Quellen aus {@code input} und verschmilzt sie für diesen Frame zu einem {@link MergedState}.
     *
     * @param input aktueller {@link InputManager}
     * @return kombinierter Eingabezustand
     */
    public MergedState combine(InputManager input) {
        Objects.requireNonNull(input, "input");

        float[] axes = new float[InputManager.GAMEPAD_AXIS_COUNT];
        for (int a = 0; a < axes.length; a++) {
            float v1 = readAxis(input, primary, a);
            float v2 = readAxis(input, secondary, a);
            axes[a] = Math.clamp(v1 + v2, -1.0f, 1.0f);
        }
        clampStickPair(axes, GLFW.GLFW_GAMEPAD_AXIS_LEFT_X, GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y);
        clampStickPair(axes, GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X, GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y);

        boolean[] down = new boolean[InputManager.GAMEPAD_BUTTON_COUNT];
        boolean[] justPressed = new boolean[InputManager.GAMEPAD_BUTTON_COUNT];
        boolean[] justReleased = new boolean[InputManager.GAMEPAD_BUTTON_COUNT];
        for (int b = 0; b < down.length; b++) {
            boolean d = isButtonDown(input, primary, b) || isButtonDown(input, secondary, b);
            down[b] = d;
            justPressed[b] = d && !previousButtonsDown[b];
            justReleased[b] = !d && previousButtonsDown[b];
            previousButtonsDown[b] = d;
        }

        return new MergedState(playerId, axes, down, justPressed, justReleased,
                jumpButton, dashButton, interactButton);
    }

    /**
     * Kombiniert beide Quellen und schreibt das Ergebnis in einen virtuellen Gamepad-Slot von {@code target}.
     *
     * @param input             Quell-{@link InputManager}
     * @param target            Ziel-{@link InputManager}
     * @param virtualGamepadSlot Ziel-Slot ({@code 0..15})
     * @return erzeugter {@link MergedState}
     */
    public MergedState applyToInputManager(InputManager input, InputManager target, int virtualGamepadSlot) {
        Objects.requireNonNull(target, "target");
        MergedState state = combine(input);
        target.setVirtualGamepadSlot(virtualGamepadSlot, true);
        target.updateGamepadState(virtualGamepadSlot, true, state.buttonsDown(), state.axes());
        return state;
    }

    /** Setzt den internen Flankenzustand zurück. */
    public void reset() {
        Arrays.fill(previousButtonsDown, false);
    }

    /**
     * Logische Spieler-ID.
     *
     * @return Spieler-ID
     */
    public String playerId() {
        return playerId;
    }

    /**
     * Erste Eingabequelle.
     *
     * @return Primärquelle
     */
    public InputSource primary() {
        return primary;
    }

    /**
     * Zweite Eingabequelle.
     *
     * @return Sekundärquelle
     */
    public InputSource secondary() {
        return secondary;
    }

    private static void clampStickPair(float[] axes, int axisX, int axisY) {
        float x = axes[axisX];
        float y = axes[axisY];
        double len = Math.hypot(x, y);
        if (len > 1.0) {
            axes[axisX] = (float) (x / len);
            axes[axisY] = (float) (y / len);
        }
    }

    private static float readAxis(InputManager input, InputSource src, int axis) {
        if (src.kind() == SourceKind.GAMEPAD) {
            if (!input.isGamepadConnected(src.gamepadSlot())) {
                return 0.0f;
            }
            return input.getGamepadAxis(src.gamepadSlot(), axis);
        }
        KeyboardProfile kp = src.keyboardProfile();
        boolean up = input.isKeyDown(kp.upKey()) || (kp.includeArrows() && input.isKeyDown(GLFW.GLFW_KEY_UP));
        boolean down = input.isKeyDown(kp.downKey()) || (kp.includeArrows() && input.isKeyDown(GLFW.GLFW_KEY_DOWN));
        boolean left = input.isKeyDown(kp.leftKey()) || (kp.includeArrows() && input.isKeyDown(GLFW.GLFW_KEY_LEFT));
        boolean right = input.isKeyDown(kp.rightKey()) || (kp.includeArrows() && input.isKeyDown(GLFW.GLFW_KEY_RIGHT));
        return switch (axis) {
            case GLFW.GLFW_GAMEPAD_AXIS_LEFT_X -> (right ? 1.0f : 0.0f) - (left ? 1.0f : 0.0f);
            case GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y -> (down ? 1.0f : 0.0f) - (up ? 1.0f : 0.0f);
            default -> 0.0f;
        };
    }

    private boolean isButtonDown(InputManager input, InputSource src, int button) {
        if (src.kind() == SourceKind.GAMEPAD) {
            return input.isGamepadConnected(src.gamepadSlot())
                    && input.isGamepadButtonDown(src.gamepadSlot(), button);
        }
        KeyboardProfile kp = src.keyboardProfile();
        if (button == jumpButton) {
            return input.isKeyDown(kp.jumpKey());
        }
        if (button == dashButton) {
            return input.isKeyDown(kp.dashKey());
        }
        if (button == interactButton) {
            return input.isKeyDown(kp.interactKey());
        }
        return switch (button) {
            case GLFW.GLFW_GAMEPAD_BUTTON_START -> input.isKeyDown(kp.startKey());
            case GLFW.GLFW_GAMEPAD_BUTTON_DPAD_UP -> isDirDown(input, kp.upKey(), GLFW.GLFW_KEY_UP, kp);
            case GLFW.GLFW_GAMEPAD_BUTTON_DPAD_DOWN -> isDirDown(input, kp.downKey(), GLFW.GLFW_KEY_DOWN, kp);
            case GLFW.GLFW_GAMEPAD_BUTTON_DPAD_LEFT -> isDirDown(input, kp.leftKey(), GLFW.GLFW_KEY_LEFT, kp);
            case GLFW.GLFW_GAMEPAD_BUTTON_DPAD_RIGHT -> isDirDown(input, kp.rightKey(), GLFW.GLFW_KEY_RIGHT, kp);
            default -> false;
        };
    }

    private static boolean isDirDown(InputManager input, int primaryKey, int arrowKey, KeyboardProfile kp) {
        return input.isKeyDown(primaryKey) || (kp.includeArrows() && input.isKeyDown(arrowKey));
    }
}
