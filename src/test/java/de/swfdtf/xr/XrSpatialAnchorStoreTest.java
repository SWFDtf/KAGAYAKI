package de.swfdtf.xr;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Akzeptanztest {@code #6063}: Nach Neustart erscheint die Bühne am selben realen Ort.
 */
class XrSpatialAnchorStoreTest {

    @Test
    void stageAnchorSurvivesRestartWithIdenticalPoseAndRoom(@TempDir Path tempDir) throws IOException {
        Path file = tempDir.resolve("xr/anchors.json");
        XrPose stagePose = new XrPose(1.25f, 0.0f, -2.4f, 0.0f, 0.38268343f, 0.0f, 0.9238795f);
        Instant savedAt = Instant.parse("2026-12-01T18:00:00Z");

        XrSpatialAnchorStore beforeRestart = new XrSpatialAnchorStore(file);
        beforeRestart.save(new XrSpatialAnchor("main_stage", stagePose, "wohnzimmer-1", savedAt));

        // Neustart simulieren: komplett neue Store-Instanz liest dieselbe Datei.
        XrSpatialAnchorStore afterRestart = new XrSpatialAnchorStore(file);
        Optional<XrSpatialAnchor> loaded = afterRestart.find("main_stage");
        assertTrue(loaded.isPresent());
        assertEquals("wohnzimmer-1", loaded.get().roomId());
        assertEquals(savedAt, loaded.get().savedAt());
        assertEquals(stagePose.px(), loaded.get().pose().px(), 1e-6f);
        assertEquals(stagePose.py(), loaded.get().pose().py(), 1e-6f);
        assertEquals(stagePose.pz(), loaded.get().pose().pz(), 1e-6f);
        assertEquals(stagePose.qy(), loaded.get().pose().qy(), 1e-6f);
        assertEquals(stagePose.qw(), loaded.get().pose().qw(), 1e-6f);

        assertTrue(afterRestart.remove("main_stage"));
        assertFalse(afterRestart.remove("main_stage"));
        XrSpatialAnchorStore afterDelete = new XrSpatialAnchorStore(file);
        assertTrue(afterDelete.list().isEmpty());
    }
}
