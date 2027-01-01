package de.swfdtf.core;

import java.util.Objects;

/**
 * Schaltet beim Halten einer Modifikatortaste einen {@link InputActionLayer} zu, der D-Pad oder Stick neu belegt
 * ({@code #2464}). Vor jedem {@link InputActionStack#resolve} aufrufen.
 */
public final class ModeShiftModifier {

    private final String modifierControl;
    private final InputActionLayer layer;

    /**
     * Erstellt einen Mode-Shift.
     *
     * @param modifierControl Steuerelement-ID, z. B. {@code "pad:4"} für L1 (siehe
     *                        {@link InputActionStack#gamepadButton(int)})
     * @param layer           Belegung, die gilt, solange der Modifikator gehalten wird
     */
    public ModeShiftModifier(String modifierControl, InputActionLayer layer) {
        this.modifierControl = Objects.requireNonNull(modifierControl, "modifierControl");
        this.layer = Objects.requireNonNull(layer, "layer");
    }

    /**
     * Schaltet den Layer passend zum Modifikator.
     *
     * @param stack  Action-Stack
     * @param reader aktuelle Eingabewerte
     * @return {@code true}, solange der Mode-Shift aktiv ist
     */
    public boolean update(InputActionStack stack, InputActionStack.ControlReader reader) {
        boolean held = Math.abs(reader.value(modifierControl)) >= InputActionStack.DEFAULT_ACTIVATION_THRESHOLD;
        if (!held) {
            stack.disableLayer(layer.name());
        } else if (!stack.isLayerEnabled(layer.name())) {
            stack.enableLayer(layer);
        }
        return held;
    }
}
