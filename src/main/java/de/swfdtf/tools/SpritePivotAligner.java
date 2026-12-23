package de.swfdtf.tools;

import java.util.List;
import java.util.Objects;

/**
 * Ermittelt Alpha-Bounding-Boxen und Standlinien aller Ausdrucks-Varianten eines Charakters und berechnet
 * vertikale Versätze, die jede Variante auf eine gemeinsame Bodenlinie setzen ({@code #1384}).
 *
 * <p>Die Standlinie ist die unterste Zeile, in der mindestens ein Pixel über dem Alpha-Schwellwert liegt.
 * Als Bezugslinie dient die tiefste Standlinie aller Varianten, damit kein Sprite nach oben verschoben
 * werden muss, das Zittern entfällt trotzdem.</p>
 */
public final class SpritePivotAligner {

    private SpritePivotAligner() {
    }

    /**
     * Alpha-Bounding-Box einer Variante (Koordinaten inklusiv).
     *
     * @param left   erste Spalte mit sichtbarem Pixel
     * @param top    erste Zeile mit sichtbarem Pixel
     * @param right  letzte Spalte mit sichtbarem Pixel
     * @param bottom letzte Zeile mit sichtbarem Pixel (Standlinie)
     */
    public record Bounds(int left, int top, int right, int bottom) {
    }

    /**
     * Berechnet die Alpha-Bounding-Box.
     *
     * @param image          Variante als RGBA-Bild
     * @param alphaThreshold Alpha-Wert (0..255), ab dem ein Pixel als sichtbar gilt
     * @return Bounding-Box
     * @throws IllegalArgumentException wenn kein Pixel über dem Schwellwert liegt
     */
    public static Bounds alphaBounds(PngImageCodec.Image image, int alphaThreshold) {
        Objects.requireNonNull(image, "image");
        int left = Integer.MAX_VALUE;
        int top = Integer.MAX_VALUE;
        int right = -1;
        int bottom = -1;
        for (int y = 0; y < image.height(); y++) {
            for (int x = 0; x < image.width(); x++) {
                if ((image.channel(x, y, 3) & 0xFF) > alphaThreshold) {
                    left = Math.min(left, x);
                    top = Math.min(top, y);
                    right = Math.max(right, x);
                    bottom = Math.max(bottom, y);
                }
            }
        }
        if (right < 0) {
            throw new IllegalArgumentException("Variante ohne sichtbare Pixel");
        }
        return new Bounds(left, top, right, bottom);
    }

    /**
     * Berechnet je Variante den vertikalen Versatz, der ihre Standlinie auf die gemeinsame Bezugslinie setzt.
     *
     * @param variants       alle Ausdrucks- und Posen-Varianten eines Charakters
     * @param alphaThreshold Alpha-Schwellwert (0..255)
     * @return Versatz in Pixeln je Variante (positiv = nach unten verschieben)
     */
    public static int[] groundOffsets(List<PngImageCodec.Image> variants, int alphaThreshold) {
        Objects.requireNonNull(variants, "variants");
        if (variants.isEmpty()) {
            throw new IllegalArgumentException("Keine Varianten");
        }
        int[] bottoms = new int[variants.size()];
        int reference = Integer.MIN_VALUE;
        for (int i = 0; i < bottoms.length; i++) {
            bottoms[i] = alphaBounds(variants.get(i), alphaThreshold).bottom();
            reference = Math.max(reference, bottoms[i]);
        }
        int[] offsets = new int[bottoms.length];
        for (int i = 0; i < offsets.length; i++) {
            offsets[i] = reference - bottoms[i];
        }
        return offsets;
    }
}
