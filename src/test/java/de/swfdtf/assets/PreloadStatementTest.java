package de.swfdtf.assets;

import de.swfdtf.parser.ScriptRuntime;
import de.swfdtf.parser.VJavaAst;
import de.swfdtf.parser.VJavaParseException;
import de.swfdtf.parser.VJavaParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Belegt {@code #5644}: {@code preload} lädt im Hintergrund, das Folgekapitel startet ohne Ladepause. */
class PreloadStatementTest {

    private static final String SCRIPT = """
            image bg park = "bg/park.png"
            image bg school = "bg/school.png"
            image bg roof = "bg/roof.png"

            label start:
                scene bg park
                preload chapter "ch02"
                preload asset "bg/extra.png"
                "Hallo"

            label ch02:
                scene bg school
                show bg roof
                play music "audio/ch02.ogg"
                "Kapitel 2"
            """;

    private static final long LOAD_MILLIS = 40;

    private final ExecutorService executor = Executors.newFixedThreadPool(4);

    @AfterEach
    void shutdown() {
        executor.shutdownNow();
    }

    private static VJavaAst.ScriptFileAst parse(String script) {
        return VJavaParser.parse(Path.of("story.vjava"), script);
    }

    private static VJavaAst.ProjectAst project() {
        VJavaAst.ScriptFileAst ast = parse(SCRIPT);
        Map<String, VJavaAst.LabelNode> labels = new LinkedHashMap<>();
        ast.labels().forEach(l -> labels.put(l.name(), l));
        return new VJavaAst.ProjectAst(Path.of("."), null, List.of(), Map.of(), Map.of(), Map.of(), Map.of(),
                labels, Map.of(), List.of(), List.of(), List.of(), List.of(), List.of());
    }

    @Test
    void parserAcceptsBothFormsAndRejectsMalformedOnes() {
        VJavaAst.ScriptFileAst ast = parse(SCRIPT);
        List<VJavaAst.Statement> statements = ast.labels().get(0).statements();
        VJavaAst.PreloadStatement chapter = (VJavaAst.PreloadStatement) statements.get(1);
        assertTrue(chapter.chapter());
        assertEquals("ch02", chapter.target());
        assertEquals(7, chapter.lineNumber());
        VJavaAst.PreloadStatement asset = (VJavaAst.PreloadStatement) statements.get(2);
        assertFalse(asset.chapter());
        assertEquals("bg/extra.png", asset.target());

        for (String bad : List.of("preload", "preload chapter", "preload music \"x\"")) {
            assertThrows(VJavaParseException.class, () -> parse("label a:\n    " + bad + "\n    \"x\"\n"), bad);
        }
    }

    @Test
    void runtimeForwardsPreloadToHandlerAndIgnoresItWithoutOne() {
        List<String> calls = new ArrayList<>();
        ScriptRuntime runtime = new ScriptRuntime(project());
        runtime.setPreloadHandler(new ScriptRuntime.PreloadHandler() {
            @Override
            public void preloadChapter(String chapter) {
                calls.add("chapter:" + chapter);
            }

            @Override
            public void preloadAsset(String assetPath) {
                calls.add("asset:" + assetPath);
            }
        });
        runtime.start("start");
        assertEquals(List.of("chapter:ch02", "asset:bg/extra.png"), calls);
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, runtime.getStatus());

        ScriptRuntime plain = new ScriptRuntime(project());
        plain.start("start");
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, plain.getStatus());
    }

    /** Baut Cache, Manifest und Wechsler mit simulierter Ladezeit je Asset. */
    private record Setup(AssetCache<String> cache, SceneAssetSwitcher<String> switcher, ScriptRuntime runtime,
                         CountDownLatch extraLoaded) {
    }

    private Setup setup() {
        SceneAssetManifest manifest = SceneAssetManifest.build(List.of(parse(SCRIPT)));
        Map<String, AssetGuid> guids = new ConcurrentHashMap<>();
        CountDownLatch extraLoaded = new CountDownLatch(1);
        AssetCache<String> cache = new AssetCache<>(executor, guid -> {
            try {
                Thread.sleep(LOAD_MILLIS);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
            }
            String path = guids.entrySet().stream().filter(e -> e.getValue().equals(guid)).findFirst()
                    .orElseThrow().getKey();
            if (path.equals("bg/extra.png")) {
                extraLoaded.countDown();
            }
            return path;
        }, path -> { });
        SceneAssetSwitcher<String> switcher = new SceneAssetSwitcher<>(manifest,
                ref -> cache.acquire(guids.computeIfAbsent(ref.path(), k -> AssetGuid.newGuid())));
        ScriptRuntime runtime = new ScriptRuntime(project());
        runtime.setPreloadHandler(switcher);
        return new Setup(cache, switcher, runtime, extraLoaded);
    }

    private static long stallNanosAfterSwitch(SceneAssetSwitcher<String> switcher) throws InterruptedException {
        long start = System.nanoTime();
        long deadline = start + TimeUnit.SECONDS.toNanos(10);
        while (!switcher.allReady() && System.nanoTime() < deadline) {
            Thread.sleep(1);
        }
        return System.nanoTime() - start;
    }

    @Test
    void followingChapterStartsWithoutLoadingStallAfterPreload() throws Exception {
        // Ohne preload: der Kapitelstart muss auf die Ladevorgänge warten.
        Setup cold = setup();
        cold.switcher().switchTo("start");
        assertTrue(stallNanosAfterSwitch(cold.switcher()) >= 0);
        long loadsBefore = cold.cache().loadCount();
        SceneAssetSwitcher.Switch coldSwitch = cold.switcher().switchTo("ch02");
        assertEquals(3, coldSwitch.loaded());
        long coldStall = stallNanosAfterSwitch(cold.switcher());
        assertTrue(coldStall >= TimeUnit.MILLISECONDS.toNanos(LOAD_MILLIS / 2),
                "Kaltstart muss spürbar warten, war " + coldStall + " ns");
        assertEquals(loadsBefore + 3, cold.cache().loadCount());

        // Mit preload: Skript löst preload im Hintergrund aus, Wechsel findet alles bereit vor.
        Setup warm = setup();
        warm.switcher().switchTo("start");
        warm.runtime().start("start");
        assertEquals(ScriptRuntime.Status.WAITING_DIALOGUE, warm.runtime().getStatus());
        assertTrue(warm.extraLoaded().await(10, TimeUnit.SECONDS), "preload asset muss im Hintergrund laden");
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while ((!warm.switcher().allReady() || warm.cache().loadCount() < 5) && System.nanoTime() < deadline) {
            Thread.sleep(5);
        }
        long loadsAfterPreload = warm.cache().loadCount();
        assertEquals(5, loadsAfterPreload, "start (1) + ch02 (3) + extra (1) geladen");
        assertEquals(4, warm.switcher().preloadedCount());

        long switchStart = System.nanoTime();
        SceneAssetSwitcher.Switch warmSwitch = warm.switcher().switchTo("ch02");
        long switchNanos = System.nanoTime() - switchStart;
        assertEquals(0, warmSwitch.loaded(), "Kein neuer Ladevorgang beim Kapitelstart");
        assertEquals(3, warmSwitch.reused());
        assertTrue(warm.switcher().allReady(), "Alle Assets des Folgekapitels sofort bereit (keine Ladepause)");
        assertEquals(loadsAfterPreload, warm.cache().loadCount());
        assertTrue(switchNanos < TimeUnit.MILLISECONDS.toNanos(LOAD_MILLIS),
                "Wechsel darf nicht auf Laden warten, dauerte " + switchNanos + " ns");
        assertEquals(1, warm.switcher().preloadedCount(), "nur das unabhängig vorgeladene extra bleibt");
        warm.switcher().dropPreloaded();
        assertEquals(0, warm.switcher().preloadedCount());
    }

    @Test
    void preloadOfUnknownChapterIsIgnoredAndRepeatedPreloadLoadsOnce() throws Exception {
        Setup setup = setup();
        setup.switcher().preloadChapter("does_not_exist");
        assertEquals(0, setup.switcher().preloadedCount());
        setup.switcher().preloadChapter("ch02");
        setup.switcher().preloadChapter("ch02");
        assertEquals(3, setup.switcher().preloadedCount());
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (!setup.switcher().allReady() && System.nanoTime() < deadline) {
            Thread.sleep(5);
        }
        assertEquals(3, setup.cache().loadCount());
    }
}
