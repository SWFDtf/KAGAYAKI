package de.swfdtf.platform;

/**
 * Pflichtereignisse für Plattformzertifizierungen ({@code #5493}).
 */
public enum CertificationEvent {

    /** Der angemeldete Nutzer wurde gewechselt. */
    USER_SWITCH,

    /** Das System meldet, dass Speicherplatz knapp ist oder ein Speichersymbol angezeigt wird. */
    STORAGE_NOTICE,

    /** Die Netzwerkverbindung ist verloren gegangen. */
    NETWORK_LOSS,

    /** Das Systemmenü hat die Anwendung pausiert. */
    SYSTEM_MENU_PAUSE
}
