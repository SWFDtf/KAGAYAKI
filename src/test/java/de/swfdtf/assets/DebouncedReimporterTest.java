package de.swfdtf.assets;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

/** Tests des {@link DebouncedReimporter} ({@code #5629}). */
class DebouncedReimporterTest {

    @TempDir
    Path root;

    private final List<List<Path>> calls = new CopyOnWriteArrayList<>();

    private DebouncedReimporter reimporter(CountDownLatch latch) {
        return new DebouncedReimporter(root, Duration.ofMillis(300), changed -> {
            calls.add(changed);
            latch.countDown();
        });
    }

    @Test
    void burstOfWritesWithGapsBelowWindowYieldsExactlyOneReimport() throws Exception {
        Path file = root.resolve("a.ppm");
        Files.write(file, CountingImporter.ppm(2, 2, 0));
        CountDownLatch latch = new CountDownLatch(1);
        try (DebouncedReimporter debouncer = reimporter(latch)) {
            debouncer.start();
            long maxGap = 0;
            long last = 0;
            for (int i = 1; i <= 8; i++) {
                Files.write(file, CountingImporter.ppm(2, 2, i));
                long now = System.nanoTime();
                maxGap = last == 0 ? 0 : Math.max(maxGap, now - last);
                last = now;
                debouncer.notifyChanged(file);
                Thread.sleep(60);
            }
            maxGap = Math.max(maxGap, System.nanoTime() - last);
            // Stockt der Rechner länger als das Fenster, ist die Schreibserie keine mehr.
            assumeTrue(maxGap < Duration.ofMillis(300).toNanos(), "Pause in der Schreibserie über dem Fenster");
            assertEquals(0, debouncer.reimportCount(), "während der Schreibserie darf nichts ausgelöst werden");
            assertTrue(latch.await(5, TimeUnit.SECONDS));
            Thread.sleep(800);
            assertEquals(1, debouncer.reimportCount());
            assertEquals(List.of(List.of(Path.of("a.ppm"))), calls);
            assertNull(debouncer.lastError());
        }
    }

    @Test
    void rewritingIdenticalContentTriggersNoReimport() throws Exception {
        Path file = root.resolve("a.ppm");
        Files.write(file, CountingImporter.ppm(2, 2, 0));
        try (DebouncedReimporter debouncer = reimporter(new CountDownLatch(1))) {
            debouncer.start();
            Files.write(file, CountingImporter.ppm(2, 2, 0));
            debouncer.notifyChanged(file);
            debouncer.notifyChanged(root.resolve("a.ppm.vmeta"));
            debouncer.notifyChanged(root.resolve("scratch.tmp"));
            Thread.sleep(900);
            assertEquals(0, debouncer.reimportCount());
        }
    }

    @Test
    void separateBurstsBeyondTheWindowTriggerSeparateReimports() throws Exception {
        Path file = root.resolve("a.ppm");
        Files.write(file, CountingImporter.ppm(2, 2, 0));
        CountDownLatch latch = new CountDownLatch(2);
        try (DebouncedReimporter debouncer = reimporter(latch)) {
            debouncer.start();
            Files.write(file, CountingImporter.ppm(2, 2, 1));
            debouncer.notifyChanged(file);
            Thread.sleep(700);
            Files.write(file, CountingImporter.ppm(2, 2, 2));
            debouncer.notifyChanged(file);
            assertTrue(latch.await(5, TimeUnit.SECONDS));
            assertEquals(2, debouncer.reimportCount());
        }
    }

