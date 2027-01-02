package de.swfdtf.tools;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest für {@code #4970}: Filter auf loopfähig und unter 2 s liefert korrekte Treffer aus 3000 Clips.
 */
class AnimLibraryIndexTest {

    @Test
    void filtersLoopingClipsUnderTwoSecondsAcrossThreeThousandEntries() {
        AnimLibraryIndex index = new AnimLibraryIndex();
        int expectedCount = 0;
        for (int i = 0; i < 3000; i++) {
            boolean looping = (i % 3) == 0;
            float duration = 0.5f + (i % 10) * 0.4f; // 0.5 .. 4.1 s
            float rootDist = (i % 5) * 0.8f;
            Set<String> tags = (i % 2 == 0) ? Set.of("locomotion") : Set.of("combat");
            index.add(new AnimLibraryIndex.ClipEntry("clip_" + i, tags, duration, rootDist, looping));
            if (looping && duration < 2.0f) {
                expectedCount++;
            }
        }
        assertEquals(3000, index.size());

        AnimLibraryIndex.Query query = new AnimLibraryIndex.Query(
                Set.of(), null, 1.999f, null, null, true);
        List<AnimLibraryIndex.ClipEntry> results = index.search(query);
        assertEquals(expectedCount, results.size());
        for (AnimLibraryIndex.ClipEntry entry : results) {
            assertTrue(entry.looping());
            assertTrue(entry.durationSeconds() < 2.0f);
        }
    }
}
