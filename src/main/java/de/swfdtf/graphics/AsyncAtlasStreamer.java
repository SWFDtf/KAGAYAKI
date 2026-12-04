package de.swfdtf.graphics;

import org.lwjgl.opengl.GL11;
import org.lwjgl.opengl.GL15;
import org.lwjgl.opengl.GL21;
import org.lwjgl.opengl.GL30;
import org.lwjgl.opengl.GL32;

import java.nio.ByteBuffer;
import java.util.ArrayDeque;
import java.util.Objects;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;
import java.util.concurrent.TimeUnit;

/**
 * Asynchrones Streaming gekachelter Atlas-Pages über einen Ring aus Pixel Buffer Objects mit Fence-Synchronisation
 * ({@code #1428}).
 *
 * <p>Erzeuger-Threads liefern Kacheln per {@link #offer(Tile, long, TimeUnit)} (begrenzte Warteschlange mit
 * Gegendruck). Der Render-Thread ruft einmal je Frame {@link #pump(int)} auf: Fertige Ring-Segmente werden per
 * nicht blockierender Fence-Abfrage ({@code glClientWaitSync} mit Timeout 0) freigegeben, danach werden bis zu
 * {@code maxTiles} Kacheln in ein freies, unsynchronisiert abgebildetes PBO kopiert, per
 * {@code glTexSubImage2D} (Quelle: PBO-Offset, Treiber-DMA) in die Atlas-Textur übertragen und mit
 * {@code glFenceSync} markiert. Der Render-Thread wartet nie auf die GPU; ein Segment wird erst wiederverwendet,
 * wenn seine Fence signalisiert ist.</p>
 *
 * <p>Die Atlas-Texturen ({@code GL_TEXTURE_2D}, {@code RGBA8}) muss der Aufrufer anlegen und vor dem Streaming
 * einmal beschreiben (der Treiber bindet den Speicher einer mit {@code null} angelegten Page erst beim ersten
 * Schreiben; diese Kosten fielen sonst in einen Stream-Frame). Das Fence-Flushen übernimmt der reguläre
 * Frame-Abschluss ({@code glFlush}/Swap). Der Streamer verändert nur
 * die Bindung von {@code GL_PIXEL_UNPACK_BUFFER} (wird auf 0 zurückgesetzt) und {@code GL_TEXTURE_2D} der aktiven
 * Textureinheit (wird wiederhergestellt). Alle Methoden außer {@link #offer} gehören dem Render-Thread.</p>
 */
public final class AsyncAtlasStreamer implements AutoCloseable {

    /** Bytes je Pixel ({@code RGBA8}). */
    public static final int BYTES_PER_PIXEL = 4;

    /**
     * Eine zu übertragende Kachel.
     *
     * @param textureId GL-Textur der Atlas-Page
     * @param x linke Kante in Pixeln
     * @param y untere Kante in Pixeln
     * @param width Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param rgba {@code width * height * 4} Bytes ab {@code position()}; wird beim Pumpen kopiert
     */
    public record Tile(int textureId, int x, int y, int width, int height, ByteBuffer rgba) {

        /**
         * Prüft die Größe des Puffers.
         *
         * @throws IllegalArgumentException wenn der Puffer zu klein ist
         */
        public Tile {
            Objects.requireNonNull(rgba, "rgba");
            if (width <= 0 || height <= 0 || rgba.remaining() < width * height * BYTES_PER_PIXEL) {
                throw new IllegalArgumentException("Kachelpuffer zu klein");
            }
        }

        long bytes() {
            return (long) width * height * BYTES_PER_PIXEL;
        }
    }

    /** GL-SPI des Streamers; die Implementierung {@link GlBackend} ruft OpenGL, Tests setzen ein Double ein. */
    public interface Backend extends AutoCloseable {

        /**
         * Bildet ein Ring-Segment schreibend ab.
         *
         * @param slot Segmentindex
         * @return beschreibbarer Puffer der Segmentgröße
         */
        ByteBuffer map(int slot);

        /**
         * Hebt die Abbildung des Segments auf.
         *
         * @param slot Segmentindex
         */
        void unmap(int slot);

        /**
         * Überträgt eine Kachel aus dem Segment in die Textur (asynchron).
         *
         * @param slot Segmentindex
         * @param tile Zielkachel
         * @param byteOffset Offset der Kachel im Segment
         */
        void upload(int slot, Tile tile, int byteOffset);

        /**
         * Setzt eine Fence hinter alle bisherigen Befehle des Segments.
         *
         * @param slot Segmentindex
         */
        void fence(int slot);

