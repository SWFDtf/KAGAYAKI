package de.swfdtf.state;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #5052}: Prioritäts-Akkumulator verteilt das Paket-Budget nach Distanz, Wichtigkeit und
 * Wartezeit; keine relevante Entität bleibt länger als 1 s ohne Update.
 */
class ReplicationPrioritizerTest {

    @Test
    void noRelevantEntityStarvesLongerThanOneSecondUnderTightBudget() {
        ReplicationPrioritizer prioritizer = new ReplicationPrioritizer();
        Random rnd = new Random(5052);
        int entityCount = 200;
        List<ReplicationPrioritizer.EntitySnapshotInfo> entities = new ArrayList<>(entityCount);
        for (int i = 0; i < entityCount; i++) {
            double distance = i < 20 ? 2.0 + rnd.nextDouble() * 8.0 : 20.0 + rnd.nextDouble() * 480.0;
            double importance = i < 20 ? 6.0 + rnd.nextDouble() * 4.0 : 0.1 + rnd.nextDouble() * 0.9;
            entities.add(new ReplicationPrioritizer.EntitySnapshotInfo(i, distance, importance, 20));
        }

        int budgetBytes = 160; // 8 Entitäten pro Tick bei 60 Hz = 480 Updates/s für 200 Entitäten
        double dt = 1.0 / 60.0;
        int ticks = 360; // 6 Sekunden

        double[] lastUpdated = new double[entityCount];
        int[] updateCounts = new int[entityCount];
        double worstGapSeconds = 0.0;

        for (int tick = 1; tick <= ticks; tick++) {
            double now = tick * dt;
            ReplicationPrioritizer.Allocation alloc = prioritizer.select(entities, budgetBytes, now);
            assertTrue(alloc.bytesUsed() <= budgetBytes, "Budget überschritten");
            assertEquals(8, alloc.entityIds().length, "Budget voll ausgenutzt");

            for (int id : alloc.entityIds()) {
                double gap = now - lastUpdated[id];
                if (gap > worstGapSeconds) {
                    worstGapSeconds = gap;
                }
                lastUpdated[id] = now;
                updateCounts[id]++;
            }
            assertTrue(alloc.maxStalenessSeconds() < 1.0,
                    "Maximale Rest-Wartezeit darf 1 s nicht überschreiten: " + alloc.maxStalenessSeconds());
        }

        for (int i = 0; i < entityCount; i++) {
            double tailGap = ticks * dt - lastUpdated[i];
            worstGapSeconds = Math.max(worstGapSeconds, tailGap);
            assertTrue(updateCounts[i] >= 5, "Entität " + i + " zu selten aktualisiert: " + updateCounts[i]);
        }
        assertTrue(worstGapSeconds < 1.0, "Größte Lücke zwischen Updates >= 1 s: " + worstGapSeconds);

        double closeAvg = 0.0;
        for (int i = 0; i < 20; i++) {
            closeAvg += updateCounts[i];
        }
        closeAvg /= 20.0;
        double farAvg = 0.0;
        for (int i = 20; i < entityCount; i++) {
            farAvg += updateCounts[i];
        }
        farAvg /= (entityCount - 20);
        assertTrue(closeAvg > farAvg * 1.5,
                "Nahe/wichtige Entitäten müssen häufiger aktualisiert werden: close=" + closeAvg + ", far=" + farAvg);
    }

    @Test
    void skipsOversizedEntityAndPrunesIrrelevantEntities() {
        ReplicationPrioritizer prioritizer = new ReplicationPrioritizer();
        List<ReplicationPrioritizer.EntitySnapshotInfo> round1 = List.of(
                new ReplicationPrioritizer.EntitySnapshotInfo(1, 1.0, 10.0, 100),
                new ReplicationPrioritizer.EntitySnapshotInfo(2, 5.0, 2.0, 24),
                new ReplicationPrioritizer.EntitySnapshotInfo(3, 10.0, 1.0, 24));

        ReplicationPrioritizer.Allocation alloc1 = prioritizer.select(round1, 50, 0.1);
        assertEquals(48, alloc1.bytesUsed());
        assertEquals(2, alloc1.entityIds().length);
        assertEquals(3, prioritizer.trackedCount());
        assertTrue(prioritizer.accumulatorOf(1) > 0.0, "Nicht gesendete Entität behält Akkumulator");

        List<ReplicationPrioritizer.EntitySnapshotInfo> round2 = List.of(
                new ReplicationPrioritizer.EntitySnapshotInfo(2, 5.0, 2.0, 24));
        prioritizer.select(round2, 50, 0.2);
        assertEquals(1, prioritizer.trackedCount());
        assertEquals(-1.0, prioritizer.stalenessSeconds(1, 0.2));
    }

    @Test
    void rejectsInvalidArgumentsAndBackwardsTime() {
        assertThrows(IllegalArgumentException.class,
                () -> new ReplicationPrioritizer.Config(0.0, 1.0, 1.0, 10.0));
        assertThrows(IllegalArgumentException.class,
                () -> new ReplicationPrioritizer.EntitySnapshotInfo(1, -1.0, 1.0, 10));

        ReplicationPrioritizer prioritizer = new ReplicationPrioritizer();
        ReplicationPrioritizer.Allocation empty = prioritizer.select(List.of(), 100, 1.0);
        assertEquals(0, empty.entityIds().length);
        assertThrows(IllegalArgumentException.class, () -> prioritizer.select(List.of(), 100, 0.5));
        assertThrows(IllegalArgumentException.class, () -> prioritizer.select(List.of(), -1, 1.1));
    }
}
