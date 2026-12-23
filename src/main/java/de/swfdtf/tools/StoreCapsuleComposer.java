package de.swfdtf.tools;

import java.util.List;
import java.util.Objects;

/**
 * Setzt Szenen-Ebenen zu Store-Kapselgrafiken in festen Zielmaßen zusammen ({@code #1390}, Bildanteil).
 *
 * <p>Jede Ebene wird mit einem einheitlichen Faktor für beide Achsen vergrößert, bis sie das Ziel füllt,
 * und mittig beschnitten. So entsteht keine Verzerrung. Die Ausgabe hat exakt das angeforderte Format,
 * etwa 616x353 oder 460x215. Die ersten Ebenen liegen unten, spätere darüber; Alpha wird per Src-over
 * verrechnet.
 * Projekttitel als Text sind nicht enthalten, weil hier keine Schrift-Rasterung verfügbar ist.</p>
 */
public final class StoreCapsuleComposer {

    private StoreCapsuleComposer() {
    }

    /**
     * Gleichmäßiger Füllfaktor, mit dem eine Quelle das Ziel bedeckt (kleinster Faktor, der beide Achsen
     * abdeckt).
     *
     * @param srcWidth  Breite der Quelle
     * @param srcHeight Höhe der Quelle
     * @param dstWidth  Zielbreite
     * @param dstHeight Zielhöhe
     * @return Skalierungsfaktor
     */
    public static double coverScale(int srcWidth, int srcHeight, int dstWidth, int dstHeight) {
        if (srcWidth <= 0 || srcHeight <= 0 || dstWidth <= 0 || dstHeight <= 0) {
            throw new IllegalArgumentException("Maße müssen positiv sein");
        }
        return Math.max((double) dstWidth / srcWidth, (double) dstHeight / srcHeight);
    }

    /**
     * Komponiert die Ebenen in das Zielformat.
     *
     * @param layers unterste Ebene zuerst; mindestens eine
     * @param width  Zielbreite in Pixeln
     * @param height Zielhöhe in Pixeln
     * @return fertiges RGBA-Bild mit exakt {@code width} x {@code height}
     */
    public static PngImageCodec.Image render(List<PngImageCodec.Image> layers, int width, int height) {
        Objects.requireNonNull(layers, "layers");
        if (layers.isEmpty()) {
            throw new IllegalArgumentException("Mindestens eine Ebene");
        }
        byte[] out = new byte[width * height * 4];
        for (PngImageCodec.Image layer : layers) {
            compositeCover(layer, out, width, height);
        }
        return new PngImageCodec.Image(width, height, out);
    }

    private static void compositeCover(PngImageCodec.Image layer, byte[] out, int width, int height) {
        double scale = coverScale(layer.width(), layer.height(), width, height);
        double offsetX = (layer.width() * scale - width) / 2.0;
        double offsetY = (layer.height() * scale - height) / 2.0;
        for (int y = 0; y < height; y++) {
            int sy = (int) Math.min(layer.height() - 1, Math.floor((y + offsetY) / scale));
            for (int x = 0; x < width; x++) {
                int sx = (int) Math.min(layer.width() - 1, Math.floor((x + offsetX) / scale));
                blendPixel(layer, sx, sy, out, (y * width + x) * 4);
            }
        }
    }

    private static void blendPixel(PngImageCodec.Image layer, int sx, int sy, byte[] out, int dst) {
        int srcAlpha = layer.channel(sx, sy, 3) & 0xFF;
        if (srcAlpha == 0) {
            return;
        }
        int dstAlpha = out[dst + 3] & 0xFF;
        double a = srcAlpha / 255.0;
        double dstA = dstAlpha / 255.0;
        double outA = a + dstA * (1 - a);
        for (int c = 0; c < 3; c++) {
            double src = layer.channel(sx, sy, c) & 0xFF;
            double back = out[dst + c] & 0xFF;
            double value = outA == 0 ? 0 : (src * a + back * dstA * (1 - a)) / outA;
            out[dst + c] = (byte) Math.round(value);
        }
        out[dst + 3] = (byte) Math.round(outA * 255);
    }
}