        /**
         * Fragt die Fence des Segments ohne Blockieren ab.
         *
         * @param slot Segmentindex
         * @return {@code true}, wenn die GPU alle Übertragungen des Segments abgeschlossen hat
         */
        boolean isSignaled(int slot);

        /** Gibt alle GL-Objekte frei. */
        @Override
        void close();
    }

    private final Backend backend;
    private final int slotCount;
    private final int slotBytes;
    private final BlockingQueue<Tile> queue;
    private final ArrayDeque<Integer> freeSlots = new ArrayDeque<>();
    private final ArrayDeque<Integer> inFlight = new ArrayDeque<>();
    private final int[] slotTiles;
    private long uploadedTiles;
    private long uploadedBytes;
    private long completedTiles;
    private long fenceStalls;

    /**
     * Erzeugt einen Streamer.
     *
     * @param backend GL-Backend
     * @param slotCount Anzahl Ring-Segmente (mindestens 2)
     * @param slotBytes Segmentgröße in Bytes (muss mindestens eine Kachel fassen)
     * @param queueCapacity Kapazität der Erzeuger-Warteschlange (mindestens 1)
     * @throws IllegalArgumentException bei ungültigen Größen
     */
    public AsyncAtlasStreamer(Backend backend, int slotCount, int slotBytes, int queueCapacity) {
        if (slotCount < 2 || slotBytes <= 0 || queueCapacity < 1) {
            throw new IllegalArgumentException("slotCount >= 2, slotBytes > 0 und queueCapacity >= 1 erforderlich");
        }
        this.backend = Objects.requireNonNull(backend, "backend");
        this.slotCount = slotCount;
        this.slotBytes = slotBytes;
        this.queue = new ArrayBlockingQueue<>(queueCapacity);
        this.slotTiles = new int[slotCount];
        for (int i = 0; i < slotCount; i++) {
            freeSlots.add(i);
        }
    }

    /**
     * Reiht eine Kachel ein (threadsicher, blockiert bei voller Warteschlange bis zum Timeout).
     *
     * @param tile Kachel
     * @param timeout Wartezeit
     * @param unit Einheit der Wartezeit
     * @return {@code false}, wenn die Warteschlange voll blieb
     * @throws InterruptedException wenn der Thread unterbrochen wird
     * @throws IllegalArgumentException wenn die Kachel größer als ein Ring-Segment ist
     */
    public boolean offer(Tile tile, long timeout, TimeUnit unit) throws InterruptedException {
        if (tile.bytes() > slotBytes) {
            throw new IllegalArgumentException("Kachel größer als Ring-Segment");
        }
        return queue.offer(tile, timeout, unit);
    }

    /**
     * Gibt abgeschlossene Segmente frei und überträgt bis zu {@code maxTiles} wartende Kacheln. Blockiert nie auf
     * die GPU. Muss auf dem Render-Thread mit aktivem GL-Kontext laufen.
     *
     * @param maxTiles Obergrenze der in diesem Aufruf eingereihten Kacheln (Frame-Budget)
     * @return Anzahl der eingereihten Kacheln
     */
    public int pump(int maxTiles) {
        retire();
        int submitted = 0;
        while (submitted < maxTiles && !queue.isEmpty()) {
            if (freeSlots.isEmpty()) {
                fenceStalls++;
                break;
            }
            int slot = freeSlots.poll();
            ByteBuffer mapped = backend.map(slot);
            int offset = 0;
            int count = 0;
            Tile[] batch = new Tile[maxTiles - submitted];
            while (count < batch.length) {
                Tile next = queue.peek();
                if (next == null || offset + next.bytes() > slotBytes) {
                    break;
                }
                queue.poll();
                ByteBuffer dst = mapped.duplicate().position(offset).limit(offset + (int) next.bytes());
                dst.put(next.rgba().duplicate().limit(next.rgba().position() + (int) next.bytes()));
                batch[count++] = next;
                offset += (int) next.bytes();
            }
            backend.unmap(slot);
            int at = 0;
            for (int i = 0; i < count; i++) {
                backend.upload(slot, batch[i], at);
                at += (int) batch[i].bytes();
                uploadedBytes += batch[i].bytes();
            }
            if (count == 0) {
                freeSlots.addFirst(slot);
                break;
            }
            backend.fence(slot);
            slotTiles[slot] = count;
            inFlight.add(slot);
            uploadedTiles += count;
            submitted += count;
        }
        return submitted;
    }

    private void retire() {
        while (!inFlight.isEmpty() && backend.isSignaled(inFlight.peek())) {
            int slot = inFlight.poll();
            completedTiles += slotTiles[slot];
            slotTiles[slot] = 0;
            freeSlots.add(slot);
        }
    }

