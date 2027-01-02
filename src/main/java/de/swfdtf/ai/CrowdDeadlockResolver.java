package de.swfdtf.ai;

import java.util.Arrays;
import java.util.Objects;

/**
 * Löst gegenseitige Blockaden ({@code #4468}): Summiert je Agent, wie weit er hinter seinem Wunschtempo zurückbleibt,
 * und lenkt ihn dann vorübergehend nach rechts. Weil alle zur selben Seite ausweichen, löst sich auch die symmetrische
 * Begegnung. Nach jedem {@link OrcaSimulator#step()} einmal {@link #update(double)} aufrufen.
 */
public final class CrowdDeadlockResolver {

    private static final double THRESHOLD_SECONDS = 0.15;
    private static final double SIDE_STEP = -Math.PI / 4;

    private final OrcaSimulator simulator;
    private double[] lag = new double[16];

    /**
     * Beobachtet eine Simulation.
     *
     * @param simulator Simulation
     */
    public CrowdDeadlockResolver(OrcaSimulator simulator) {
        this.simulator = Objects.requireNonNull(simulator, "simulator");
    }

    /**
     * Wertet den letzten Schritt aus.
     *
     * @param dt Schrittweite in Sekunden
     */
    public void update(double dt) {
        if (lag.length < simulator.agentCount()) {
            lag = Arrays.copyOf(lag, simulator.agentCount() * 2);
        }
        for (int a = 0; a < simulator.agentCount(); a++) {
            double shortfall = 1.0 - Math.max(0, simulator.progressSpeed(a)) / simulator.maxSpeed(a);
            boolean waiting = simulator.distanceToGoal(a) > simulator.radius(a) && shortfall > 0.4;
            lag[a] = Math.clamp(lag[a] + (waiting ? dt * shortfall : -dt), 0, 3 * THRESHOLD_SECONDS);
            simulator.setSideStep(a, lag[a] > THRESHOLD_SECONDS ? SIDE_STEP : 0);
        }
    }
}
