package de.swfdtf.platform;

/**
 * Verzerrungsfreie Einpassung der Entwurfsfläche in ein frei skalierbares iPadOS-Fenster ({@code #5530}).
 *
 * <p>Die Entwurfsfläche (Standard 1920×1080) wird mit einheitlichem Faktor skaliert und zentriert, bis sie das
 * Fenster ausfüllt. Die Seitenverhältnisse von Entwurf und Viewport stimmen dadurch bis auf Rundung überein.
 * Bei jeder Größenänderung im Stage Manager genügt ein neuer Aufruf, ein Neustart der Engine ist nicht nötig.</p>
 *
 * <p><b>Nicht belegt:</b> Die Abnahme verlangt flüssiges Rendern im Stage Manager auf einem iPad. Diese Klasse
 * berechnet nur die Anordnung, das Messen auf dem Gerät fehlt.</p>
 */
public final class WindowAspectFit {

    /** Standard-Entwurfsbreite. */
    public static final int DESIGN_WIDTH = 1920;
    /** Standard-Entwurfshöhe. */
    public static final int DESIGN_HEIGHT = 1080;

    /**
     * Viewport innerhalb des Fensters.
     *
     * @param x      linke Kante
     * @param y      obere Kante
     * @param width  Breite
     * @param height Höhe
     */
    public record Viewport(int x, int y, int width, int height) {
    }

    private WindowAspectFit() {
    }

    /**
     * Berechnet den zentrierten, verzerrungsfreien Viewport.
     *
     * @param windowWidth  Fensterbreite, positiv
     * @param windowHeight Fensterhöhe, positiv
     * @param designWidth  Entwurfsbreite, positiv
     * @param designHeight Entwurfshöhe, positiv
     * @return Viewport
     * @throws IllegalArgumentException bei nicht positiver Größe
     */
    public static Viewport fit(int windowWidth, int windowHeight, int designWidth, int designHeight) {
        if (windowWidth <= 0 || windowHeight <= 0 || designWidth <= 0 || designHeight <= 0) {
            throw new IllegalArgumentException("Größen müssen positiv sein");
        }
        double scale = Math.min((double) windowWidth / designWidth, (double) windowHeight / designHeight);
        int width = (int) Math.floor(designWidth * scale);
        int height = (int) Math.floor(designHeight * scale);
        return new Viewport((windowWidth - width) / 2, (windowHeight - height) / 2, width, height);
    }

    /**
     * Liefert die relative Abweichung des Viewport-Seitenverhältnisses vom Entwurf.
     *
     * @param viewport     Viewport
     * @param designWidth  Entwurfsbreite, positiv
     * @param designHeight Entwurfshöhe, positiv
     * @return relative Abweichung, 0 bei unverzerrter Darstellung
     */
    public static double aspectDistortion(Viewport viewport, int designWidth, int designHeight) {
        double design = (double) designWidth / designHeight;
        double actual = (double) viewport.width() / viewport.height();
        return Math.abs(actual - design) / design;
    }
}
