package de.swfdtf.ui;

import de.swfdtf.graphics.GpuUploadQueue;
import de.swfdtf.graphics.Texture;
import org.lwjgl.stb.STBImage;
import org.lwjgl.system.MemoryStack;
import org.lwjgl.system.MemoryUtil;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.IntBuffer;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.LinkedBlockingDeque;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * Textur-Streaming für {@link AsyncImageWidget} ({@code #1848}): dekodiert große Bilder (PNG/JPEG über STB) auf
 * Worker-Threads, skaliert sie auf höchstens {@code maxEdge} Pixel herunter und lädt sie zeitbudgetiert auf die GPU.
 * Alle Texturen unterliegen einem VRAM-Budget mit LRU-Verdrängung.
 *
 * <p>Ablauf: {@link #acquire(String, ImageSource)} (Render-Thread) markiert ein Bild als in diesem Frame benutzt und
 * stößt bei Bedarf die Dekodierung an. Worker dekodieren die zuletzt angeforderten Bilder zuerst (LIFO), sodass beim
 * schnellen Scrollen die gerade sichtbaren Karten Vorrang vor bereits vorbeigezogenen haben. {@link #beginFrame()}
 * führt die GPU-Uploads im Zeitbudget der {@link GpuUploadQueue} aus, verdrängt am längsten unbenutzte Texturen und
 * bricht Anforderungen ab, die zwei Frames lang niemand mehr sehen wollte.</p>
 *
 * <p>Das Budget ist hart: Ein dekodiertes Bild wird erst hochgeladen, wenn es nach der Verdrängung unbenutzter
 * Texturen in {@link #vramBudgetBytes()} passt; bis dahin zeigt die Karte ihren Platzhalter. Texturen, die im
 * aktuellen oder vorigen Frame benutzt wurden, werden nie verdrängt.</p>
 */
public final class AsyncImageStreamer implements AutoCloseable {

    /** Lieferant der kodierten Bildbytes; läuft auf einem Worker-Thread. */
    @FunctionalInterface
    public interface ImageSource {
        /**
         * Lädt die kodierten Bildbytes (PNG, JPEG, ...).
         *
         * @return kodierte Bytes
         * @throws IOException bei Lesefehlern
         */
        byte[] load() throws IOException;
    }

    /** Fertig hochgeladenes Bild auf der GPU. */
    public interface GpuImage {
        /**
         * Liefert die OpenGL-Textur-ID.
         *
         * @return Textur-ID
         */
        int textureId();

        /**
         * Liefert die Breite.
         *
         * @return Breite in Pixeln
         */
        int width();

        /**
         * Liefert die Höhe.
         *
         * @return Höhe in Pixeln
         */
        int height();

        /** Gibt die GPU-Ressource frei (Render-Thread). */
        void dispose();
    }

    /** Anbindung an die GPU; in Tests durch eine Attrappe ersetzbar. */
    public interface TextureSink {
        /**
         * Reiht einen Upload ein (beliebiger Thread); der Future wird auf dem Render-Thread abgeschlossen.
         *
         * @param name         Diagnosename
         * @param width        Breite
         * @param height       Höhe
         * @param straightRgba nicht vormultipliziertes RGBA8
         * @return Future des hochgeladenen Bildes
         */
        CompletableFuture<GpuImage> upload(String name, int width, int height, byte[] straightRgba);

        /**
         * Lädt sofort hoch (nur Render-Thread; für winzige Platzhalter).
         *
         * @param name         Diagnosename
         * @param width        Breite
         * @param height       Höhe
         * @param straightRgba nicht vormultipliziertes RGBA8
         * @return hochgeladenes Bild
         */
        GpuImage uploadNow(String name, int width, int height, byte[] straightRgba);

        /** Führt fällige Upload-Schritte im Zeitbudget aus (Render-Thread). */
        void processFrame();
    }

    /** Zustand eines Bildes. */
    public enum State {
        /** Angefordert oder in Dekodierung bzw. wartet auf VRAM-Platz. */
        LOADING,
        /** Textur ist hochgeladen und zeichenbar. */
        READY,
        /** Dekodierung oder Upload ist fehlgeschlagen. */
        FAILED
    }

    /** Eintrag je Bildschlüssel. */
    public static final class Entry {
        private final String key;
        private final ImageSource source;
        private volatile State state = State.LOADING;
        private volatile GpuImage image;
        private volatile boolean cancelled;
        private volatile long lastUsedFrame;
        private byte[] decoded;
        private int decodedWidth;
        private int decodedHeight;

        Entry(String key, ImageSource source, long frame) {
            this.key = key;
            this.source = source;
            this.lastUsedFrame = frame;
        }

        /**
         * Liefert den Schlüssel.
         *
         * @return Bildschlüssel
         */
        public String key() {
            return key;
        }

        /**
         * Liefert den Zustand.
         *
         * @return Zustand
         */
        public State state() {
            return state;
        }

        /**
         * Liefert das hochgeladene Bild.
         *
         * @return Bild oder {@code null}, solange nicht {@link State#READY}
         */
        public GpuImage image() {
            return image;
        }
    }

    private final TextureSink sink;
    private final long vramBudgetBytes;
    private final int maxEdge;
    private final ThreadPoolExecutor workers;
    private final Object lock = new Object();
    private final LinkedHashMap<String, Entry> entries = new LinkedHashMap<>(256, 0.75f, true);
    private final Map<String, GpuImage> placeholders = new LinkedHashMap<>(64, 0.75f, true);
    private final List<Entry> blocked = new ArrayList<>();
    private long usedBytes;
    private long frame;
    private long evictions;
    private long cancelledRequests;
    private long peakUsedBytes;
    private volatile boolean closed;

    /**
     * Erzeugt einen Streamer für die echte GPU über eine {@link GpuUploadQueue}.
     *
     * @param queue           Upload-Warteschlange (wird vom Render-Thread über {@link #beginFrame()} geleert)
     * @param workerThreads   Anzahl Dekodier-Threads ({@code >= 1})
     * @param vramBudgetBytes VRAM-Budget in Bytes ({@code > 0})
     * @param maxEdge         größte Kantenlänge dekodierter Bilder in Pixeln ({@code >= 1})
     * @return Streamer
     */
    public static AsyncImageStreamer forGpu(GpuUploadQueue queue, int workerThreads, long vramBudgetBytes,
            int maxEdge) {
        Objects.requireNonNull(queue, "queue");
        TextureSink sink = new TextureSink() {
            @Override
            public CompletableFuture<GpuImage> upload(String name, int width, int height, byte[] straightRgba) {
                return queue.uploadTexture(name, width, height, straightRgba).thenApply(GlImage::new);
            }

            @Override
            public GpuImage uploadNow(String name, int width, int height, byte[] straightRgba) {
                return new GlImage(Texture.createFromRgba(width, height, straightRgba, false, name));
            }

            @Override
            public void processFrame() {
                queue.processFrame();
            }
        };
        return new AsyncImageStreamer(sink, workerThreads, vramBudgetBytes, maxEdge);
    }

    /** {@link GpuImage} über eine {@link Texture}. */
    private record GlImage(Texture texture) implements GpuImage {
        @Override
        public int textureId() {
            return texture.getTextureId();
        }

        @Override
        public int width() {
            return texture.getWidth();
        }

        @Override
        public int height() {
            return texture.getHeight();
        }

        @Override
        public void dispose() {
            texture.dispose();
        }
    }

    /**
     * Erzeugt einen Streamer mit eigener GPU-Anbindung.
     *
     * @param sink            GPU-Anbindung
     * @param workerThreads   Anzahl Dekodier-Threads ({@code >= 1})
     * @param vramBudgetBytes VRAM-Budget in Bytes ({@code > 0})
     * @param maxEdge         größte Kantenlänge dekodierter Bilder in Pixeln ({@code >= 1})
     */
    public AsyncImageStreamer(TextureSink sink, int workerThreads, long vramBudgetBytes, int maxEdge) {
        if (workerThreads < 1 || vramBudgetBytes <= 0 || maxEdge < 1) {
            throw new IllegalArgumentException("Ungültige Streamer-Parameter");
        }
        this.sink = Objects.requireNonNull(sink, "sink");
        this.vramBudgetBytes = vramBudgetBytes;
        this.maxEdge = maxEdge;
        AtomicInteger counter = new AtomicInteger();
        // LIFO: zuletzt angeforderte (= aktuell sichtbare) Bilder werden zuerst dekodiert.
        LinkedBlockingDeque<Runnable> lifo = new LinkedBlockingDeque<>() {
            @Override
            public boolean offer(Runnable task) {
                return offerFirst(task);
            }
        };
        this.workers = new ThreadPoolExecutor(workerThreads, workerThreads, 0L, TimeUnit.MILLISECONDS, lifo,
                runnable -> {
                    Thread thread = new Thread(runnable, "async-image-" + counter.incrementAndGet());
                    thread.setDaemon(true);
                    return thread;
                });
    }

    /**
     * Liefert das VRAM-Budget.
     *
     * @return Budget in Bytes
     */
    public long vramBudgetBytes() {
        return vramBudgetBytes;
    }

    /**
     * Liefert die aktuell belegten (oder reservierten) Texturbytes.
     *
     * @return Bytes
     */
    public long usedBytes() {
        synchronized (lock) {
            return usedBytes;
        }
    }

    /**
     * Liefert den höchsten je belegten Wert.
     *
     * @return Spitzenbelegung in Bytes
     */
    public long peakUsedBytes() {
        synchronized (lock) {
            return peakUsedBytes;
        }
    }

    /**
     * Liefert die Anzahl verdrängter Texturen.
     *
     * @return Anzahl
     */
    public long evictionCount() {
        return evictions;
    }

    /**
     * Liefert die Anzahl abgebrochener Anforderungen (aus dem Sichtbereich gescrollt, bevor sie fertig waren).
     *
     * @return Anzahl
     */
    public long cancelledCount() {
        return cancelledRequests;
    }

    /**
     * Liefert die Anzahl derzeit geladener oder ladender Bilder.
     *
     * @return Anzahl Einträge
     */
    public int entryCount() {
        synchronized (lock) {
            return entries.size();
        }
    }

    /**
     * Markiert ein Bild als in diesem Frame benutzt und stößt bei Bedarf das Laden an (Render-Thread).
     *
     * @param key    Bildschlüssel (Cache-Schlüssel)
     * @param source Quelle der kodierten Bytes
     * @return Eintrag mit aktuellem Zustand
     */
    public Entry acquire(String key, ImageSource source) {
        Objects.requireNonNull(key, "key");
        Entry entry;
        boolean created = false;
        synchronized (lock) {
            entry = entries.get(key);
            if (entry == null) {
                entry = new Entry(key, Objects.requireNonNull(source, "source"), frame);
                entries.put(key, entry);
                created = true;
            }
            entry.lastUsedFrame = frame;
        }
        if (created && !closed) {
            Entry task = entry;
            workers.execute(() -> decode(task));
        }
        return entry;
    }

    /**
     * Liefert (und erzeugt bei Bedarf) die winzige Platzhalter-Textur zu einem BlurHash (Render-Thread).
     *
     * @param blurHash BlurHash
     * @return Platzhalter oder {@code null} bei ungültigem Hash
     */
    public GpuImage placeholder(String blurHash) {
        if (!BlurHash.isValid(blurHash)) {
            return null;
        }
        GpuImage cached = placeholders.get(blurHash);
        if (cached == null) {
            cached = sink.uploadNow("blurhash", PLACEHOLDER_EDGE, PLACEHOLDER_EDGE,
                    BlurHash.decode(blurHash, PLACEHOLDER_EDGE, PLACEHOLDER_EDGE));
            placeholders.put(blurHash, cached);
            if (placeholders.size() > MAX_PLACEHOLDERS) {
                Iterator<Map.Entry<String, GpuImage>> it = placeholders.entrySet().iterator();
                it.next().getValue().dispose();
                it.remove();
            }
        }
        return cached;
    }

    private static final int PLACEHOLDER_EDGE = 16;
    private static final int MAX_PLACEHOLDERS = 1024;

    /**
     * Beginnt einen Frame (Render-Thread): führt Uploads im Zeitbudget aus, verdrängt am längsten unbenutzte
     * Texturen, gibt wartenden Bildern Platz und bricht verwaiste Anforderungen ab.
     */
    public void beginFrame() {
        sink.processFrame();
        List<Entry> toUpload = new ArrayList<>();
        synchronized (lock) {
            frame++;
            cancelStale();
            if (!blocked.isEmpty()) {
                admitBlocked(toUpload);
            }
        }
        for (Entry entry : toUpload) {
            workers.execute(() -> upload(entry));
        }
    }

    private void cancelStale() {
        Iterator<Entry> it = entries.values().iterator();
        while (it.hasNext()) {
            Entry e = it.next();
            if (e.state == State.LOADING && e.lastUsedFrame < frame - 2) {
                e.cancelled = true;
                it.remove();
                if (blocked.remove(e)) {
                    e.decoded = null;
                }
                cancelledRequests++;
            }
        }
    }

    private void admitBlocked(List<Entry> toUpload) {
        // Neueste Anforderung zuerst: sie ist am wahrscheinlichsten noch sichtbar.
        blocked.sort((a, b) -> Long.compare(b.lastUsedFrame, a.lastUsedFrame));
        for (Iterator<Entry> it = blocked.iterator(); it.hasNext();) {
            Entry e = it.next();
            long bytes = (long) e.decodedWidth * e.decodedHeight * 4L;
            while (usedBytes + bytes > vramBudgetBytes && evictOne()) {
                // verdrängen, bis das Bild passt oder nichts mehr verdrängbar ist
            }
            if (usedBytes + bytes > vramBudgetBytes) {
                break;
            }
            usedBytes += bytes;
            peakUsedBytes = Math.max(peakUsedBytes, usedBytes);
            it.remove();
            toUpload.add(e);
        }
    }

    /** Verdrängt die am längsten unbenutzte, nicht angeheftete Textur; {@code false}, wenn keine verdrängbar ist. */
    private boolean evictOne() {
        for (Iterator<Entry> it = entries.values().iterator(); it.hasNext();) {
            Entry e = it.next();
            if (e.state == State.READY && e.lastUsedFrame < frame - 1) {
                it.remove();
                GpuImage image = e.image;
                e.image = null;
                if (image != null) {
                    usedBytes -= (long) image.width() * image.height() * 4L;
                    image.dispose();
                }
                evictions++;
                return true;
            }
        }
        return false;
    }

    // ---- Worker ------------------------------------------------------------------------------------------------

    private void decode(Entry entry) {
        if (entry.cancelled || closed) {
            return;
        }
        ByteBuffer raw = null;
        ByteBuffer pixels = null;
        try {
            byte[] encoded = entry.source.load();
            raw = MemoryUtil.memAlloc(encoded.length);
            raw.put(encoded).flip();
            try (MemoryStack stack = MemoryStack.stackPush()) {
                IntBuffer w = stack.mallocInt(1);
                IntBuffer h = stack.mallocInt(1);
                IntBuffer c = stack.mallocInt(1);
                pixels = STBImage.stbi_load_from_memory(raw, w, h, c, STBImage.STBI_rgb_alpha);
                if (pixels == null) {
                    throw new IOException("STB konnte '" + entry.key + "' nicht dekodieren");
                }
                if (entry.cancelled) {
                    return;
                }
                int sw = w.get(0);
                int sh = h.get(0);
                int scale = Math.max(1, (Math.max(sw, sh) + maxEdge - 1) / maxEdge);
                int dw = Math.max(1, sw / scale);
                int dh = Math.max(1, sh / scale);
                entry.decoded = boxDownscale(pixels, sw, sh, dw, dh);
                entry.decodedWidth = dw;
                entry.decodedHeight = dh;
            }
        } catch (IOException | RuntimeException ex) {
            entry.state = State.FAILED;
            return;
        } finally {
            if (pixels != null) {
                STBImage.stbi_image_free(pixels);
            }
            if (raw != null) {
                MemoryUtil.memFree(raw);
            }
        }
        long bytes = (long) entry.decodedWidth * entry.decodedHeight * 4L;
        boolean fits;
        synchronized (lock) {
            if (entry.cancelled) {
                entry.decoded = null;
                return;
            }
            fits = bytes <= vramBudgetBytes && usedBytes + bytes <= vramBudgetBytes;
            if (fits) {
                usedBytes += bytes;
                peakUsedBytes = Math.max(peakUsedBytes, usedBytes);
            } else if (bytes <= vramBudgetBytes) {
                blocked.add(entry);
            } else {
                entry.decoded = null;
                entry.state = State.FAILED;
            }
        }
        if (fits) {
            upload(entry);
        }
    }

    private void upload(Entry entry) {
        byte[] rgba = entry.decoded;
        entry.decoded = null;
        long bytes = (long) entry.decodedWidth * entry.decodedHeight * 4L;
        if (rgba == null || entry.cancelled) {
            release(bytes);
            return;
        }
        sink.upload(entry.key, entry.decodedWidth, entry.decodedHeight, rgba).whenComplete((image, error) -> {
            synchronized (lock) {
                if (error != null || image == null || entry.cancelled || closed) {
                    usedBytes -= bytes;
                    entry.state = error != null ? State.FAILED : entry.state;
                    if (image != null) {
                        image.dispose();
                    }
                    return;
                }
                entry.image = image;
                entry.state = State.READY;
            }
        });
    }

    private void release(long bytes) {
        synchronized (lock) {
            usedBytes -= bytes;
        }
    }

    /** Flächenmittelwert über ganzzahlige Blöcke; Reihenfolge RGBA, Alpha gerade (nicht vormultipliziert). */
    static byte[] boxDownscale(ByteBuffer src, int sw, int sh, int dw, int dh) {
        byte[] out = new byte[dw * dh * 4];
        for (int y = 0; y < dh; y++) {
            int y0 = (int) ((long) y * sh / dh);
            int y1 = Math.max(y0 + 1, (int) ((long) (y + 1) * sh / dh));
            for (int x = 0; x < dw; x++) {
                int x0 = (int) ((long) x * sw / dw);
                int x1 = Math.max(x0 + 1, (int) ((long) (x + 1) * sw / dw));
                long r = 0;
                long g = 0;
                long b = 0;
                long a = 0;
                int n = 0;
                for (int sy = y0; sy < y1; sy++) {
                    for (int sx = x0; sx < x1; sx++) {
                        int o = (sy * sw + sx) * 4;
                        r += src.get(o) & 255;
                        g += src.get(o + 1) & 255;
                        b += src.get(o + 2) & 255;
                        a += src.get(o + 3) & 255;
                        n++;
                    }
                }
                int d = (y * dw + x) * 4;
                out[d] = (byte) (r / n);
                out[d + 1] = (byte) (g / n);
                out[d + 2] = (byte) (b / n);
                out[d + 3] = (byte) (a / n);
            }
        }
        return out;
    }

    /** Gibt alle Texturen frei und beendet die Worker (Render-Thread). */
    @Override
    public void close() {
        closed = true;
        workers.shutdownNow();
        synchronized (lock) {
            for (Entry e : entries.values()) {
                e.cancelled = true;
                if (e.image != null) {
                    e.image.dispose();
                    e.image = null;
                }
            }
            entries.clear();
            blocked.clear();
            usedBytes = 0;
        }
        placeholders.values().forEach(GpuImage::dispose);
        placeholders.clear();
    }
}
