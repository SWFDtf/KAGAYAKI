package de.swfdtf.graphics;

import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * LRU-Cache für interpolierte Variable-Font-Glyphen ({@code #2637}).
 *
 * <p>Achsenwerte werden auf ein Raster ({@code quantum}, z. B. 1,0 für {@code wght}) gerundet. Dadurch erzeugt
 * eine Animation von {@code wght=300} nach {@code wght=800} je Frame höchstens eine neue Instanz pro Glyphe,
 * und beim Wiederholen oder Rückwärtsspielen trifft jeder Frame den Cache. Die Kapazität ist hart begrenzt;
 * Verdrängungen werden gezählt ({@link #evictions()}), damit Cache-Thrashing messbar bleibt.</p>
 */
public final class VariableGlyphCache {

    private record Key(int glyphId, int[] quantized) {
        @Override
        public boolean equals(Object other) {
            return other instanceof Key k && k.glyphId == glyphId && Arrays.equals(k.quantized, quantized);
        }

        @Override
        public int hashCode() {
            return 31 * glyphId + Arrays.hashCode(quantized);
        }
    }

    private final VariableFont font;
    private final float quantum;
    private final int capacity;
    private final LinkedHashMap<Key, VariableFont.GlyphInstance> entries;
    private long hits;
    private long misses;
    private long evictions;

    /**
     * Erzeugt einen Cache.
     *
     * @param font     Variable Font
     * @param quantum  Rasterweite der Achsenwerte im Benutzerraum (&gt; 0)
     * @param capacity maximale Anzahl gespeicherter Glyphen-Instanzen (&gt; 0)
     */
    public VariableGlyphCache(VariableFont font, float quantum, int capacity) {
        if (quantum <= 0f || capacity < 1) {
            throw new IllegalArgumentException("quantum und capacity müssen positiv sein");
        }
        this.font = Objects.requireNonNull(font, "font");
        this.quantum = quantum;
        this.capacity = capacity;
        this.entries = new LinkedHashMap<>(16, 0.75f, true) {
            private static final long serialVersionUID = 1L;

            @Override
            protected boolean removeEldestEntry(Map.Entry<Key, VariableFont.GlyphInstance> eldest) {
                if (size() > VariableGlyphCache.this.capacity) {
                    evictions++;
                    return true;
                }
                return false;
            }
        };
    }

    /**
     * Rundet Achsenwerte auf das Cache-Raster.
     *
     * @param settings Achsenwerte
     * @return gerasterte Achsenwerte (alle Achsen der Schrift)
     */
    public VariationAxisSettings snap(VariationAxisSettings settings) {
        VariationAxisSettings out = VariationAxisSettings.EMPTY;
        for (VariableFont.Axis axis : font.axes()) {
            float v = settings.get(axis.tag(), axis.defaultValue());
            out = out.with(axis.tag(), Math.round(v / quantum) * quantum);
        }
        return out;
    }

    /**
     * Liefert die Instanz einer Glyphe, berechnet sie bei Bedarf.
     *
     * @param glyphId  Glyph-ID
     * @param settings Achsenwerte (werden auf das Raster gerundet)
     * @return interpolierte Glyphe
     */
    public VariableFont.GlyphInstance get(int glyphId, VariationAxisSettings settings) {
        VariationAxisSettings snapped = snap(settings);
        int[] q = new int[font.axes().size()];
        for (int i = 0; i < q.length; i++) {
            VariableFont.Axis axis = font.axes().get(i);
            q[i] = Math.round(snapped.get(axis.tag(), axis.defaultValue()) / quantum);
        }
        Key key = new Key(glyphId, q);
        VariableFont.GlyphInstance cached = entries.get(key);
        if (cached != null) {
            hits++;
            return cached;
        }
        misses++;
        VariableFont.GlyphInstance created = font.instance(glyphId, snapped);
        entries.put(key, created);
        return created;
    }

    /**
     * Liefert die Zahl der Cache-Treffer seit Erzeugung.
     *
     * @return Treffer
     */
    public long hits() {
        return hits;
    }

    /**
     * Liefert die Zahl der Berechnungen (Cache-Fehlgriffe) seit Erzeugung.
     *
     * @return Fehlgriffe
     */
    public long misses() {
        return misses;
    }

    /**
     * Liefert die Zahl der verdrängten Einträge seit Erzeugung.
     *
     * @return Verdrängungen
     */
    public long evictions() {
        return evictions;
    }

    /**
     * Liefert die aktuelle Zahl gespeicherter Instanzen.
     *
     * @return Eintragszahl
     */
    public int size() {
        return entries.size();
    }
}
