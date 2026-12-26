package de.swfdtf.ui;

import de.swfdtf.core.InputDeviceAndAccessibilityServices.RumbleEffect;

import java.util.Objects;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Leichte Rumble-Impulse an Grenzen der Oberfläche ({@code #1975}): Slider-Raste, gesperrtes Element, Ende einer
 * Rollfläche. Alle Impulse gehen durch dieses Tor; ist die Einstellung aus, erreicht keiner den Empfänger. GLFW kennt
 * kein Rumble, den Motor bedient erst ein Empfänger, den die Plattform mit {@link #setSink} einsetzt.
 */
public final class HapticUiBoundaryFeedback {

    private final BooleanSupplier enabled;
    private Consumer<RumbleEffect> sink = effect -> { };

    /**
     * Erzeugt das Tor.
     *
     * @param enabled Einstellung der Barrierefreiheit
     */
    public HapticUiBoundaryFeedback(BooleanSupplier enabled) {
        this.enabled = Objects.requireNonNull(enabled, "enabled");
    }

    /**
     * Setzt den Empfänger.
     *
     * @param value Ausgabe an den Controller
     */
    public void setSink(Consumer<RumbleEffect> value) {
        this.sink = Objects.requireNonNull(value, "sink");
    }

    /** Ein Slider ist auf eine neue Raste gesprungen. */
    public void detent() {
        pulse(0.0f, 0.2f, 0.02);
    }

    /** Ein gesperrtes Element wurde gedrückt. */
    public void denied() {
        pulse(0.45f, 0.2f, 0.08);
    }

    /** Eine Rollfläche ist am Ende. */
    public void scrollEnd() {
        pulse(0.3f, 0.0f, 0.04);
    }

    private void pulse(float low, float high, double seconds) {
        if (enabled.getAsBoolean()) {
            sink.accept(new RumbleEffect(low, high, seconds));
        }
    }
}
