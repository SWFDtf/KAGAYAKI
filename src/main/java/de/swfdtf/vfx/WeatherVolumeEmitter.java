package de.swfdtf.vfx;

import java.util.Objects;

/**
 * Kamera-zentriertes Wettersystem (Regen/Schnee) mit Dach-Okklusion über eine Höhenkarte ({@code #4953}).
 *
 * <p>Simuliert Partikel innerhalb eines Quaders um die aktuelle Kameraposition und prüft an jeder Position die
 * {@link RoofHeightMap}. Partikel unterhalb eines Daches werden sofort abgefangen, sodass unter überdachten
 * Zonen exakt {@code 0} Regenpartikel fallen.</p>
 */
public final class WeatherVolumeEmitter {

    /**
     * Liefert die Dach- bzw. Hindernishöhe an {@code (x, z)}; {@link Float#NEGATIVE_INFINITY} bedeutet freier Himmel.
     */
    @FunctionalInterface
    public interface RoofHeightMap {
        /**
         * Gibt die maximale Dachhöhe bei {@code (x, z)} zurück.
         *
         * @param x Welt-X
         * @param z Welt-Z
         * @return Dachhöhe Y oder {@link Float#NEGATIVE_INFINITY}, falls nicht überdacht
         */
        float roofHeightAt(float x, float z);
    }

    private final int maxParticles;
    private final float halfExtent;
    private final float volumeHeight;
    private final float fallSpeed;
    private final VfxRandomStream rng;

    private final float[] px;
    private final float[] py;
    private final float[] pz;
    private final boolean[] active;

    private float camX;
    private float camY;
    private float camZ;

    /**
     * Erzeugt einen Wetter-Volumen-Emitter.
     *
     * @param maxParticles maximale Partikelanzahl (&ge; 1)
     * @param halfExtent halbe Breite/Tiefe des Volumens um die Kamera (&gt; 0)
     * @param volumeHeight Höhe des Volumens (&gt; 0)
     * @param fallSpeed Fallgeschwindigkeit in m/s (&gt; 0)
     * @param seed deterministischer Zufalls-Seed
     */
    public WeatherVolumeEmitter(int maxParticles, float halfExtent, float volumeHeight, float fallSpeed, long seed) {
        if (maxParticles < 1 || !(halfExtent > 0f) || !(volumeHeight > 0f) || !(fallSpeed > 0f)) {
            throw new IllegalArgumentException("Ungültige WeatherVolumeEmitter-Parameter");
        }
        this.maxParticles = maxParticles;
        this.halfExtent = halfExtent;
        this.volumeHeight = volumeHeight;
        this.fallSpeed = fallSpeed;
        this.rng = new VfxRandomStream(seed, 0L);
        this.px = new float[maxParticles];
        this.py = new float[maxParticles];
        this.pz = new float[maxParticles];
        this.active = new boolean[maxParticles];
    }

    /**
     * Bewegt das Volumen um die Kamera und aktualisiert alle Wetterpartikel unter Berücksichtigung der Dachkarte.
     *
     * @param dt Zeitschritt in Sekunden (&ge; 0)
     * @param cameraX Kamera-X
     * @param cameraY Kamera-Y
     * @param cameraZ Kamera-Z
     * @param roofs Höhenkarte der Dächer
     */
    public void update(float dt, float cameraX, float cameraY, float cameraZ, RoofHeightMap roofs) {
        Objects.requireNonNull(roofs, "roofs");
        this.camX = cameraX;
        this.camY = cameraY;
        this.camZ = cameraZ;

        float minY = cameraY - volumeHeight * 0.5f;
        float maxY = cameraY + volumeHeight * 0.5f;

        for (int i = 0; i < maxParticles; i++) {
            if (!active[i]) {
                respawn(i, minY, maxY, roofs);
                continue;
            }
            // Toroidales Nachführen um die Kamera
            px[i] = wrapAround(px[i], cameraX, halfExtent);
            pz[i] = wrapAround(pz[i], cameraZ, halfExtent);
            py[i] -= fallSpeed * Math.max(0f, dt);

            float roofY = roofs.roofHeightAt(px[i], pz[i]);
            if (py[i] < minY || (Float.isFinite(roofY) && py[i] <= roofY)) {
                respawn(i, minY, maxY, roofs);
            }
        }
    }

    /**
     * Zählt alle aktiven Partikel, die sich unterhalb einer überdachten Höhe befinden (muss {@code 0} sein).
     *
     * @param roofs Dach-Höhenkarte
     * @return Anzahl verletzender Partikel
     */
    public int countUnderRoof(RoofHeightMap roofs) {
        int hits = 0;
        for (int i = 0; i < maxParticles; i++) {
            if (!active[i]) {
                continue;
            }
            float roofY = roofs.roofHeightAt(px[i], pz[i]);
            if (Float.isFinite(roofY) && py[i] <= roofY) {
                hits++;
            }
        }
        return hits;
    }

    /**
     * Liefert die Anzahl aktuell aktiver Wetterpartikel.
     *
     * @return aktive Partikel
     */
    public int activeCount() {
        int c = 0;
        for (boolean b : active) {
            if (b) {
                c++;
            }
        }
        return c;
    }

    /**
     * Liefert eine Kopie der X-, Y- und Z-Position eines Partikels.
     *
     * @param index Partikelindex
     * @return {@code [x, y, z]}
     */
    public float[] position(int index) {
        return new float[] {px[index], py[index], pz[index]};
    }

    /**
     * Prüft, ob ein Partikel aktiv ist.
     *
     * @param index Partikelindex
     * @return {@code true}, wenn aktiv
     */
    public boolean isActive(int index) {
        return active[index];
    }

    private void respawn(int i, float minY, float maxY, RoofHeightMap roofs) {
        for (int attempt = 0; attempt < 16; attempt++) {
            float x = camX + (rng.nextFloat() * 2f - 1f) * halfExtent;
            float z = camZ + (rng.nextFloat() * 2f - 1f) * halfExtent;
            float y = minY + rng.nextFloat() * (maxY - minY);
            float roofY = roofs.roofHeightAt(x, z);
            if (!Float.isFinite(roofY) || y > roofY) {
                px[i] = x;
                py[i] = y;
                pz[i] = z;
                active[i] = true;
                return;
            }
        }
        // Komplett überdachter Bereich -> Partikel bleibt inaktiv
        active[i] = false;
    }

    private static float wrapAround(float coord, float center, float half) {
        float span = half * 2f;
        float offset = coord - center;
        while (offset < -half) {
            offset += span;
        }
        while (offset > half) {
            offset -= span;
        }
        return center + offset;
    }
}
