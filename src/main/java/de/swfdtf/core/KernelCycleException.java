package de.swfdtf.core;

import java.util.List;
import java.util.stream.Collectors;

/**
 * Zyklische Abhängigkeit zwischen Subsystemen, erkannt beim Start des {@link EngineKernel} ({@code #6026}).
 */
public final class KernelCycleException extends IllegalStateException {

    private static final long serialVersionUID = 1L;

    /** Zyklus als Typnamen, erstes Element = letztes Element. */
    private final List<String> cycle;

    /**
     * Erzeugt die Ausnahme.
     *
     * @param cycle Zyklus als Klassen, erstes Element am Ende wiederholt
     */
    public KernelCycleException(List<Class<?>> cycle) {
        super("Zyklische Subsystem-Abhängigkeit: "
                + cycle.stream().map(Class::getSimpleName).collect(Collectors.joining(" → ")));
        this.cycle = cycle.stream().map(Class::getName).toList();
    }

    /**
     * Zyklus als voll qualifizierte Typnamen (erstes Element am Ende wiederholt).
     *
     * @return Zykluspfad
     */
    public List<String> cycle() {
        return cycle;
    }
}
