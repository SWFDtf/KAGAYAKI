package de.swfdtf.core;

import de.swfdtf.graphics.GraphicsRuntimeServices;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link PowerState} ({@code #5445}).
 */
class PowerStateTest {

    @Test
    void simulatedBatteryDropsFrameLimitTo30AndMainsRestoresMonitorRate() {
        GraphicsRuntimeServices.FramePacer pacer = new GraphicsRuntimeServices.FramePacer();
        List<PowerState.EffectQuality> qualities = new ArrayList<>();
        PowerState power = new PowerState(144, pacer::setTargetFps, qualities::add);
        assertEquals(144, pacer.getTargetFps(), "Start im Netzbetrieb: Monitorrate");

        power.update(PowerState.Snapshot.battery(80));
        assertEquals(30, pacer.getTargetFps());
        assertEquals(30, power.frameLimit());
        assertEquals(PowerState.EffectQuality.MEDIUM, power.effectQuality());

        power.update(PowerState.Snapshot.mains());
        assertEquals(144, pacer.getTargetFps());
        assertEquals(PowerState.EffectQuality.HIGH, power.effectQuality());
        assertEquals(List.of(PowerState.EffectQuality.HIGH, PowerState.EffectQuality.MEDIUM,
                PowerState.EffectQuality.HIGH), qualities);
    }

    @Test
    void powerSavingAndLowChargeReduceEffectQuality() {
        PowerState power = new PowerState(60, null, null);

        power.poll(() -> new PowerState.Snapshot(PowerState.PowerSource.BATTERY, false, 15, false));
        assertEquals(PowerState.EffectQuality.LOW, power.effectQuality());
        power.update(new PowerState.Snapshot(PowerState.PowerSource.BATTERY, true, 90, false));
        assertEquals(PowerState.EffectQuality.LOW, power.effectQuality());
        assertEquals(30, power.frameLimit());

        PowerState fast = new PowerState(120, null, null);
        fast.update(new PowerState.Snapshot(PowerState.PowerSource.AC, true, 100, true));
        assertEquals(60, fast.frameLimit());
        assertEquals(PowerState.EffectQuality.MEDIUM, fast.effectQuality());
    }

    @Test
    void parsesMacOsPmsetOutput() {
        String battery = "Now drawing from 'Battery Power'\n"
                + " -InternalBattery-0 (id=1234)\t76%; discharging; 5:12 remaining present: true\n";
        String ac = "Now drawing from 'AC Power'\n -InternalBattery-0 (id=1234)\t100%; charged; 0:00 remaining\n";

        PowerState.Snapshot b = PowerState.parsePmset(battery, " lowpowermode         1\n");
        assertEquals(PowerState.PowerSource.BATTERY, b.source());
        assertEquals(76, b.chargePercent());
        assertTrue(b.powerSaving());
        assertFalse(b.charging());
        PowerState.Snapshot a = PowerState.parsePmset(ac, " lowpowermode         0\n");
        assertEquals(PowerState.PowerSource.AC, a.source());
        assertTrue(a.charging());
        assertFalse(a.powerSaving());
    }

    @Test
    void parsesLinuxSysfs(@TempDir Path dir) throws Exception {
        Path ac = Files.createDirectories(dir.resolve("AC"));
        Files.writeString(ac.resolve("type"), "Mains\n");
        Files.writeString(ac.resolve("online"), "0\n");
        Path bat = Files.createDirectories(dir.resolve("BAT0"));
        Files.writeString(bat.resolve("type"), "Battery\n");
        Files.writeString(bat.resolve("capacity"), "42\n");
        Files.writeString(bat.resolve("status"), "Discharging\n");

        PowerState.Snapshot s = PowerState.parseLinuxSysfs(dir);
        assertEquals(PowerState.PowerSource.BATTERY, s.source());
        assertEquals(42, s.chargePercent());

        Files.writeString(ac.resolve("online"), "1\n");
        assertEquals(PowerState.PowerSource.AC, PowerState.parseLinuxSysfs(dir).source());
    }

    @Test
    void systemProbeNeverThrows() {
        assertNotNull(PowerState.systemProbe().sample().source());
    }
}
