package de.swfdtf.ui;

/**
 * Regelt, wann ein Tooltip erscheint ({@code #1961}): Beim ersten Ziel nach der eingestellten Verzögerung; ist schon
 * einer offen (oder gerade geschlossen), öffnet der eines Nachbarn derselben Gruppe sofort. Gruppe ist der gemeinsame
 * Elternknoten, z. B. eine Werkzeugleiste.
 */
public final class TooltipLockManager {

    /** Größte einstellbare Verzögerung. */
    public static final double MAX_DELAY_SECONDS = 1.5;
    /** So lange bleibt die Sofortöffnung nach dem Verlassen erhalten, etwa im Spalt zwischen zwei Icons. */
    public static final double GRACE_SECONDS = 0.3;

    private double delay = ScreenManager.TOOLTIP_HOVER_DELAY_SECONDS;
    private UiNode target;
    private double elapsed;
    private UiNode lockedGroup;
    private double sinceShown;

    /** Erzeugt den Verwalter mit der bisherigen Standard-Verzögerung. */
    public TooltipLockManager() {
    }

    /**
     * Setzt die globale Einblendverzögerung.
     *
     * @param seconds Sekunden, auf 0 bis {@value #MAX_DELAY_SECONDS} geklemmt
     */
    public void setDelaySeconds(double seconds) {
        delay = Math.clamp(seconds, 0.0, MAX_DELAY_SECONDS);
    }

    /**
     * Globale Einblendverzögerung.
     *
     * @return Sekunden
     */
    public double getDelaySeconds() {
        return delay;
    }

    /** Vergisst Ziel und Gruppe. */
    public void reset() {
        target = null;
        lockedGroup = null;
        elapsed = 0.0;
    }

    /**
     * Schreibt die Zeit fort.
     *
     * @param hit Knoten mit Tooltip unter Zeiger oder Tastaturfokus, sonst {@code null}
     * @param dt  Sekunden
     * @return Knoten, dessen Tooltip jetzt sichtbar ist, oder {@code null}
     */
    public UiNode update(UiNode hit, double dt) {
        boolean changed = hit != target;
        target = hit;
        elapsed = changed ? 0.0 : elapsed + Math.max(0.0, dt);
        boolean locked = lockedGroup != null && sinceShown <= GRACE_SECONDS;
        if (hit == null || elapsed < delay && !(locked && hit.getParent() == lockedGroup)) {
            sinceShown += Math.max(0.0, dt);
            return null;
        }
        lockedGroup = hit.getParent();
        sinceShown = 0.0;
        return hit;
    }
}
