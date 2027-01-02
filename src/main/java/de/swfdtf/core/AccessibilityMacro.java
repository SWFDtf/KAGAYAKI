package de.swfdtf.core;

import java.util.List;
import java.util.Objects;

/**
 * Spielt auf einen Auslöser hin eine Aktionsfolge tickgenau über den {@link AccessibilityInputBus} ab
 * ({@code #2504}).
 */
public final class AccessibilityMacro implements VirtualActionSource {

    /**
     * Ein Schritt: nach {@code waitTicks} Takten wird {@code action} angetippt.
     *
     * @param waitTicks Wartezeit seit dem vorigen Schritt in Takten
     * @param action    Aktion
     */
    public record Step(int waitTicks, AccessibilityInputBus.VirtualAction action) {

        /** Prüft den Schritt. */
        public Step {
            Objects.requireNonNull(action, "action");
            if (waitTicks < 0) {
                throw new IllegalArgumentException("waitTicks darf nicht negativ sein");
            }
        }
    }

    private final String id;
    private final List<Step> steps;
    private boolean triggered;
    private int next = -1;
    private long dueFrame;

    /**
     * Erstellt ein Makro.
     *
     * @param id    eindeutiger Name
     * @param steps Schritte
     */
    public AccessibilityMacro(String id, List<Step> steps) {
        this.id = Objects.requireNonNull(id, "id");
        this.steps = List.copyOf(steps);
    }

    /** Startet die Folge beim nächsten Takt neu. */
    public synchronized void trigger() {
        triggered = true;
    }

    /**
     * Gibt an, ob die Folge noch läuft.
     *
     * @return {@code true} bis zum letzten Schritt
     */
    public synchronized boolean isRunning() {
        return triggered || next >= 0;
    }

    @Override
    public String id() {
        return id;
    }

    @Override
    public Kind kind() {
        return Kind.SCRIPTED;
    }

    @Override
    public synchronized void poll(long frame, Sink sink) {
        if (triggered && !steps.isEmpty()) {
            next = 0;
            dueFrame = frame + steps.get(0).waitTicks();
        }
        triggered = false;
        while (next >= 0 && frame >= dueFrame) {
            sink.emit(steps.get(next).action(), AccessibilityInputBus.Phase.TAP);
            next++;
            if (next >= steps.size()) {
                next = -1;
            } else {
                dueFrame = frame + steps.get(next).waitTicks();
            }
        }
    }
}
