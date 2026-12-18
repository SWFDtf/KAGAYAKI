package de.swfdtf.demo.bench;

/**
 * CPU-Referenz des Light-Culling-Passes ({@code #3048}): teilt den Bildschirm in Kacheln und ermittelt je Kachel eine
 * 64-Bit-Maske der Punktlichter, deren Radius die Kachel berührt. Der GL-Pass
 * ({@link DynamicLighting2DRenderer#CULLING_FRAGMENT_SHADER}) rechnet dieselbe Formel mit zwei {@code uint}-Hälften.
 */
public final class LightCulling2D {

    private LightCulling2D() {
    }

    /**
     * Berechnet die Lichtmasken aller Kacheln.
     *
     * @param lights   {@code x, y, radius, unbenutzt} je Licht, Koordinaten in Pixeln (y von unten)
     * @param tilesX   Kachelspalten
     * @param tilesY   Kachelzeilen
     * @param tileSize Kantenlänge einer Kachel in Pixeln
     * @return Masken je Kachel ({@code y * tilesX + x}); Bit {@code i} gesetzt, wenn Licht {@code i} die Kachel
     *         berührt
     */
    public static long[] cull(float[] lights, int tilesX, int tilesY, int tileSize) {
        int count = lights.length / 4;
        if (count > Long.SIZE) {
            throw new IllegalArgumentException("Höchstens 64 Lichter pro Maske");
        }
        long[] masks = new long[tilesX * tilesY];
        for (int ty = 0; ty < tilesY; ty++) {
            for (int tx = 0; tx < tilesX; tx++) {
                float loX = (float) tx * tileSize;
                float loY = (float) ty * tileSize;
                float hiX = loX + tileSize;
                float hiY = loY + tileSize;
                long mask = 0L;
                for (int i = 0; i < count; i++) {
                    float lx = lights[i * 4];
                    float ly = lights[i * 4 + 1];
                    float r = lights[i * 4 + 2];
                    float dx = lx - Math.min(Math.max(lx, loX), hiX);
                    float dy = ly - Math.min(Math.max(ly, loY), hiY);
                    if (dx * dx + dy * dy <= r * r) {
                        mask |= 1L << i;
                    }
                }
                masks[ty * tilesX + tx] = mask;
            }
        }
        return masks;
    }
}
