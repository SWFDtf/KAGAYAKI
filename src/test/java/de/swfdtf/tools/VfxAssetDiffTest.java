package de.swfdtf.tools;

import de.swfdtf.vfx.EmitterAsset;
import de.swfdtf.vfx.VfxModule;
import de.swfdtf.vfx.VfxModuleType;
import de.swfdtf.vfx.VfxParam;
import de.swfdtf.vfx.VfxSimTarget;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4956}: Diff zeigt geänderten Parameter mit altem und neuem Wert.
 */
class VfxAssetDiffTest {

    @Test
    void diffReportsChangedParameterWithOldAndNewValues() {
        EmitterAsset before = new EmitterAsset("fire", VfxSimTarget.CPU, 10, 500, 1f, true, List.of(
                VfxModule.of(VfxModuleType.SPAWN_RATE, Map.of("rate", new VfxParam.FloatValue(20f))),
                VfxModule.of(VfxModuleType.INIT_LIFETIME, Map.of(
                        "min", new VfxParam.FloatValue(0.5f),
                        "max", new VfxParam.FloatValue(1.5f))),
                VfxModule.of(VfxModuleType.RENDER_SPRITE)));

        EmitterAsset after = new EmitterAsset("fire", VfxSimTarget.CPU, 10, 500, 1f, true, List.of(
                VfxModule.of(VfxModuleType.SPAWN_RATE, Map.of("rate", new VfxParam.FloatValue(80f))),
                VfxModule.of(VfxModuleType.INIT_LIFETIME, Map.of(
                        "min", new VfxParam.FloatValue(0.5f),
                        "max", new VfxParam.FloatValue(1.5f))),
                VfxModule.of(VfxModuleType.UPDATE_GRAVITY),
                VfxModule.of(VfxModuleType.RENDER_SPRITE)));

        VfxAssetDiff differ = new VfxAssetDiff();
        assertTrue(differ.diff(before, before).isIdentical());

        VfxAssetDiff.DiffReport report = differ.diff(before, after);
        assertFalse(report.isIdentical());
        assertEquals(2, report.changes().size());

        VfxAssetDiff.Change paramChange = report.changes().get(0);
        assertEquals(VfxAssetDiff.ChangeKind.PARAM_CHANGED, paramChange.kind());
        assertEquals("SPAWN_RATE.rate", paramChange.location());
        assertTrue(paramChange.oldValue().contains("20.0"));
        assertTrue(paramChange.newValue().contains("80.0"));

        VfxAssetDiff.Change modAdded = report.changes().get(1);
        assertEquals(VfxAssetDiff.ChangeKind.MODULE_ADDED, modAdded.kind());
        assertEquals("UPDATE_GRAVITY", modAdded.location());
        assertTrue(report.formatSummary().contains("20.0 -> "));
    }
}
