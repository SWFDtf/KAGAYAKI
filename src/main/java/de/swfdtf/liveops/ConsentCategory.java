package de.swfdtf.liveops;

/**
 * Getrennte Opt-in-Kategorien der Einwilligungsverwaltung nach DSGVO ({@code #5822}).
 */
public enum ConsentCategory {
    /** Anonyme Nutzungs-Telemetrie. */
    TELEMETRY,
    /** Absturzberichte. */
    CRASH_REPORTS,
    /** Abruf von Ankündigungen/News (verrät die IP-Adresse an den Server). */
    ANNOUNCEMENTS
}
