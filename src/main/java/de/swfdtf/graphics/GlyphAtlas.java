package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.LongConsumer;

/**
 * LRU-Glyphenatlas mit festem Speicherbudget und Seiten-Defragmentierung ({@code #2647}).
 *
 * <p>Verwaltet quadratische Atlas-Seiten (Standard 2048×2048) im Format {@link Format#R8} (Raster-Coverage) oder
 * {@link Format#RGBA8} (MSDF/Farbe). Die Gesamtgröße aller allokierten Seiten bleibt <em>strikt</em> unter dem
 * Budget ({@code seiten × seitenbytes < budget}); ist das Budget erschöpft, werden die am längsten ungenutzten
 * Glyphen verdrängt (Least Recently Used). Platz wird per Shelf-Packing in Bändern vergeben; leere Bänder
 * verschmelzen vertikal. {@link #compact()} packt alle lebenden Glyphen höhensortiert neu und gibt leere Seiten
 * an den {@link PageStorage} zurück (Aufruf bei Szenenwechseln).</p>
 *
 * <p>Die Pixel liegen zusätzlich in einem CPU-Schatten ({@code byte[]} je Seite), damit die Kompaktierung ohne
 * zusätzlichen GPU-Speicher und ohne {@code glCopyImageSubData} (GL 4.3) auskommt. Die Klasse ist nicht
 * thread-sicher.</p>
 */
public final class GlyphAtlas implements AutoCloseable {

    /** Pixelformat einer Atlas-Seite. */
    public enum Format {
        /** Ein Byte je Pixel (Coverage / SDF). */
        R8(1),
        /** Vier Bytes je Pixel (MSDF, Farbglyphen). */
        RGBA8(4);

        private final int bytesPerPixel;

        Format(int bytesPerPixel) {
            this.bytesPerPixel = bytesPerPixel;
        }

        /**
         * Liefert die Bytes je Pixel.
         *
         * @return 1 oder 4
         */
        public int bytesPerPixel() {
            return bytesPerPixel;
        }
    }

    /** Austauschbarer Speicher der Atlas-Seiten (GPU-Texturen oder Zähler für Headless-Läufe). */
    public interface PageStorage {
        /**
         * Legt eine neue, leere Seite an.
         *
         * @param size   Kantenlänge in Pixeln
         * @param format Pixelformat
         * @return Seiten-Handle (z. B. GL-Textur-Name)
         */
        int allocatePage(int size, Format format);

        /**
         * Schreibt einen Pixelblock in eine Seite.
         *
         * @param page   Seiten-Handle
         * @param x      linke Kante
         * @param y      obere Kante
         * @param width  Breite
         * @param height Höhe
         * @param pixels Zeilenweise Pixeldaten ({@code width*height*bytesPerPixel} Bytes)
         */
        void upload(int page, int x, int y, int width, int height, byte[] pixels);

        /**
         * Gibt eine Seite frei.
         *
         * @param page Seiten-Handle
         */
        void freePage(int page);
    }

    /**
     * Position einer Glyphe im Atlas.
     *
     * @param page   Index der Seite (Handle des {@link PageStorage})
     * @param x      linke Kante in Pixeln
     * @param y      obere Kante in Pixeln
     * @param width  Breite
     * @param height Höhe
     */
    public record GlyphRegion(int page, int x, int y, int width, int height) {
    }

    /**
     * Ergebnis einer Kompaktierung.
     *
     * @param pagesBefore Seitenzahl vor der Kompaktierung
     * @param pagesAfter  Seitenzahl danach
     * @param glyphsMoved neu platzierte Glyphen
     * @param glyphsLost  Glyphen, die nicht mehr passten und verdrängt wurden
     * @param bytesFreed  an den Speicher zurückgegebene Bytes
     */
    public record CompactionResult(int pagesBefore, int pagesAfter, int glyphsMoved, int glyphsLost,
                                   long bytesFreed) {
    }

    /** Waagerechtes Band einer Seite; leer, wenn {@code live == 0}. */
    private static final class Shelf {
        private int y;
        private int height;
        private int live;
        private final List<int[]> freeSpans = new ArrayList<>();

