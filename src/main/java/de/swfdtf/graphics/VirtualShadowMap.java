package de.swfdtf.graphics;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/**
 * Virtual-Shadow-Map-Clipmap ({@code #1716}): je Stufe eine virtuelle 16k×16k-Karte aus Seiten; nur Seiten, die
 * sichtbare Bildschirmpixel brauchen, belegen einen Platz im physischen Pool.
 *
 * <p>Die Stufe wird abgerundet gewählt, der Schatten-Texel ist dadurch nie größer als der Pixel-Fußabdruck
 * (Stufe 0 begrenzt nach unten: dort gilt {@code Texel = baseTexel}). Koordinaten sind Positionen in der
 * Lichtebene relativ zum Clipmap-Zentrum (Kamera). Ein voller Pool wird gemeldet und nie durch heimliches
 * Vergröbern kaschiert. Das Rendern der Seiten selbst ist Sache des Schatten-Passes.</p>
 */
public final class VirtualShadowMap {

    /** Virtuelle Auflösung je Stufe in Texeln. */
    public static final int VIRTUAL_SIZE = 16_384;
    /** Kantenlänge einer Seite in Texeln. */
    public static final int PAGE_SIZE = 128;

    /**
     * Adresse einer virtuellen Seite.
     *
     * @param level Clipmap-Stufe
     * @param x     Seiten-Index X
     * @param y     Seiten-Index Y
     */
    public record Page(int level, int x, int y) {
    }

    private final double baseTexel;
    private final int levels;
    private final int poolPages;
    private final Set<Page> requested = new LinkedHashSet<>();
    private final Map<Page, Integer> resident = new HashMap<>();

    /**
     * Erzeugt die Clipmap.
     *
     * @param baseTexel Welt-Texelgröße der feinsten Stufe
     * @param levels    Anzahl Stufen
     * @param poolPages physische Seiten
     */
    public VirtualShadowMap(double baseTexel, int levels, int poolPages) {
        if (!(baseTexel > 0) || levels <= 0 || poolPages <= 0) {
            throw new IllegalArgumentException("Parameter müssen positiv sein");
        }
        this.baseTexel = baseTexel;
        this.levels = levels;
        this.poolPages = poolPages;
    }

    /**
     * Weltgröße eines Bildschirmpixels in gegebener Entfernung.
     *
     * @param distance      Entfernung
     * @param verticalFovRad vertikaler Öffnungswinkel
     * @param screenHeight  Bildschirmhöhe in Pixeln
     * @return Fußabdruck
     */
    public static double pixelFootprint(double distance, double verticalFovRad, int screenHeight) {
        return 2 * distance * Math.tan(verticalFovRad / 2) / screenHeight;
    }

    /**
     * Welt-Texelgröße einer Stufe.
     *
     * @param level Stufe
     * @return Texelgröße
     */
    public double texelSize(int level) {
        return baseTexel * (1L << level);
    }

    /**
     * Stufe für einen Fußabdruck und eine Lage; nie gröber als der Fußabdruck, außer die Lage liegt außerhalb.
     *
     * @param footprint Pixel-Fußabdruck
     * @param x         Lage X relativ zum Zentrum
     * @param y         Lage Y relativ zum Zentrum
     * @return Stufe
     * @throws IllegalStateException wenn keine ausreichend feine Stufe die Lage abdeckt
     */
    public int levelFor(double footprint, double x, double y) {
        int level = 0;
        while (level + 1 < levels && texelSize(level + 1) <= footprint) {
            level++;
        }
        double half = texelSize(level) * VIRTUAL_SIZE / 2;
        if (Math.abs(x) >= half || Math.abs(y) >= half) {
            throw new IllegalStateException("Lage außerhalb der Clipmap-Stufe " + level);
        }
        return level;
    }

    /**
     * Merkt die Seite vor, die ein sichtbarer Pixel braucht.
     *
     * @param x         Lage X in der Lichtebene
     * @param y         Lage Y in der Lichtebene
     * @param footprint Pixel-Fußabdruck
     * @return benötigte Seite
     */
    public Page mark(double x, double y, double footprint) {
        int level = levelFor(footprint, x, y);
        double pageWorld = texelSize(level) * PAGE_SIZE;
        int half = VIRTUAL_SIZE / PAGE_SIZE / 2;
        Page page = new Page(level, (int) Math.floor(x / pageWorld) + half,
                (int) Math.floor(y / pageWorld) + half);
        requested.add(page);
        return page;
    }

    /**
     * Belegt die vorgemerkten Seiten im Pool und gibt nicht mehr benötigte frei.
     *
     * @return Seiten, die neu belegt wurden und gerendert werden müssen
     * @throws IllegalStateException wenn der Pool nicht ausreicht
     */
    public Set<Page> allocate() {
        if (requested.size() > poolPages) {
            throw new IllegalStateException("Seiten-Pool zu klein: " + requested.size() + " > " + poolPages);
        }
        resident.keySet().retainAll(requested);
        boolean[] used = new boolean[poolPages];
        resident.values().forEach(slot -> used[slot] = true);
        Set<Page> fresh = new LinkedHashSet<>();
        int free = 0;
        for (Page p : requested) {
            if (!resident.containsKey(p)) {
                while (used[free]) {
                    free++;
                }
                used[free] = true;
                resident.put(p, free);
                fresh.add(p);
            }
        }
        requested.clear();
        return fresh;
    }

    /**
     * Physischer Platz einer Seite.
     *
     * @param page Seite
     * @return Platz oder {@code -1}
     */
    public int physicalSlot(Page page) {
        return resident.getOrDefault(page, -1);
    }

    /**
     * Anzahl belegter Seiten.
     *
     * @return Anzahl
     */
    public int residentPages() {
        return resident.size();
    }
}
