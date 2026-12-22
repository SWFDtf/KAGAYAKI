package de.swfdtf.platform;

import de.swfdtf.platform.ThermalGovernor.Decision;
import de.swfdtf.platform.ThermalGovernor.Level;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Prüft {@link ThermalGovernor} ({@code #5473}). Die Dauerlauf-Simulation ist nur eine Ergänzung: sie ersetzt den
 * Test auf realer Hardware nicht.
 */
class ThermalGovernorTest {

    /** Wärmemenge, bei der die Drosselung einsetzt (Headroom 1.0). */
    private static final double THROTTLE_HEAT = 250.0;
    /** Zeitkonstante der Wärmeabgabe in Sekunden. */
    private static final double DISSIPATION_SECONDS = 300.0;

    @Test
    void androidHeadroomMapsToSharedLevelsAndUnknownValueIsEmpty() {
        assertEquals(Optional.of(Level.NOMINAL), ThermalGovernor.fromAndroidHeadroom(0.2));
        assertEquals(Optional.of(Level.ELEVATED), ThermalGovernor.fromAndroidHeadroom(0.6));
        assertEquals(Optional.of(Level.HOT), ThermalGovernor.fromAndroidHeadroom(0.85));
        assertEquals(Optional.of(Level.CRITICAL), ThermalGovernor.fromAndroidHeadroom(1.0));
        assertEquals(Optional.empty(), ThermalGovernor.fromAndroidHeadroom(Double.NaN));
    }

    @Test
    void iosThermalStateMapsToSharedLevels() {
        assertEquals(Level.NOMINAL, ThermalGovernor.fromIosThermalState(0));
        assertEquals(Level.ELEVATED, ThermalGovernor.fromIosThermalState(1));
        assertEquals(Level.HOT, ThermalGovernor.fromIosThermalState(2));
        assertEquals(Level.CRITICAL, ThermalGovernor.fromIosThermalState(3));
        assertThrows(IllegalArgumentException.class, () -> ThermalGovernor.fromIosThermalState(4));
    }

    @Test
    void risingLevelAppliesImmediatelyButCoolingNeedsSeveralSamples() {
        ThermalGovernor governor = new ThermalGovernor();

        assertEquals(Level.HOT, governor.update(Optional.of(Level.HOT)).level());
        assertEquals(Level.HOT, governor.update(Optional.of(Level.NOMINAL)).level());
        assertEquals(Level.HOT, governor.update(Optional.of(Level.NOMINAL)).level());
        assertEquals(Level.NOMINAL, governor.update(Optional.of(Level.NOMINAL)).level());
    }

    @Test
    void unknownSampleLeavesStateUnchanged() {
        ThermalGovernor governor = new ThermalGovernor();
        governor.update(Optional.of(Level.ELEVATED));

        Decision decision = governor.update(Optional.empty());

        assertEquals(Level.ELEVATED, decision.level());
        assertEquals(Level.ELEVATED, governor.level());
    }

    @Test
    void resolutionDropsBeforeFrameRateAndFrameRateDropsFromHot() {
        Decision elevated = ThermalGovernor.decisionFor(Level.ELEVATED);
        Decision hot = ThermalGovernor.decisionFor(Level.HOT);

        assertTrue(elevated.resolutionScale() < 1.0f);
        assertEquals(60, elevated.targetFps());
        assertEquals(45, hot.targetFps());
    }

    @Test
    void thirtyMinuteSimulationWithGovernorAvoidsOsThrottlingWithoutGovernorItThrottles() {
        SimulationResult withoutGovernor = simulate(false);
        SimulationResult withGovernor = simulate(true);

        assertTrue(withoutGovernor.throttledAtSecond() > 0,
                "Ohne Regler muss die Drosselung im Modell einsetzen");
        assertTrue(withoutGovernor.throttledAtSecond() < 1200,
                "Ohne Regler setzt die Drosselung etwa nach 10 min ein, war " + withoutGovernor.throttledAtSecond());
        assertEquals(-1, withGovernor.throttledAtSecond(), "Mit Regler darf die Drosselung nicht einsetzen");
        assertTrue(withGovernor.minTargetFps() >= 45, "Bildrate fiel unter 45, war " + withGovernor.minTargetFps());
    }

    /**
     * Ergebnis einer Dauerlaufsimulation.
     *
     * @param throttledAtSecond Sekunde des ersten Drosselns oder {@code -1}
     * @param minTargetFps      niedrigste angeforderte Bildrate
     */
    private record SimulationResult(int throttledAtSecond, int minTargetFps) {
    }

    /**
     * Einfaches Wärmemodell: Last = Skalierung² · Bildrate/60, Wärme folgt {@code dW/dt = Last − W/τ}. Die
     * Drosselung setzt bei {@link #THROTTLE_HEAT} ein. Die Modellwerte sind Annahmen, keine Messung.
     */
    private static SimulationResult simulate(boolean withGovernor) {
        ThermalGovernor governor = new ThermalGovernor();
        double heat = 0.0;
        int throttledAt = -1;
        int minFps = Integer.MAX_VALUE;
        for (int second = 0; second < 30 * 60; second++) {
            Decision decision = withGovernor
                    ? governor.update(ThermalGovernor.fromAndroidHeadroom(heat / THROTTLE_HEAT))
                    : new Decision(Level.NOMINAL, 1.0f, 60);
            double scale = decision.resolutionScale();
            double load = scale * scale * (decision.targetFps() / 60.0);
            heat += load - heat / DISSIPATION_SECONDS;
            if (throttledAt < 0 && heat >= THROTTLE_HEAT) {
                throttledAt = second;
            }
            minFps = Math.min(minFps, decision.targetFps());
        }
        return new SimulationResult(throttledAt, minFps);
    }
}
