package de.swfdtf.graphics;

import java.util.Objects;

/**
 * Kompositionsraster für Screenshots: Drittelregel und Seitenverhältnis-Maske ({@code #1397}).
 *
 * <p>Die Funktion arbeitet nicht-destruktiv: sie liefert immer eine Kopie des Quellpuffers und verändert das
 * Original nicht. Goldene Spirale und Pixelraster sind bewusst nicht enthalten.</p>
 */
public final class CompositionGuides {

    /**
     * Auswahl der einzublendenden Raster.
     *
     * @param thirds      {@code true} für die Drittelregel
     * @param aspectRatio Seitenverhältnis (Breite/Höhe) der Maske, {@code 0} für keine Maske
     */
    public record Options(boolean thirds, float aspectRatio) {

        /** Keine Raster. */
        public static final Options NONE = new Options(false, 0.0f);

        /** Prüft die Argumente. */
        public Options {
            if (aspectRatio < 0.0f || Float.isNaN(aspectRatio)) {
                throw new IllegalArgumentException("aspectRatio muss >= 0 sein: " + aspectRatio);
            }
        }
    }

    private static final byte LINE = (byte) 0xFF;
    private static final byte MASK_R = (byte) 0xFF;
    private static final byte MASK_G = 0;
    private static final byte MASK_B = (byte) 0xFF;

    private CompositionGuides() {
    }

    /**
     * Liefert eine Kopie des Puffers mit eingeblendeten Rastern.
     *
     * @param rgba    top-down RGBA8-Bytes, Länge {@code width * height * 4}
     * @param width   Bildbreite in Pixeln
     * @param height  Bildhöhe in Pixeln
     * @param options auszugebende Raster
     * @return neue Byte-Kopie mit Rastern
     * @throws IllegalArgumentException wenn die Puffergröße nicht passt
     */
    public static byte[] overlay(byte[] rgba, int width, int height, Options options) {
        Objects.requireNonNull(rgba, "rgba");
        Objects.requireNonNull(options, "options");
        if (width <= 0 || height <= 0 || rgba.length != width * height * 4) {
            throw new IllegalArgumentException("Puffergröße passt nicht zu " + width + "x" + height);
        }
        byte[] out = rgba.clone();
        if (options.thirds()) {
            drawThirds(out, width, height);
        }
        if (options.aspectRatio() > 0.0f) {
            drawAspectMask(out, width, height, options.aspectRatio());
        }
        return out;
    }

    private static void drawThirds(byte[] out, int width, int height) {
        for (int k = 1; k <= 2; k++) {
            int x = width * k / 3;
            for (int y = 0; y < height; y++) {
                paint(out, width, x, y, LINE, LINE, LINE);
            }
            int row = height * k / 3;
            for (int x2 = 0; x2 < width; x2++) {
                paint(out, width, x2, row, LINE, LINE, LINE);
            }
        }
    }

    private static void drawAspectMask(byte[] out, int width, int height, float ratio) {
        int frameWidth = width;
        int frameHeight = Math.round(width / ratio);
        if (frameHeight > height) {
            frameHeight = height;
            frameWidth = Math.round(height * ratio);
        }
        int left = (width - frameWidth) / 2;
        int top = (height - frameHeight) / 2;
        int right = left + frameWidth - 1;
        int bottom = top + frameHeight - 1;
        for (int x = left; x <= right; x++) {
            paint(out, width, x, top, MASK_R, MASK_G, MASK_B);
            paint(out, width, x, bottom, MASK_R, MASK_G, MASK_B);
        }
        for (int y = top; y <= bottom; y++) {
            paint(out, width, left, y, MASK_R, MASK_G, MASK_B);
            paint(out, width, right, y, MASK_R, MASK_G, MASK_B);
        }
    }

    private static void paint(byte[] out, int width, int x, int y, byte r, byte g, byte b) {
        int i = (y * width + x) * 4;
        out[i] = r;
        out[i + 1] = g;
        out[i + 2] = b;
        out[i + 3] = (byte) 0xFF;
    }
}
