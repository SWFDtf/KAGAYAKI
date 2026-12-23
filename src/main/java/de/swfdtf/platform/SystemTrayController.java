package de.swfdtf.platform;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Steuert das Tray-Symbol für Idle- und Hintergrundspiele ({@code #5573}).
 *
 * <p>Die Klasse hält den Zustand (im Tray oder sichtbar) und das Schnellmenü. Das native Symbol liefert ein
 * {@link Backend}. Dieses Projekt enthält kein Backend für Windows, Linux oder macOS; ohne eines bleibt das Ziel
 * teilweise erfüllt.</p>
 */
public final class SystemTrayController {

    /** Native Anbindung des Tray-Symbols. */
    public interface Backend {

        /**
         * Zeigt das Symbol mit Hinweistext.
         *
         * @param tooltip Hinweistext
         */
        void showIcon(String tooltip);

        /** Entfernt das Symbol. */
        void hideIcon();
    }

    /**
     * Eintrag des Schnellmenüs.
     *
     * @param id     eindeutige Kennung
     * @param label  Anzeigetext
     * @param action auszuführende Aktion
     */
    public record QuickMenuItem(String id, String label, Runnable action) {

        /** Prüft die Felder. */
        public QuickMenuItem {
            Objects.requireNonNull(id, "id");
            Objects.requireNonNull(label, "label");
            Objects.requireNonNull(action, "action");
        }
    }

    private final Backend backend;
    private final List<QuickMenuItem> quickMenu;
    private boolean inTray;

    /**
     * Erzeugt den Controller.
     *
     * @param backend   natives Backend
     * @param quickMenu Schnellmenü in Anzeigereihenfolge
     */
    public SystemTrayController(Backend backend, List<QuickMenuItem> quickMenu) {
        this.backend = Objects.requireNonNull(backend, "backend");
        this.quickMenu = List.copyOf(quickMenu);
    }

    /**
     * Minimiert in den Tray. Ein zweiter Aufruf ohne Wiederherstellung bleibt wirkungslos.
     *
     * @param tooltip Hinweistext des Symbols
     */
    public void minimizeToTray(String tooltip) {
        if (!inTray) {
            backend.showIcon(Objects.requireNonNull(tooltip, "tooltip"));
            inTray = true;
        }
    }

    /** Stellt das Fenster wieder her und entfernt das Symbol. Ohne vorheriges Minimieren ohne Wirkung. */
    public void restore() {
        if (inTray) {
            backend.hideIcon();
            inTray = false;
        }
    }

    /**
     * Gibt an, ob das Spiel im Tray liegt.
     *
     * @return {@code true} nach {@link #minimizeToTray(String)} bis {@link #restore()}
     */
    public boolean isInTray() {
        return inTray;
    }

    /**
     * Führt einen Schnellmenü-Eintrag aus.
     *
     * @param itemId Kennung des Eintrags
     * @return {@code true}, wenn der Eintrag existiert und ausgeführt wurde
     */
    public boolean activate(String itemId) {
        Optional<QuickMenuItem> item = quickMenu.stream().filter(i -> i.id().equals(itemId)).findFirst();
        item.ifPresent(i -> i.action().run());
        return item.isPresent();
    }

    /**
     * Liefert das Schnellmenü.
     *
     * @return unveränderliche Liste der Einträge
     */
    public List<QuickMenuItem> quickMenu() {
        return quickMenu;
    }
}
