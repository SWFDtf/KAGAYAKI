package de.swfdtf.core;

import de.swfdtf.core.InputDeviceAndAccessibilityServices.RumbleEffect;

import java.util.Objects;
import java.util.function.Consumer;

/**
 * Kurze Haptik-Klicks für Menüs und Regler ({@code #2501}). Nicht thread-sicher.
 */
public final class MicroHaptics {

    /** Der Impuls je Raste: 10 ms, schwach, nur der feine Motor. */
    public static final RumbleEffect MICRO_TICK = new RumbleEffect(0.0f, 0.2f, 0.010);

    private static final int NOTCHES = 10;

    private final Consumer<RumbleEffect> output;

    /**
     * Erstellt den Geber.
     *
     * @param output Ziel, z. B. das Rumble des Controllers
     */
    public MicroHaptics(Consumer<RumbleEffect> output) {
        this.output = Objects.requireNonNull(output, "output");
    }

    /**
     * Meldet eine Regleränderung; beim Wechsel in eine andere 10-%-Raste folgt genau ein Impuls.
     *
     * @param before alter Wert in {@code [0, 1]}
     * @param after  neuer Wert in {@code [0, 1]}
     */
    public void sliderMoved(float before, float after) {
        if (notch(before) != notch(after)) {
            output.accept(MICRO_TICK);
        }
    }

    /** Meldet, dass der Fokus auf einen anderen Knopf oder eine Auswahl gewandert ist. */
    public void focusMoved() {
        output.accept(MICRO_TICK);
    }

    private static int notch(float value) {
        return (int) Math.floor(Math.clamp(value, 0.0f, 1.0f) * NOTCHES + 1e-4f);
    }
}
