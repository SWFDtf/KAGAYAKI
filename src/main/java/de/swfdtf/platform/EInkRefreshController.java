package de.swfdtf.platform;

import java.util.Objects;

/**
 * Teil-Refresh-Steuerung für E-Ink ({@code #5604}): vergleicht das neue Bild kachelweise mit dem zuletzt
 * gezeigten und steuert nur geänderte Kacheln an, und zwar löschend, damit keine Geisterbilder entstehen. Nach
 * {@code fullRefreshInterval} Teil-Refreshes folgt vorsorglich ein Voll-Refresh (bei echten Panels nötig).
 */
public final class EInkRefreshController {

    private static final int TILE = 16;

    private final EInkPanelSimulator panel;
    private final int fullRefreshInterval;
    private EInkImage previous;
    private int partialSinceFull;

    /**
     * Erzeugt die Steuerung.
     *
     * @param panel               Panel
     * @param fullRefreshInterval Teil-Refreshes bis zum nächsten Voll-Refresh, mindestens 1
     */
    public EInkRefreshController(EInkPanelSimulator panel, int fullRefreshInterval) {
        this.panel = Objects.requireNonNull(panel, "panel");
        if (fullRefreshInterval < 1) {
            throw new IllegalArgumentException("fullRefreshInterval muss >= 1 sein");
        }
        this.fullRefreshInterval = fullRefreshInterval;
    }

    /**
     * Zeigt ein Bild an.
     *
     * @param image neues Bild in Panelgröße
     * @return Anzahl angesteuerter Pixel (0 bei unverändertem Bild)
     */
    public long show(EInkImage image) {
        Objects.requireNonNull(image, "image");
        boolean full = previous == null || partialSinceFull >= fullRefreshInterval;
        long driven = 0;
        if (full) {
            panel.drive(image, 0, 0, image.width(), image.height(), EInkPanelSimulator.Waveform.CLEARING);
            driven = (long) image.width() * image.height();
            partialSinceFull = 0;
        } else {
            for (int y = 0; y < image.height(); y += TILE) {
                for (int x = 0; x < image.width(); x += TILE) {
                    if (changed(image, x, y)) {
                        panel.drive(image, x, y, TILE, TILE, EInkPanelSimulator.Waveform.CLEARING);
                        driven += (long) Math.min(TILE, image.width() - x) * Math.min(TILE, image.height() - y);
                    }
                }
            }
            if (driven > 0) {
                partialSinceFull++;
            }
        }
        previous = image;
        return driven;
    }

    private boolean changed(EInkImage image, int x, int y) {
        for (int row = y; row < Math.min(image.height(), y + TILE); row++) {
            for (int col = x; col < Math.min(image.width(), x + TILE); col++) {
                if (image.at(col, row) != previous.at(col, row)) {
                    return true;
                }
            }
        }
        return false;
    }
}
