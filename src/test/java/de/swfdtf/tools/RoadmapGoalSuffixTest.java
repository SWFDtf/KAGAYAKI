package de.swfdtf.tools;

import de.swfdtf.tools.QualityAssuranceAndReleaseServices.RoadmapProgressReporter;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Zielnummern mit Buchstaben-Suffix (z. B. {@code #5621b}) zählen im Fortschrittsbericht mit. */
class RoadmapGoalSuffixTest {

    @Test
    void goalsWithLetterSuffixAreCountedByPriority(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("ZIELE.md");
        Files.writeString(file, String.join("\n",
                "- [x] **#5621** `[P5]` `de.swfdtf.platform` — **Alt:** *Akzeptanz:* ok.",
                "- [ ] **#5621b** `[P0]` `de.swfdtf.platform` — **Neu:** *Akzeptanz:* ok.",
                "- [ ] **#5621c** `[P0]` `docs` — **Neu:** *Akzeptanz:* ok.",
                "- [x] **#0001** `[P0]` `de.swfdtf.core` — **Alt:** *Akzeptanz:* ok.",
                ""));
        var summary = RoadmapProgressReporter.summarizeZieleMarkdown(file);
        assertEquals(2, summary.openByPriority().get("P0"));
        assertEquals(1, summary.completedByPriority().get("P0"));
        assertEquals(1, summary.completedByPriority().get("P5"));
    }

    @Test
    void realRoadmapListsBothNewGoalsAsOpenP0() throws Exception {
        String text = Files.readString(Path.of("ZIELE.md"));
        assertEquals(true, text.contains("- [ ] **#5621b** `[P0]`"));
        assertEquals(true, text.contains("- [ ] **#5621c** `[P0]`"));
    }
}