        Shelf(int y, int height, int pageSize) {
            this.y = y;
            this.height = height;
            freeSpans.add(new int[] {0, pageSize});
        }

        void reset(int pageSize) {
            live = 0;
            freeSpans.clear();
            freeSpans.add(new int[] {0, pageSize});
        }

        int takeSpan(int width) {
            for (int[] span : freeSpans) {
                if (span[1] >= width) {
                    int x = span[0];
                    span[0] += width;
                    span[1] -= width;
                    if (span[1] == 0) {
                        freeSpans.remove(span);
                    }
                    return x;
                }
            }
            return -1;
        }

        boolean hasSpan(int width) {
            for (int[] span : freeSpans) {
                if (span[1] >= width) {
                    return true;
                }
            }
            return false;
        }

        void giveSpan(int x, int width) {
            freeSpans.add(new int[] {x, width});
            freeSpans.sort(Comparator.comparingInt(s -> s[0]));
            for (int i = 0; i + 1 < freeSpans.size(); ) {
                int[] a = freeSpans.get(i);
                int[] b = freeSpans.get(i + 1);
                if (a[0] + a[1] == b[0]) {
                    a[1] += b[1];
                    freeSpans.remove(i + 1);
                } else {
                    i++;
                }
            }
        }
    }

    private static final class Page {
        private final int handle;
        private final byte[] shadow;
        private final List<Shelf> shelves = new ArrayList<>();
        private int live;

        Page(int handle, int size, int bytesPerPixel) {
            this.handle = handle;
            this.shadow = new byte[size * size * bytesPerPixel];
            shelves.add(new Shelf(0, size, size));
        }
    }

    private static final class Entry {
        private Page page;
        private Shelf shelf;
        private int slotX;
        private int slotWidth;
        private GlyphRegion region;
    }

    private final PageStorage storage;
    private final Format format;
    private final int pageSize;
    private final long pageBytes;
    private final long budgetBytes;
    private final int maxPages;
    private final int padding;
    private final List<Page> pages = new ArrayList<>();
    private final LinkedHashMap<Long, Entry> entries = new LinkedHashMap<>(256, 0.75f, true);
    private final Map<Long, Entry> index = new HashMap<>();
    private LongConsumer evictionListener = key -> { };
    private long allocatedBytes;
    private long peakBytes;
    private long hits;
    private long misses;
    private long evictions;
    private long compactions;
    private int generation;

    /**
     * Erzeugt einen Atlas.
     *
     * @param storage     Seitenspeicher
     * @param format      Pixelformat aller Seiten
     * @param pageSize    Kantenlänge einer Seite (z. B. 2048)
     * @param budgetBytes Budget für alle Seiten zusammen; die Summe bleibt strikt darunter
     * @throws IllegalArgumentException wenn nicht einmal eine Seite strikt unter das Budget passt
     */
    public GlyphAtlas(PageStorage storage, Format format, int pageSize, long budgetBytes) {
        this.storage = Objects.requireNonNull(storage, "storage");
        this.format = Objects.requireNonNull(format, "format");
        if (pageSize < 16) {
            throw new IllegalArgumentException("pageSize < 16");
        }
        this.pageSize = pageSize;
        this.pageBytes = (long) pageSize * pageSize * format.bytesPerPixel();
        this.budgetBytes = budgetBytes;
        this.maxPages = (int) ((budgetBytes - 1) / pageBytes);
        this.padding = 1;
        if (maxPages < 1) {
            throw new IllegalArgumentException("Budget " + budgetBytes + " fasst keine Seite à " + pageBytes);
        }
    }

    /**
     * Liefert das Pixelformat der Seiten.
     *
     * @return Format
     */
    public Format format() {
        return format;
    }

    /**
     * Registriert einen Beobachter, der bei jeder Verdrängung den Schlüssel erhält.
     *
     * @param listener Beobachter
     */
    public void setEvictionListener(LongConsumer listener) {
        this.evictionListener = Objects.requireNonNull(listener, "listener");
    }

