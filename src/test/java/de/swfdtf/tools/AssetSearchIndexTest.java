package de.swfdtf.tools;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Akzeptanztest für {@code #1243}. */
class AssetSearchIndexTest {

    private static final String[] NAMES = {"lena", "markus", "forest", "castle", "theme"};

    private static byte[] png(int width, int height) {
        ByteBuffer b = ByteBuffer.allocate(24);
        b.put(new byte[] {(byte) 0x89, 'P', 'N', 'G', '\r', '\n', 26, '\n'});
        b.putInt(13).put("IHDR".getBytes(StandardCharsets.US_ASCII)).putInt(width).putInt(height);
        return b.array();
    }

    private static byte[] wav(int seconds) {
        int data = seconds * 100;
        ByteBuffer b = ByteBuffer.allocate(44 + data).order(ByteOrder.LITTLE_ENDIAN);
        b.put("RIFF".getBytes(StandardCharsets.US_ASCII)).putInt(36 + data);
        b.put("WAVEfmt ".getBytes(StandardCharsets.US_ASCII)).putInt(16);
        b.putShort((short) 1).putShort((short) 1).putInt(100).putInt(100).putShort((short) 1).putShort((short) 8);
        b.put("data".getBytes(StandardCharsets.US_ASCII)).putInt(data);
        return b.array();
    }

    private static AssetSearchIndex.Query query(String text, Set<String> tags,
                                                Set<AssetMetadataInspector.MediaType> types, Integer minWidth,
                                                Double maxDuration) {
        return new AssetSearchIndex.Query(text, tags, types, minWidth, null, null, null, null, maxDuration);
    }

    @Test
    @Timeout(value = 300, unit = TimeUnit.SECONDS)
    void combinedQueryOverFifteenThousandAssetsFillsGridFast(@TempDir Path root) throws IOException {
        int images = 10_000;
        int sounds = 5_000;
        for (int i = 0; i < images; i++) {
            Path dir = root.resolve("assets/img/" + NAMES[i % 4]);
            Files.createDirectories(dir);
            Files.write(dir.resolve(NAMES[i % 4] + "_" + i + ".png"), png(i % 2 == 0 ? 1920 : 640, 1080));
        }
        Files.createDirectories(root.resolve("assets/audio"));
        for (int i = 0; i < sounds; i++) {
            Files.write(root.resolve("assets/audio/theme_" + i + ".wav"), wav(1 + i % 10));
        }
        try (AssetCatalogIndex catalog = AssetCatalogIndex.open(root)) {
            catalog.scan();
            assertEquals(images + sounds, catalog.size());
            Map<String, Set<String>> tags = new HashMap<>();
            for (AssetCatalogIndex.AssetRecord a : catalog.all()) {
                boolean character = a.path().contains("/lena/") || a.path().contains("/markus/");
                tags.put(a.path(), Set.of(character ? "char/" + (a.path().contains("/lena/") ? "lena" : "markus")
                        : "world"));
            }
            catalog.setTags(tags);

            AssetSearchIndex index = new AssetSearchIndex(catalog.all());
            AssetBrowserView view = new AssetBrowserView(index);
            view.layout(new Rect2f(0, 0, 960, 600));
            assertEquals(6 * 15, view.getChildren().size());

            // Fehlertolerant: "lnea" (Dreher) und "markus" mit fehlendem Buchstaben.
            AssetSearchIndex.Query combined = query("lnea png", Set.of("char"),
                    Set.of(AssetMetadataInspector.MediaType.IMAGE), 1000, null);
            AssetSearchIndex.Result r = view.apply(combined);
            assertEquals(2500, r.hits().size());
            assertTrue(r.hits().stream().allMatch(a -> a.path().contains("/lena/") && a.width() >= 1000));
            assertEquals(2500, r.facetCounts().get("char/lena"));
            assertEquals(2500, r.facetCounts().get("char"));
            assertEquals(90, view.getChildren().size());
            assertFalse(view.apply(query("marks", null, null, null, null)).hits().isEmpty());
            assertEquals(1500, view.apply(query("theme", Set.of("world"),
                    Set.of(AssetMetadataInspector.MediaType.AUDIO), null, 3.0)).hits().size());
            assertTrue(view.apply(query("zzzzqqqq", null, null, null, null)).hits().isEmpty());
            assertTrue(view.getChildren().isEmpty());

            view.apply(combined);
            view.dispatchMouseScroll(10, 10, -1);
            assertEquals(r.hits().get(6).path(), "assets/img/lena/" + text(view, 0));

            long best = Long.MAX_VALUE;
            for (int i = 0; i < 100; i++) {
                long t0 = System.nanoTime();
                view.apply(combined);
                best = Math.min(best, System.nanoTime() - t0);
            }
            System.out.println("#1243 Abfrage+Grid best ns=" + best);
            int cores = Runtime.getRuntime().availableProcessors();
            if (cores >= 8 && ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage() < cores * 0.5) {
                assertTrue(best < 10_000_000, "best ns=" + best);
            }
        }
    }

    private static String text(AssetBrowserView view, int cell) {
        return ((de.swfdtf.ui.TextWidget) view.getChildren().get(cell)).getText();
    }
}
