package de.swfdtf.assets;

import de.swfdtf.state.ContentHash;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests des atomaren Artefakt-Schreibens ({@code #5647}). */
class AtomicArtifactWriteTest {

    /** Simulierter harter Prozessabbruch: ein {@link Error} wird weder gefangen noch räumt er auf. */
    private static final class SimulatedCrash extends Error {
        private static final long serialVersionUID = 1L;
    }

    @TempDir
    Path project;

    private static ImportResult sampleResult(AssetGuid guid) {
        TreeMap<String, byte[]> artifacts = new TreeMap<>();
        for (int a = 0; a < 3; a++) {
            byte[] data = new byte[10_000 + a * 3_000];
            for (int i = 0; i < data.length; i++) {
                data[i] = (byte) (i * 31 + a * 17);
            }
            artifacts.put("part" + a + ".bin", data);
        }
        return new ImportResult(guid, "test.importer", 1, ContentHash.of(new byte[] {1}),
                ContentHash.of(new byte[] {2}), artifacts, new TreeSet<>());
    }

    private static List<Path> regularFiles(Path dir) throws IOException {
        try (Stream<Path> walk = Files.walk(dir)) {
            return walk.filter(Files::isRegularFile).toList();
        }
    }

    /** Akzeptanz: Abbruch an JEDEM Schreibpunkt hinterlässt nie halbe Artefakte im Cache. */
    @Test
    void abortAtAnyWritePointNeverLeavesPartialArtifacts() throws IOException {
        AssetGuid guid = AssetGuid.newGuid();
        ImportResult result = sampleResult(guid);

        AtomicInteger points = new AtomicInteger();
        Path countingProject = project.resolve("count");
        new ArtifactCache(countingProject, (stage, target, bytes) -> points.incrementAndGet()).store(result);
        assertTrue(points.get() > 15, "mehrere Blöcke je Datei erwartet: " + points.get());

        int crashes = 0;
        for (int crashAt = 1; crashAt <= points.get(); crashAt++) {
            Path root = project.resolve("run" + crashAt);
            AtomicInteger seen = new AtomicInteger();
            int limit = crashAt;
            ArtifactCache cache = new ArtifactCache(root, (stage, target, bytes) -> {
                if (seen.incrementAndGet() == limit) {
                    throw new SimulatedCrash();
                }
            });
            assertThrows(SimulatedCrash.class, () -> cache.store(result));
            crashes++;

            assertCacheHoldsOnlyCompleteArtifacts(root, guid, result);
            // Neustart des Prozesses: Reste im Staging werden aufgeräumt, der Cache bleibt konsistent
            ArtifactCache restarted = new ArtifactCache(root);
            restarted.writer().sweepStale(Duration.ZERO);
            assertEquals(0, regularFiles(restarted.writer().tempDirectory()).size());
            assertCacheHoldsOnlyCompleteArtifacts(root, guid, result);
            restarted.store(result);
            assertEquals(Optional.of(result.artifacts().keySet()),
                    restarted.load(guid, "test.importer", 1, result.sourceHash(), result.settingsHash())
                            .map(r -> r.artifacts().keySet()));
        }
        assertEquals(points.get(), crashes);
    }

    private void assertCacheHoldsOnlyCompleteArtifacts(Path root, AssetGuid guid, ImportResult expected)
            throws IOException {
        Path cacheDir = root.resolve(ArtifactCache.RELATIVE_PATH);
        for (Path blob : regularFiles(cacheDir.resolve("blobs"))) {
            assertEquals(blob.getFileName().toString(), ContentHash.of(Files.readAllBytes(blob)).toHex(),
                    "Blob nicht vollständig: " + blob);
        }
        assertEquals(0, regularFiles(cacheDir.resolve("entries")).stream()
                .filter(entry -> entry.getFileName().toString().startsWith(".tmp")).count());
        Optional<ImportResult> loaded = new ArtifactCache(root).load(guid, "test.importer", 1,
                expected.sourceHash(), expected.settingsHash());
        if (loaded.isPresent()) {
            expected.artifacts().forEach((name, bytes) -> assertArrayEquals(bytes, loaded.get().artifact(name)));
        }
    }

    /** Ein fehlschlagender Schreibvorgang lässt das Ziel unverändert und räumt die temporäre Datei auf. */
    @Test
    void failedWriteKeepsPreviousFileAndRemovesTemp() throws IOException {
        Path target = project.resolve("out/artifact.bin");
        AtomicArtifactWriter plain = new AtomicArtifactWriter(project.resolve("stage"));
        plain.write(target, new byte[] {1, 2, 3});

        AtomicArtifactWriter failing = new AtomicArtifactWriter(project.resolve("stage"), (stage, path, bytes) -> {
            if (stage == AtomicArtifactWriter.Stage.BEFORE_MOVE) {
                throw new IOException("Platte voll");
            }
        });
        assertThrows(IOException.class, () -> failing.write(target, new byte[20_000]));
        assertArrayEquals(new byte[] {1, 2, 3}, Files.readAllBytes(target));
        assertEquals(0, regularFiles(project.resolve("stage")).size());
    }

    /** Ein Importer, der mitten im Lauf scheitert, hinterlässt weder Cache-Einträge noch Datenbankstand. */
    @Test
    void importerFailureMidImportLeavesCacheAndDatabaseEmpty() throws IOException {
        AssetGuid guid = AssetGuid.newGuid();
        SourceAsset source = new SourceAsset(guid, "assets/a.bin", "test.failing", ImportSettings.EMPTY,
                new byte[] {1, 2, 3});
        AssetImporter failing = new AssetImporter() {
            @Override
            public String id() {
                return "test.failing";
            }

            @Override
            public int version() {
                return 1;
            }

            @Override
            public void importAsset(byte[] bytes, ImportSettings settings, ImportContext context) {
                context.writeArtifact("first.bin", new byte[50_000]);
                throw new IllegalStateException("Abbruch mitten im Import");
            }
        };
        ArtifactCache cache = new ArtifactCache(project);
        try (ImportDatabase db = ImportDatabase.open(project)) {
            AssetImportPipeline pipeline = new AssetImportPipeline(db, new AssetDependencyGraph(),
                    g -> g.equals(guid) ? source : null);
            pipeline.registerImporter(failing);
            pipeline.useArtifactCache(cache);
            assertThrows(RuntimeException.class, () -> pipeline.importAll(List.of(guid)));
            assertEquals(0, db.size());
        }
        assertEquals(0, cache.entryCount());
        assertTrue(regularFiles(project.resolve(ArtifactCache.RELATIVE_PATH)).isEmpty(), "Cache muss leer sein");
    }
}
