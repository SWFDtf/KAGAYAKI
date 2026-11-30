package de.swfdtf.xr;

/**
 * Sitzungszustände nach OpenXR {@code XrSessionState} ({@code #6023}).
 */
public enum XrSessionState {
    /** Unbekannt bzw. noch nicht gemeldet. */
    UNKNOWN,
    /** Sitzung angelegt, Laufzeit wartet. */
    IDLE,
    /** Laufzeit bereit; die Anwendung soll {@code xrBeginSession} aufrufen. */
    READY,
    /** Frame-Schleife mit der Laufzeit synchronisiert, nichts sichtbar. */
    SYNCHRONIZED,
    /** Inhalte sichtbar, aber ohne Eingabefokus. */
    VISIBLE,
    /** Inhalte sichtbar mit Eingabefokus. */
    FOCUSED,
    /** Anwendung soll {@code xrEndSession} aufrufen. */
    STOPPING,
    /** Sitzung geht verloren (z. B. Gerät getrennt); Instanz neu aufbauen. */
    LOSS_PENDING,
    /** Anwendung soll die Sitzung zerstören und beenden. */
    EXITING;

    /**
     * Gibt an, ob in diesem Zustand Frames gerendert und abgegeben werden sollen.
     *
     * @return {@code true} für {@link #VISIBLE} und {@link #FOCUSED}
     */
    public boolean shouldRender() {
        return this == VISIBLE || this == FOCUSED;
    }

    /**
     * Gibt an, ob die Frame-Schleife ({@code xrWaitFrame}/{@code xrEndFrame}) laufen muss.
     *
     * @return {@code true} zwischen {@code xrBeginSession} und {@code xrEndSession}
     */
    public boolean frameLoopActive() {
        return this == READY || this == SYNCHRONIZED || this == VISIBLE || this == FOCUSED || this == STOPPING;
    }
}
