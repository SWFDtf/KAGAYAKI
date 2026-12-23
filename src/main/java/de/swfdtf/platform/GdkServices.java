package de.swfdtf.platform;

/**
 * Dienste der Xbox-GDK-Laufzeit, die {@link GdkBridge} benötigt ({@code #5523}).
 *
 * <p>Die native Anbindung an die GDK-Nutzer-, Connected-Storage- und Suspend-Dienste setzt Windows mit installiertem
 * GDK voraus und liegt außerhalb dieses Repositories. Tests verwenden einen Simulator, der diese Schnittstelle
 * erfüllt.</p>
 */
public interface GdkServices {

    /**
     * Kennung des angemeldeten GDK-Nutzers.
     *
     * @return nicht leere Nutzer-ID
     */
    String currentUserId();

    /**
     * Fragt, ob das System jetzt suspendieren darf.
     *
     * @return {@code true}, wenn Suspend erlaubt ist
     */
    boolean suspendAllowed();

    /**
     * Zeigt einen Systembestätigungsdialog an.
     *
     * @param title   Titel, nicht leer
     * @param message anzuzeigender Text
     * @return {@code true}, wenn der Nutzer bestätigt hat
     */
    boolean confirm(String title, String message);
}
