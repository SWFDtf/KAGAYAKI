package de.swfdtf.core;

import java.util.Objects;

/**
 * Meldet Wechsel des Headset-Bits an den {@link EngineEventBus} ({@code #2584}).
 */
public final class HeadsetWatcher {

    private final EngineEventBus bus;
    private boolean plugged;

    /**
     * Erzeugt die Instanz.
     *
     * @param bus Ereignisbus
     */
    public HeadsetWatcher(EngineEventBus bus) {
        this.bus = Objects.requireNonNull(bus, "bus");
    }

    /**
     * Wertet das Bit eines Reports aus.
     *
     * @param headsetBit aktueller Zustand
     */
    public void update(boolean headsetBit) {
        if (headsetBit != plugged) {
            plugged = headsetBit;
            bus.publish(new ControllerHeadsetChangedEvent(headsetBit));
        }
    }
}
