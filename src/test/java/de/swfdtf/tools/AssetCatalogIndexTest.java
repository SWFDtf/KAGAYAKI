package de.swfdtf.tools;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.security.MessageDigest;
import java.time.Instant;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * P0-Welle 23 ({@code #1227}): persistenter Asset-Katalog mit inkrementellem Hash-Scanner.
 */
class AssetCatalogIndexTest {

    private static final int ASSETS = 10_000;

    @TempDir
    Path project;

    @Test
    void incrementalRescanOfTenThousandAssetsWithFiveChangesFinishesBelow80Ms() throws Exception {
        List<Path> files = createProject();
        long bestNanos = Long.MAX_VALUE;
        try (AssetCatalogIndex catalog = AssetCatalogIndex.open(project)) {
            AssetCatalogIndex.ScanReport full = catalog.scan();
            assertEquals(ASSETS, full.assetsScanned());
            assertEquals(ASSETS, full.added());
            assertEquals(ASSETS, full.hashed());
            AssetCatalogIndex.ScanReport idle = catalog.scan();
            assertEquals(0, idle.hashed(), "unveränderte Dateien werden nicht gehasht");
            assertEquals(0, idle.scriptsReparsed());

            for (int round = 0; round < 3; round++) {
                List<String> expected = new ArrayList<>();
                for (int k = 0; k < 5; k++) {
                    Path f = files.get(17 + round * 997 + k * 1_733);
                    Files.writeString(f, "geändert " + round + "/" + k, StandardCharsets.UTF_8);
                    Files.setLastModifiedTime(f, FileTime.from(Instant.now().plusSeconds(60L + round)));
                    expected.add(project.relativize(f).toString().replace('\\', '/'));
                }
                expected.sort(null);
                AssetCatalogIndex.ScanReport delta = catalog.scan();
                assertEquals(5, delta.hashed(), "nur geänderte Dateien gehasht");
                assertEquals(5, delta.modified());
                assertEquals(expected, delta.changedPaths());
                bestNanos = Math.min(bestNanos, delta.elapsedNanos());
                String sha = catalog.get(expected.get(0)).orElseThrow().sha256();
                assertEquals(sha256(project.resolve(expected.get(0))), sha);
            }
        }
        System.out.println("#1227 inkrementeller Re-Scan (10.000 Assets, 5 geändert): " + bestNanos / 1_000 + " µs");
        assertTrue(bestNanos < 80_000_000L, "Re-Scan dauerte " + bestNanos / 1_000_000.0 + " ms");
    }

    @Test
    void storesMetadataTagsAndScriptReferencesPersistentlyAndScansInBackground() throws Exception {
        Path assets = Files.createDirectories(project.resolve("assets/bg"));
        Files.createDirectories(project.resolve("assets/audio"));
        Files.write(assets.resolve("park.png"), png(1920, 1080));
        Files.write(project.resolve("assets/audio/wald.wav"), wav(44_100, 2, 88_200));
        Files.writeString(project.resolve("assets/unbenutzt.txt"), "x");
        Files.writeString(project.resolve("main.vjava"),
                "label start:\n    scene \"bg/park.png\"\n    play music \"assets/audio/wald.wav\"\n"
                        + "    \"Es war einmal.\"\n");
        try (AssetCatalogIndex catalog = AssetCatalogIndex.open(project)) {
            ExecutorService pool = Executors.newSingleThreadExecutor();
            try {
                AssetCatalogIndex.ScanReport report = catalog.scanInBackground(pool).get(30, TimeUnit.SECONDS);
                assertEquals(3, report.added());
                assertEquals(1, report.scriptsReparsed());
            } finally {
                pool.shutdownNow();
            }
            AssetCatalogIndex.AssetRecord park = catalog.get("assets/bg/park.png").orElseThrow();
            assertEquals(1920, park.width());
            assertEquals(1080, park.height());
            assertEquals(Set.of("main.vjava:2"), park.references());
            AssetCatalogIndex.AssetRecord wald = catalog.get("assets/audio/wald.wav").orElseThrow();
            assertEquals(0.5, wald.durationSeconds(), 1e-9);
            assertEquals(Set.of("main.vjava:3"), wald.references());
            catalog.setTags("assets/bg/park.png", Set.of("hintergrund", "kapitel1"));
            assertEquals(List.of("assets/unbenutzt.txt"),
                    catalog.unreferenced().stream().map(AssetCatalogIndex.AssetRecord::path).toList());
        }
        Files.writeString(project.resolve("main.vjava"), "label start:\n\n    scene \"bg/park.png\"\n");
        Files.setLastModifiedTime(project.resolve("main.vjava"), FileTime.from(Instant.now().plusSeconds(120)));
        try (AssetCatalogIndex reopened = AssetCatalogIndex.open(project)) {
            assertEquals(3, reopened.size(), "Katalog nach Neustart aus der Datenbank geladen");
            assertEquals(Set.of("hintergrund", "kapitel1"), reopened.get("assets/bg/park.png").orElseThrow().tags());
            AssetCatalogIndex.ScanReport report = reopened.scan();
            assertEquals(0, report.hashed());
            assertEquals(1, report.scriptsReparsed());
            assertEquals(Set.of("main.vjava:3"), reopened.get("assets/bg/park.png").orElseThrow().references());
            assertTrue(reopened.get("assets/audio/wald.wav").orElseThrow().references().isEmpty());
            assertEquals(List.of("assets/bg/park.png"),
                    reopened.findByTag("kapitel1").stream().map(AssetCatalogIndex.AssetRecord::path).toList());
            Files.delete(project.resolve("assets/unbenutzt.txt"));
            AssetCatalogIndex.ScanReport removal = reopened.scan();
            assertEquals(1, removal.removed());
            assertEquals(2, reopened.size());
        }
    }

    private List<Path> createProject() throws IOException {
        List<Path> files = new ArrayList<>(ASSETS);
        for (int i = 0; i < ASSETS; i++) {
            Path dir = project.resolve("assets/set" + (i / 100));
            if (i % 100 == 0) {
                Files.createDirectories(dir);
            }
            Path f;
            if (i % 10 == 0) {
                f = dir.resolve("img" + i + ".png");
                Files.write(f, png(64 + i % 50, 32 + i % 20));
            } else {
                f = dir.resolve("data" + i + ".bin");
                Files.writeString(f, "asset-" + i, StandardCharsets.UTF_8);
            }
            files.add(f);
        }
        Files.writeString(project.resolve("story.vjava"), "label start:\n    scene \"set0/img0.png\"\n");
        return files;
    }

    private static byte[] png(int w, int h) {
        ByteBuffer b = ByteBuffer.allocate(33);
        b.put(new byte[] {(byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A});
        b.putInt(13).put("IHDR".getBytes(StandardCharsets.US_ASCII)).putInt(w).putInt(h);
        b.put(new byte[] {8, 6, 0, 0, 0}).putInt(0);
        return b.array();
    }

    private static byte[] wav(int rate, int channels, int dataBytes) {
        ByteBuffer b = ByteBuffer.allocate(44 + dataBytes).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + dataBytes);
        b.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16).putShort((short) 1)
                .putShort((short) channels).putInt(rate).putInt(rate * channels * 2)
                .putShort((short) (channels * 2)).putShort((short) 16);
        b.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(dataBytes);
        return b.array();
    }

    private static String sha256(Path file) throws Exception {
        return HexFormat.of().formatHex(
                MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(file)));
    }
}