    @Test
    void temporaryEditorFileThatVanishesCausesNoExtraReimport() throws Exception {
        Path file = root.resolve("a.ppm");
        Files.write(file, CountingImporter.ppm(2, 2, 0));
        CountDownLatch latch = new CountDownLatch(1);
        try (DebouncedReimporter debouncer = reimporter(latch)) {
            debouncer.start();
            Path temp = root.resolve("a.ppm.new");
            Files.write(temp, CountingImporter.ppm(2, 2, 9));
            debouncer.notifyChanged(temp);
            Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            debouncer.notifyChanged(temp);
            debouncer.notifyChanged(file);
            assertTrue(latch.await(5, TimeUnit.SECONDS));
            Thread.sleep(600);
            assertEquals(1, debouncer.reimportCount());
            assertEquals(List.of(Path.of("a.ppm")), calls.get(0));
        }
    }

    /**
     * Akzeptanz: Speichern in einem Bildeditor (mehrere Schreibvorgänge auf dem echten {@code WatchService})
     * löst über {@link AssetImportPipeline} genau einen Reimport aus.
     */
    @Test
    void editorSaveWithMultipleWritesTriggersExactlyOnePipelineReimport() throws Exception {
        Files.createDirectories(root.resolve("assets"));
        Path file = root.resolve("assets/hero.ppm");
        Files.write(file, CountingImporter.ppm(4, 4, 0));
        AssetGuidIndex index = new AssetGuidIndex(root, p -> PpmTextureImporter.ID);
        index.scan();
        AssetGuid guid = index.guidOf(Path.of("assets/hero.ppm")).orElseThrow();

        CountingImporter importer = new CountingImporter(new PpmTextureImporter());
        CountDownLatch done = new CountDownLatch(1);
        try (ImportDatabase db = ImportDatabase.open(root);
                DebouncedReimporter debouncer = new DebouncedReimporter(root.resolve("assets"),
                        Duration.ofMillis(300), changed -> {
                            try {
                                List<AssetGuid> guids = new ArrayList<>();
                                for (Path rel : changed) {
                                    index.guidOf(Path.of("assets").resolve(rel)).ifPresent(guids::add);
                                }
                                pipelineRef(db, importer, index).reimportChanged(guids);
                            } catch (IOException e) {
                                throw new IllegalStateException(e);
                            } finally {
                                done.countDown();
                            }
                        })) {
            AssetImportPipeline initial = pipelineRef(db, importer, index);
            initial.importAll(List.of(guid));
            assertEquals(1, importer.runs());
            debouncer.start();

            // Bildeditor-Speichern: Temp-Datei, mehrere Schreibvorgänge, Umbenennen.
            Path temp = root.resolve("assets/hero.ppm.tmp");
            for (int i = 1; i <= 4; i++) {
                Files.write(temp, CountingImporter.ppm(4, 4, i));
                Thread.sleep(40);
            }
            Files.move(temp, file, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            Files.write(file, CountingImporter.ppm(4, 4, 7));
            Files.write(file, CountingImporter.ppm(4, 4, 8));

            assertTrue(done.await(20, TimeUnit.SECONDS), "Reimport wurde nicht ausgelöst");
            Thread.sleep(3500);
            assertEquals(1, debouncer.reimportCount());
            assertEquals(2, importer.runs(), "genau ein Reimport zusätzlich zum Erstimport");
            assertNull(debouncer.lastError());
        }
    }

    private AssetImportPipeline pipelineRef(ImportDatabase db, CountingImporter importer, AssetGuidIndex index) {
        return pipelines.computeIfAbsent("p", k -> {
            AssetImportPipeline pipeline = new AssetImportPipeline(db, new AssetDependencyGraph(), guid -> {
                try {
                    Path rel = index.pathOf(guid).orElseThrow();
                    return new SourceAsset(guid, rel.toString(), PpmTextureImporter.ID, ImportSettings.EMPTY,
                            Files.readAllBytes(root.resolve(rel)));
                } catch (IOException e) {
                    throw new IllegalStateException(e);
                }
            });
            pipeline.registerImporter(importer);
            return pipeline;
        });
    }

    private final java.util.Map<String, AssetImportPipeline> pipelines = new java.util.concurrent.ConcurrentHashMap<>();
}
