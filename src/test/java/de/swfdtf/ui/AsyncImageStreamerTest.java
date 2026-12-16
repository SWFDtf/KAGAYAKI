package de.swfdtf.ui;

import de.swfdtf.math.Rect2f;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.lwjgl.BufferUtils;
import org.lwjgl.stb.STBIWriteCallback;
import org.lwjgl.stb.STBImageWrite;
import org.lwjgl.system.MemoryUtil;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.locks.LockSupport;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Streaming, LRU-VRAM-Budget, Abbruch und Fade zu {@code #1848} ohne GPU (Attrappen-Senke). */
@Timeout(value = 60, unit = TimeUnit.SECONDS)
class AsyncImageStreamerTest {

    /** Erzeugt ein PNG mit horizontalem Verlauf; {@code seed} verschiebt die Farben. */
    static byte[] png(int width, int height, int seed) {
        ByteBuffer pixels = BufferUtils.createByteBuffer(width * height * 4);
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                pixels.put((byte) (x * 255 / width)).put((byte) (y * 255 / height)).put((byte) (seed * 37))
                        .put((byte) 255);
            }
        }
        pixels.flip();
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        STBIWriteCallback callback = STBIWriteCallback.create((context, data, size) -> {
            byte[] chunk = new byte[size];
            MemoryUtil.memByteBuffer(data, size).get(chunk);
            out.write(chunk, 0, size);
        });
        try {
            assertTrue(STBImageWrite.stbi_write_png_to_func(callback, 0L, width, height, 4, pixels, width * 4));
        } finally {
            callback.free();
        }
        return out.toByteArray();
    }

    private static final class FakeSink implements AsyncImageStreamer.TextureSink {
        final AtomicInteger nextId = new AtomicInteger(1);
        final AtomicInteger live = new AtomicInteger();
        final AtomicInteger uploads = new AtomicInteger();
        final List<Runnable> deferred = new ArrayList<>();
        volatile boolean immediate = true;

        private final class Image implements AsyncImageStreamer.GpuImage {
            private final int id = nextId.getAndIncrement();
            private final int width;
            private final int height;
            private boolean disposed;

            Image(int width, int height) {
                this.width = width;
                this.height = height;
                live.incrementAndGet();
            }

            @Override
            public int textureId() {
                return id;
            }

            @Override
            public int width() {
                return width;
            }

            @Override
            public int height() {
                return height;
            }

            @Override
            public void dispose() {
                assertFalse(disposed, "doppelt freigegeben");
                disposed = true;
                live.decrementAndGet();
            }
        }

        @Override
        public CompletableFuture<AsyncImageStreamer.GpuImage> upload(String name, int w, int h, byte[] rgba) {
            assertEquals(w * h * 4, rgba.length);
            uploads.incrementAndGet();
            CompletableFuture<AsyncImageStreamer.GpuImage> future = new CompletableFuture<>();
            Runnable finish = () -> future.complete(new Image(w, h));
            if (immediate) {
                finish.run();
            } else {
                synchronized (deferred) {
                    deferred.add(finish);
                }
            }
            return future;
        }

        @Override
        public AsyncImageStreamer.GpuImage uploadNow(String name, int w, int h, byte[] rgba) {
            return new Image(w, h);
        }

        @Override
        public void processFrame() {
            List<Runnable> run;
            synchronized (deferred) {
                run = new ArrayList<>(deferred);
                deferred.clear();
            }
            run.forEach(Runnable::run);
        }
    }

    private static void awaitReady(AsyncImageStreamer streamer, AsyncImageStreamer.Entry... entries) {
        long deadline = System.nanoTime() + 20_000_000_000L;
        while (System.nanoTime() < deadline) {
            // Wie ein sichtbares Widget: Das Bild wird in jedem Frame erneut angefordert.
            for (AsyncImageStreamer.Entry e : entries) {
                streamer.acquire(e.key(), () -> new byte[0]);
            }
            streamer.beginFrame();
            boolean all = true;
            for (AsyncImageStreamer.Entry e : entries) {
                all &= e.state() != AsyncImageStreamer.State.LOADING;
            }
            if (all) {
                return;
            }
            Thread.onSpinWait();
        }
        throw new AssertionError("Bilder wurden nicht rechtzeitig geladen");
    }

    @Test
    void blurHashRoundTripKeepsSolidAndGradientColors() {
        byte[] solid = new byte[16 * 16 * 4];
        for (int i = 0; i < 256; i++) {
            solid[i * 4] = (byte) 0x33;
            solid[i * 4 + 1] = (byte) 0x66;
            solid[i * 4 + 2] = (byte) 0xcc;
            solid[i * 4 + 3] = (byte) 255;
        }
        String hash = BlurHash.encode(solid, 16, 16, 4, 3);
        assertEquals(4 + 2 * 12, hash.length());
        assertTrue(BlurHash.isValid(hash));
        assertEquals("#3366cc", BlurHash.averageColorHex(hash));
        byte[] decoded = BlurHash.decode(hash, 8, 8);
        // Das Format tastet die Kosinus-Basis ohne Halbpixel-Versatz ab; Einfarbiges hat daher leichte AC-Anteile.
        double error = 0.0;
        for (int i = 0; i < 64; i++) {
            error += Math.abs((decoded[i * 4] & 255) - 0x33) + Math.abs((decoded[i * 4 + 1] & 255) - 0x66)
                    + Math.abs((decoded[i * 4 + 2] & 255) - 0xcc);
        }
        assertTrue(error / (64 * 3) < 12.0, "mittlere Abweichung " + error / (64 * 3));
        assertFalse(BlurHash.isValid("kurz"));
        assertFalse(BlurHash.isValid(hash + "0"));
        assertThrows(IllegalArgumentException.class, () -> BlurHash.decode("###", 4, 4));

        // Verlauf: der Platzhalter zeigt links dunkler Rot als rechts.
        byte[] gradient = new byte[32 * 8 * 4];
        for (int y = 0; y < 8; y++) {
            for (int x = 0; x < 32; x++) {
                gradient[(y * 32 + x) * 4] = (byte) (x * 8);
                gradient[(y * 32 + x) * 4 + 3] = (byte) 255;
            }
        }
        byte[] blurred = BlurHash.decode(BlurHash.encode(gradient, 32, 8, 5, 1), 32, 8);
        assertTrue((blurred[28 * 4] & 255) > (blurred[3 * 4] & 255) + 100);
    }

    @Test
    void imageIsDecodedOnAWorkerAndUploadedWithTheDecodedSize() throws Exception {
        FakeSink sink = new FakeSink();
        byte[] encoded = png(300, 200, 1);
        try (AsyncImageStreamer streamer = new AsyncImageStreamer(sink, 2, 10_000_000L, 100)) {
            String callerThread = Thread.currentThread().getName();
            AtomicInteger loadedOnCaller = new AtomicInteger();
            AsyncImageStreamer.Entry entry = streamer.acquire("a", () -> {
                if (Thread.currentThread().getName().equals(callerThread)) {
                    loadedOnCaller.incrementAndGet();
                }
                return encoded;
            });
            assertEquals(AsyncImageStreamer.State.LOADING, entry.state());
            awaitReady(streamer, entry);
            assertEquals(AsyncImageStreamer.State.READY, entry.state());
            assertEquals(0, loadedOnCaller.get(), "kein Laden auf dem Aufrufer-Thread");
            assertEquals(100, entry.image().width(), "300x200 auf höchstens 100 Pixel Kante verkleinert");
            assertEquals(66, entry.image().height());
            assertEquals(100L * 66L * 4L, streamer.usedBytes());
        }
        assertEquals(0, sink.live.get(), "close() gibt alle Texturen frei");
    }

    @Test
    void failingSourcesEndInFailedWithoutLeakingBudget() {
        FakeSink sink = new FakeSink();
        try (AsyncImageStreamer streamer = new AsyncImageStreamer(sink, 1, 1_000_000L, 64)) {
            AsyncImageStreamer.Entry broken = streamer.acquire("kaputt", () -> new byte[]{1, 2, 3});
            AsyncImageStreamer.Entry missing = streamer.acquire("fehlt", () -> {
                throw new java.io.IOException("weg");
            });
            awaitReady(streamer, broken, missing);
            assertEquals(AsyncImageStreamer.State.FAILED, broken.state());
            assertEquals(AsyncImageStreamer.State.FAILED, missing.state());
            assertEquals(0L, streamer.usedBytes());
        }
    }

    @Test
    void lruEvictsOldestUnusedTexturesAndNeverExceedsTheBudget() {
        FakeSink sink = new FakeSink();
        long perImage = 64L * 64L * 4L;
        try (AsyncImageStreamer streamer = new AsyncImageStreamer(sink, 2, perImage * 3, 64)) {
            for (int i = 0; i < 12; i++) {
                String key = "img" + i;
                byte[] data = png(64, 64, i);
                AsyncImageStreamer.Entry e = streamer.acquire(key, () -> data);
                awaitReady(streamer, e);
                assertEquals(AsyncImageStreamer.State.READY, e.state());
                // Mehrere Frames ohne diese Karte: sie wird unbenutzt und damit verdrängbar.
                for (int f = 0; f < 3; f++) {
                    streamer.beginFrame();
                    assertTrue(streamer.usedBytes() <= streamer.vramBudgetBytes(), "Budget verletzt");
                }
            }
            assertTrue(streamer.evictionCount() >= 9 - 3, "verdrängt: " + streamer.evictionCount());
            assertTrue(streamer.peakUsedBytes() <= perImage * 3);
            assertTrue(sink.live.get() <= 3);
        }
        assertEquals(0, sink.live.get());
    }

    @Test
    void visibleTexturesArePinnedAndOverflowingImagesWaitForRoom() {
        FakeSink sink = new FakeSink();
        long perImage = 32L * 32L * 4L;
        try (AsyncImageStreamer streamer = new AsyncImageStreamer(sink, 2, perImage * 2, 32)) {
            List<AsyncImageStreamer.Entry> entries = new ArrayList<>();
            List<byte[]> data = new ArrayList<>();
            for (int i = 0; i < 4; i++) {
                data.add(png(32, 32, i));
            }
            long deadline = System.nanoTime() + 5_000_000_000L;
            while (System.nanoTime() < deadline) {
                entries.clear();
                for (int i = 0; i < 4; i++) {
                    byte[] bytes = data.get(i);
                    entries.add(streamer.acquire("sichtbar" + i, () -> bytes));
                }
                streamer.beginFrame();
                assertTrue(streamer.usedBytes() <= streamer.vramBudgetBytes());
                Thread.onSpinWait();
            }
            long ready = entries.stream().filter(e -> e.state() == AsyncImageStreamer.State.READY).count();
            assertEquals(2, ready, "nur zwei passen ins Budget; sichtbare werden nie verdrängt");
            assertEquals(0L, streamer.evictionCount());
            assertEquals(perImage * 2, streamer.usedBytes());
        }
    }

    @Test
    void requestsNobodyWantsAnymoreAreCancelledAndForgotten() {
        FakeSink sink = new FakeSink();
        sink.immediate = true;
        AtomicInteger started = new AtomicInteger();
        byte[] data = png(64, 64, 2);
        try (AsyncImageStreamer streamer = new AsyncImageStreamer(sink, 1, 10_000_000L, 64)) {
            for (int i = 0; i < 200; i++) {
                streamer.acquire("weg" + i, () -> {
                    started.incrementAndGet();
                    LockSupport.parkNanos(2_000_000L);
                    return data;
                });
            }
            for (int f = 0; f < 4; f++) {
                streamer.beginFrame();
            }
            assertTrue(streamer.cancelledCount() > 100, "abgebrochen: " + streamer.cancelledCount());
            assertEquals(200, streamer.entryCount() + streamer.cancelledCount(), "Abgebrochenes wird vergessen");
            int before = started.get();
            try {
                Thread.sleep(200);
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
            assertTrue(started.get() - before < 20, "Worker laden Abgebrochenes nicht mehr");
        }
    }

    @Test
    void widgetFadesInOverFadeSecondsAfterTheTextureIsReady() {
        FakeSink sink = new FakeSink();
        byte[] data = png(64, 64, 3);
        try (AsyncImageStreamer streamer = new AsyncImageStreamer(sink, 1, 1_000_000L, 64)) {
            AsyncImageWidget widget = new AsyncImageWidget(streamer);
            widget.setFadeSeconds(0.5f);
            widget.setImage("karte", () -> data, "LEHV6nWB2yk8pyo0adR*.7kCMdnj");
            AsyncImageStreamer.Entry entry = widget.touch();
            assertNotNull(entry);
            assertFalse(widget.isImageReady());
            assertEquals(0.0f, widget.getFadeProgress(), 0.0f);
            awaitReady(streamer, entry);
            widget.touch();
            assertTrue(widget.isImageReady());
            widget.update(0.25);
            assertEquals(0.5f, widget.getFadeProgress(), 1.0e-6f);
            widget.touch();
            widget.update(0.5);
            assertEquals(1.0f, widget.getFadeProgress(), 0.0f);

            widget.setImage("andere", () -> data, null);
            assertEquals(0.0f, widget.getFadeProgress(), 0.0f, "neuer Schlüssel startet das Einblenden neu");
        }
    }

    @Test
    void widgetOnlyRequestsWhileItIsDrawn() {
        FakeSink sink = new FakeSink();
        try (AsyncImageStreamer streamer = new AsyncImageStreamer(sink, 1, 1_000_000L, 64)) {
            AsyncImageWidget widget = new AsyncImageWidget(streamer);
            assertNull(widget.touch(), "ohne Quelle keine Anforderung");
            widget.setImage("k", () -> png(8, 8, 1), null);
            assertEquals(0, streamer.entryCount());
            widget.touch();
            assertTrue(widget.isRequested());
            widget.update(0.016);
            assertFalse(widget.isRequested(), "wer nicht gezeichnet wird, fordert nicht erneut an");
        }
    }

    @Test
    void coverUvCropsTheLongerAxisCentered() {
        Rect2f wide = AsyncImageWidget.coverUv(200, 100, new Rect2f(0, 0, 100, 100));
        assertEquals(0.25f, wide.x(), 1.0e-6f);
        assertEquals(0.5f, wide.width(), 1.0e-6f);
        Rect2f tall = AsyncImageWidget.coverUv(100, 200, new Rect2f(0, 0, 100, 100));
        assertEquals(0.25f, tall.y(), 1.0e-6f);
        assertEquals(0.5f, tall.height(), 1.0e-6f);
    }
}
