package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für {@link ThreadAffinity} ({@code #3444}).
 */
class ThreadAffinityTest {

    private static final Set<ThreadAffinity.Status> DOCUMENTED_FALLBACKS = EnumSet.of(
            ThreadAffinity.Status.NATIVE_UNAVAILABLE, ThreadAffinity.Status.CALL_FAILED,
            ThreadAffinity.Status.UNSUPPORTED_PLATFORM, ThreadAffinity.Status.DISABLED);

    /**
     * Akzeptanz: Für alle drei Zielplattformpfade (macOS, Linux, Windows) liefert die API {@code true} oder einen
     * dokumentierten Fallback-Status – ohne Exception. Auf der Host-Plattform wird der echte native Aufruf geprüft.
     */
    @Test
    void allThreePlatformsReturnAppliedOrDocumentedFallbackWithoutException() throws Exception {
        ThreadAffinity.OsFamily host = ThreadAffinity.OsFamily.current();
        for (ThreadAffinity.OsFamily platform : List.of(ThreadAffinity.OsFamily.MACOS,
                ThreadAffinity.OsFamily.LINUX, ThreadAffinity.OsFamily.WINDOWS)) {
            for (ThreadAffinity.WorkerRole role : ThreadAffinity.WorkerRole.values()) {
                ThreadAffinity.Result r = runOnFreshThread(new ThreadAffinity(platform), role);
                assertEquals(platform, r.platform());
                assertTrue(r.applied() || DOCUMENTED_FALLBACKS.contains(r.status()),
                        platform + "/" + role + " → " + r);
                if (platform != host) {
                    // Fremde Plattform: Bibliothek ist hier nicht ladbar → dokumentierter Fallback
                    assertEquals(ThreadAffinity.Status.NATIVE_UNAVAILABLE, r.status(), r.toString());
                }
            }
        }
        if (host == ThreadAffinity.OsFamily.MACOS) {
            ThreadAffinity.Result r = runOnFreshThread(new ThreadAffinity(), ThreadAffinity.WorkerRole.AUDIO);
            assertEquals(ThreadAffinity.Status.APPLIED_QOS_HINT, r.status(), r.toString());
            assertTrue(r.applied());
        } else if (host == ThreadAffinity.OsFamily.LINUX) {
            ThreadAffinity.Result r = runOnFreshThread(new ThreadAffinity(), ThreadAffinity.WorkerRole.AUDIO);
            assertTrue(r.status() == ThreadAffinity.Status.APPLIED_AFFINITY
                    || r.status() == ThreadAffinity.Status.CALL_FAILED, r.toString());
        } else if (host == ThreadAffinity.OsFamily.WINDOWS) {
            ThreadAffinity.Result r = runOnFreshThread(new ThreadAffinity(), ThreadAffinity.WorkerRole.AUDIO);
            assertTrue(r.applied() || DOCUMENTED_FALLBACKS.contains(r.status()), r.toString());
        }
    }

    @Test
    void otherPlatformAndDisabledPropertyAreDocumentedFallbacks() throws Exception {
        ThreadAffinity.Result other = new ThreadAffinity(ThreadAffinity.OsFamily.OTHER)
                .pinCurrentThread(ThreadAffinity.WorkerRole.RENDER);
        assertEquals(ThreadAffinity.Status.UNSUPPORTED_PLATFORM, other.status());
        String old = System.getProperty(ThreadAffinity.DISABLE_PROPERTY);
        System.setProperty(ThreadAffinity.DISABLE_PROPERTY, "false");
        try {
            ThreadAffinity.Result disabled = new ThreadAffinity().pinCurrentThread(ThreadAffinity.WorkerRole.AUDIO);
            assertEquals(ThreadAffinity.Status.DISABLED, disabled.status());
        } finally {
            if (old == null) {
                System.clearProperty(ThreadAffinity.DISABLE_PROPERTY);
            } else {
                System.setProperty(ThreadAffinity.DISABLE_PROPERTY, old);
            }
        }
    }

    @Test
    void osNameMapping() {
        assertEquals(ThreadAffinity.OsFamily.MACOS, ThreadAffinity.OsFamily.fromOsName("Mac OS X"));
        assertEquals(ThreadAffinity.OsFamily.LINUX, ThreadAffinity.OsFamily.fromOsName("Linux"));
        assertEquals(ThreadAffinity.OsFamily.WINDOWS, ThreadAffinity.OsFamily.fromOsName("Windows 11"));
        assertEquals(ThreadAffinity.OsFamily.OTHER, ThreadAffinity.OsFamily.fromOsName("FreeBSD"));
        assertEquals(ThreadAffinity.OsFamily.OTHER, ThreadAffinity.OsFamily.fromOsName(null));
    }

    @Test
    void linuxPerformanceCoresPickHighestMaxFrequency(@TempDir Path root) throws IOException {
        long[] freqs = {3_600_000, 3_600_000, 2_400_000, 2_400_000};
        for (int i = 0; i < freqs.length; i++) {
            Path dir = Files.createDirectories(root.resolve("cpu" + i).resolve("cpufreq"));
            Files.writeString(dir.resolve("cpuinfo_max_freq"), freqs[i] + "\n");
        }
        assertEquals(List.of(0, 1), ThreadAffinity.linuxPerformanceCores(root, 4));
        assertEquals(List.of(0, 1, 2), ThreadAffinity.linuxPerformanceCores(root.resolve("missing"), 3));
        assertEquals(List.of(2, 3), ThreadAffinity.linuxPerformanceCores(root, List.of(2, 3)));

        ByteBuffer mask = ByteBuffer.allocate(ThreadAffinity.LINUX_CPU_SET_BYTES);
        mask.put(0, (byte) 0b0000_1100); // CPUs 2 und 3
        mask.put(1, (byte) 0b0000_0001); // CPU 8
        assertEquals(List.of(2, 3, 8), ThreadAffinity.cpusFromMask(mask, 128));
    }

    @Test
    void engineApplicationPinsRenderThreadOnInitialize() {
        EngineConfig config = EngineConfig.builder()
                .engineMode(EngineMode.STANDALONE_GAME)
                .headless(true)
                .smokeTest(true)
                .build();
        try (EngineApplication app = new EngineApplication(config)) {
            app.initialize();
            ThreadAffinity.Result affinity = app.getRenderThreadAffinity();
            assertNotNull(affinity);
            assertEquals(ThreadAffinity.WorkerRole.RENDER, affinity.role());
            assertTrue(affinity.applied() || DOCUMENTED_FALLBACKS.contains(affinity.status()), affinity.toString());
        }
    }

    @Test
    void threadFactoryPinsWorkerBeforeTask() throws Exception {
        AtomicReference<ThreadAffinity.Result> pinned = new AtomicReference<>();
        CountDownLatch ran = new CountDownLatch(1);
        Thread t = new ThreadAffinity().threadFactory(ThreadAffinity.WorkerRole.RENDER, "render", pinned::set)
                .newThread(ran::countDown);
        assertTrue(t.isDaemon());
        t.start();
        assertTrue(ran.await(5, TimeUnit.SECONDS));
        assertNotNull(pinned.get());
        assertTrue(pinned.get().applied() || DOCUMENTED_FALLBACKS.contains(pinned.get().status()));
    }

    private static ThreadAffinity.Result runOnFreshThread(ThreadAffinity affinity, ThreadAffinity.WorkerRole role)
            throws InterruptedException {
        AtomicReference<ThreadAffinity.Result> result = new AtomicReference<>();
        AtomicReference<Throwable> error = new AtomicReference<>();
        Thread t = new Thread(() -> {
            try {
                result.set(affinity.pinCurrentThread(role));
            } catch (Throwable e) {
                error.set(e);
            }
        });
        t.start();
        t.join(10_000);
        assertDoesNotThrow(() -> {
            if (error.get() != null) {
                throw error.get();
            }
        });
        assertNotNull(result.get());
        return result.get();
    }
}
