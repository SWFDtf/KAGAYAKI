package de.swfdtf.core;

import java.util.Objects;

/**
 * Schaltet die adaptiven Trigger bei niedrigem Akku ab ({@code #2581}).
 */
public final class TriggerBatterySaver {

    private static final int LOW_PERCENT = 15;

    private final AdaptiveTriggerProfile.Controller controller;

    /**
     * Erzeugt die Instanz.
     *
     * @param controller Trigger-Steuerung
     */
    public TriggerBatterySaver(AdaptiveTriggerProfile.Controller controller) {
        this.controller = Objects.requireNonNull(controller, "controller");
    }

    /**
     * Wertet den Akkustand aus.
     *
     * @param batteryPercent Ladung in Prozent
     * @return ob gespart wird
     */
    public boolean update(int batteryPercent) {
        if (batteryPercent > LOW_PERCENT) {
            return false;
        }
        for (AdaptiveTriggerProfile.Trigger trigger : AdaptiveTriggerProfile.Trigger.values()) {
            controller.apply(trigger, AdaptiveTriggerProfile.off());
        }
        return true;
    }
}
