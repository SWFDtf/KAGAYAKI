package de.swfdtf.vfx;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;

/**
 * Verwaltet persistente VFX-Handles (z. B. Spieler-Aura), die Szenenwechsel ohne Neustart oder Sprung überleben
 * ({@code #4960}).
 *
 * <p>Bei {@link #onSceneChange()} werden ausschließlich transiente Szeneneffekte gestoppt; als persistent markierte
 * Effekte laufen mit unverändertem {@link VfxWorld}-Handle und kontinuierlicher Partikelanzahl weiter.</p>
 */
public final class PersistentVfxHandle {

    /**
     * Metadaten eines verwalteten Effekts.
     *
     * @param id logische Effekt-ID
     * @param handle aktives {@link VfxWorld}-Handle
     * @param persistent {@code true}, falls der Effekt Szenenwechsel überleben soll
     * @param spawnCount Anzahl der Initialisierungen (bleibt bei persistenten Effekten konstant {@code 1})
     */
    public record Entry(String id, int handle, boolean persistent, int spawnCount) {
    }

    private final VfxWorld world;
    private final Map<String, Entry> entries = new LinkedHashMap<>();

    /**
     * Erzeugt eine Handle-Verwaltung für die angegebene {@link VfxWorld}.
     *
     * @param world VFX-Welt
     */
    public PersistentVfxHandle(VfxWorld world) {
        this.world = Objects.requireNonNull(world, "world");
    }

    /**
     * Registriert und startet einen neuen Effekt.
     *
     * @param id eindeutige Effekt-ID
     * @param asset Emitter-Asset
     * @param x Start-X
     * @param y Start-Y
     * @param z Start-Z
     * @param seed Zufalls-Seed
     * @param persistent {@code true}, um Szenenwechsel zu überleben
     * @return Handle in {@link VfxWorld}
     */
    public int spawn(String id, EmitterAsset asset, float x, float y, float z, long seed, boolean persistent) {
        Objects.requireNonNull(id, "id");
        Objects.requireNonNull(asset, "asset");
        int handle = world.spawn(asset, x, y, z, seed);
        entries.put(id, new Entry(id, handle, persistent, 1));
        return handle;
    }

    /**
     * Führt einen Szenenwechsel aus: stoppt alle transienten Effekte und erhält alle persistenten Effekte
     * ohne Neustart.
     *
     * @return Anzahl der gestoppten transienten Effekte
     */
    public int onSceneChange() {
        int stopped = 0;
        Map<String, Entry> kept = new LinkedHashMap<>();
        for (Entry entry : entries.values()) {
            if (entry.persistent()) {
                kept.put(entry.id(), entry);
            } else {
                world.stop(entry.handle());
                stopped++;
            }
        }
        entries.clear();
        entries.putAll(kept);
        return stopped;
    }

    /**
     * Liefert den Eintrag zu einer Effekt-ID.
     *
     * @param id Effekt-ID
     * @return Eintrag oder {@code null}
     */
    public Entry entry(String id) {
        return entries.get(id);
    }

    /**
     * Liefert alle aktuell verwalteten Einträge unveränderlich.
     *
     * @return Map von ID zu Eintrag
     */
    public Map<String, Entry> entries() {
        return Collections.unmodifiableMap(entries);
    }
}
