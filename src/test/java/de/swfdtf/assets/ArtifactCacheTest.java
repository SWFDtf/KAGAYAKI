package de.swfdtf.assets;

import de.swfdtf.state.ContentHash;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests des {@link ArtifactCache} ({@code #5630}). */
class ArtifactCacheTest {

    @TempDir
    Path project;

    private final Map<AssetGuid, SourceAsset> sources = new HashMap<>();

    private List<AssetGuid> createAssets(int count) {
        List<AssetGuid> guids = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            AssetGuid guid = AssetGuid.newGuid();
            sources.put(guid, new SourceAsset(guid, "assets/tex" + i + ".ppm", PpmTextureImporter.ID,
                    ImportSettings.EMPTY, CountingImporter.ppm(4 + i, 4, i)));
            guids.add(guid);
        }
        return guids;
    }

    private AssetImportPipeline pipeline(ImportDatabase db, CountingImporter importer, ArtifactCache cache) {
        AssetImportPipeline pipeline = new AssetImportPipeline(db, new AssetDependencyGraph(), sources::get);
        pipeline.registerImporter(importer);
        pipeline.useArtifactCache(cache);
        return pipeline;
    }

    /** Akzeptanz: Datenbank löschen und neu erzeugen stellt alle Artefakte ohne Importerlauf wieder her. */
    @Test
    void recreatedImportDatabaseRestoresAllArtifactsWithoutRunningImporters() throws IOException {
        List<AssetGuid> guids = createAssets(6);
        CountingImporter importer = new CountingImporter(new PpmTextureImporter());
        ArtifactCache cache = new ArtifactCache(project);

        Map<AssetGuid, Map<String, byte[]>> firstArtifacts = new HashMap<>();
        Map<AssetGuid, ImportRecord> firstRecords = new HashMap<>();
        try (ImportDatabase db = ImportDatabase.open(project)) {
            AssetImportPipeline pipeline = pipeline(db, importer, cache);
            assertEquals(6, pipeline.importAll(guids).size());
            for (AssetGuid guid : guids) {
                firstArtifacts.put(guid, pipeline.latestResult(guid).orElseThrow().artifacts());
                firstRecords.put(guid, db.get(guid).orElseThrow());
            }
        }
        assertEquals(6, importer.runs());
        assertEquals(6, cache.entryCount());

        Files.delete(project.resolve(ImportDatabase.RELATIVE_PATH));
        ArtifactCache reopened = new ArtifactCache(project);
        try (ImportDatabase fresh = ImportDatabase.open(project)) {
            assertEquals(0, fresh.size());
            AssetImportPipeline pipeline = pipeline(fresh, importer, reopened);
            assertEquals(6, pipeline.importAll(guids).size());
            assertEquals(6, importer.runs(), "kein Importer darf erneut laufen");
            assertEquals(6, reopened.hits());
            for (AssetGuid guid : guids) {
                ImportResult result = pipeline.latestResult(guid).orElseThrow();
                assertEquals(firstArtifacts.get(guid).keySet(), result.artifacts().keySet());
                firstArtifacts.get(guid).forEach((name, bytes) -> assertArrayEquals(bytes, result.artifact(name)));
                assertEquals(firstRecords.get(guid), fresh.get(guid).orElseThrow());
            }
        }
    }

    @Test
    void identicalInputsOfAnotherAssetShareTheCacheEntry() throws IOException {
        CountingImporter importer = new CountingImporter(new PpmTextureImporter());
        ArtifactCache cache = new ArtifactCache(project);
        AssetGuid a = AssetGuid.newGuid();
        AssetGuid b = AssetGuid.newGuid();
        byte[] bytes = CountingImporter.ppm(3, 3, 5);
        sources.put(a, new SourceAsset(a, "a.ppm", PpmTextureImporter.ID, ImportSettings.EMPTY, bytes));
        sources.put(b, new SourceAsset(b, "b.ppm", PpmTextureImporter.ID, ImportSettings.EMPTY, bytes));
        try (ImportDatabase db = ImportDatabase.open(project)) {
            AssetImportPipeline pipeline = pipeline(db, importer, cache);
            pipeline.importAll(List.of(a, b));
            assertEquals(1, importer.runs());
            assertEquals(1, cache.entryCount());
        }
    }

    @Test
    void corruptedBlobCountsAsMissAndIsReimported() throws IOException {
        List<AssetGuid> guids = createAssets(1);
        CountingImporter importer = new CountingImporter(new PpmTextureImporter());
        ArtifactCache cache = new ArtifactCache(project);
        try (ImportDatabase db = ImportDatabase.open(project)) {
            pipeline(db, importer, cache).importAll(guids);
        }
        try (Stream<Path> blobs = Files.walk(cache.directory().resolve("blobs"))) {
            for (Path blob : blobs.filter(Files::isRegularFile).toList()) {
                Files.write(blob, new byte[] {1, 2, 3});
            }
        }
        Files.delete(project.resolve(ImportDatabase.RELATIVE_PATH));
        try (ImportDatabase db = ImportDatabase.open(project)) {
            ArtifactCache again = new ArtifactCache(project);
            ImportResult result = pipelineResult(db, importer, again, guids.get(0));
            assertEquals(2, importer.runs());
            assertEquals(1, again.misses());
            assertTrue(result.artifacts().containsKey(PpmTextureImporter.ARTIFACT));
        }
    }

    private ImportResult pipelineResult(ImportDatabase db, CountingImporter importer, ArtifactCache cache,
            AssetGuid guid) throws IOException {
        AssetImportPipeline pipeline = pipeline(db, importer, cache);
        pipeline.importAll(List.of(guid));
        return pipeline.latestResult(guid).orElseThrow();
    }

    @Test
    void keyDependsOnEveryInput() {
        ContentHash s = ContentHash.of(new byte[] {1});
        ContentHash t = ContentHash.of(new byte[] {2});
        ContentHash base = ArtifactCache.keyOf("x", 1, s, t);
        assertEquals(base, ArtifactCache.keyOf("x", 1, s, t));
        assertTrue(!base.equals(ArtifactCache.keyOf("y", 1, s, t)));
        assertTrue(!base.equals(ArtifactCache.keyOf("x", 2, s, t)));
        assertTrue(!base.equals(ArtifactCache.keyOf("x", 1, t, t)));
        assertTrue(!base.equals(ArtifactCache.keyOf("x", 1, s, s)));
    }
}
