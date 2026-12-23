package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Belegt den prüfbaren Rechenteil von {@code #5585}: Akkustand lesen, Entladung und Leistungsintegration in mWh
 * je Szene. Die 5-Minuten-Messung am echten Gerät und die Studio-Anzeige fehlen auf dieser Maschine.
 */
class EnergyProbeTest {

    private static final String DUMP = """
            Current Battery Service state:
              AC powered: false
              status: 3
              level: 87
              voltage: 4100
              Charge counter: 3000000
            """;

    @Test
    void parsesLevelVoltageAndChargeCounterFromDumpsys() {
        EnergyProbe.BatterySnapshot snapshot = EnergyProbe.parseBatteryDump(DUMP);

        assertEquals(new EnergyProbe.BatterySnapshot(87, 4100, 3_000_000L), snapshot);
    }

    @Test
    void parseFailsWhenChargeCounterIsMissing() {
        assertThrows(IllegalArgumentException.class,
                () -> EnergyProbe.parseBatteryDump("  level: 50\n  voltage: 4000\n"));
    }

    @Test
    void dischargeOf50MilliAmpHoursAt4100MilliVoltIs205MilliWattHours() {
        EnergyProbe.BatterySnapshot start = new EnergyProbe.BatterySnapshot(87, 4100, 3_000_000L);
        EnergyProbe.BatterySnapshot end = new EnergyProbe.BatterySnapshot(86, 4100, 2_950_000L);

        assertEquals(205.0, EnergyProbe.dischargeMilliWattHours(start, end), 1e-9);
    }

    @Test
    void dischargeRejectsChargingDuringMeasurement() {
        EnergyProbe.BatterySnapshot start = new EnergyProbe.BatterySnapshot(50, 4000, 1_000_000L);
        EnergyProbe.BatterySnapshot end = new EnergyProbe.BatterySnapshot(51, 4000, 1_100_000L);

        assertThrows(IllegalArgumentException.class, () -> EnergyProbe.dischargeMilliWattHours(start, end));
    }

    @Test
    void fiveMinuteSceneAt1200MilliWattIsOneHundredMilliWattHours() {
        List<EnergyProbe.PowerSample> samples = List.of(
                new EnergyProbe.PowerSample(0L, 1200.0),
                new EnergyProbe.PowerSample(150_000L, 1200.0),
                new EnergyProbe.PowerSample(300_000L, 1200.0));

        EnergyProbe.SceneEnergy scene = EnergyProbe.measureScene("Testszene", samples);

        assertEquals("Testszene", scene.scene());
        assertEquals(100.0, scene.milliWattHours(), 1e-9);
    }

    @Test
    void integrationUsesTrapezoidRuleForRampingPower() {
        List<EnergyProbe.PowerSample> samples = List.of(
                new EnergyProbe.PowerSample(0L, 0.0),
                new EnergyProbe.PowerSample(3_600_000L, 2000.0));

        assertEquals(1000.0, EnergyProbe.integrateMilliWattHours(samples), 1e-9);
    }

    @Test
    void integrationRejectsNonIncreasingTimestamps() {
        List<EnergyProbe.PowerSample> samples = List.of(
                new EnergyProbe.PowerSample(1000L, 100.0),
                new EnergyProbe.PowerSample(1000L, 100.0));

        assertThrows(IllegalArgumentException.class, () -> EnergyProbe.integrateMilliWattHours(samples));
    }
}
