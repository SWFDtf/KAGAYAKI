package de.swfdtf.core;

/**
 * Dichtekarte der Blickpunkte in 1920×1080 ({@code #2538}).
 */
public final class GazeDensityGrid {

    /** Breite des Rasters. */
    public static final int WIDTH = 1920;

    /** Höhe des Rasters. */
    public static final int HEIGHT = 1080;

    private static final int RADIUS = 24;

    private final float[] cells = new float[WIDTH * HEIGHT];

    /** Erzeugt ein leeres Raster. */
    public GazeDensityGrid() {
    }

    /**
     * Trägt eine Probe als weichen Fleck ein; Punkte außerhalb entfallen.
     *
     * @param x Blick X
     * @param y Blick Y
     */
    public void add(float x, float y) {
        if (!(x >= 0.0f && x < WIDTH && y >= 0.0f && y < HEIGHT)) {
            return;
        }
        int cx = (int) x;
        int cy = (int) y;
        for (int py = Math.max(0, cy - RADIUS); py < Math.min(HEIGHT, cy + RADIUS + 1); py++) {
            for (int px = Math.max(0, cx - RADIUS); px < Math.min(WIDTH, cx + RADIUS + 1); px++) {
                float d = (float) Math.hypot(px - cx, py - cy) / RADIUS;
                if (d < 1.0f) {
                    cells[py * WIDTH + px] += 1.0f - d;
                }
            }
        }
    }

    /**
     * Liefert eine Kopie der Zellen, zeilenweise.
     *
     * @return {@code WIDTH * HEIGHT} Werte
     */
    public float[] export() {
        return cells.clone();
    }
}
