package de.swfdtf.assets;

import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.lang.ref.WeakReference;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt {@code #5642}: Szenen-Manifest aus Skripten und gesammeltes Entladen beim Szenenwechsel. */
class SceneAssetManifestTest {

    static final String SCRIPT = """
            image bg park = "bg/park.png"
            image bg school = "bg/school.png"
            image eileen happy = "chars/eileen_happy.png"
            image eileen sad = "chars/eileen_sad.png"

            label ch01:
                scene bg park
                show eileen happy
                play music "audio/theme.ogg"
                menu "Wahl:":
                    "A":
                        show eileen sad
                        voice "audio/v_sad.ogg"
                    "B":
                        pass
                if flag:
                    queue sfx "audio/s1.ogg" "audio/s2.ogg"
                "Hallo"

            label ch02:
                scene bg school
                show eileen happy
                voice "audio/v1.ogg"
                "Kapitel 2"
            """;

    /** Texturdaten mit echter Heap-Belegung. */
    record Texture(String path, byte[] pixels) {
    }

    private final ExecutorService executor = Executors.newFixedThreadPool(3);
    private final Map<String, AssetGuid> guids = new ConcurrentHashMap<>();
    private final AtomicLong liveBytes = new AtomicLong();
    private final List<WeakReference<Texture>> everLoaded = Collections.synchronizedList(new ArrayList<>());

    @AfterEach
    void shutdown() {
        executor.shutdownNow();
    }

    private static SceneAssetManifest manifest() {
        return SceneAssetManifest.build(List.of(VJavaParser.parse(Path.of("story.vjava"), SCRIPT)));
    }

    private static int sizeOf(String path) {
        return path.endsWith(".ogg") ? 1_000_000 : 4_000_000;
    }

    @Test
    void manifestListsStaticAssetsPerSceneIncludingNestedStatements() {
        SceneAssetManifest manifest = manifest();
        assertEquals(Set.of("ch01", "ch02"), manifest.scenes());
        assertEquals(Set.of(
                new SceneAssetManifest.AssetRef("bg/park.png", SceneAssetManifest.Kind.TEXTURE),
                new SceneAssetManifest.AssetRef("chars/eileen_happy.png", SceneAssetManifest.Kind.TEXTURE),
                new SceneAssetManifest.AssetRef("chars/eileen_sad.png", SceneAssetManifest.Kind.TEXTURE),
                new SceneAssetManifest.AssetRef("audio/theme.ogg", SceneAssetManifest.Kind.AUDIO),
                new SceneAssetManifest.AssetRef("audio/v_sad.ogg", SceneAssetManifest.Kind.AUDIO),
                new SceneAssetManifest.AssetRef("audio/s1.ogg", SceneAssetManifest.Kind.AUDIO),
                new SceneAssetManifest.AssetRef("audio/s2.ogg", SceneAssetManifest.Kind.AUDIO)),
                manifest.assetsOf("ch01"));
        assertEquals(3, manifest.assetsOf("ch02").size());
        assertTrue(manifest.unresolved().isEmpty());
        assertThrows(IllegalArgumentException.class, () -> manifest.assetsOf("nope"));
    }

    @Test
    void unresolvedImageTagsAreReported() {
        SceneAssetManifest manifest = SceneAssetManifest.build(List.of(VJavaParser.parse(Path.of("x.vjava"),
                "label a:\n    scene bg nowhere\n    \"x\"\n")));
        assertEquals(List.of("a: bg nowhere"), manifest.unresolved());
    }

    private AssetCache<Texture> cache() {
        return new AssetCache<>(executor, guid -> {
            String path = guids.entrySet().stream().filter(e -> e.getValue().equals(guid)).findFirst()
                    .orElseThrow().getKey();
            Texture texture = new Texture(path, new byte[sizeOf(path)]);
            liveBytes.addAndGet(texture.pixels().length);
            everLoaded.add(new WeakReference<>(texture));
            return texture;
        }, texture -> liveBytes.addAndGet(-texture.pixels().length));
    }

    private AssetHandle<Texture> acquire(AssetCache<Texture> cache, SceneAssetManifest.AssetRef ref) {
        return cache.acquire(guids.computeIfAbsent(ref.path(), k -> AssetGuid.newGuid()));
    }

    private static void awaitTrue(BooleanSupplier condition) throws InterruptedException {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (!condition.getAsBoolean() && System.nanoTime() < deadline) {
            Thread.sleep(5);
        }
        assertTrue(condition.getAsBoolean(), "Zeitüberschreitung beim Warten");
    }

    @Test
    void sceneSwitchUnloadsUnneededAssetsAndMemoryDropsToManifestLevel() throws Exception {
        SceneAssetManifest manifest = manifest();
        for (SceneAssetManifest.AssetRef ref : manifest.assetsOf("ch01")) {
            guids.computeIfAbsent(ref.path(), k -> AssetGuid.newGuid());
        }
        for (SceneAssetManifest.AssetRef ref : manifest.assetsOf("ch02")) {
            guids.computeIfAbsent(ref.path(), k -> AssetGuid.newGuid());
        }
        AssetCache<Texture> cache = cache();
        SceneAssetSwitcher<Texture> switcher = new SceneAssetSwitcher<>(manifest, ref -> acquire(cache, ref));

        SceneAssetSwitcher.Switch first = switcher.switchTo("ch01");
        assertEquals(new SceneAssetSwitcher.Switch(7, 0, 0), first);
        awaitTrue(switcher::allReady);
        long ch01Bytes = manifest.assetsOf("ch01").stream().mapToLong(r -> sizeOf(r.path())).sum();
        assertEquals(ch01Bytes, liveBytes.get());

        SceneAssetSwitcher.Switch second = switcher.switchTo("ch02");
        assertEquals(new SceneAssetSwitcher.Switch(2, 1, 6), second, "happy bleibt, 6 Assets werden entladen");
        awaitTrue(switcher::allReady);
        long ch02Bytes = manifest.assetsOf("ch02").stream().mapToLong(r -> sizeOf(r.path())).sum();
        assertEquals(ch02Bytes, liveBytes.get(), "Speicher muss auf das Manifest-Niveau von ch02 sinken");
        assertTrue(ch02Bytes < ch01Bytes);
        assertEquals(manifest.assetsOf("ch02").size(), cache.residentCount());
        assertEquals(6, cache.unloadCount());
        assertEquals("ch02", switcher.currentScene());

        // Echte Heap-Freigabe: die entladenen Texturen sind nach GC nicht mehr erreichbar.
        long collected = 0;
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (System.nanoTime() < deadline) {
            System.gc();
            collected = everLoaded.stream().filter(ref -> ref.get() == null).count();
            if (collected >= 6) {
                break;
            }
            Thread.sleep(20);
        }
        assertTrue(collected >= 6, "nur " + collected + " Texturen vom GC freigegeben");
        assertThrows(IllegalArgumentException.class, () -> switcher.switchTo("missing"));
    }
}
