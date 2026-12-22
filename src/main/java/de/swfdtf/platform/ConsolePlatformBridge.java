package de.swfdtf.platform;

import de.swfdtf.core.VirtualFileSystem;

/**
 * NDA-freie Konsolen-Brücke für Benutzer, Speicher, Suspend und Systemdialoge ({@code #5491}).
 *
 * <p>Proprietäre Konsolen-Ports implementieren diese Schnittstelle als separate Module; die Engine kennt nur diesen
 * Vertrag. Referenzimplementierungen sind {@link DesktopConsolePlatformBridge} und
 * {@link SimulatedConsolePlatformBridge}. Beide müssen {@code ConsolePlatformBridgeContractTest} bestehen.</p>
 */
public interface ConsolePlatformBridge {

    /**
     * Kennung des aktuell angemeldeten Benutzers.
     *
     * @return nicht leere Benutzer-ID
     */
    String userId();

    /**
     * Speicher des angemeldeten Benutzers; Dateien liegen unter {@code user://}.
     *
     * @return virtuelles Dateisystem
     */
    VirtualFileSystem storage();

    /**
     * Fragt, ob die Plattform jetzt pausieren darf (Systemmenü, Ruhezustand).
     *
     * @return {@code true}, wenn die Suspend-Anfrage angenommen wurde
     */
    boolean requestSuspend();

    /**
     * Zeigt einen Systembestätigungsdialog an.
     *
     * @param title   Titel, nicht leer
     * @param message anzuzeigender Text
     * @return {@code true}, wenn der Benutzer bestätigt hat
     * @throws IllegalArgumentException bei leerem Titel
     */
    boolean confirm(String title, String message);
}
