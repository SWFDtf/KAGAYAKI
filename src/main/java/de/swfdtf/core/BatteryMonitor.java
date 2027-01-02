package de.swfdtf.core;

import java.util.Objects;

/**
 * Meldet je Sitzung einmal einen fast leeren Controller-Akku ({@code #2487}).
 */
public final class BatteryMonitor {

    /** Unter diesem Ladestand wird gewarnt. */
    public static final int WARNING_PERCENT = 15;

    private final EngineEventBus bus;
    private boolean warned;

    /**
     * Erstellt den Monitor.
     *
     * @param bus Ziel für {@link LowBatteryWarningEvent}
     */
    public BatteryMonitor(EngineEventBus bus) {
        this.bus = Objects.requireNonNull(bus, "bus");
    }

    /**
     * Verarbeitet das Statusbyte eines DualSense-Input-Reports: untere vier Bit Ladestand in Zehnerschritten,
     * obere vier Bit Ladezustand (0 = entlädt).
     *
     * @param status Statusbyte
     */
    public void acceptDualSenseStatus(int status) {
        accept(status & 0x0F, ((status >> 4) & 0x0F) != 0);
    }

    /**
     * Verarbeitet einen Ladestand.
     *
     * @param level    Stufe {@code 0..10}
     * @param charging {@code true}, solange das Gerät lädt
     */
    public void accept(int level, boolean charging) {
        int percent = Math.clamp(level * 10, 0, 100);
        if (!warned && !charging && percent < WARNING_PERCENT) {
            warned = true;
            bus.publish(new LowBatteryWarningEvent(percent));
        }
    }
}
