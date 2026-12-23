package de.swfdtf.platform;

import java.util.Arrays;
import java.util.Objects;

/**
 * Vereinfachtes Panel-Modell eines E-Ink-Displays ({@code #5604}). Die schnelle Wellenform lässt einen Anteil
 * {@code residual} des alten Bildes stehen (Ghosting); die löschende Wellenform treibt die Pixel erst in die
 * Sättigung (schwarz, weiß) und setzt danach exakt den Zielwert. Kein Modell eines konkreten Gerätes.
 */
public final class EInkPanelSimulator {

    /** Ansteuerung eines Bereichs. */
    public enum Waveform {
        /** Schnell, ohne Löschen; hinterlässt Geisterbilder. */
        FAST,
        /** Mit Löschphase; ohne Rückstände. */
        CLEARING
    }

    private final int width;
    private final int height;
    private final double residual;
    private final double[] shown;

    /**
     * Erzeugt ein weißes Panel.
     *
     * @param width    Breite
     * @param height   Höhe
     * @param residual Rückstandsanteil der schnellen Wellenform, 0 bis unter 1
     */
    public EInkPanelSimulator(int width, int height, double residual) {
        if (width <= 0 || height <= 0 || residual < 0 || residual >= 1) {
            throw new IllegalArgumentException("ungültiges Panel");
        }
        this.width = width;
        this.height = height;
        this.residual = residual;
        this.shown = new double[width * height];
        Arrays.fill(shown, 255.0);
    }

    /**
     * Steuert einen Ausschnitt an.
     *
     * @param target   vollständiges Zielbild in Panelgröße
     * @param x        linke Kante
     * @param y        obere Kante
     * @param w        Breite (wird am Rand gekappt)
     * @param h        Höhe (wird am Rand gekappt)
     * @param waveform Wellenform
     */
    public void drive(EInkImage target, int x, int y, int w, int h, Waveform waveform) {
        requireSameSize(target);
        Objects.requireNonNull(waveform, "waveform");
        for (int row = y; row < Math.min(height, y + h); row++) {
            for (int col = x; col < Math.min(width, x + w); col++) {
                int i = row * width + col;
                int goal = target.at(col, row);
                shown[i] = waveform == Waveform.CLEARING ? goal : goal + (shown[i] - goal) * residual;
            }
        }
    }

    /**
     * Größte Abweichung zwischen Anzeige und Sollbild (Ghosting-Maß).
     *
     * @param expected Sollbild
     * @return maximale Grauwertdifferenz, 0 = artefaktfrei
     */
    public double maxGhost(EInkImage expected) {
        requireSameSize(expected);
        double max = 0;
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                max = Math.max(max, Math.abs(shown[y * width + x] - expected.at(x, y)));
            }
        }
        return max;
    }

    private void requireSameSize(EInkImage image) {
        if (image.width() != width || image.height() != height) {
            throw new IllegalArgumentException("Bildgröße passt nicht zum Panel");
        }
    }
}
