package de.swfdtf.tools;

import de.swfdtf.assets.AssetDependencyGraph;
import de.swfdtf.assets.AssetGuid;
import de.swfdtf.assets.AssetImportPipeline;
import de.swfdtf.assets.AssetImporter;
import de.swfdtf.assets.ImportContext;
import de.swfdtf.assets.ImportDatabase;
import de.swfdtf.assets.ImportSettings;
import de.swfdtf.assets.SourceAsset;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Belegt {@code #5631}: Erhöhung der glTF-Importer-Version reimportiert nach einem Neustart ausschließlich die
 * glTF-Assets; PNG-Assets und unveränderte Assets bleiben unberührt.
 */
class ImporterVersionMassReimportTest {

    private static final byte[] GLTF_JSON =
            "{\"asset\":{\"version\":\"2.0\"},\"meshes\":[{\"primitives\":[]}],\"nodes\":[{}]}"
                    .getBytes(StandardCharsets.UTF_8);

    @TempDir
    Path tempDir;

    @Test
    void versionBumpOfGltfImporterReimportsOnlyGltfAssetsAfterRestart() throws IOException {
        Path dbFile = tempDir.resolve("import.db");
        AssetGuid gltfA = AssetGuid.newGuid();
        AssetGuid gltfB = AssetGuid.newGuid();
        AssetGuid png = AssetGuid.newGuid();
        Map<AssetGuid, SourceAsset> sources = new HashMap<>();
        sources.put(gltfA, source(gltfA, "models/a.gltf", GltfAssetImporter.ID, GLTF_JSON));
        sources.put(gltfB, source(gltfB, "models/b.gltf", GltfAssetImporter.ID, GLTF_JSON));
        sources.put(png, source(png, "textures/t.png", PngAssetImporter.ID, pngBytes()));

        // Erster Start: alle Assets werden importiert.
        try (ImportDatabase database = ImportDatabase.openFile(dbFile)) {
            AssetImportPipeline first = pipeline(database, sources, new GltfAssetImporter(), new PngAssetImporter());
            assertEquals(Set.of(gltfA, gltfB, png), new HashSet<>(first.reimportChanged(sources.keySet())));
        }

        // Neuer Start mit erhöhter glTF-Importer-Version: nur glTF-Assets sind veraltet.
        try (ImportDatabase database = ImportDatabase.openFile(dbFile)) {
            AssetImportPipeline restarted = pipeline(database, sources, new BumpedGltfImporter(),
                    new PngAssetImporter());
            List<AssetGuid> reimported = restarted.reimportChanged(sources.keySet());
            assertEquals(Set.of(gltfA, gltfB), new HashSet<>(reimported));
            assertEquals(2, reimported.size());
            assertFalse(reimported.contains(png));
            assertTrue(restarted.latestResult(gltfA).isPresent());
            assertEquals(Set.of(GltfAssetImporter.ARTIFACT),
                    restarted.latestResult(gltfA).get().artifacts().keySet());
            assertFalse(restarted.latestResult(png).isPresent());
        }

        // Dritter Start ohne weitere Änderung: nichts wird reimportiert.
        try (ImportDatabase database = ImportDatabase.openFile(dbFile)) {
            AssetImportPipeline third = pipeline(database, sources, new BumpedGltfImporter(),
                    new PngAssetImporter());
            assertTrue(third.reimportChanged(sources.keySet()).isEmpty());
        }
    }

    private static AssetImportPipeline pipeline(ImportDatabase database, Map<AssetGuid, SourceAsset> sources,
            AssetImporter... importers) {
        AssetImportPipeline pipeline = new AssetImportPipeline(database, new AssetDependencyGraph(), sources::get);
        for (AssetImporter importer : importers) {
            pipeline.registerImporter(importer);
        }
        return pipeline;
    }

    private static SourceAsset source(AssetGuid guid, String path, String importerId, byte[] bytes) {
        return new SourceAsset(guid, path, importerId, ImportSettings.EMPTY, bytes);
    }

    private static byte[] pngBytes() {
        byte[] pixels = new byte[4 * 4 * 4];
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = (byte) (i * 7);
        }
        return PngImageCodec.encode(new PngImageCodec.Image(4, 4, pixels));
    }

    /** Gleicher Importer wie {@link GltfAssetImporter}, aber mit erhöhter Version. */
    private static final class BumpedGltfImporter implements AssetImporter {

        private final GltfAssetImporter delegate = new GltfAssetImporter();

        @Override
        public String id() {
            return delegate.id();
        }

        @Override
        public int version() {
            return GltfAssetImporter.VERSION + 1;
        }

        @Override
        public void importAsset(byte[] source, ImportSettings settings, ImportContext context) {
            delegate.importAsset(source, settings, context);
        }
    }
}