    /**
     * Fügt eine Glyphe ein oder ersetzt sie; verdrängt bei Bedarf die am längsten ungenutzten Glyphen.
     *
     * @param key    Glyphen-Schlüssel (frei wählbar, z. B. Font/Codepoint/Größe)
     * @param width  Breite in Pixeln
     * @param height Höhe in Pixeln
     * @param pixels zeilenweise Pixel ({@code width*height*bytesPerPixel} Bytes)
     * @return Atlas-Position
     * @throws IllegalArgumentException wenn die Glyphe größer als eine Seite ist oder die Pixelmenge nicht passt
     */
    public GlyphRegion put(long key, int width, int height, byte[] pixels) {
        int bpp = format.bytesPerPixel();
        if (width < 1 || height < 1 || width + 2 * padding > pageSize || height + 2 * padding > pageSize) {
            throw new IllegalArgumentException("Glyphengröße " + width + "x" + height + " passt nicht auf eine Seite");
        }
        if (pixels.length != width * height * bpp) {
            throw new IllegalArgumentException("Pixelmenge passt nicht zu " + width + "x" + height);
        }
        remove(key);
        misses++;
        int slotW = width + 2 * padding;
        int slotH = height + 2 * padding;
        Entry entry = allocate(slotW, slotH);
        while (entry == null) {
            if (!evictOldest()) {
                throw new IllegalStateException("Glyphe passt trotz leerem Atlas nicht");
            }
            entry = allocate(slotW, slotH);
        }
        entry.region = new GlyphRegion(entry.page.handle, entry.slotX + padding, entry.shelf.y + padding,
                width, height);
        write(entry.page, entry.region, pixels);
        entries.put(key, entry);
        index.put(key, entry);
        return entry.region;
    }

    /**
     * Sucht eine Glyphe und markiert sie als zuletzt benutzt.
     *
     * @param key Glyphen-Schlüssel
     * @return Position oder {@code null}, wenn nicht (mehr) vorhanden
     */
    public GlyphRegion get(long key) {
        Entry entry = entries.get(key);
        if (entry == null) {
            return null;
        }
        hits++;
        return entry.region;
    }

    /**
     * Prüft die Existenz einer Glyphe, ohne die LRU-Reihenfolge zu ändern.
     *
     * @param key Glyphen-Schlüssel
     * @return {@code true}, wenn vorhanden
     */
    public boolean contains(long key) {
        return index.containsKey(key);
    }

    /**
     * Liest die gespeicherten Pixel einer Glyphe (aus dem CPU-Schatten); ändert die LRU-Reihenfolge nicht.
     *
     * @param key Glyphen-Schlüssel
     * @return Pixelkopie oder {@code null}
     */
    public byte[] readPixels(long key) {
        Entry entry = index.get(key);
        if (entry == null) {
            return null;
        }
        return copyOut(entry.page, entry.region);
    }

    /**
     * Entfernt eine Glyphe und gibt ihren Platz frei.
     *
     * @param key Glyphen-Schlüssel
     * @return {@code true}, wenn sie vorhanden war
     */
    public boolean remove(long key) {
        Entry entry = entries.remove(key);
        if (entry == null) {
            return false;
        }
        index.remove(key);
        release(entry);
        return true;
    }

