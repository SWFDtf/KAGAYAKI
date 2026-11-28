package de.swfdtf.ecs;

import java.util.List;

/**
 * Wird vom {@link SystemScheduler} geworfen, wenn explizite Ordnungsabhängigkeiten einen Zyklus bilden
 * ({@code #3424}).
 */
public final class SchedulerCycleException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    /** Systemnamen entlang des Zyklus (unveränderlich). */
    private final List<String> cycle;

    /**
     * Erzeugt die Ausnahme.
     *
     * @param cycle Systemnamen entlang des Zyklus (erstes Element wiederholt sich am Ende)
     */
    public SchedulerCycleException(List<String> cycle) {
        super("cyclic system dependency: " + String.join(" -> ", cycle));
        this.cycle = List.copyOf(cycle);
    }

    /**
     * Liefert die Systemnamen entlang des Zyklus.
     *
     * @return unveränderliche Liste
     */
    public List<String> cycle() {
        return cycle;
    }
}
