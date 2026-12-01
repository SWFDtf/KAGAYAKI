package de.swfdtf.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.RegisterExtension;
import org.lwjgl.system.MemoryUtil;

import java.nio.ByteBuffer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Tests für den LWJGL-Native-Memory- und DirectBuffer-Leak-Detektor samt JUnit-Extension ({@code #3234}).
 */
class NativeResourceLeakDetectorTest {

    @RegisterExtension
    final NativeResourceLeakExtension leakExtension = new NativeResourceLeakExtension();

    @Test
    void properlyFreedDirectBuffersAndHandlesReportZeroLeaks(NativeResourceLeakDetector detector) {
        ByteBuffer buf1 = detector.allocByteBuffer(256, "vertex-staging");
        ByteBuffer buf2 = detector.callocByteBuffer(4, 64, "uniform-staging");
        ByteBuffer raw = MemoryUtil.memAlloc(128);
        detector.trackDirectBuffer(raw, "raw-memAlloc");
        detector.trackGlTexture(42, "albedo.png");
        detector.trackGlHandle("GL_VAO", 7, "quad-vao");
        detector.trackAlBuffer(11, "voice.ogg");
        detector.trackAlSource(12, "bgm-src");

        detector.free(buf1);
        detector.free(buf2);
        detector.releaseDirectBuffer(raw);
        MemoryUtil.memFree(raw);
        detector.releaseGlTexture(42);
        detector.releaseGlHandle("GL_VAO", 7);
        detector.releaseAlBuffer(11);
        detector.releaseAlSource(12);

        NativeResourceLeakDetector.LeakReport report = leakExtension.consumeReportForAssertion();
        assertFalse(report.hasLeaks(), report.formatReport());
        assertEquals(0L, report.leakedByteBufferCount());
        assertEquals(0L, report.leakedGlTextureCount());
        assertEquals(0, report.totalLeaks());
    }

    @Test
    void intentionalLeaksAreReportedWithExactCountsAndStackTraces(NativeResourceLeakDetector detector) {
        ByteBuffer leakedBuf = detector.allocByteBuffer(512, "forgotten-buffer");
        detector.trackGlTexture(99, "forgotten-texture");

        NativeResourceLeakDetector.LeakReport report = leakExtension.consumeReportForAssertion();
        try {
            assertTrue(report.hasLeaks());
            assertEquals(2, report.totalLeaks());
            assertEquals(1L, report.leakedByteBufferCount());
            assertEquals(1L, report.leakedGlTextureCount());
            String formatted = report.formatReport();
            assertTrue(formatted.contains("forgotten-buffer"), formatted);
            assertTrue(formatted.contains("forgotten-texture"), formatted);
            assertTrue(formatted.contains("NativeResourceLeakDetectorTest"), formatted);
        } finally {
            MemoryUtil.memFree(leakedBuf);
        }
    }

    @Test
    void trackingMemoryAllocatorAndShutdownLoggerDetectUnfreedNativeBlocks() {
        NativeResourceLeakDetector isolated = new NativeResourceLeakDetector();
        NativeResourceLeakDetector.TrackingMemoryAllocator allocator =
                new NativeResourceLeakDetector.TrackingMemoryAllocator(isolated);
        EngineLogger logger = new EngineLogger();
        logger.setConsoleOutputEnabled(false);

        long ptr1 = MemoryUtil.NULL;
        long ptr2 = MemoryUtil.NULL;
        try (NativeResourceLeakDetector.Scope ignored = isolated.beginScope("allocator-test")) {
            ptr1 = allocator.malloc(1024);
            ptr2 = allocator.calloc(8, 16);
            allocator.free(ptr1);
            ptr1 = MemoryUtil.NULL;

            NativeResourceLeakDetector.LeakReport shutdownReport = isolated.reportOnShutdown(logger);
            assertEquals(1, shutdownReport.totalLeaks());
            assertEquals(128L, shutdownReport.leaks().get(0).bytes());
            assertTrue(logger.getRecentEntries(10).stream()
                    .anyMatch(e -> e.level() == EngineLogger.Level.WARN
                            && e.message().contains("MemoryAllocator.calloc")));
        } finally {
            if (ptr1 != MemoryUtil.NULL) {
                allocator.free(ptr1);
            }
            if (ptr2 != MemoryUtil.NULL) {
                allocator.free(ptr2);
            }
        }
        assertFalse(isolated.snapshotAllLeaks().hasLeaks());
    }
}
