package de.swfdtf.assets;

import de.swfdtf.assets.ResumableImportRunner.RunReport;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link ResumableImportRunner} ({@code #5687}). */
class ResumableImportRunnerTest {

    @TempDir
    Path project;

    /** Akzeptanz: Abbruch bei 50 % und Neustart importiert nur die verbleibende Hälfte. */
    @Test
    void cancelAtHalfwayAndResumeImportsOnlyRemainingHalf() throws IOException {
        Map<AssetGuid, SourceAsset> sources = new HashMap<>();
        List<AssetGuid> guids = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
            AssetGuid guid = AssetGuid.newGuid();
            sources.put(guid, new SourceAsset(guid, "assets/tex" + i + ".ppm",
                    PpmTextureImporter.ID, ImportSettings.EMPTY, CountingImporter.ppm(4 + i, 4, i)));
            guids.add(guid);
        }

        CountingImporter importer = new CountingImporter(new PpmTextureImporter());
        ResumableImportRunner runner = new ResumableImportRunner(project);
        AtomicInteger checks = new AtomicInteger();

        // Erster Lauf bricht nach 5 abgeschlossenen Assets (50 %) ab.
        try (ImportDatabase db = ImportDatabase.open(project)) {
            AssetImportPipeline pipeline = new AssetImportPipeline(db, new AssetDependencyGraph(), sources::get);
            pipeline.registerImporter(importer);

            RunReport first = runner.run(pipeline, guids, () -> checks.getAndIncrement() >= 5);
            assertTrue(first.cancelled());
            assertFalse(first.isComplete());
            assertEquals(5, first.completedThisRun().size());
            assertEquals(0, first.skippedAlreadyDone().size());
            assertEquals(5, first.remainingAssets().size());
            assertEquals(5, importer.runs());
            assertTrue(Files.isRegularFile(runner.checkpointFile()));
        }

        // Zweiter Lauf mit frischer Datenbank-/Pipeline-Instanz setzt genau ab der zweiten Hälfte fort.
        try (ImportDatabase db = ImportDatabase.open(project)) {
            AssetImportPipeline pipeline = new AssetImportPipeline(db, new AssetDependencyGraph(), sources::get);
            pipeline.registerImporter(importer);

            RunReport second = runner.run(pipeline, guids, () -> false);
            assertFalse(second.cancelled());
            assertTrue(second.isComplete());
            assertEquals(5, second.skippedAlreadyDone().size());
            assertEquals(5, second.completedThisRun().size());
            assertTrue(second.remainingAssets().isEmpty());
            assertEquals(guids.subList(0, 5), second.skippedAlreadyDone());
            assertEquals(guids.subList(5, 10), second.completedThisRun());
            assertEquals(10, importer.runs());
            assertFalse(Files.exists(runner.checkpointFile()));
        }
    }
}
