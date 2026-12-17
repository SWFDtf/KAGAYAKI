package de.swfdtf.ai;

/**
 * Summe der Schalldämpfung entlang eines Schallpfades ({@code #4439}). Die Welt implementiert diese Schnittstelle,
 * {@code ai} bleibt geometrie-frei.
 */
@FunctionalInterface
public interface SoundOcclusion {

    /** Keine Wände: keine Dämpfung. */
    SoundOcclusion NONE = (sx, sy, sz, lx, ly, lz) -> 0.0;

    /**
     * Berechnet den Verlust entlang des Pfades von Quelle zu Hörer.
     *
     * @param sx Quelle x
     * @param sy Quelle y
     * @param sz Quelle z
     * @param lx Hörer x
     * @param ly Hörer y
     * @param lz Hörer z
     * @return Dämpfung in dB (nicht negativ)
     */
    double lossDb(double sx, double sy, double sz, double lx, double ly, double lz);
}
