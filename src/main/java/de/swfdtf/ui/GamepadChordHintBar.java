package de.swfdtf.ui;

import de.swfdtf.core.InputManager;
import de.swfdtf.graphics.SceneLayer;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Objects;

/**
 * Chord-Leiste für Gamepads ({@code #1990}): Solange {@code LB} oder {@code LT} gehalten wird, zeigt sie die
 * Zweitbelegung und führt sie aus. Beim Loslassen verschwindet sie im selben Frame.
 */
public final class GamepadChordHintBar extends Screen {

    /** Name in der Screen-Registry. */
    public static final String SCREEN_NAME = "chord_hints";

    /** Modifikatortaste. */
    public enum Modifier {
        /** Linke Schultertaste. */
        LB,
        /** Linker Trigger. */
        LT
    }

    /**
     * Zweitbelegung.
     *
     * @param modifier gehaltene Taste
     * @param button   GLFW-Gamepad-Taste
     * @param label    Aufschrift
     * @param action   Aktion
     */
    public record Chord(Modifier modifier, int button, String label, Runnable action) {
    }

    private final List<Chord> chords;
    private final HBox row = new HBox();
    private Modifier held;
    private boolean used;
    private boolean tapped;

    /**
     * Erzeugt die Leiste.
     *
     * @param chords Belegung
     */
    public GamepadChordHintBar(List<Chord> chords) {
        super(SCREEN_NAME, SceneLayer.Z_OVERLAY + 40, false);
        this.chords = List.copyOf(Objects.requireNonNull(chords, "chords"));
        row.setSpacing(12.0f);
        row.setAlignCenterY(true);
        Fixed root = new Fixed();
        root.addChildAt(row, 360.0f, 920.0f, 1200.0f, 56.0f);
        setRoot(root);
        setVisible(false);
    }

    /**
     * Wertet das Gamepad aus: blendet ein und aus und löst Chords aus.
     *
     * @param input Eingaben dieses Frames
     * @param act   ob Chords auslösen dürfen (nicht über einem modalen Screen)
     * @return ob ein Modifikator gehalten wird (die Tasten gehören dann der Leiste)
     */
    public boolean observe(InputManager input, boolean act) {
        Modifier now = null;
        if (input.isGamepadButtonDown(GLFW.GLFW_GAMEPAD_BUTTON_LEFT_BUMPER)) {
            now = Modifier.LB;
        } else if (input.getGamepadAxis(GLFW.GLFW_GAMEPAD_AXIS_LEFT_TRIGGER) > 0.5f) {
            now = Modifier.LT;
        }
        tapped = act && held == Modifier.LB && now == null && !used;
        if (now != held) {
            if (held == null) {
                used = !act;
            }
            held = now;
            rebuild();
            setVisible(now != null);
        }
        if (now == null) {
            return false;
        }
        for (Chord chord : chords) {
            if (act && chord.modifier() == now && input.wasGamepadButtonJustPressed(chord.button())) {
                used = true;
                chord.action().run();
            }
        }
        return true;
    }

    /**
     * Ob {@code LB} in diesem Frame ohne Chord losgelassen wurde; dann gilt die Tipp-Belegung.
     *
     * @return {@code true} beim Tippen
     */
    public boolean tapped() {
        return tapped;
    }

    /**
     * Aufschriften der gerade gezeigten Chords.
     *
     * @return Texte, leer ohne Modifikator
     */
    public List<String> shownLabels() {
        return row.getChildren().stream().map(n -> ((TextWidget) n).getText()).toList();
    }

    private void rebuild() {
        row.clearChildren();
        for (Chord chord : chords) {
            if (chord.modifier() != held) {
                continue;
            }
            String key = switch (chord.button()) {
                case GLFW.GLFW_GAMEPAD_BUTTON_A -> "A";
                case GLFW.GLFW_GAMEPAD_BUTTON_B -> "B";
                case GLFW.GLFW_GAMEPAD_BUTTON_X -> "X";
                case GLFW.GLFW_GAMEPAD_BUTTON_Y -> "Y";
                default -> "?";
            };
            TextWidget label = new TextWidget(held + "+" + key + "  " + chord.label());
            label.setFontSize(18.0f).setColorHex(ThemePalette.TEXT_PRIMARY);
            label.setPreferredSize(280.0f, 48.0f);
            label.setBackgroundColorHex(ThemePalette.PANEL_SURFACE).setCornerRadius(6.0f).setPadding(10.0f);
            row.addChild(label);
        }
    }
}