    /**
     * Packt alle lebenden Glyphen neu (höhensortiert, ohne Lücken) und gibt leere Seiten frei. Gedacht für
     * Szenenwechsel; die LRU-Reihenfolge bleibt erhalten. Nach dem Aufruf können sich {@link GlyphRegion}s
     * geändert haben ({@link #generation()} steigt).
     *
     * @return Kennzahlen der Kompaktierung
     */
    public CompactionResult compact() {
        int pagesBefore = pages.size();
        long bytesBefore = allocatedBytes;
        List<Map.Entry<Long, Entry>> order = new ArrayList<>(entries.entrySet());
        Map<Long, byte[]> snapshot = new LinkedHashMap<>();
        for (Map.Entry<Long, Entry> e : order) {
            snapshot.put(e.getKey(), copyOut(e.getValue().page, e.getValue().region));
        }
        for (Page page : pages) {
            page.shelves.clear();
            page.shelves.add(new Shelf(0, pageSize, pageSize));
            page.live = 0;
        }
        List<Map.Entry<Long, Entry>> sorted = new ArrayList<>(order);
        sorted.sort(Comparator.<Map.Entry<Long, Entry>>comparingInt(e -> -e.getValue().region.height())
                .thenComparingInt(e -> -e.getValue().region.width()));
        int moved = 0;
        int lost = 0;
        for (Map.Entry<Long, Entry> e : sorted) {
            Entry entry = e.getValue();
            GlyphRegion old = entry.region;
            Entry placed = allocateExisting(old.width() + 2 * padding, old.height() + 2 * padding);
            if (placed == null) {
                entries.remove(e.getKey());
                index.remove(e.getKey());
                evictions++;
                lost++;
                evictionListener.accept(e.getKey());
                continue;
            }
            entry.page = placed.page;
            entry.shelf = placed.shelf;
            entry.slotX = placed.slotX;
            entry.slotWidth = placed.slotWidth;
            entry.region = new GlyphRegion(placed.page.handle, placed.slotX + padding,
                    placed.shelf.y + padding, old.width(), old.height());
            write(entry.page, entry.region, snapshot.get(e.getKey()));
            moved++;
        }
        Iterator<Page> it = pages.iterator();
        while (it.hasNext()) {
            Page page = it.next();
            if (page.live == 0) {
                storage.freePage(page.handle);
                allocatedBytes -= pageBytes;
                it.remove();
            }
        }
        compactions++;
        generation++;
        return new CompactionResult(pagesBefore, pages.size(), moved, lost, bytesBefore - allocatedBytes);
    }

    // ------------------------------------------------------------------ Platzvergabe

    private Entry allocate(int slotW, int slotH) {
        Entry entry = allocateExisting(slotW, slotH);
        if (entry != null) {
            return entry;
        }
        if (pages.size() < maxPages) {
            Page page = new Page(storage.allocatePage(pageSize, format), pageSize, format.bytesPerPixel());
            pages.add(page);
            allocatedBytes += pageBytes;
            peakBytes = Math.max(peakBytes, allocatedBytes);
            return place(page, slotW, slotH);
        }
        return null;
    }

    private Entry allocateExisting(int slotW, int slotH) {
        for (Page page : pages) {
            Entry entry = place(page, slotW, slotH);
            if (entry != null) {
                return entry;
            }
        }
        return null;
    }

    private Entry place(Page page, int slotW, int slotH) {
        Shelf best = null;
        for (Shelf shelf : page.shelves) {
            if (shelf.live > 0 && shelf.height >= slotH && shelf.height <= slotH + slotH / 4 + 2
                    && shelf.hasSpan(slotW) && (best == null || shelf.height < best.height)) {
                best = shelf;
            }
        }
        if (best == null) {
            Shelf empty = null;
            for (Shelf shelf : page.shelves) {
                if (shelf.live == 0 && shelf.height >= slotH && (empty == null || shelf.height < empty.height)) {
                    empty = shelf;
                }
            }
            if (empty == null) {
                return null;
            }
            int index = page.shelves.indexOf(empty);
            int remainder = empty.height - slotH;
            if (remainder >= 4) {
                empty.height = slotH;
                page.shelves.add(index + 1, new Shelf(empty.y + slotH, remainder, pageSize));
            }
            best = empty;
        }
        int x = best.takeSpan(slotW);
        if (x < 0) {
            return null;
        }
        best.live++;
        page.live++;
        Entry entry = new Entry();
        entry.page = page;
        entry.shelf = best;
        entry.slotX = x;
        entry.slotWidth = slotW;
        return entry;
    }

    private void release(Entry entry) {
        Shelf shelf = entry.shelf;
        shelf.giveSpan(entry.slotX, entry.slotWidth);
        shelf.live--;
        entry.page.live--;
        if (shelf.live == 0) {
            shelf.reset(pageSize);
            mergeEmptyNeighbours(entry.page, shelf);
        }
    }

    private void mergeEmptyNeighbours(Page page, Shelf shelf) {
        List<Shelf> list = page.shelves;
        int index = list.indexOf(shelf);
        if (index + 1 < list.size() && list.get(index + 1).live == 0) {
            shelf.height += list.get(index + 1).height;
            list.remove(index + 1);
        }
        if (index > 0 && list.get(index - 1).live == 0) {
            Shelf prev = list.get(index - 1);
            prev.height += shelf.height;
            list.remove(index);
        }
    }

