package de.swfdtf.ui;

import de.swfdtf.core.InputActionContext;
import de.swfdtf.core.InputActionStack;
import de.swfdtf.core.InputDeviceAndAccessibilityServices;
import de.swfdtf.core.InputDeviceAndAccessibilityServices.ControllerGlyphStyle;
import de.swfdtf.core.InputManager;
import de.swfdtf.core.KeybindingRemapper;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Kontextsensitive Auflösung von Eingabe-Prompt-Symbolen ({@code #2442}).
 *
 * <p>Der Resolver kennt das zuletzt benutzte Eingabegerät ({@link DeviceFamily}) und den aktiven
 * {@link InputActionStack} (oberster Kontext gewinnt). {@link #resolve(String)} liefert für eine Aktion das
 * Symbol der Steuerung, die im aktiven Action-Set zum Gerät passt, z. B. {@code [A]} (Xbox), {@code [R2]}
 * (PlayStation-Trigger), {@code [L4]} (Steam-Deck-Griff), {@code [Touch]} oder {@code [Hold Space]}
 * (Steuer-ID mit Präfix {@code hold:}). {@link #expand(String, boolean)} ersetzt die Tags
 * {@code {action:interact}} in {@code .vjava}-Textboxen; {@link TextWidget} baut seinen Text neu, sobald sich
 * {@link #revision()} ändert (spätestens im nächsten Frame).</p>
 *
 * <p>Steuer-IDs: {@code key:<glfw>}, {@code mouse:<n>}, {@code pad:<glfwButton>}, {@code pad:l4|r4|l5|r5},
 * {@code axis:<glfwAxis>}, {@code touch:<geste>}, optional mit {@code hold:}-Präfix. Jedes Symbol trägt eine
 * Atlas-ID ({@link Glyph#atlasId()}) für ein MSDF-Icon-Atlas; solange kein Icon-Atlas existiert, wird die
 * Beschriftung als Text gezeichnet.</p>
 */
public final class ActionGlyphResolver {

    /** Gerätefamilie des zuletzt benutzten Eingabegeräts. */
    public enum DeviceFamily {
        /** Tastatur und Maus. */
        KEYBOARD_MOUSE,
        /** Xbox-Controller. */
        XBOX,
        /** PlayStation-Controller (DualShock/DualSense). */
        PLAYSTATION,
        /** Nintendo-Controller. */
        NINTENDO,
        /** Steam Deck (Rückgriffe L4/L5/R4/R5). */
        STEAM_DECK,
        /** Sonstiges Gamepad. */
        GENERIC_PAD,
        /** Touchscreen. */
        TOUCH;

        /**
         * Liefert, ob die Familie ein Gamepad ist.
         *
         * @return {@code true} bei Gamepad-Familien
         */
        public boolean isGamepad() {
            return this == XBOX || this == PLAYSTATION || this == NINTENDO || this == STEAM_DECK
                    || this == GENERIC_PAD;
        }
    }

    /**
     * Aufgelöstes Symbol.
     *
     * @param action  Aktionsname
     * @param control Steuer-ID, aus der das Symbol stammt
     * @param family  Gerätefamilie des Symbols
     * @param label   Beschriftung ohne Klammern, z. B. {@code Hold Space}
     * @param hold    {@code true} bei Halten-Steuerung
     * @param atlasId Schlüssel im MSDF-Icon-Atlas
     */
    public record Glyph(String action, String control, DeviceFamily family, String label, boolean hold,
                        String atlasId) {

        /**
         * Liefert das Inline-Tag.
         *
         * @return {@code "[" + label + "]"}
         */
        public String tag() {
            return "[" + label + "]";
        }
    }

    private static final Pattern ACTION_TAG = Pattern.compile("\\{(?:action|btn)[:=]([A-Za-z0-9_.\\-]+)\\}");
    private static final String[] PAD_XBOX = {"A", "B", "X", "Y", "LB", "RB", "View", "Menu", "Xbox", "LS", "RS",
        "D-Pad Up", "D-Pad Right", "D-Pad Down", "D-Pad Left"};
    private static final String[] PAD_PLAYSTATION = {"Cross", "Circle", "Square", "Triangle", "L1", "R1", "Create",
        "Options", "PS", "L3", "R3", "D-Pad Up", "D-Pad Right", "D-Pad Down", "D-Pad Left"};
    private static final String[] PAD_NINTENDO = {"B", "A", "Y", "X", "L", "R", "-", "+", "Home", "LS", "RS",
        "D-Pad Up", "D-Pad Right", "D-Pad Down", "D-Pad Left"};
    private static final String[] PAD_STEAM_DECK = {"A", "B", "X", "Y", "L1", "R1", "View", "Menu", "Steam", "L3",
        "R3", "D-Pad Up", "D-Pad Right", "D-Pad Down", "D-Pad Left"};

    private InputActionStack stack;
    private KeybindingRemapper keybindings;
    private DeviceFamily active = DeviceFamily.KEYBOARD_MOUSE;
    private DeviceFamily gamepadFamily = DeviceFamily.GENERIC_PAD;
    private String stackSignature = "";
    private int revision;

    /** Erzeugt einen Resolver ohne Action-Set (nur Tastatur-Fallback über {@link #setKeybindings}). */
    public ActionGlyphResolver() {
        this(new InputActionStack());
    }

    /**
     * Erzeugt einen Resolver über einem Action-Set-Stapel.
     *
     * @param stack Stapel der aktiven Action-Sets
     */
    public ActionGlyphResolver(InputActionStack stack) {
        this.stack = Objects.requireNonNull(stack, "stack");
    }

    /**
     * Ersetzt den Action-Set-Stapel.
     *
     * @param newStack Stapel
     * @return {@code this}
     */
    public ActionGlyphResolver setActionStack(InputActionStack newStack) {
        this.stack = Objects.requireNonNull(newStack, "stack");
        revision++;
        return this;
    }

    /**
     * Liefert den Action-Set-Stapel.
     *
     * @return Stapel
     */
    public InputActionStack actionStack() {
        return stack;
    }

    /**
     * Setzt die Tastaturbelegung als Rückfall für Aktionen ohne Eintrag im Action-Set.
     *
     * @param remapper Belegung oder {@code null}
     * @return {@code this}
     */
    public ActionGlyphResolver setKeybindings(KeybindingRemapper remapper) {
        this.keybindings = remapper;
        revision++;
        return this;
    }

    /**
     * Liefert das zuletzt benutzte Gerät.
     *
     * @return Gerätefamilie
     */
    public DeviceFamily activeDevice() {
        return active;
    }

    /**
     * Liefert den Änderungszähler; er steigt bei Gerätewechsel, Controller-Typwechsel und Action-Set-Wechsel.
     *
     * @return Zähler
     */
    public int revision() {
        return revision;
    }

    /** Meldet Tastatur- oder Mausbenutzung. */
    public void noteKeyboardMouse() {
        setActive(DeviceFamily.KEYBOARD_MOUSE);
    }

    /** Meldet Touch-Benutzung. */
    public void noteTouch() {
        setActive(DeviceFamily.TOUCH);
    }

    /** Meldet Gamepad-Benutzung (Typ laut {@link #setGamepadStyle}). */
    public void noteGamepad() {
        setActive(gamepadFamily);
    }

    /**
     * Legt den Typ des angeschlossenen Controllers fest (z. B. aus
     * {@code GamepadDeviceProfiles.detectGlyphStyle}); ist gerade ein Gamepad aktiv, wechselt es mit.
     *
     * @param style Stil
     */
    public void setGamepadStyle(ControllerGlyphStyle style) {
        setGamepadFamily(switch (Objects.requireNonNull(style, "style")) {
            case XBOX -> DeviceFamily.XBOX;
            case PLAYSTATION -> DeviceFamily.PLAYSTATION;
            case NINTENDO -> DeviceFamily.NINTENDO;
            case GENERIC_ABXY -> DeviceFamily.GENERIC_PAD;
        });
    }

    /**
     * Erkennt die Controller-Familie am Gerätenamen (GLFW {@code glfwGetGamepadName}), auch Steam Deck.
     *
     * @param name Gerätename oder {@code null}
     */
    public void setGamepadName(String name) {
        if (name != null && name.toLowerCase(Locale.ROOT).contains("steam")) {
            setGamepadFamily(DeviceFamily.STEAM_DECK);
        } else {
            setGamepadStyle(InputDeviceAndAccessibilityServices.GamepadDeviceProfiles
                    .detectGlyphStyle(0, 0, name));
        }
    }

    /**
     * Legt die Controller-Familie direkt fest (auch {@link DeviceFamily#STEAM_DECK}).
     *
     * @param family Gamepad-Familie
     */
    public void setGamepadFamily(DeviceFamily family) {
        if (!Objects.requireNonNull(family, "family").isGamepad()) {
            throw new IllegalArgumentException("Keine Gamepad-Familie: " + family);
        }
        boolean wasActive = active.isGamepad();
        gamepadFamily = family;
        if (wasActive) {
            setActive(family);
        }
    }

    /**
     * Wertet einen Frame des {@link InputManager} aus: Tastendruck, Mausklick oder -bewegung wechseln auf
     * Tastatur/Maus, Gamepad-Taste oder Stick-Ausschlag auf das Gamepad; danach wird der Action-Set-Stapel
     * auf Änderungen geprüft.
     *
     * @param input Eingabe des aktuellen Frames
     */
    public void observe(InputManager input) {
        Objects.requireNonNull(input, "input");
        DeviceFamily seen = null;
        for (int key = GLFW.GLFW_KEY_SPACE; key <= GLFW.GLFW_KEY_LAST && seen == null; key++) {
            if (input.wasKeyJustPressed(key)) {
                seen = DeviceFamily.KEYBOARD_MOUSE;
            }
        }
        for (int b = 0; b < InputManager.MOUSE_BUTTON_COUNT && seen == null; b++) {
            if (input.wasMouseButtonJustPressed(b)) {
                seen = DeviceFamily.KEYBOARD_MOUSE;
            }
        }
        if (input.isGamepadConnected()) {
            for (int b = 0; b <= GLFW.GLFW_GAMEPAD_BUTTON_LAST; b++) {
                if (input.wasGamepadButtonJustPressed(b)) {
                    seen = gamepadFamily;
                }
            }
            for (int axis = 0; axis <= GLFW.GLFW_GAMEPAD_AXIS_LAST; axis++) {
                float v = input.getGamepadAxis(axis);
                boolean trigger = axis >= GLFW.GLFW_GAMEPAD_AXIS_LEFT_TRIGGER;
                if (trigger ? v > 0.0f : Math.abs(v) > 0.5f) {
                    seen = gamepadFamily;
                }
            }
        }
        if (seen != null) {
            setActive(seen);
        }
        refresh();
    }

    /** Prüft den Action-Set-Stapel auf Änderungen (Aktivierung/Deaktivierung von Sets und Layern). */
    public void refresh() {
        StringBuilder sb = new StringBuilder();
        for (InputActionContext ctx : stack.effectiveContexts()) {
            sb.append(ctx.name()).append('|').append(ctx.bindings().hashCode()).append(';');
        }
        String signature = sb.toString();
        if (!signature.equals(stackSignature)) {
            stackSignature = signature;
            revision++;
        }
    }

    private void setActive(DeviceFamily family) {
        if (family != active) {
            active = family;
            revision++;
        }
    }

    /**
     * Löst eine Aktion für das zuletzt benutzte Gerät auf.
     *
     * @param action Aktionsname, z. B. {@code interact}
     * @return Symbol, leer wenn keine passende Steuerung gebunden ist
     */
    public Optional<Glyph> resolve(String action) {
        Objects.requireNonNull(action, "action");
        for (InputActionContext ctx : stack.effectiveContexts()) {
            java.util.List<String> controls = ctx.bindings().get(action);
            if (controls == null) {
                continue;
            }
            for (String control : controls) {
                Optional<Glyph> glyph = glyphFor(action, control, active);
                if (glyph.isPresent()) {
                    return glyph;
                }
            }
        }
        if (active == DeviceFamily.KEYBOARD_MOUSE && keybindings != null) {
            Optional<Integer> key = keybindings.getKeyCode(action);
            if (key.isEmpty() && !action.isEmpty()) {
                key = keybindings.getKeyCode(Character.toUpperCase(action.charAt(0)) + action.substring(1));
            }
            if (key.isPresent()) {
                return glyphFor(action, InputActionStack.key(key.get()), active);
            }
        }
        return Optional.empty();
    }

    /**
     * Liefert das Symbol einer Steuer-ID für eine Gerätefamilie, sofern sie zu dieser Familie gehört.
     *
     * @param action  Aktionsname
     * @param control Steuer-ID
     * @param family  Gerätefamilie
     * @return Symbol oder leer, wenn die Steuerung nicht zur Familie passt oder unbekannt ist
     */
    public static Optional<Glyph> glyphFor(String action, String control, DeviceFamily family) {
        boolean hold = control.startsWith("hold:");
        String id = hold ? control.substring("hold:".length()) : control;
        int colon = id.indexOf(':');
        if (colon <= 0) {
            return Optional.empty();
        }
        String kind = id.substring(0, colon);
        String code = id.substring(colon + 1);
        String label = switch (kind) {
            case "key" -> family == DeviceFamily.KEYBOARD_MOUSE ? keyLabel(parseInt(code)) : null;
            case "mouse" -> family == DeviceFamily.KEYBOARD_MOUSE ? mouseLabel(parseInt(code)) : null;
            case "pad" -> family.isGamepad() ? padLabel(family, code) : null;
            case "axis" -> family.isGamepad() ? axisLabel(family, parseInt(code)) : null;
            case "touch" -> family == DeviceFamily.TOUCH ? "Touch" : null;
            default -> null;
        };
        if (label == null) {
            return Optional.empty();
        }
        String shown = hold ? "Hold " + label : label;
        String atlas = "glyph/" + family.name().toLowerCase(Locale.ROOT) + "/"
                + atlasName(label) + (hold ? "+hold" : "");
        return Optional.of(new Glyph(action, control, family, shown, hold, atlas));
    }

    /**
     * Ersetzt alle {@code {action:name}}-Tags eines Textes durch das aktuelle Symbol; unaufgelöste Aktionen
     * erscheinen als {@code [name]}.
     *
     * @param text         Text mit Tags
     * @param escapeBrackets {@code true} schützt die öffnende Klammer für den {@code TextTagParser} ({@code [[A]})
     * @return Text mit Symbolen
     */
    public String expand(String text, boolean escapeBrackets) {
        if (text == null || !hasTagStart(text)) {
            return text == null ? "" : text;
        }
        Matcher m = ACTION_TAG.matcher(text);
        StringBuilder out = new StringBuilder(text.length() + 16);
        while (m.find()) {
            String action = m.group(1);
            String tag = resolve(action).map(Glyph::tag).orElse("[" + action + "]");
            if (escapeBrackets) {
                tag = "[" + tag;
            }
            m.appendReplacement(out, Matcher.quoteReplacement(tag));
        }
        m.appendTail(out);
        return out.toString();
    }

    /**
     * Liefert, ob ein Text {@code {action:…}}-Tags enthält.
     *
     * @param text Text
     * @return {@code true} bei mindestens einem Tag
     */
    public static boolean containsTag(String text) {
        return text != null && hasTagStart(text) && ACTION_TAG.matcher(text).find();
    }

    private static String atlasName(String label) {
        return switch (label) {
            case "+" -> "plus";
            case "-" -> "minus";
            default -> label.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9]+", "_");
        };
    }

    private static boolean hasTagStart(String text) {
        return text.indexOf("{action") >= 0 || text.indexOf("{btn") >= 0;
    }

    private static int parseInt(String s) {
        try {
            return Integer.parseInt(s);
        } catch (NumberFormatException ex) {
            return Integer.MIN_VALUE;
        }
    }

    private static String keyLabel(int key) {
        if (key == Integer.MIN_VALUE) {
            return null;
        }
        if (key >= GLFW.GLFW_KEY_A && key <= GLFW.GLFW_KEY_Z) {
            return String.valueOf((char) ('A' + key - GLFW.GLFW_KEY_A));
        }
        if (key >= GLFW.GLFW_KEY_0 && key <= GLFW.GLFW_KEY_9) {
            return String.valueOf((char) ('0' + key - GLFW.GLFW_KEY_0));
        }
        if (key >= GLFW.GLFW_KEY_F1 && key <= GLFW.GLFW_KEY_F12) {
            return "F" + (key - GLFW.GLFW_KEY_F1 + 1);
        }
        return switch (key) {
            case GLFW.GLFW_KEY_TAB -> "Tab";
            case GLFW.GLFW_KEY_UP -> "Up";
            case GLFW.GLFW_KEY_DOWN -> "Down";
            case GLFW.GLFW_KEY_LEFT -> "Left";
            case GLFW.GLFW_KEY_RIGHT -> "Right";
            default -> KeybindingRemapper.localizeKeyName(key, "en");
        };
    }

    private static String mouseLabel(int button) {
        return switch (button) {
            case GLFW.GLFW_MOUSE_BUTTON_LEFT -> "LMB";
            case GLFW.GLFW_MOUSE_BUTTON_RIGHT -> "RMB";
            case GLFW.GLFW_MOUSE_BUTTON_MIDDLE -> "MMB";
            default -> button >= 0 ? "Mouse " + (button + 1) : null;
        };
    }

    private static String padLabel(DeviceFamily family, String code) {
        if ("l4".equals(code) || "r4".equals(code) || "l5".equals(code) || "r5".equals(code)) {
            return code.toUpperCase(Locale.ROOT);
        }
        int button = parseInt(code);
        String[] names = switch (family) {
            case PLAYSTATION -> PAD_PLAYSTATION;
            case NINTENDO -> PAD_NINTENDO;
            case STEAM_DECK -> PAD_STEAM_DECK;
            default -> PAD_XBOX;
        };
        return button >= 0 && button < names.length ? names[button] : null;
    }

    private static String axisLabel(DeviceFamily family, int axis) {
        boolean xbox = family == DeviceFamily.XBOX;
        boolean nintendo = family == DeviceFamily.NINTENDO;
        if (axis == GLFW.GLFW_GAMEPAD_AXIS_LEFT_X || axis == GLFW.GLFW_GAMEPAD_AXIS_LEFT_Y) {
            return "Left Stick";
        }
        if (axis == GLFW.GLFW_GAMEPAD_AXIS_RIGHT_X || axis == GLFW.GLFW_GAMEPAD_AXIS_RIGHT_Y) {
            return "Right Stick";
        }
        if (axis == GLFW.GLFW_GAMEPAD_AXIS_LEFT_TRIGGER) {
            return xbox ? "LT" : nintendo ? "ZL" : "L2";
        }
        if (axis == GLFW.GLFW_GAMEPAD_AXIS_RIGHT_TRIGGER) {
            return xbox ? "RT" : nintendo ? "ZR" : "R2";
        }
        return null;
    }
}
