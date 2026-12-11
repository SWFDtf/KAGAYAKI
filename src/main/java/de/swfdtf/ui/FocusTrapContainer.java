package de.swfdtf.ui;

import java.util.List;

/**
 * Fokus-Käfig für Modals, Popovers und Drawer ({@code #1841}).
 *
 * <p>Solange der Container sichtbar und aktiv ist, bewegt der {@link ScreenManager} den Tastatur- und
 * Gamepad-Fokus (Tab, {@code Shift+Tab}, Pfeile, D-Pad, Stick) ausschließlich innerhalb dieses Teilbaums; liegt
 * der Fokus beim Aktivieren außerhalb, wird er hineingezogen. Bei mehreren aktiven Käfigen gewinnt der zuletzt
 * hinzugefügte, bei Verschachtelung der innerste. Kinder füllen den Inhaltsbereich.</p>
 */
public class FocusTrapContainer extends UiNode {

    private boolean trapActive = true;

    /** Erzeugt einen aktiven Fokus-Käfig. */
    public FocusTrapContainer() {
    }

    /**
     * Schaltet den Käfig ein oder aus (z. B. für einen eingeklappten, noch sichtbaren Drawer).
     *
     * @param active neuer Zustand
     */
    public void setTrapActive(boolean active) {
        this.trapActive = active;
    }

    /**
     * Liefert, ob der Käfig eingeschaltet ist.
     *
     * @return {@code true} wenn aktiv
     */
    public boolean isTrapActive() {
        return trapActive;
    }

    /**
     * Sucht den wirksamen Käfig eines Baums.
     *
     * @param node Wurzel (darf {@code null} sein)
     * @return wirksamer Käfig oder {@code null}
     */
    public static FocusTrapContainer findActive(UiNode node) {
        if (node == null || !node.isVisible() || !node.isEnabled()) {
            return null;
        }
        List<UiNode> children = node.getChildren();
        for (int i = children.size() - 1; i >= 0; i--) {
            FocusTrapContainer nested = findActive(children.get(i));
            if (nested != null) {
                return nested;
            }
        }
        return node instanceof FocusTrapContainer trap && trap.trapActive ? trap : null;
    }
}
