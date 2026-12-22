package de.swfdtf.tools;

import de.swfdtf.tools.HotReloadChangeSet.Change;
import de.swfdtf.tools.HotReloadChangeSet.Kind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Prüft die Änderungserkennung {@link HotReloadChangeSet} für {@code #5489} (ohne Transport). */
class HotReloadChangeSetTest {

    @TempDir
    Path tempDir;

    @Test
    void diffReportsAddedChangedAndRemovedFilesSortedByPath() throws IOException {
        Files.writeString(tempDir.resolve("a.vjava"), "label intro");
        Files.writeString(tempDir.resolve("b.vjava"), "label outro");
        Map<String, String> before = HotReloadChangeSet.snapshot(tempDir);

        Files.writeString(tempDir.resolve("a.vjava"), "label intro changed");
        Files.delete(tempDir.resolve("b.vjava"));
        Files.writeString(tempDir.resolve("c.vjava"), "label new");
        Map<String, String> after = HotReloadChangeSet.snapshot(tempDir);

        assertEquals(List.of(
                new Change("a.vjava", Kind.CHANGED),
                new Change("b.vjava", Kind.REMOVED),
                new Change("c.vjava", Kind.ADDED)),
                HotReloadChangeSet.diff(before, after));
    }

    @Test
    void unchangedTreeYieldsNoChangesAndHiddenFilesAreIgnored() throws IOException {
        Files.writeString(tempDir.resolve("scene.vjava"), "label start");
        Files.writeString(tempDir.resolve(".DS_Store"), "junk");
        Map<String, String> before = HotReloadChangeSet.snapshot(tempDir);

        Files.writeString(tempDir.resolve(".DS_Store"), "other junk");
        Map<String, String> after = HotReloadChangeSet.snapshot(tempDir);

        assertFalse(before.containsKey(".DS_Store"));
        assertTrue(HotReloadChangeSet.diff(before, after).isEmpty());
    }
}
