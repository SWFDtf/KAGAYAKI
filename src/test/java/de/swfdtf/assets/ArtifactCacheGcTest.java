package de.swfdtf.assets;

import de.swfdtf.assets.ArtifactCacheGc.GcReport;
import de.swfdtf.state.ContentHash;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für {@link ArtifactCacheGc} ({@code #5683}). */
class ArtifactCacheGcTest {

    @TempDir
    Path project;

    /** Akzeptanz: Nach GC liegt der Cache unter dem Limit und aktuelle Artefakte bleiben erhalten. */
    @Test
    void gcEnforcesByteLimitAndKeepsMostRecentEntries() throws IOException {
        ArtifactCache cache = new ArtifactCache(project);
        AssetImporter importer = new PpmTextureImporter();
        List<ImportResult> results = new ArrayList<>();
        Instant base = Instant.now().minusSeconds(6000);

        for (int i = 0; i < 5; i++) {
            byte[] ppm = CountingImporter.ppm(32, 32, i + 1);
            ImportResult result = AssetImporter.execute(importer, AssetGuid.newGuid(), ppm, ImportSettings.EMPTY);
            cache.store(result);
            results.add(result);

            ContentHash key = ArtifactCache.keyOf(result.importerId(), result.importerVersion(),
                    result.sourceHash(), result.settingsHash());
            String hex = key.toHex();
            Path entryFile = cache.directory().resolve("entries").resolve(hex.substring(0, 2)).resolve(hex);
            Files.setLastModifiedTime(entryFile, FileTime.from(base.plusSeconds(i * 1000L)));
        }

        // Genug Platz für die zwei neuesten Einträge samt Blobs.
        long perEntryApprox = directorySize(cache.directory()) / 5L;
        long limit = perEntryApprox * 2L + perEntryApprox / 2L;

        GcReport report = ArtifactCacheGc.collect(cache.directory(), limit);
        assertTrue(report.bytesAfter() <= limit,
                "Cache nach GC über Limit: " + report.bytesAfter() + " > " + limit);
        assertTrue(report.entriesRemoved() >= 3);
        assertTrue(report.blobsRemoved() >= 3);
        assertTrue(report.bytesFreed() > 0);

        // Die zwei neuesten Artefakte bleiben lesbar.
        for (int i = 3; i < 5; i++) {
            ImportResult r = results.get(i);
            assertTrue(cache.load(r.guid(), r.importerId(), r.importerVersion(),
                    r.sourceHash(), r.settingsHash()).isPresent(),
                    "Neuer Eintrag " + i + " muss erhalten bleiben");
        }
    }

    @Test
    void parsesHumanReadableSizesAndRunsCli() throws IOException {
        assertEquals(10L * 1024L * 1024L * 1024L, ArtifactCacheGc.parseSize("10G"));
        assertEquals(512L * 1024L * 1024L, ArtifactCacheGc.parseSize("512MB"));
        assertEquals(128L * 1024L, ArtifactCacheGc.parseSize("128k"));
        assertEquals(2048L, ArtifactCacheGc.parseSize("2048B"));
        assertThrows(IllegalArgumentException.class, () -> ArtifactCacheGc.parseSize("abc"));

        ArtifactCache cache = new ArtifactCache(project);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ByteArrayOutputStream err = new ByteArrayOutputStream();
        int exit = ArtifactCacheGc.runCli(
                new String[] {"gc", "--max", "10G", "--cache", cache.directory().toString()},
                new PrintStream(out, true, StandardCharsets.UTF_8),
                new PrintStream(err, true, StandardCharsets.UTF_8));
        assertEquals(0, exit);
        assertTrue(out.toString(StandardCharsets.UTF_8).contains("Cache GC done:"));
    }

    private static long directorySize(Path root) throws IOException {
        long total = 0L;
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path file : walk.filter(Files::isRegularFile).toList()) {
                total += Files.size(file);
            }
        }
        return total;
    }
}
