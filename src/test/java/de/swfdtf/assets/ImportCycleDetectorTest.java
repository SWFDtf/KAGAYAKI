package de.swfdtf.assets;

import de.swfdtf.assets.ImportCycleDetector.ImportCycleException;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link ImportCycleDetector} ({@code #5688}). */
class ImportCycleDetectorTest {

    /** Akzeptanz: Zwei sich gegenseitig referenzierende Prefabs erzeugen Fehler mit vollständigem Zyklus. */
    @Test
    void mutuallyReferencingPrefabsThrowExceptionWithCompleteCyclePath() {
        Map<String, List<String>> graph = Map.of(
                "prefab/a.vprefab", List.of("prefab/b.vprefab"),
                "prefab/b.vprefab", List.of("prefab/a.vprefab")
        );

        ImportCycleException ex = assertThrows(ImportCycleException.class,
                () -> ImportCycleDetector.assertAcyclic(graph));
        assertEquals(List.of("prefab/a.vprefab", "prefab/b.vprefab", "prefab/a.vprefab"), ex.cyclePath());
        assertTrue(ex.getMessage().contains("prefab/a.vprefab -> prefab/b.vprefab -> prefab/a.vprefab"));
    }

    @Test
    void detectsTransitiveCycleAndAcceptsAcyclicGraph() {
        Map<String, List<String>> cyclic = Map.of(
                "root", List.of("a"),
                "a", List.of("b"),
                "b", List.of("c"),
                "c", List.of("a")
        );
        Optional<List<String>> cycle = ImportCycleDetector.findCycle(cyclic);
        assertTrue(cycle.isPresent());
        assertEquals(List.of("a", "b", "c", "a"), cycle.get());

        Map<String, List<String>> acyclic = Map.of(
                "scene", List.of("prefab/a", "prefab/b"),
                "prefab/a", List.of("tex/wood"),
                "prefab/b", List.of("tex/wood")
        );
        assertTrue(ImportCycleDetector.findCycle(acyclic).isEmpty());
        assertDoesNotThrow(() -> ImportCycleDetector.assertAcyclic(acyclic));
    }
}
