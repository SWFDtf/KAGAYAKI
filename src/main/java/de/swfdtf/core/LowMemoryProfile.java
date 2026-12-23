package de.swfdtf.core;

/**
 * Niedrigspeicher-Profil für sehr speicherknappe Ziele ({@code #5581}): begrenzt Texturauflösung, Textur-Cache und
 * den Vorpuffer dekodierter Audiodaten.
 *
 * <p>Vor {@link EngineApplication#initialize()} per {@link EngineAPI#registerService(Class, Object)} registrieren;
 * die Laufzeit wendet die Grenzen dann auf Textur-Loader und Audio-Engine an.</p>
 *
 * @param maxTextureDimension größte Kantenlänge hochgeladener Texturen in Pixeln
 * @param textureCacheBytes   Budget des LRU-Textur-Caches in Bytes
 * @param audioCacheBytes     Budget dekodierter Audiodaten in Bytes
 */
public record LowMemoryProfile(int maxTextureDimension, long textureCacheBytes, long audioCacheBytes) {

    /** Profil für Geräte mit 512 MB Arbeitsspeicher. */
    public static final LowMemoryProfile MB_512 = new LowMemoryProfile(1024, 96L << 20, 32L << 20);

    /** Prüft die Grenzen. */
    public LowMemoryProfile {
        if (maxTextureDimension < 1 || textureCacheBytes < 1 || audioCacheBytes < 1) {
            throw new IllegalArgumentException("Profilgrenzen müssen positiv sein");
        }
    }
}
