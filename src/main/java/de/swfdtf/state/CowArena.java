package de.swfdtf.state;

import java.lang.invoke.MethodHandles;
import java.lang.invoke.VarHandle;
import java.nio.ByteOrder;
import java.util.Arrays;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * Copy-on-Write-Arena für große Byte- und Float-Puffer des Spielzustands ({@code #2229}).
 *
 * <p>Ein {@link Buffer} besteht aus {@value #PAGE_SIZE}-Byte-Seiten mit atomarem Referenzzähler.
 * {@link Buffer#snapshot()} teilt alle Seiten (nur die Seitentabelle wird kopiert); der erste Schreibzugriff
 * auf eine geteilte Seite kopiert genau diese eine Seite. Fällt der Zähler einer Seite auf 0, wird sie
 * vergiftet und freigegeben; jeder spätere Zugriff wirft {@link UseAfterFreeException}. Die Freigabe alter
 * Versionen bei parallelen Lesern übernimmt der {@link EpochReclaimer} ({@code #2230}).</p>
 *
 * <p>Die Arena selbst ist threadsicher (Zähler); ein einzelner {@link Buffer} darf nur von einem Thread
 * beschrieben werden, aber von beliebig vielen gelesen werden, solange er nicht freigegeben ist.</p>
 */
public final class CowArena {

    /** Seitengröße in Byte. */
    public static final int PAGE_SIZE = 4096;

    private static final byte POISON = (byte) 0xDE;
    private static final VarHandle FLOAT_LE =
            MethodHandles.byteArrayViewVarHandle(float[].class, ByteOrder.LITTLE_ENDIAN);

    private final AtomicLong livePages = new AtomicLong();
    private final AtomicLong copiedBytes = new AtomicLong();
    private final AtomicLong pageCopies = new AtomicLong();

    /** Erzeugt eine leere Arena. */
    public CowArena() {
    }

    /**
     * Ausnahme bei Zugriff auf eine bereits freigegebene Seite oder einen freigegebenen Puffer.
     */
    public static final class UseAfterFreeException extends IllegalStateException {

        private static final long serialVersionUID = 1L;

        /**
         * Erzeugt die Ausnahme.
         *
         * @param message Beschreibung
         */
        public UseAfterFreeException(String message) {
            super(message);
        }
    }

    /**
     * Legt einen mit Nullen gefüllten Byte-Puffer an.
     *
     * @param byteLength Länge in Byte
     * @return neuer Puffer (Referenzzähler aller Seiten = 1)
     */
    public Buffer allocate(long byteLength) {
        if (byteLength < 0) {
            throw new IllegalArgumentException("Negative Pufferlänge: " + byteLength);
        }
        int count = (int) ((byteLength + PAGE_SIZE - 1) / PAGE_SIZE);
        Page[] pages = new Page[count];
        for (int i = 0; i < count; i++) {
            pages[i] = new Page(new byte[PAGE_SIZE]);
        }
        return new Buffer(pages, byteLength);
    }

    /**
     * Legt einen mit {@code 0.0f} gefüllten Float-Puffer an.
     *
     * @param floatCount Anzahl Floats
     * @return neuer Puffer
     */
    public Buffer allocateFloats(int floatCount) {
        return allocate((long) floatCount * Float.BYTES);
    }

    /**
     * Liefert die Anzahl lebender (nicht freigegebener) Seiten.
     *
     * @return lebende Seiten
     */
    public long livePages() {
        return livePages.get();
    }

    /**
     * Liefert die Summe aller durch Copy-on-Write kopierten Bytes.
     *
     * @return kopierte Bytes
     */
    public long copiedBytes() {
        return copiedBytes.get();
    }

    /**
     * Liefert die Anzahl Copy-on-Write-Seitenkopien.
     *
     * @return Seitenkopien
     */
    public long pageCopies() {
        return pageCopies.get();
    }

    /** Referenzgezählte Seite. */
    private final class Page {
        private volatile byte[] data;
        private final AtomicInteger refCount = new AtomicInteger(1);

        Page(byte[] data) {
            this.data = data;
            livePages.incrementAndGet();
        }

        byte[] data() {
            byte[] d = data;
            if (d == null) {
                throw new UseAfterFreeException("Zugriff auf freigegebene CoW-Seite");
            }
            return d;
        }

        void retain() {
            int c;
            do {
                c = refCount.get();
                if (c <= 0) {
                    throw new UseAfterFreeException("retain auf freigegebener CoW-Seite");
                }
            } while (!refCount.compareAndSet(c, c + 1));
        }

        void release() {
            int c = refCount.decrementAndGet();
            if (c == 0) {
                byte[] d = data;
                data = null;
                Arrays.fill(d, POISON);
                livePages.decrementAndGet();
            } else if (c < 0) {
                throw new UseAfterFreeException("Doppelte Freigabe einer CoW-Seite");
            }
        }
    }

    /**
     * Seitenbasierter Copy-on-Write-Puffer.
     */
    public final class Buffer {
        private final Page[] pages;
        private final long byteLength;
        private volatile boolean released;

        private Buffer(Page[] pages, long byteLength) {
            this.pages = pages;
            this.byteLength = byteLength;
        }

        /**
         * Liefert die Länge in Byte.
         *
         * @return Länge
         */
        public long byteLength() {
            return byteLength;
        }

        /**
         * Liefert die Anzahl Seiten.
         *
         * @return Seitenanzahl
         */
        public int pageCount() {
            return pages.length;
        }

        /**
         * Erzeugt einen Snapshot, der alle Seiten teilt (O(Seitenanzahl), keine Datenkopie).
         *
         * @return neuer Puffer mit geteilten Seiten
         * @throws UseAfterFreeException wenn dieser Puffer bereits freigegeben ist
         */
        public Buffer snapshot() {
            ensureAlive();
            Page[] copy = pages.clone();
            for (Page page : copy) {
                page.retain();
            }
            return new Buffer(copy, byteLength);
        }

        /**
         * Liest ein Byte.
         *
         * @param index Byte-Index
         * @return Wert
         */
        public byte getByte(long index) {
            checkIndex(index, 1);
            return pages[(int) (index / PAGE_SIZE)].data()[(int) (index % PAGE_SIZE)];
        }

        /**
         * Schreibt ein Byte (kopiert höchstens die betroffene Seite).
         *
         * @param index Byte-Index
         * @param value Wert
         */
        public void setByte(long index, byte value) {
            checkIndex(index, 1);
            writable((int) (index / PAGE_SIZE))[(int) (index % PAGE_SIZE)] = value;
        }

        /**
         * Liest einen Float (Little Endian).
         *
         * @param floatIndex Float-Index
         * @return Wert
         */
        public float getFloat(int floatIndex) {
            long index = (long) floatIndex * Float.BYTES;
            checkIndex(index, Float.BYTES);
            return (float) FLOAT_LE.get(pages[(int) (index / PAGE_SIZE)].data(), (int) (index % PAGE_SIZE));
        }

        /**
         * Schreibt einen Float (kopiert höchstens die betroffene Seite).
         *
         * @param floatIndex Float-Index
         * @param value      Wert
         */
        public void setFloat(int floatIndex, float value) {
            long index = (long) floatIndex * Float.BYTES;
            checkIndex(index, Float.BYTES);
            FLOAT_LE.set(writable((int) (index / PAGE_SIZE)), (int) (index % PAGE_SIZE), value);
        }

        /**
         * Zählt die Seiten, die dieser Puffer physisch mit einem anderen teilt.
         *
         * @param other anderer Puffer
         * @return Anzahl identischer Seiten
         */
        public int sharedPages(Buffer other) {
            int shared = 0;
            for (int i = 0; i < Math.min(pages.length, other.pages.length); i++) {
                if (pages[i] == other.pages[i]) {
                    shared++;
                }
            }
            return shared;
        }

        /**
         * Prüft, ob dieser Puffer noch gültig ist (nicht freigegeben, keine Seite vergiftet).
         *
         * @return {@code true}, solange alle Zugriffe gültig sind
         */
        public boolean isAlive() {
            if (released) {
                return false;
            }
            for (Page page : pages) {
                if (page.data == null) {
                    return false;
                }
            }
            return true;
        }

        /**
         * Gibt den Puffer frei (Referenzzähler aller Seiten −1).
         *
         * @throws UseAfterFreeException bei doppelter Freigabe
         */
        public void release() {
            synchronized (this) {
                if (released) {
                    throw new UseAfterFreeException("Puffer wurde bereits freigegeben");
                }
                released = true;
            }
            for (Page page : pages) {
                page.release();
            }
        }

        private byte[] writable(int pageIndex) {
            ensureAlive();
            Page page = pages[pageIndex];
            if (page.refCount.get() == 1) {
                return page.data();
            }
            Page copy = new Page(page.data().clone());
            pages[pageIndex] = copy;
            page.release();
            copiedBytes.addAndGet(PAGE_SIZE);
            pageCopies.incrementAndGet();
            return copy.data();
        }

        private void ensureAlive() {
            if (released) {
                throw new UseAfterFreeException("Puffer wurde bereits freigegeben");
            }
        }

        private void checkIndex(long index, int width) {
            ensureAlive();
            if (index < 0 || index + width > byteLength) {
                throw new IndexOutOfBoundsException("Index " + index + " außerhalb von " + byteLength);
            }
        }
    }
}
