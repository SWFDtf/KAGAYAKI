package de.swfdtf.vfx;

import java.nio.FloatBuffer;

/**
 * 2D-God-Rays: Raymarching vom Pixel zur Lichtquelle gegen einen RGBA-Occluder-Puffer ({@code #1448}).
 *
 * <p>Beim Eintritt in eine Scheibe wird die Transmission je Farbkanal mit {@code T = (1 − a) + a · rgb}
 * multipliziert: {@code a = 0} lässt das Licht unverändert, {@code a = 1} färbt es vollständig mit {@code rgb}
 * (schwarz = Wand). Eine Scheibe ist ein zusammenhängender Lauf gleicher Texelwerte entlang des Strahls; sie
 * filtert genau einmal, unabhängig von ihrer Dicke und der Schrittzahl. Weiche Farbverläufe im Occluder-Puffer
 * würden daher mehrfach filtern und sind nicht vorgesehen. Pixelwert:
 * {@code Lichtfarbe · max(0, 1 − Abstand/Reichweite) · Produkt der T}. {@link #render(float[])} ist die
 * CPU-Referenz; denselben Pass als OpenGL-3.3-Fragment-Shader zeichnet
 * {@code de.swfdtf.graphics.GlVolumetricLightRenderer}.</p>
 */
public final class VolumetricLight2D {

    /** Abstand der Abtastpunkte in Texeln. */
    public static final float STEP = 0.5f;

    private final int width;
    private final int height;
    private final float[] occluder;
    private float lightX;
    private float lightY;
    private float red = 1f;
    private float green = 1f;
    private float blue = 1f;
    private float range;

    /**
     * Erstellt den Pass mit leerem Occluder-Puffer (ohne GL-Aufrufe).
     *
     * @param width Breite in Texeln
     * @param height Höhe in Texeln
     */
    public VolumetricLight2D(int width, int height) {
        if (width < 1 || height < 1) {
            throw new IllegalArgumentException("Ungültige Größe");
        }
        this.width = width;
        this.height = height;
        this.occluder = new float[width * height * 4];
        this.range = 2f * (width + height);
    }

    /**
     * Setzt die Lichtquelle.
     *
     * @param x Position X in Texeln (auch außerhalb des Puffers)
     * @param y Position Y in Texeln
     * @param r Rot
     * @param g Grün
     * @param b Blau
     * @param reach Reichweite in Texeln ({@code > 0})
     */
    public void light(float x, float y, float r, float g, float b, float reach) {
        if (!(reach > 0f)) {
            throw new IllegalArgumentException("Reichweite muss > 0 sein");
        }
        lightX = x;
        lightY = y;
        red = r;
        green = g;
        blue = b;
        range = reach;
    }

    /**
     * Füllt ein Rechteck des Occluder-Puffers (am Rand beschnitten).
     *
     * @param x linke Spalte
     * @param y untere Zeile
     * @param w Breite
     * @param h Höhe
     * @param r Rot
     * @param g Grün
     * @param b Blau
     * @param a Deckkraft {@code 0..1}
     */
    public void fill(int x, int y, int w, int h, float r, float g, float b, float a) {
        for (int j = Math.max(0, y); j < Math.min(height, y + h); j++) {
            for (int i = Math.max(0, x); i < Math.min(width, x + w); i++) {
                int o = (j * width + i) * 4;
                occluder[o] = r;
                occluder[o + 1] = g;
                occluder[o + 2] = b;
                occluder[o + 3] = a;
            }
        }
    }

    /**
     * Berechnet das Streulicht je Texel (CPU-Referenz).
     *
     * @param out Ziel mit {@code 3 · width · height} Werten (RGB)
     */
    public void render(float[] out) {
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                shade(x + 0.5f, y + 0.5f, out, (y * width + x) * 3);
            }
        }
    }

    private void shade(float fromX, float fromY, float[] out, int offset) {
        float dx = lightX - fromX;
        float dy = lightY - fromY;
        float dist = (float) Math.sqrt(dx * dx + dy * dy);
        float falloff = Math.max(0f, 1f - dist / range);
        float tr = 1f;
        float tg = 1f;
        float tb = 1f;
        float pr = 0f;
        float pg = 0f;
        float pb = 0f;
        float pa = 0f;
        int steps = (int) Math.ceil(dist / STEP);
        for (int i = 0; i <= steps && falloff > 0f; i++) {
            float t = (float) i / Math.max(steps, 1);
            int x = (int) Math.floor(fromX + dx * t);
            int y = (int) Math.floor(fromY + dy * t);
            boolean inside = x >= 0 && y >= 0 && x < width && y < height;
            int o = inside ? (y * width + x) * 4 : 0;
            float r = inside ? occluder[o] : 0f;
            float g = inside ? occluder[o + 1] : 0f;
            float b = inside ? occluder[o + 2] : 0f;
            float a = inside ? occluder[o + 3] : 0f;
            if (r != pr || g != pg || b != pb || a != pa) {
                tr *= 1f - a + a * r;
                tg *= 1f - a + a * g;
                tb *= 1f - a + a * b;
                pr = r;
                pg = g;
                pb = b;
                pa = a;
            }
        }
        out[offset] = red * falloff * tr;
        out[offset + 1] = green * falloff * tg;
        out[offset + 2] = blue * falloff * tb;
    }

    /**
     * Pufferbreite.
     *
     * @return Wert
     */
    public int width() {
        return width;
    }

    /**
     * Pufferhöhe.
     *
     * @return Wert
     */
    public int height() {
        return height;
    }

    /**
     * Lichtposition X.
     *
     * @return Wert
     */
    public float lightX() {
        return lightX;
    }

    /**
     * Lichtposition Y.
     *
     * @return Wert
     */
    public float lightY() {
        return lightY;
    }

    /**
     * Rotanteil des Lichts.
     *
     * @return Wert
     */
    public float red() {
        return red;
    }

    /**
     * Grünanteil des Lichts.
     *
     * @return Wert
     */
    public float green() {
        return green;
    }

    /**
     * Blauanteil des Lichts.
     *
     * @return Wert
     */
    public float blue() {
        return blue;
    }

    /**
     * Reichweite des Lichts.
     *
     * @return Wert
     */
    public float range() {
        return range;
    }

    /**
     * Kopiert den RGBA-Occluder-Puffer zeilenweise (für den Textur-Upload).
     *
     * @param out Ziel mit {@code 4 · width · height} freien Werten
     */
    public void copyOccluder(FloatBuffer out) {
        out.put(occluder);
    }
}
