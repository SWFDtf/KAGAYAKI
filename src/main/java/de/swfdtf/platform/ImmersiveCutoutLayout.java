package de.swfdtf.platform;

import java.util.List;
import java.util.Objects;

/**
 * Android-Immersive-Mode und Display-Cutout-Layout ({@code #5472}).
 *
 * <p>Im Immersive-Modus werden Statusleiste und Navigationsleiste ausgeblendet; das Rendering nutzt den
 * gesamten Bildschirm ({@link #renderArea()}). Textinhalte liegen in {@link #safeArea()}: dem Bildschirm minus
 * der Cutout-Ränder (aus {@code WindowInsets.getDisplayCutout()}) und, solange sichtbar, der Systemleisten. Eine
 * Wischgeste blendet die Leisten vorübergehend ein ({@link #onSystemBarsVisibilityChanged(boolean, Insets)});
 * der Controller verlangt danach über den {@link BarsHider} das erneute Ausblenden. Nicht thread-sicher.</p>
 */
public final class ImmersiveCutoutLayout {

    /**
     * Ränder in Pixeln.
     *
     * @param left   links
     * @param top    oben
     * @param right  rechts
     * @param bottom unten
     */
    public record Insets(int left, int top, int right, int bottom) {

        /** Keine Ränder. */
        public static final Insets NONE = new Insets(0, 0, 0, 0);

        /**
         * Komponentenweises Maximum.
         *
         * @param o anderer Rand
         * @return Maximum
         */
        public Insets max(Insets o) {
            return new Insets(Math.max(left, o.left), Math.max(top, o.top), Math.max(right, o.right),
                    Math.max(bottom, o.bottom));
        }
    }

    /**
     * Rechteck in Pixeln.
     *
     * @param x      linke Kante
     * @param y      obere Kante
     * @param width  Breite
     * @param height Höhe
     */
    public record Rect(int x, int y, int width, int height) {

        /**
         * Prüft Überlappung.
         *
         * @param o anderes Rechteck
         * @return {@code true} bei positiver Schnittfläche
         */
        public boolean intersects(Rect o) {
            return x < o.x + o.width && o.x < x + width && y < o.y + o.height && o.y < y + height;
        }
    }

    /** Blendet die Systemleisten aus ({@code WindowInsetsController.hide}). */
    @FunctionalInterface
    public interface BarsHider {

        /** Fordert das Ausblenden der Systemleisten an. */
        void hideSystemBars();
    }

    private final int width;
    private final int height;
    private final BarsHider hider;
    private Insets cutout = Insets.NONE;
    private Insets visibleBars = Insets.NONE;

    /**
     * Erzeugt das Layout und fordert den Immersive-Modus an.
     *
     * @param width  Bildschirmbreite in Pixeln
     * @param height Bildschirmhöhe in Pixeln
     * @param hider  Ausblender für die Systemleisten
     */
    public ImmersiveCutoutLayout(int width, int height, BarsHider hider) {
        this.width = width;
        this.height = height;
        this.hider = Objects.requireNonNull(hider, "hider");
        hider.hideSystemBars();
    }

    /**
     * Setzt die Cutout-Ränder aus den {@code WindowInsets}.
     *
     * @param cutoutInsets sichere Ränder des Display-Cutouts
     */
    public void onCutoutInsets(Insets cutoutInsets) {
        this.cutout = Objects.requireNonNull(cutoutInsets, "cutoutInsets");
    }

    /**
     * Meldet sichtbare Systemleisten (nach Wischgeste) bzw. deren Verschwinden.
     *
     * @param visible {@code true}, wenn die Leisten (wieder) eingeblendet sind
     * @param bars    Höhe/Breite der sichtbaren Leisten
     */
    public void onSystemBarsVisibilityChanged(boolean visible, Insets bars) {
        visibleBars = visible ? Objects.requireNonNull(bars, "bars") : Insets.NONE;
        if (visible) {
            hider.hideSystemBars();
        }
    }

    /**
     * Fläche, in die gerendert wird: der gesamte Bildschirm.
     *
     * @return Vollbild-Rechteck
     */
    public Rect renderArea() {
        return new Rect(0, 0, width, height);
    }

    /**
     * Sichere Fläche für Text und Bedienelemente.
     *
     * @return Rechteck ohne Cutout und sichtbare Leisten
     */
    public Rect safeArea() {
        Insets i = cutout.max(visibleBars);
        return new Rect(i.left(), i.top(), Math.max(0, width - i.left() - i.right()),
                Math.max(0, height - i.top() - i.bottom()));
    }

    /**
     * Prüft, ob ein Textblock mit keinem Cutout-Bereich überlappt.
     *
     * @param text    Textrechteck
     * @param cutouts Cutout-Rechtecke ({@code DisplayCutout.getBoundingRects()})
     * @return {@code true}, wenn keine Überlappung
     */
    public static boolean clearOfCutouts(Rect text, List<Rect> cutouts) {
        return cutouts.stream().noneMatch(text::intersects);
    }
}
