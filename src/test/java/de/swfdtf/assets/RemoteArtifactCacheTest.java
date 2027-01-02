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
import java.util.Optional;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link RemoteArtifactCache} ({@code #5682}). */
class RemoteArtifactCacheTest {

    @TempDir
    Path tempDir;

    /**
     * Akzeptanz: Ein frischer Checkout lädt mindestens 95 % (hier 100 %) der Artefakte aus dem Remote-Cache
     * statt sie lokal zu importieren.
     */
    @Test
    void freshCheckoutRestoresAllAssetsFromRemoteCacheWithoutRunningImporters() throws IOException {
        Path projectA = tempDir.resolve("checkout-a");
        Path projectB = tempDir.resolve("checkout-b");
        Path serverDir = tempDir.resolve("remote-store");

        Map<AssetGuid, SourceAsset> sources = new HashMap<>();
        List<AssetGuid> guids = new ArrayList<>();
        for (int i = 0; i < 20; i++) {
            AssetGuid guid = AssetGuid.newGuid();
            sources.put(guid, new SourceAsset(guid, "assets/tex" + i + ".ppm", PpmTextureImporter.ID,
                    ImportSettings.EMPTY, CountingImporter.ppm(4 + i, 4, i)));
            guids.add(guid);
        }

        try (RemoteArtifactCache.CacheServer server = new RemoteArtifactCache.CacheServer(serverDir, 0)) {
            ArtifactCache cacheA = new ArtifactCache(projectA);
            CountingImporter importerA = new CountingImporter(new PpmTextureImporter());
            Map<AssetGuid, byte[]> expected = new HashMap<>();
            try (ImportDatabase dbA = ImportDatabase.open(projectA)) {
                AssetImportPipeline pipelineA = new AssetImportPipeline(dbA, new AssetDependencyGraph(),
                        sources::get);
                pipelineA.registerImporter(importerA);
                pipelineA.useArtifactCache(cacheA);
                pipelineA.importAll(guids);
                for (AssetGuid guid : guids) {
                    expected.put(guid, pipelineA.latestResult(guid).orElseThrow()
                            .artifact(PpmTextureImporter.ARTIFACT));
                }
            }
            assertEquals(20, importerA.runs());

            RemoteArtifactCache remoteA = new RemoteArtifactCache(server.baseUri());
            assertEquals(20, remoteA.pushAll(cacheA));
            assertEquals(20, remoteA.uploads());

            // Frischer Checkout B: leerer lokaler Cache, kein lokaler Importerlauf.
            ArtifactCache cacheB = new ArtifactCache(projectB);
            RemoteArtifactCache remoteB = new RemoteArtifactCache(server.baseUri());
            int restoredCount = 0;
            for (AssetGuid guid : guids) {
                SourceAsset src = sources.get(guid);
                Optional<ImportResult> restored = remoteB.load(
                        cacheB, guid, src.importerId(), importerA.version(),
                        ContentHash.of(src.bytes()), src.settings().hash());
                assertTrue(restored.isPresent(), "Asset muss aus Remote-Cache geladen werden: " + src.path());
                assertArrayEquals(expected.get(guid), restored.get().artifact(PpmTextureImporter.ARTIFACT));
                restoredCount++;
            }
            assertEquals(20, restoredCount);
            assertEquals(20, remoteB.remoteHits());
            assertEquals(0, remoteB.remoteMisses());
            assertTrue((double) remoteB.remoteHits() / guids.size() >= 0.95);
        }
    }

    @Test
    void corruptedRemoteBlobIsRejectedByHashVerification() throws IOException {
        Path projectA = tempDir.resolve("proj-a");
        Path projectB = tempDir.resolve("proj-b");
        Path serverDir = tempDir.resolve("server");

        AssetGuid guid = AssetGuid.newGuid();
        byte[] ppm = CountingImporter.ppm(4, 4, 1);
        AssetImporter importer = new PpmTextureImporter();
        ImportResult result = AssetImporter.execute(importer, guid, ppm, ImportSettings.EMPTY);

        try (RemoteArtifactCache.CacheServer server = new RemoteArtifactCache.CacheServer(serverDir, 0)) {
            ArtifactCache cacheA = new ArtifactCache(projectA);
            cacheA.store(result);
            RemoteArtifactCache remoteA = new RemoteArtifactCache(server.baseUri());
            assertEquals(1, remoteA.pushAll(cacheA));

            try (Stream<Path> blobs = Files.walk(serverDir.resolve("blobs"))) {
                for (Path blob : blobs.filter(Files::isRegularFile).toList()) {
                    Files.write(blob, new byte[] {9, 9, 9});
                }
            }

            ArtifactCache cacheB = new ArtifactCache(projectB);
            RemoteArtifactCache remoteB = new RemoteArtifactCache(server.baseUri());
            Optional<ImportResult> loaded = remoteB.load(cacheB, guid, importer.id(), importer.version(),
                    result.sourceHash(), result.settingsHash());
            assertFalse(loaded.isPresent());
            assertEquals(1, remoteB.remoteMisses());
        }
    }
}
