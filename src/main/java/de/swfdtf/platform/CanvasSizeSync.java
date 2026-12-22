package de.swfdtf.platform;

import java.util.function.Consumer;

/**
 * Synchronisiert die Canvas-Pufferauflösung mit der CSS-Größe und dem {@code devicePixelRatio} ({@code #5464}).
 *
 * <p>Der Browser-Adapter ruft {@link #onResize(double, double, double)} aus dem {@code ResizeObserver} (und bei
 * Änderung des {@code devicePixelRatio}, etwa durch Browser-Zoom). Der Puffer ist {@code round(css × dpr)} je
 * Achse, mindestens 1 Pixel; die Abbildung CSS auf Puffer bleibt dadurch 1:1 auf die physische Auflösung
 * ausgelegt. Das Seitenverhältnis des Puffers weicht höchstens um die Rundung (±0,5 Pixel je Achse) vom
 * CSS-Seitenverhältnis ab. Nicht thread-sicher; Aufruf nur aus dem Hauptthread des Adapters.</p>
 */
public final class CanvasSizeSync {

    /**
     * Pufferauflösung eines Canvas.
     *
     * @param width  Pufferbreite in Pixeln
     * @param height Pufferhöhe in Pixeln
     */
    public record BufferSize(int width, int height) {
    }

    private final Consumer<BufferSize> applyBuffer;
    private BufferSize current;

    /**
     * Erzeugt die Synchronisation.
     *
     * @param applyBuffer setzt {@code canvas.width/height}; wird nur bei geänderter Größe aufgerufen
     */
    public CanvasSizeSync(Consumer<BufferSize> applyBuffer) {
        this.applyBuffer = java.util.Objects.requireNonNull(applyBuffer, "applyBuffer");
    }

    /**
     * Berechnet die Pufferauflösung.
     *
     * @param cssWidth  CSS-Breite
     * @param cssHeight CSS-Höhe
     * @param dpr       {@code devicePixelRatio} (größer 0)
     * @return Pufferauflösung
     */
    public static BufferSize bufferFor(double cssWidth, double cssHeight, double dpr) {
        if (!(dpr > 0) || cssWidth < 0 || cssHeight < 0) {
            throw new IllegalArgumentException("Ungueltige Groesse oder devicePixelRatio");
        }
        return new BufferSize(Math.max(1, (int) Math.round(cssWidth * dpr)),
                Math.max(1, (int) Math.round(cssHeight * dpr)));
    }

    /**
     * Verarbeitet eine Größen- oder DPR-Änderung.
     *
     * @param cssWidth  CSS-Breite
     * @param cssHeight CSS-Höhe
     * @param dpr       {@code devicePixelRatio}
     * @return neue Pufferauflösung
     */
    public BufferSize onResize(double cssWidth, double cssHeight, double dpr) {
        BufferSize next = bufferFor(cssWidth, cssHeight, dpr);
        if (!next.equals(current)) {
            current = next;
            applyBuffer.accept(next);
        }
        return next;
    }

    /**
     * Aktuelle Pufferauflösung.
     *
     * @return Auflösung oder {@code null} vor dem ersten Resize
     */
    public BufferSize current() {
        return current;
    }

    /**
     * Abweichung des Puffer-Seitenverhältnisses vom CSS-Seitenverhältnis (relativ).
     *
     * @param cssWidth  CSS-Breite (größer 0)
     * @param cssHeight CSS-Höhe (größer 0)
     * @param buffer    Puffer
     * @return relative Abweichung, 0 = identisch
     */
    public static double aspectError(double cssWidth, double cssHeight, BufferSize buffer) {
        double css = cssWidth / cssHeight;
        double buf = (double) buffer.width() / buffer.height();
        return Math.abs(buf - css) / css;
    }
}
