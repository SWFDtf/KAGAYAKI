package de.swfdtf.tools;

import de.swfdtf.tools.IncrementalBakeTracker.ChartSpec;
import de.swfdtf.tools.IncrementalBakeTracker.LightSpec;
import de.swfdtf.tools.IncrementalBakeTracker.RebakePlan;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4687}: {@link IncrementalBakeTracker} hasht Geometrie, Materialien und Lichter pro
 * Lightmap-Chart und bakt beim Verschieben einer Lampe höchstens die Charts innerhalb ihres Einflussradius neu.
 */
class IncrementalBakeTrackerTest {

    @Test
    void movingLampRebakesOnlyChartsWithinOldOrNewInfluenceRadius() {
        // 20 Charts entlang der X-Achse: jeder Chart belegt [2*i, 2*i + 1.5] x [0, 1] x [0, 1].
        List<ChartSpec> charts = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            float x0 = i * 2.0f;
            charts.add(new ChartSpec(
                    "chart_" + i,
                    x0, 0f, 0f,
                    x0 + 1.5f, 1f, 1f,
                    "geo_v1_" + i,
                    "mat_v1_" + i));
        }

        LightSpec sun = new LightSpec("sun_far", 100f, 100f, 100f, 5f, 10f, 1f, 1f, 1f);
        LightSpec lampBefore = new LightSpec("corridor_lamp", 10.5f, 0.5f, 0.5f, 2.5f, 40f, 1f, 0.9f, 0.8f);
        List<LightSpec> initialLights = List.of(sun, lampBefore);

        IncrementalBakeTracker tracker = new IncrementalBakeTracker();
        RebakePlan initial = tracker.commitBake(charts, initialLights);
        assertEquals(20, initial.dirtyCharts().size(), "Erster Bake muss alle 20 Charts backen");

        // Unveränderter Lauf bakt 0 Charts neu.
        RebakePlan unchanged = tracker.planRebake(charts, initialLights);
        assertTrue(unchanged.dirtyCharts().isEmpty());
        assertEquals(20, unchanged.cleanCharts().size());

        // Lampe um 1,0 m entlang +X verschieben (Radius bleibt 2,5 m).
        LightSpec lampAfter = new LightSpec("corridor_lamp", 11.5f, 0.5f, 0.5f, 2.5f, 40f, 1f, 0.9f, 0.8f);
        List<LightSpec> movedLights = List.of(sun, lampAfter);

        Set<String> expectedAffected = new HashSet<>();
        for (ChartSpec c : charts) {
            if (IncrementalBakeTracker.affectsChart(c, lampBefore)
                    || IncrementalBakeTracker.affectsChart(c, lampAfter)) {
                expectedAffected.add(c.id());
            }
        }
        assertTrue(expectedAffected.size() >= 2 && expectedAffected.size() <= 5,
                "Erwartet kleine lokale Chart-Gruppe im Einflussradius, war " + expectedAffected.size());

        RebakePlan movedPlan = tracker.commitBake(charts, movedLights);
        assertEquals(expectedAffected, new HashSet<>(movedPlan.dirtyCharts()),
                "Es dürfen höchstens die Charts im alten/neuen Einflussradius neu gebacken werden");
        for (String clean : movedPlan.cleanCharts()) {
            assertFalse(expectedAffected.contains(clean));
        }

        // Persistenz über JSON-Roundtrip erhält den Cache-Zustand vollständig.
        IncrementalBakeTracker reloaded = IncrementalBakeTracker.fromJson(tracker.toJson());
        assertTrue(reloaded.planRebake(charts, movedLights).dirtyCharts().isEmpty());

        // Materialänderung an genau einem Chart invalidiert nur diesen einen Chart.
        List<ChartSpec> updatedCharts = new ArrayList<>(charts);
        ChartSpec c0 = charts.get(0);
        updatedCharts.set(0, new ChartSpec(
                c0.id(), c0.minX(), c0.minY(), c0.minZ(), c0.maxX(), c0.maxY(), c0.maxZ(),
                c0.geometryHash(), "mat_v2_0"));
        RebakePlan matChange = reloaded.planRebake(updatedCharts, movedLights);
        assertEquals(List.of("chart_0"), matChange.dirtyCharts());
    }
}
