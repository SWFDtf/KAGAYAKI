package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link AssetJobScope} ({@code #3434}).
 */
class AssetJobScopeTest {

    /**
     * Akzeptanz {@code #3434}: Abbruch eines Parent-Scopes terminiert alle laufenden Child-Ladejobs
     * (inklusive verschachteltem Child-Scope) und schließt deren temporäre {@link FrameLinearArena}-Instanzen sauber.
     */
    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    void parentCancelTerminatesAllChildLoadJobsAndClosesTemporaryArenas() throws InterruptedException {
        CountDownLatch allJobsRunning = new CountDownLatch(4);
        AtomicInteger completedNormally = new AtomicInteger();

        AssetJobScope.Subtask<String> textureTask;
        AssetJobScope.Subtask<String> shaderTask;
        AssetJobScope.Subtask<String> scriptTask;
        AssetJobScope.Subtask<String> nestedTask;

        AssetJobScope parent = AssetJobScope.open("scene-preload");
        try (parent) {
            textureTask = parent.forkTexture("textures/snow_white.png", 4096, ctx -> {
                int offset = ctx.tempArena().allocate(256);
                ctx.tempArena().memory().putInt(offset, 0x12345678);
                ctx.allocateTempArena(1024).allocate(64);
                allJobsRunning.countDown();
                Thread.sleep(60_000);
                completedNormally.incrementAndGet();
                return "texture";
            });

            shaderTask = parent.forkShader("shaders/pbr.glsl", ctx -> {
                ctx.tempArena().allocate(512);
                allJobsRunning.countDown();
                while (!ctx.isCancelled()) {
                    Thread.onSpinWait();
                }
                ctx.checkCancelled();
                completedNormally.incrementAndGet();
                return "shader";
            });

            AssetJobScope childScope = parent.openChildScope("chapter-scripts");
            scriptTask = childScope.forkScript("scripts/chapter1.vjava", ctx -> {
                ctx.tempArena().allocate(128);
                allJobsRunning.countDown();
                Thread.sleep(60_000);
                completedNormally.incrementAndGet();
                return "script";
            });

            nestedTask = childScope.fork(AssetJobScope.AssetKind.GENERIC, "audio/intro.ogg", 2048, ctx -> {
                ctx.tempArena().allocate(64);
                allJobsRunning.countDown();
                while (!ctx.isCancelled()) {
                    Thread.sleep(10);
                }
                ctx.checkCancelled();
                completedNormally.incrementAndGet();
                return "audio";
            });

            assertTrue(allJobsRunning.await(5, TimeUnit.SECONDS), "Alle Child-Ladejobs müssen anlaufen");
            assertEquals(4, parent.activeJobCount());
            assertTrue(parent.openArenaCount() >= 5);

            parent.cancel();
            parent.join();
        }

        assertEquals(0, completedNormally.get());
        assertEquals(0, parent.activeJobCount());
        assertEquals(AssetJobScope.SubtaskState.CANCELLED, textureTask.state());
        assertEquals(AssetJobScope.SubtaskState.CANCELLED, shaderTask.state());
        assertEquals(AssetJobScope.SubtaskState.CANCELLED, scriptTask.state());
        assertEquals(AssetJobScope.SubtaskState.CANCELLED, nestedTask.state());

        List<FrameLinearArena> arenas = parent.trackedArenas();
        assertEquals(5, arenas.size());
        assertEquals(0, parent.openArenaCount());
        for (FrameLinearArena arena : arenas) {
            assertTrue(arena.isClosed(), "Temporäre Arena muss geschlossen sein");
            assertThrows(IllegalStateException.class, () -> arena.allocate(8));
        }
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    void parallelAssetLoadingCompletesAndClosesAllTemporaryArenas() throws Exception {
        AssetJobScope scope = AssetJobScope.open("chapter-assets");
        AssetJobScope.Subtask<String> tex;
        AssetJobScope.Subtask<String> shd;
        AssetJobScope.Subtask<String> scr;
        try (scope) {
            tex = scope.forkTexture("bg.png", ctx -> {
                int off = ctx.tempArena().allocate(64);
                ctx.tempArena().memory().putLong(off, 42L);
                return "tex:42";
            });
            shd = scope.forkShader("toon.glsl", ctx -> {
                ctx.tempArena().allocate(128);
                return "shd:ok";
            });
            scr = scope.forkScript("intro.vjava", ctx -> {
                ctx.tempArena().allocate(256);
                return "scr:ok";
            });
            scope.join().throwIfFailed();
            assertEquals("tex:42", tex.get());
            assertEquals("shd:ok", shd.get());
            assertEquals("scr:ok", scr.get());
        }

        assertEquals(0, scope.activeJobCount());
        assertEquals(0, scope.openArenaCount());
        assertEquals(3, scope.trackedArenas().size());
    }

    @Test
    @Timeout(value = 10, unit = TimeUnit.SECONDS)
    void shutdownOnFailureCancelsSiblingJobsAndClosesArenas() throws InterruptedException {
        CountDownLatch siblingStarted = new CountDownLatch(1);
        AssetJobScope scope = AssetJobScope.open("fail-fast", AssetJobScope.ShutdownPolicy.SHUTDOWN_ON_FAILURE);
        AssetJobScope.Subtask<String> sibling;
        AssetJobScope.Subtask<String> failing;

        try (scope) {
            sibling = scope.forkTexture("slow.png", ctx -> {
                ctx.tempArena().allocate(64);
                siblingStarted.countDown();
                Thread.sleep(60_000);
                return "never";
            });
            failing = scope.forkShader("broken.glsl", ctx -> {
                assertTrue(siblingStarted.await(3, TimeUnit.SECONDS));
                ctx.tempArena().allocate(64);
                throw new IllegalStateException("Shader-Kompilierfehler");
            });
            scope.join();
            assertThrows(ExecutionException.class, scope::throwIfFailed);
        }

        assertEquals(AssetJobScope.SubtaskState.FAILED, failing.state());
        assertEquals(AssetJobScope.SubtaskState.CANCELLED, sibling.state());
        assertEquals(0, scope.openArenaCount());
    }
}