    private boolean evictOldest() {
        Iterator<Map.Entry<Long, Entry>> it = entries.entrySet().iterator();
        if (!it.hasNext()) {
            return false;
        }
        Map.Entry<Long, Entry> eldest = it.next();
        it.remove();
        index.remove(eldest.getKey());
        release(eldest.getValue());
        evictions++;
        evictionListener.accept(eldest.getKey());
        return true;
    }

    // ------------------------------------------------------------------ Pixel

    private void write(Page page, GlyphRegion region, byte[] pixels) {
        int bpp = format.bytesPerPixel();
        int rowBytes = region.width() * bpp;
        for (int row = 0; row < region.height(); row++) {
            System.arraycopy(pixels, row * rowBytes, page.shadow,
                    ((region.y() + row) * pageSize + region.x()) * bpp, rowBytes);
        }
        storage.upload(page.handle, region.x(), region.y(), region.width(), region.height(), pixels);
    }

    private byte[] copyOut(Page page, GlyphRegion region) {
        int bpp = format.bytesPerPixel();
        int rowBytes = region.width() * bpp;
        byte[] out = new byte[rowBytes * region.height()];
        for (int row = 0; row < region.height(); row++) {
            System.arraycopy(page.shadow, ((region.y() + row) * pageSize + region.x()) * bpp, out,
                    row * rowBytes, rowBytes);
        }
        return out;
    }

    // ------------------------------------------------------------------ Kennzahlen

    /**
     * Liefert die aktuell allokierten Seitenbytes (Summe aller Seiten).
     *
     * @return Bytes
     */
    public long allocatedBytes() {
        return allocatedBytes;
    }

    /**
     * Liefert den Höchststand der allokierten Seitenbytes seit Erzeugung.
     *
     * @return Bytes
     */
    public long peakAllocatedBytes() {
        return peakBytes;
    }

    /**
     * Liefert die Kantenlänge einer Seite in Pixeln.
     *
     * @return Pixel
     */
    public int pageSize() {
        return pageSize;
    }

    /**
     * Liefert das konfigurierte Budget.
     *
     * @return Bytes
     */
    public long budgetBytes() {
        return budgetBytes;
    }

    /**
     * Liefert die aktuelle Seitenzahl.
     *
     * @return Seiten
     */
    public int pageCount() {
        return pages.size();
    }

    /**
     * Liefert die maximal erlaubte Seitenzahl (strikt unter dem Budget).
     *
     * @return Seiten
     */
    public int maxPages() {
        return maxPages;
    }

    /**
     * Liefert die Zahl gespeicherter Glyphen.
     *
     * @return Glyphen
     */
    public int glyphCount() {
        return entries.size();
    }

    /**
     * Liefert die Zahl der Treffer von {@link #get(long)}.
     *
     * @return Treffer
     */
    public long hits() {
        return hits;
    }

    /**
     * Liefert die Zahl der Einfügungen ({@link #put}).
     *
     * @return Einfügungen
     */
    public long misses() {
        return misses;
    }

    /**
     * Liefert die Zahl verdrängter Glyphen.
     *
     * @return Verdrängungen
     */
    public long evictions() {
        return evictions;
    }

    /**
     * Liefert die Zahl der Kompaktierungen.
     *
     * @return Kompaktierungen
     */
    public long compactions() {
        return compactions;
    }

    /**
     * Liefert den Layout-Zähler; er steigt, wenn {@link #compact()} Regionen verschoben hat.
     *
     * @return Generation
     */
    public int generation() {
        return generation;
    }

    /**
     * Liefert den Anteil belegter Fläche an der Gesamtfläche der Seiten (0..1).
     *
     * @return Belegungsgrad
     */
    public double occupancy() {
        if (pages.isEmpty()) {
            return 0.0;
        }
        long used = 0;
        for (Entry e : entries.values()) {
            used += (long) e.slotWidth * (e.region.height() + 2 * padding);
        }
        return (double) used / ((double) pages.size() * pageSize * pageSize);
    }

    @Override
    public void close() {
        for (Page page : pages) {
            storage.freePage(page.handle);
        }
        pages.clear();
        entries.clear();
        index.clear();
        allocatedBytes = 0;
    }
}