    /**
     * Liefert, ob nichts mehr wartet und keine Übertragung in Flug ist.
     *
     * @return {@code true}, wenn Warteschlange leer und alle Fences signalisiert sind
     */
    public boolean isIdle() {
        retire();
        return queue.isEmpty() && inFlight.isEmpty();
    }

    /**
     * Liefert die Zahl der eingereihten Kacheln.
     *
     * @return Kachelzähler
     */
    public long uploadedTiles() {
        return uploadedTiles;
    }

    /**
     * Liefert die Zahl der eingereihten Bytes.
     *
     * @return Byte-Zähler
     */
    public long uploadedBytes() {
        return uploadedBytes;
    }

    /**
     * Liefert die Zahl der von der GPU bestätigten Kacheln.
     *
     * @return Zähler abgeschlossener Kacheln
     */
    public long completedTiles() {
        return completedTiles;
    }

    /**
     * Liefert, wie oft {@link #pump(int)} wegen fehlender freier Segmente Arbeit zurückstellen musste.
     *
     * @return Zahl der Rückstellungen (kein Blockieren, nur Verschieben auf den nächsten Frame)
     */
    public long deferrals() {
        return fenceStalls;
    }

    /**
     * Liefert die Zahl der Ring-Segmente.
     *
     * @return Segmentanzahl
     */
    public int slotCount() {
        return slotCount;
    }

    @Override
    public void close() {
        backend.close();
    }

    /** OpenGL-3.2+-Backend: je Segment ein PBO ({@code GL_PIXEL_UNPACK_BUFFER}) und eine {@code GLsync}-Fence. */
    public static final class GlBackend implements Backend {

        private final int[] pbos;
        private final long[] fences;
        private final int slotBytes;

        /**
         * Legt die PBOs an (aktiver GL-Kontext erforderlich).
         *
         * @param slotCount Anzahl Segmente
         * @param slotBytes Größe je Segment in Bytes
         */
        public GlBackend(int slotCount, int slotBytes) {
            this.slotBytes = slotBytes;
            this.pbos = new int[slotCount];
            this.fences = new long[slotCount];
            for (int i = 0; i < slotCount; i++) {
                pbos[i] = GL15.glGenBuffers();
                GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, pbos[i]);
                GL15.glBufferData(GL21.GL_PIXEL_UNPACK_BUFFER, slotBytes, GL15.GL_STREAM_DRAW);
            }
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
        }

        @Override
        public ByteBuffer map(int slot) {
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, pbos[slot]);
            ByteBuffer mapped = GL30.glMapBufferRange(GL21.GL_PIXEL_UNPACK_BUFFER, 0, slotBytes,
                    GL30.GL_MAP_WRITE_BIT | GL30.GL_MAP_UNSYNCHRONIZED_BIT);
            if (mapped == null) {
                GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
                throw new IllegalStateException("glMapBufferRange fehlgeschlagen");
            }
            return mapped;
        }

        @Override
        public void unmap(int slot) {
            GL15.glUnmapBuffer(GL21.GL_PIXEL_UNPACK_BUFFER);
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
        }

        @Override
        public void upload(int slot, Tile tile, int byteOffset) {
            int previous = GL11.glGetInteger(GL11.GL_TEXTURE_BINDING_2D);
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, pbos[slot]);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, tile.textureId());
            GL11.glPixelStorei(GL11.GL_UNPACK_ALIGNMENT, 4);
            GL11.glTexSubImage2D(GL11.GL_TEXTURE_2D, 0, tile.x(), tile.y(), tile.width(), tile.height(),
                    GL11.GL_RGBA, GL11.GL_UNSIGNED_BYTE, byteOffset);
            GL15.glBindBuffer(GL21.GL_PIXEL_UNPACK_BUFFER, 0);
            GL11.glBindTexture(GL11.GL_TEXTURE_2D, previous);
        }

        @Override
        public void fence(int slot) {
            fences[slot] = GL32.glFenceSync(GL32.GL_SYNC_GPU_COMMANDS_COMPLETE, 0);
        }

        @Override
        public boolean isSignaled(int slot) {
            long f = fences[slot];
            if (f == 0L) {
                return true;
            }
            int r = GL32.glClientWaitSync(f, 0, 0L);
            if (r == GL32.GL_ALREADY_SIGNALED || r == GL32.GL_CONDITION_SATISFIED) {
                GL32.glDeleteSync(f);
                fences[slot] = 0L;
                return true;
            }
            return false;
        }

        @Override
        public void close() {
            for (int i = 0; i < pbos.length; i++) {
                if (fences[i] != 0L) {
                    GL32.glDeleteSync(fences[i]);
                    fences[i] = 0L;
                }
                GL15.glDeleteBuffers(pbos[i]);
            }
        }
    }
}
