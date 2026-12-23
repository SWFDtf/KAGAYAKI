package de.swfdtf.ui;

/**
 * Schwebendes Referenz-Overlay über dem Studio-Arbeitsbereich mit Click-Through-Umschaltung ({@code #1376}).
 *
 * <p>Ist Click-Through aktiv, verbraucht das Overlay keine Mausklicks: der {@link ScreenManager} reicht sie an
 * den Screen darunter weiter. Ohne Click-Through liegt das Overlay über dem Canvas und fängt Klicks in seinen
 * Grenzen ab. Die Deckkraft wird als Alpha des Knotens gesetzt.</p>
 */
public class ReferenceOverlayNode extends UiNode {

    private boolean clickThrough;

    /** Erzeugt ein Overlay ohne Click-Through. */
    public ReferenceOverlayNode() {
        // Standardzustand: Overlay fängt Klicks ab.
    }

    /**
     * Liefert, ob Mausklicks durch das Overlay hindurchgehen.
     *
     * @return {@code true} bei Click-Through
     */
    public boolean isClickThrough() {
        return clickThrough;
    }

    /**
     * Schaltet das Click-Through um.
     *
     * @param enabled {@code true} leitet Klicks an den darunterliegenden Canvas weiter
     */
    public void setClickThrough(boolean enabled) {
        this.clickThrough = enabled;
    }

    /**
     * Setzt die Deckkraft des Overlays.
     *
     * @param opacity Wert in {@code [0, 1]}, außerhalb wird begrenzt
     */
    public void setOpacity(float opacity) {
        setAlpha(Math.clamp(opacity, 0.0f, 1.0f));
    }

    @Override
    protected boolean onMouseDown(float lx, float ly, int button) {
        return !clickThrough;
    }
}
