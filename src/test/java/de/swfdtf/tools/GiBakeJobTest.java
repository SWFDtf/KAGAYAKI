package de.swfdtf.tools;

import de.swfdtf.graphics.CompressedTextureLoader;
import de.swfdtf.graphics.PathTracedLightmapBaker;
import de.swfdtf.math.Rect2f;
import de.swfdtf.ui.Bar;
import de.swfdtf.ui.TextButton;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Tests für Lightmap-Bake-Job und Studio-Panel ({@code #4642}). */
class GiBakeJobTest {

    private static final int SAMPLES = 16;
    private static final int BATCH = 4;
    private static final long TIMEOUT_MS = 60_000;

    @TempDir
    Path dir;

    private static List<GiBakeJob.AtlasSpec> atlases(int count) {
        List<GiBakeJob.AtlasSpec> list = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            list.add(new GiBakeJob.AtlasSpec("atlas" + i, PathTracedLightmapBaker.cornellBox(), 3 + i, SAMPLES));
        }
        return list;
    }

    private static Set<String> files(Path directory) throws IOException {
        try (Stream<Path> stream = Files.list(directory)) {
            Set<String> names = new TreeSet<>();
            stream.forEach(p -> names.add(p.getFileName().toString()));
            return names;
        }
    }

    private static void assertDirectoryIsConsistent(Path directory) throws IOException {
        for (String name : files(directory)) {
            assertFalse(name.endsWith(".part"), "halbfertige Datei " + name);
            if (name.endsWith(".ktx2")) {
                // vollständig lesbar: Kopf, Level-Index und Nutzdatenlänge passen zueinander
                CompressedTextureLoader.Ktx2Image image = CompressedTextureLoader.readKtx2(
                        Files.readAllBytes(directory.resolve(name)));
                assertEquals(97, image.vkFormat());
                assertEquals((long) image.width() * image.height() * 8, image.levelData().length, name);
            }
        }
    }

    @Test
    void cancelDuringBakeLeavesNoPartialFilesAtAnyMoment() throws Exception {
        int callbacksPerRun = -1;
        // Abbruch an jeder Stelle: nach dem n-ten Listener-Aufruf (Atlas-Start, Sample-Blöcke, Atlas-Ende)
        for (int cancelAt = 1; cancelAt <= 14; cancelAt++) {
            Path out = dir.resolve("run" + cancelAt);
            GiBakeJob job = new GiBakeJob(out, atlases(3), BATCH, 7L);
            AtomicInteger calls = new AtomicInteger();
            int at = cancelAt;
            job.addListener(j -> {
                if (calls.incrementAndGet() == at) {
                    j.cancel();
                }
            });
            job.start();
            GiBakeJob.State end = job.await(TIMEOUT_MS);
            assertDirectoryIsConsistent(out);
            if (end == GiBakeJob.State.CANCELLED) {
                assertTrue(job.bakedAtlasCount() < 3, "Abbruch nach " + cancelAt);
                for (int i = 0; i < 3; i++) {
                    boolean exists = Files.exists(job.outputFile(i));
                    assertEquals(job.atlasState(i) == GiBakeJob.AtlasState.DONE, exists,
                            "Atlas " + i + " bei Abbruch " + cancelAt);
                }
            }
            callbacksPerRun = Math.max(callbacksPerRun, calls.get());
        }
        assertTrue(callbacksPerRun > 10, "Job meldet zu selten: " + callbacksPerRun);
        // zusätzlich Abbruch von außen zu wechselnden Zeitpunkten (auch während des Schreibens)
        for (int i = 0; i < 12; i++) {
            Path out = dir.resolve("timed" + i);
            GiBakeJob job = new GiBakeJob(out, atlases(3), BATCH, 7L);
            job.start();
            Thread.sleep(i * 4L);
            job.cancel();
            GiBakeJob.State end = job.await(TIMEOUT_MS);
            assertTrue(end == GiBakeJob.State.CANCELLED || end == GiBakeJob.State.COMPLETED, end.toString());
            assertDirectoryIsConsistent(out);
        }
    }

    @Test
    void cancelWhileBakingTheSecondAtlasKeepsOnlyTheFinishedFirstOne() throws Exception {
        GiBakeJob job = new GiBakeJob(dir, atlases(4), BATCH, 11L);
        job.addListener(j -> {
            if (j.atlasState(1) == GiBakeJob.AtlasState.BAKING && j.atlasProgress(1) >= 0.5) {
                j.cancel();
            }
        });
        job.start();
        assertEquals(GiBakeJob.State.CANCELLED, job.await(TIMEOUT_MS));
        assertEquals(Set.of("atlas0.ktx2", GiBakeJob.MANIFEST), files(dir));
        assertEquals(GiBakeJob.AtlasState.DONE, job.atlasState(0));
        assertEquals(GiBakeJob.AtlasState.PENDING, job.atlasState(1));
    }

    @Test
    void resumeContinuesAtTheLastAtlasAndMatchesAnUninterruptedBake() throws Exception {
        GiBakeJob first = new GiBakeJob(dir.resolve("resumed"), atlases(4), BATCH, 5L);
        first.addListener(j -> {
            if (j.atlasState(2) == GiBakeJob.AtlasState.BAKING && j.atlasProgress(2) >= 0.25) {
                j.cancel();
            }
        });
        first.start();
        assertEquals(GiBakeJob.State.CANCELLED, first.await(TIMEOUT_MS));
        assertEquals(2, first.bakedAtlasCount());
        assertEquals(Set.of("atlas0.ktx2", "atlas1.ktx2", GiBakeJob.MANIFEST), files(dir.resolve("resumed")));
        byte[] atlas0Before = Files.readAllBytes(dir.resolve("resumed/atlas0.ktx2"));

        GiBakeJob second = new GiBakeJob(dir.resolve("resumed"), atlases(4), BATCH, 5L);
        second.start();
        assertEquals(GiBakeJob.State.COMPLETED, second.await(TIMEOUT_MS));
        assertEquals(GiBakeJob.AtlasState.RESUMED, second.atlasState(0));
        assertEquals(GiBakeJob.AtlasState.RESUMED, second.atlasState(1));
        assertEquals(GiBakeJob.AtlasState.DONE, second.atlasState(2));
        assertEquals(GiBakeJob.AtlasState.DONE, second.atlasState(3));
        assertEquals(2, second.bakedAtlasCount(), "nur die zwei fehlenden Atlanten werden gebacken");
        assertArrayEquals(atlas0Before, Files.readAllBytes(dir.resolve("resumed/atlas0.ktx2")));

        GiBakeJob straight = new GiBakeJob(dir.resolve("straight"), atlases(4), BATCH, 5L);
        straight.start();
        assertEquals(GiBakeJob.State.COMPLETED, straight.await(TIMEOUT_MS));
        for (int i = 0; i < 4; i++) {
            assertArrayEquals(Files.readAllBytes(straight.outputFile(i)), Files.readAllBytes(second.outputFile(i)),
                    "Atlas " + i);
        }
        assertDirectoryIsConsistent(dir.resolve("resumed"));
    }

    @Test
    void changedInputInvalidatesTheManifestEntry() throws Exception {
        GiBakeJob first = new GiBakeJob(dir, atlases(2), BATCH, 1L);
        first.start();
        assertEquals(GiBakeJob.State.COMPLETED, first.await(TIMEOUT_MS));
        GiBakeJob other = new GiBakeJob(dir, atlases(2), BATCH, 2L);
        other.start();
        assertEquals(GiBakeJob.State.COMPLETED, other.await(TIMEOUT_MS));
        assertEquals(2, other.bakedAtlasCount(), "anderer Seed ⇒ Ergebnisse dürfen nicht übernommen werden");
    }

    @Test
    void staleAndCorruptFilesAreNotTrustedOnResume() throws Exception {
        GiBakeJob first = new GiBakeJob(dir, atlases(2), BATCH, 3L);
        first.start();
        assertEquals(GiBakeJob.State.COMPLETED, first.await(TIMEOUT_MS));
        Files.write(dir.resolve("atlas1.ktx2"), new byte[] {1, 2, 3});
        Files.writeString(dir.resolve("atlas1.ktx2.part"), "halb");
        GiBakeJob again = new GiBakeJob(dir, atlases(2), BATCH, 3L);
        again.start();
        assertEquals(GiBakeJob.State.COMPLETED, again.await(TIMEOUT_MS));
        assertEquals(1, again.bakedAtlasCount());
        assertDirectoryIsConsistent(dir);
    }

    @Test
    void ktx2ContainsTheBakedRadianceAsHalfFloats() throws Exception {
        GiBakeJob.AtlasSpec spec = atlases(1).get(0);
        GiBakeJob job = new GiBakeJob(dir, List.of(spec), BATCH, 9L);
        job.start();
        assertEquals(GiBakeJob.State.COMPLETED, job.await(TIMEOUT_MS));
        PathTracedLightmapBaker reference = new PathTracedLightmapBaker(spec.surfaces(), spec.texelsPerSide(), true, 6,
                1, 9L);
        reference.accumulate(SAMPLES);
        float[] rgb = reference.image();
        CompressedTextureLoader.Ktx2Image image = CompressedTextureLoader.readKtx2(
                Files.readAllBytes(job.outputFile(0)));
        assertEquals(reference.atlasWidth(), image.width());
        assertEquals(reference.atlasHeight(), image.height());
        ByteBuffer data = ByteBuffer.wrap(image.levelData()).order(ByteOrder.LITTLE_ENDIAN);
        for (int p = 0; p < image.width() * image.height(); p++) {
            for (int c = 0; c < 3; c++) {
                assertEquals(Float.float16ToFloat(Float.floatToFloat16(rgb[p * 3 + c])),
                        Float.float16ToFloat(data.getShort()), 0.0f);
            }
            assertEquals(1.0f, Float.float16ToFloat(data.getShort()), 0.0f);
        }
    }

    @Test
    void pauseHoldsTheProgressUntilResume() throws Exception {
        GiBakeJob job = new GiBakeJob(dir, atlases(2), BATCH, 13L);
        AtomicBoolean paused = new AtomicBoolean();
        job.addListener(j -> {
            if (j.atlasState(0) == GiBakeJob.AtlasState.BAKING && j.atlasProgress(0) >= 0.5
                    && paused.compareAndSet(false, true)) {
                j.pause();
            }
        });
        job.start();
        long deadline = System.nanoTime() + TIMEOUT_MS * 1_000_000L;
        while (job.state() != GiBakeJob.State.PAUSED && System.nanoTime() < deadline) {
            Thread.sleep(5);
        }
        assertEquals(GiBakeJob.State.PAUSED, job.state());
        double held = job.overallProgress();
        Thread.sleep(300);
        assertEquals(held, job.overallProgress(), 0.0);
        assertEquals(GiBakeJob.State.PAUSED, job.state());
        job.resume();
        assertEquals(GiBakeJob.State.COMPLETED, job.await(TIMEOUT_MS));
        assertEquals(1.0, job.overallProgress(), 0.0);
    }

    private static void press(GiBakeJobPanel panel, TextButton button) {
        Rect2f b = button.getBounds();
        float x = b.x() + b.width() / 2;
        float y = b.y() + b.height() / 2;
        panel.dispatchMouseDown(x, y, 0);
        panel.dispatchMouseUp(x, y, 0);
    }

    @Test
    void panelStartsPausesCancelsAndResumesThroughButtons() throws Exception {
        List<GiBakeJob> created = new ArrayList<>();
        GiBakeJobPanel panel = new GiBakeJobPanel(() -> {
            GiBakeJob job = new GiBakeJob(dir, atlases(3), BATCH, 21L);
            job.addListener(j -> {
                if (created.size() == 1 && j.atlasState(1) == GiBakeJob.AtlasState.BAKING
                        && j.atlasProgress(1) >= 0.5) {
                    j.pause();
                }
            });
            created.add(job);
            return job;
        });
        panel.layout(new Rect2f(0, 0, 600, 800));
        assertTrue(panel.startButton().isEnabled());
        assertFalse(panel.pauseButton().isEnabled());
        assertFalse(panel.cancelButton().isEnabled());

        press(panel, panel.startButton());
        panel.layout(new Rect2f(0, 0, 600, 800));
        assertEquals(3, panel.atlasBars().size());
        GiBakeJob job = panel.job();
        long deadline = System.nanoTime() + TIMEOUT_MS * 1_000_000L;
        while (job.state() != GiBakeJob.State.PAUSED && System.nanoTime() < deadline) {
            Thread.sleep(5);
        }
        panel.update(0.0);
        assertEquals("Weiter", panel.pauseButton().getText());
        Bar second = panel.atlasBars().get(1);
        assertEquals(0.5, second.getValue(), 0.26);
        assertEquals(1.0, panel.atlasBars().get(0).getValue(), 0.0);
        assertTrue(panel.atlasLabels().get(0).contains("DONE"), panel.atlasLabels().get(0));

        press(panel, panel.cancelButton());
        assertEquals(GiBakeJob.State.CANCELLED, job.await(TIMEOUT_MS));
        panel.update(0.0);
        assertTrue(panel.startButton().isEnabled());
        assertEquals(Set.of("atlas0.ktx2", GiBakeJob.MANIFEST), files(dir));

        press(panel, panel.startButton());
        panel.layout(new Rect2f(0, 0, 600, 800));
        GiBakeJob resumed = panel.job();
        assertEquals(GiBakeJob.State.COMPLETED, resumed.await(TIMEOUT_MS));
        panel.update(0.0);
        assertEquals(2, resumed.bakedAtlasCount(), "setzt am zweiten Atlas fort, backt zwei Atlanten");
        for (Bar bar : panel.atlasBars()) {
            assertEquals(1.0, bar.getValue(), 0.0);
        }
        assertTrue(panel.summaryText().contains("COMPLETED"));
    }
}
