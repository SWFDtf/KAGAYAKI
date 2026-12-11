package de.swfdtf.ui;

import java.util.Arrays;

/**
 * Fog-of-War-Maske ({@code #1836}): ein Byte je Texel ({@code 255} = verdeckt, {@code 0} = aufgedeckt). Aufdecken
 * läuft nur über das Begrenzungsrechteck des Kreises und merkt sich die geänderte Region für den Teil-Upload.
 */
public final class FogOfWarMask {

    private final int width;
    private final int height;
    private final byte[] data;
    private int dirtyMinX;
    private int dirtyMinY;
    private int dirtyMaxX = -1;
    private int dirtyMaxY = -1;

    /**
     * Erzeugt eine vollständig verdeckte Maske.
     *
     * @param width  Breite in Texeln ({@code > 0})
     * @param height Höhe in Texeln ({@code > 0})
     */
    public FogOfWarMask(int width, int height) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Maskengröße muss positiv sein: " + width + "x" + height);
        }
        this.width = width;
        this.height = height;
        this.data = new byte[width * height];
        Arrays.fill(data, (byte) 255);
    }

    /**
     * Deckt einen Kreis auf; der Rand ist über {@code feather} Texel weich. Bereits aufgedeckte Texel werden nie
     * wieder dunkler.
     *
     * @param cx      Mittelpunkt x in Texeln
     * @param cy      Mittelpunkt y in Texeln
     * @param radius  Radius in Texeln
     * @param feather Breite des weichen Rands in Texeln
     * @return {@code true}, wenn sich mindestens ein Texel geändert hat
     */
    public boolean reveal(float cx, float cy, float radius, float feather) {
        int x0 = Math.max(0, (int) Math.floor(cx - radius));
        int y0 = Math.max(0, (int) Math.floor(cy - radius));
        int x1 = Math.min(width - 1, (int) Math.ceil(cx + radius));
        int y1 = Math.min(height - 1, (int) Math.ceil(cy + radius));
        float inner = Math.max(0.0f, radius - Math.max(0.0f, feather));
        float innerSq = inner * inner;
        float outerSq = radius * radius;
        float scale = 255.0f / Math.max(1.0e-3f, radius - inner);
        boolean changed = false;
        for (int y = y0; y <= y1; y++) {
            float dy = y + 0.5f - cy;
            for (int x = x0; x <= x1; x++) {
                float dx = x + 0.5f - cx;
                float distSq = dx * dx + dy * dy;
                if (distSq >= outerSq) {
                    continue;
                }
                int value = distSq <= innerSq ? 0 : (int) (((float) Math.sqrt(distSq) - inner) * scale);
                int at = y * width + x;
                if (value < (data[at] & 255)) {
                    data[at] = (byte) value;
                    markDirty(x, y);
                    changed = true;
                }
            }
        }
        return changed;
    }

    private void markDirty(int x, int y) {
        if (dirtyMaxX < 0) {
            dirtyMinX = x;
            dirtyMaxX = x;
            dirtyMinY = y;
            dirtyMaxY = y;
            return;
        }
        dirtyMinX = Math.min(dirtyMinX, x);
        dirtyMaxX = Math.max(dirtyMaxX, x);
        dirtyMinY = Math.min(dirtyMinY, y);
        dirtyMaxY = Math.max(dirtyMaxY, y);
    }

    /**
     * Liefert die seit dem letzten Aufruf geänderte Region und setzt sie zurück.
     *
     * @return {@code {x, y, breite, höhe}} oder {@code null}, wenn nichts geändert wurde
     */
    public int[] consumeDirtyRegion() {
        if (dirtyMaxX < 0) {
            return null;
        }
        int[] region = {dirtyMinX, dirtyMinY, dirtyMaxX - dirtyMinX + 1, dirtyMaxY - dirtyMinY + 1};
        dirtyMaxX = -1;
        return region;
    }

    /**
     * Verdeckungswert eines Texels.
     *
     * @param x Spalte
     * @param y Zeile
     * @return {@code 0..255}
     */
    public int fogAt(int x, int y) {
        return data[y * width + x] & 255;
    }

    /**
     * Breite.
     *
     * @return Texel
     */
    public int width() {
        return width;
    }

    /**
     * Höhe.
     *
     * @return Texel
     */
    public int height() {
        return height;
    }

    /** Rohdaten für den Upload (zeilenweise, oben zuerst). */
    byte[] data() {
        return data;
    }
}
