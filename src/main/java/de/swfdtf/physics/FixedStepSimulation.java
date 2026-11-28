package de.swfdtf.physics;

/**
 * Simulation, die ausschließlich in festen Zeitschritten fortgeschrieben wird ({@code #3622}).
 */
@FunctionalInterface
public interface FixedStepSimulation {

    /**
     * Führt genau einen festen Simulationsschritt aus.
     *
     * @param fixedDelta fester Zeitschritt in Sekunden (bei jedem Aufruf identisch)
     */
    void step(double fixedDelta);
}
