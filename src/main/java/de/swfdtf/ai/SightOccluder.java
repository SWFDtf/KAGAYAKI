package de.swfdtf.ai;

/**
 * Okklusionsabfrage für Sichtlinien ({@code #4438}). Die Welt (z. B. Collider aus {@code physics}) implementiert
 * diese Schnittstelle, damit {@code ai} keine Geometrie-Abhängigkeit erhält.
 */
@FunctionalInterface
public interface SightOccluder {

    /** Okkluder ohne Geometrie: keine Sichtlinie wird blockiert. */
    SightOccluder NONE = (ox, oy, oz, tx, ty, tz) -> false;

    /**
     * Prüft, ob das Liniensegment von Ursprung zu Ziel an einem Hindernis hängen bleibt.
     *
     * @param ox Ursprung x
     * @param oy Ursprung y
     * @param oz Ursprung z
     * @param tx Ziel x
     * @param ty Ziel y
     * @param tz Ziel z
     * @return {@code true}, wenn die Sichtlinie blockiert ist
     */
    boolean blocks(double ox, double oy, double oz, double tx, double ty, double tz);
}
