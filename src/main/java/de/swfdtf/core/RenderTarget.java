package de.swfdtf.core;

import java.util.Arrays;

/**
 * Farbziel eines {@link RenderDevice} mit Pixelursprung unten links (OpenGL-Konvention) ({@code #5423}).
 *
 * <p>Die Pixel werden als vormultiplizierte RGBA-Gleitkommawerte gehalten und beim Schreiben auf die Genauigkeit
 * des {@link RenderTargetFormat} quantisiert (8 Bit bzw. FP16).</p>
 */
public final class RenderTarget {

    private final int width;
    private final int height;
    private final RenderTargetFormat format;
    private final float[] pixels;

    RenderTarget(int width, int height, RenderTargetFormat format) {
        if (width <= 0 || height <= 0) {
            throw new IllegalArgumentException("Render-Target-Größe muss > 0 sein: " + width + "x" + height);
        }
        this.width = width;
        this.height = height;
        this.format = format;
        this.pixels = new float[width * height * 4];
    }

    /**
     * Breite in Pixeln.
     *
     * @return Breite
     */
    public int width() {
        return width;
    }

    /**
     * Höhe in Pixeln.
     *
     * @return Höhe
     */
    public int height() {
        return height;
    }

    /**
     * Pixelformat.
     *
     * @return Format
     */
    public RenderTargetFormat format() {
        return format;
    }

    /**
     * Liest einen Kanal eines Pixels.
     *
     * @param x       Spalte ({@code 0} = links)
     * @param y       Zeile ({@code 0} = unten)
     * @param channel Kanal {@code 0..3} (R, G, B, A)
     * @return Kanalwert im Format des Targets
     */
    public float channel(int x, int y, int channel) {
        return pixels[(y * width + x) * 4 + channel];
    }

    /**
     * Kopie aller Pixel als RGBA-Gleitkommawerte, zeilenweise von unten nach oben.
     *
     * @return Pixelkopie
     */
    public float[] pixels() {
        return Arrays.copyOf(pixels, pixels.length);
    }

    /**
     * Liest das Target als RGBA8 aus (geklemmt auf {@code [0, 1]}, gerundet), wie {@code glReadPixels}.
     *
     * @return {@code width · height · 4} Bytes, Zeile 0 = unten
     */
    public byte[] toRgba8() {
        byte[] out = new byte[pixels.length];
        for (int i = 0; i < pixels.length; i++) {
            out[i] = (byte) toByte(pixels[i]);
        }
        return out;
    }

    /**
     * Übernimmt von einem GPU-Backend ausgelesene Pixel (Gegenstück zu {@link #toRgba8()}).
     *
     * @param rgba {@code width · height · 4} Bytes, Zeile 0 = unten
     * @throws IllegalArgumentException bei abweichender Länge
     */
    public void upload(byte[] rgba) {
        if (rgba.length != pixels.length) {
            throw new IllegalArgumentException("Pixeldaten: " + rgba.length + " statt " + pixels.length + " Bytes");
        }
        for (int i = 0; i < pixels.length; i++) {
            pixels[i] = quantize((rgba[i] & 0xFF) / 255.0f);
        }
    }

    float[] raw() {
        return pixels;
    }

    float quantize(float value) {
        if (format == RenderTargetFormat.RGBA8) {
            return toByte(value) / 255.0f;
        }
        return HalfPrecision.round(value);
    }

    private static int toByte(float value) {
        float clamped = Math.max(0.0f, Math.min(1.0f, value));
        return Math.round(clamped * 255.0f);
    }
}
