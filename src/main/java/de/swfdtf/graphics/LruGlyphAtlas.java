package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Dynamischer Glyphen-Atlas mit Guillotine-Packing und LRU-Eviction (#1560).
 *
 * <p>Glyphen werden on-the-fly in freie Rechtecke einer Seite gepackt. Ist kein Platz mehr und das
 * Seitenlimit erreicht, wird die am längsten nicht benutzte Seite geleert und wiederverwendet. Der
 * Speicherbedarf bleibt damit fest durch {@code pageCount * pageSize²} Bytes begrenzt (ein Byte je
 * Pixel, Einkanal-Glyphen). Reine CPU-Verwaltung; der Textur-Upload auf die GPU liegt beim Aufrufer.</p>
 */
public final class LruGlyphAtlas {

    /** Standard-Seitenkantenlänge in Pixeln. */
    public static final int DEFAULT_PAGE_SIZE = 1024;

    /** Standard-Speicherbudget für alle Seiten (16 MB). */
    public static final long DEFAULT_BYTE_BUDGET = 16L * 1024L * 1024L;

    /**
     * Platzierung einer Glyphe in einer Seite.
     *
     * @param page   Index der Seite
     * @param x      linke Kante in der Seite
     * @param y      obere Kante in der Seite
     * @param width  Breite der Glyphe
     * @param height Höhe der Glyphe
     */
    public record Placement(int page, int x, int y, int width, int height) {
    }

    /** Freies Rechteck innerhalb einer Seite. */
    private record Free(int x, int y, int w, int h) {
    }

    /** Eine Atlas-Seite mit freien Rechtecken und Zeitstempel der letzten Benutzung. */
    private static final class Page {
        private final List<Free> free = new ArrayList<>();
        private long lastUsed;

        Page(int size, long now) {
            free.add(new Free(0, 0, size, size));
            lastUsed = now;
        }
    }

    private final int pageSize;
    private final int maxPages;
    private final List<Page> pages = new ArrayList<>();
    private final LinkedHashMap<Integer, Placement> glyphs = new LinkedHashMap<>(16, 0.75f, true);
    private long clock;

    /**
     * Erzeugt einen Atlas mit dem angegebenen Seitenformat und Speicherbudget.
     *
     * @param pageSize   Kantenlänge einer Seite in Pixeln (mindestens 16)
     * @param byteBudget maximaler Speicher für alle Seiten in Bytes (mindestens eine Seite)
     * @throws IllegalArgumentException bei ungültigen Größen
     */
    public LruGlyphAtlas(int pageSize, long byteBudget) {
        if (pageSize < 16) {
            throw new IllegalArgumentException("pageSize muss mindestens 16 sein: " + pageSize);
        }
        long pageBytes = (long) pageSize * pageSize;
        if (byteBudget < pageBytes) {
            throw new IllegalArgumentException("byteBudget reicht nicht für eine Seite: " + byteBudget);
        }
        this.pageSize = pageSize;
        this.maxPages = (int) Math.min(Integer.MAX_VALUE, byteBudget / pageBytes);
    }

    /**
     * Liefert die Platzierung einer Glyphe und packt sie bei Bedarf neu. Wiederholte Anfragen
     * aktualisieren die LRU-Reihenfolge.
     *
     * @param codePoint Unicode-Codepoint der Glyphe
     * @param width     Breite der Glyphe in Pixeln (größer 0)
     * @param height    Höhe der Glyphe in Pixeln (größer 0)
     * @return Platzierung der Glyphe
     * @throws IllegalArgumentException wenn die Glyphe größer als eine Seite oder nicht positiv ist
     */
    public Placement request(int codePoint, int width, int height) {
        if (width <= 0 || height <= 0 || width > pageSize || height > pageSize) {
            throw new IllegalArgumentException("Glyphe passt nicht in eine Seite: " + width + "x" + height);
        }
        clock++;
        Placement existing = glyphs.get(codePoint);
        if (existing != null) {
            pages.get(existing.page()).lastUsed = clock;
            return existing;
        }
        Placement placed = place(width, height);
        if (placed == null) {
            evictLeastRecentlyUsedPage();
            placed = place(width, height);
        }
        glyphs.put(codePoint, placed);
        return placed;
    }

    /**
     * Prüft, ob eine Glyphe aktuell im Atlas liegt.
     *
     * @param codePoint Unicode-Codepoint
     * @return {@code true}, wenn die Glyphe platziert ist
     */
    public boolean contains(int codePoint) {
        return glyphs.containsKey(codePoint);
    }

    /**
     * Anzahl aktuell platzierter Glyphen.
     *
     * @return Glyphenanzahl
     */
    public int residentGlyphs() {
        return glyphs.size();
    }

    /**
     * Speicher aller bisher angelegten Seiten in Bytes; nie größer als das Budget.
     *
     * @return belegter Atlas-Speicher in Bytes
     */
    public long allocatedBytes() {
        return (long) pages.size() * pageSize * pageSize;
    }

    /**
     * Versucht, die Glyphe in eine bestehende oder neue Seite zu packen.
     *
     * @return Platzierung oder {@code null}, wenn kein Platz frei ist und keine Seite mehr angelegt werden darf
     */
    private Placement place(int width, int height) {
        for (int p = 0; p < pages.size(); p++) {
            Placement hit = packInto(p, width, height);
            if (hit != null) {
                return hit;
            }
        }
        if (pages.size() < maxPages) {
            pages.add(new Page(pageSize, clock));
            return packInto(pages.size() - 1, width, height);
        }
        return null;
    }

    /**
     * Packt eine Glyphe in die erste passende freie Fläche einer Seite (Guillotine-Schnitt).
     *
     * @return Platzierung oder {@code null}, wenn die Seite keinen passenden Platz hat
     */
    private Placement packInto(int pageIndex, int width, int height) {
        Page page = pages.get(pageIndex);
        for (int i = 0; i < page.free.size(); i++) {
            Free f = page.free.get(i);
            if (f.w() < width || f.h() < height) {
                continue;
            }
            page.free.remove(i);
            if (f.w() > width) {
                page.free.add(new Free(f.x() + width, f.y(), f.w() - width, height));
            }
            if (f.h() > height) {
                page.free.add(new Free(f.x(), f.y() + height, f.w(), f.h() - height));
            }
            page.lastUsed = clock;
            return new Placement(pageIndex, f.x(), f.y(), width, height);
        }
        return null;
    }

    /**
     * Leert die am längsten nicht benutzte Seite und entfernt alle dort liegenden Glyphen.
     */
    private void evictLeastRecentlyUsedPage() {
        int victim = 0;
        for (int p = 1; p < pages.size(); p++) {
            if (pages.get(p).lastUsed < pages.get(victim).lastUsed) {
                victim = p;
            }
        }
        Page reset = new Page(pageSize, clock);
        pages.set(victim, reset);
        Iterator<Map.Entry<Integer, Placement>> it = glyphs.entrySet().iterator();
        while (it.hasNext()) {
            if (it.next().getValue().page() == victim) {
                it.remove();
            }
        }
    }
}
