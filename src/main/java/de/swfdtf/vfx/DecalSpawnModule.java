package de.swfdtf.vfx;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Ringpuffer-Spawner für Kollisions-Decals (Einschusslöcher, Spritzer) mit fester Kapazität ({@code #4897}).
 *
 * <p>Überschreitet die Anzahl aktiver Decals {@link #capacity()} (Standard {@code 500}), werden die ältesten
 * Einträge automatisch ausgeblendet und als Slot recycelt. Reines Java ohne GPU-Abhängigkeit.</p>
 */
public final class DecalSpawnModule {

    /**
     * Zustand eines einzelnen Projektions-Decals.
     *
     * @param id monotone Decal-ID
     * @param x Welt-X
     * @param y Welt-Y
     * @param z Welt-Z
     * @param nx Oberflächennormale X
     * @param ny Oberflächennormale Y
     * @param nz Oberflächennormale Z
     * @param size Größe in Metern
     * @param alpha aktuelle Deckkraft in {@code [0, 1]}
     * @param age Alter in Sekunden
     */
    public record Decal(long id, float x, float y, float z, float nx, float ny, float nz,
                        float size, float alpha, float age) {
    }

    private final int capacity;
    private final float lifetimeSeconds;
    private final float fadeOutSeconds;
    private final Decal[] ring;
    private int writeIndex;
    private int activeCount;
    private long nextId = 1L;
    private long recycledCount;

    /**
     * Erzeugt einen Decal-Ringpuffer mit Standardkapazität ({@code 500}) und {@code 30 s} Lebensdauer.
     */
    public DecalSpawnModule() {
        this(500, 30f, 3f);
    }

    /**
     * Erzeugt einen konfigurierbaren Decal-Ringpuffer.
     *
     * @param capacity maximale gleichzeitige Decals (&ge; 1)
     * @param lifetimeSeconds Lebensdauer je Decal in Sekunden (&gt; 0)
     * @param fadeOutSeconds Ausblendzeit am Ende der Lebensdauer in Sekunden (&ge; 0)
     * @throws IllegalArgumentException bei ungültigen Parametern
     */
    public DecalSpawnModule(int capacity, float lifetimeSeconds, float fadeOutSeconds) {
        if (capacity < 1 || !(lifetimeSeconds > 0f) || !(fadeOutSeconds >= 0f)) {
            throw new IllegalArgumentException("Ungültige Parameter für DecalSpawnModule");
        }
        this.capacity = capacity;
        this.lifetimeSeconds = lifetimeSeconds;
        this.fadeOutSeconds = Math.min(fadeOutSeconds, lifetimeSeconds);
        this.ring = new Decal[capacity];
    }

    /**
     * Erzeugt ein neues Decal bei einer Kollision; ist der Puffer voll, wird der älteste Slot recycelt.
     *
     * @param x Treffer-X
     * @param y Treffer-Y
     * @param z Treffer-Z
     * @param nx Normale X
     * @param ny Normale Y
     * @param nz Normale Z
     * @param size Decal-Größe in Metern
     * @return vergebene Decal-ID
     */
    public long spawn(float x, float y, float z, float nx, float ny, float nz, float size) {
        if (ring[writeIndex] != null) {
            recycledCount++;
        } else {
            activeCount++;
        }
        long id = nextId++;
        ring[writeIndex] = new Decal(id, x, y, z, nx, ny, nz, size, 1f, 0f);
        writeIndex = (writeIndex + 1) % capacity;
        return id;
    }

    /**
     * Aktualisiert Alter und Ausblend-Alpha aller aktiven Decals und entfernt abgelaufene Einträge.
     *
     * @param dt Zeitschritt in Sekunden (&ge; 0)
     */
    public void update(float dt) {
        if (!(dt > 0f)) {
            return;
        }
        for (int i = 0; i < capacity; i++) {
            Decal d = ring[i];
            if (d == null) {
                continue;
            }
            float newAge = d.age() + dt;
            if (newAge >= lifetimeSeconds) {
                ring[i] = null;
                activeCount--;
                continue;
            }
            float alpha = 1f;
            float fadeStart = lifetimeSeconds - fadeOutSeconds;
            if (fadeOutSeconds > 0f && newAge > fadeStart) {
                alpha = Math.max(0f, Math.min(1f, (lifetimeSeconds - newAge) / fadeOutSeconds));
            }
            ring[i] = new Decal(d.id(), d.x(), d.y(), d.z(), d.nx(), d.ny(), d.nz(), d.size(), alpha, newAge);
        }
    }

    /**
     * Liefert alle derzeit aktiven Decals in beliebiger Slot-Reihenfolge.
     *
     * @return unveränderliche Liste
     */
    public List<Decal> activeDecals() {
        List<Decal> out = new ArrayList<>(activeCount);
        for (Decal d : ring) {
            if (d != null) {
                out.add(d);
            }
        }
        return Collections.unmodifiableList(out);
    }

    /**
     * Sucht ein aktives Decal anhand seiner ID.
     *
     * @param id Decal-ID
     * @return Decal oder {@code null}, falls bereits verdrängt oder abgelaufen
     */
    public Decal findById(long id) {
        for (Decal d : ring) {
            if (d != null && d.id() == id) {
                return d;
            }
        }
        return null;
    }

    /**
     * Liefert die Kapazität des Ringpuffers.
     *
     * @return maximale Decal-Anzahl
     */
    public int capacity() {
        return capacity;
    }

    /**
     * Liefert die Anzahl der aktuell aktiven Decals.
     *
     * @return aktive Decals
     */
    public int activeCount() {
        return activeCount;
    }

    /**
     * Liefert die Gesamtzahl der bisher überschriebenen (recycelten) Decals.
     *
     * @return recycelte Decals
     */
    public long recycledCount() {
        return recycledCount;
    }

    /**
     * Leert alle aktiven Decals (behalte aber die Kapazität).
     */
    public void clear() {
        for (int i = 0; i < capacity; i++) {
            ring[i] = null;
        }
        writeIndex = 0;
        activeCount = 0;
    }
}
