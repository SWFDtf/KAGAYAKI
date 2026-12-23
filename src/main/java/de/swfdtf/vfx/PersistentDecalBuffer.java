package de.swfdtf.vfx;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Weltverankerte Treffer-, Ruß- und Farbspritzer, gespeichert je Sektor ({@code #1591}).
 *
 * <p>Die Welt ist in quadratische Sektoren geteilt. Ein Decal gehört zu dem Sektor, der seine Position enthält,
 * und wird mit dem Entladen dieses Sektors vollständig freigegeben. Der Speicherbedarf ist damit die Summe der
 * geladenen Decals und nicht die Zahl der je besuchten Sektoren. Je Sektor gibt es eine Obergrenze; ist sie
 * erreicht, wird ein neues Decal verworfen. Dies ist die CPU-Referenz des Puffers: der Kachel-Overlay-Puffer auf
 * der GPU und die Bindung an den Sektor-Lader sind nicht enthalten.</p>
 */
public final class PersistentDecalBuffer {

    /** Speicher je Decal in Bytes (Position, Radius und Farbe in Standardgrößen). */
    public static final int BYTES_PER_DECAL = 16;

    private final float sectorSize;
    private final int maxDecalsPerSector;
    private final Map<Long, List<Decal>> sectors = new HashMap<>();
    private int decalCount;

    /**
     * Ein Decal.
     *
     * @param x X-Position in der Welt
     * @param y Y-Position in der Welt
     * @param radius Radius ({@code > 0})
     * @param argb Farbe als ARGB
     */
    public record Decal(float x, float y, float radius, int argb) {
    }

    /**
     * Erstellt den Puffer.
     *
     * @param sectorSize Kantenlänge eines Sektors ({@code > 0})
     * @param maxDecalsPerSector Obergrenze je Sektor ({@code >= 1})
     * @throws IllegalArgumentException bei ungültigen Werten
     */
    public PersistentDecalBuffer(float sectorSize, int maxDecalsPerSector) {
        if (!(sectorSize > 0f) || maxDecalsPerSector < 1) {
            throw new IllegalArgumentException("sectorSize > 0 und maxDecalsPerSector >= 1 verlangt");
        }
        this.sectorSize = sectorSize;
        this.maxDecalsPerSector = maxDecalsPerSector;
    }

    /**
     * Schlüssel eines Sektors aus seinen Indizes.
     *
     * @param sx Sektorindex X
     * @param sy Sektorindex Y
     * @return eindeutiger Schlüssel
     */
    public static long sectorKey(int sx, int sy) {
        return ((long) sx << 32) | (sy & 0xffffffffL);
    }

    /**
     * Sektorindex einer Weltkoordinate.
     *
     * @param coordinate Weltkoordinate
     * @return Sektorindex
     */
    public int sectorOf(float coordinate) {
        return (int) Math.floor(coordinate / sectorSize);
    }

    /**
     * Stempelt ein Decal in den Sektor seiner Position.
     *
     * @param x X-Position in der Welt
     * @param y Y-Position in der Welt
     * @param radius Radius ({@code > 0})
     * @param argb Farbe als ARGB
     * @return {@code true}, wenn das Decal gespeichert wurde; {@code false} bei erreichter Obergrenze
     * @throws IllegalArgumentException bei {@code radius <= 0}
     */
    public boolean stamp(float x, float y, float radius, int argb) {
        if (!(radius > 0f)) {
            throw new IllegalArgumentException("radius muss > 0 sein");
        }
        long key = sectorKey(sectorOf(x), sectorOf(y));
        List<Decal> list = sectors.computeIfAbsent(key, k -> new ArrayList<>());
        if (list.size() >= maxDecalsPerSector) {
            return false;
        }
        list.add(new Decal(x, y, radius, argb));
        decalCount++;
        return true;
    }

    /**
     * Gibt einen Sektor frei und entfernt alle seine Decals.
     *
     * @param key Schlüssel aus {@link #sectorKey(int, int)}
     * @return Anzahl der entfernten Decals
     */
    public int unloadSector(long key) {
        List<Decal> removed = sectors.remove(key);
        if (removed == null) {
            return 0;
        }
        decalCount -= removed.size();
        return removed.size();
    }

    /**
     * Decals eines geladenen Sektors.
     *
     * @param key Schlüssel aus {@link #sectorKey(int, int)}
     * @return unveränderliche Kopie, leer bei nicht geladenem Sektor
     */
    public List<Decal> decals(long key) {
        List<Decal> list = sectors.get(key);
        return list == null ? List.of() : List.copyOf(list);
    }

    /**
     * Anzahl der geladenen Sektoren mit mindestens einem Decal.
     *
     * @return Sektorzahl
     */
    public int loadedSectors() {
        return sectors.size();
    }

    /**
     * Gesamtzahl der geladenen Decals.
     *
     * @return Decal-Anzahl
     */
    public int decalCount() {
        return decalCount;
    }

    /**
     * Speicherbedarf der geladenen Decals.
     *
     * @return Bytes, ohne Zusatzaufwand der Verwaltungsstruktur
     */
    public long memoryBytes() {
        return (long) decalCount * BYTES_PER_DECAL;
    }
}
