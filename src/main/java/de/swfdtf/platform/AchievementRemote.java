package de.swfdtf.platform;

/**
 * Entfernter Erfolgsdienst einer Plattform, z. B. Steam, Game Center oder Google Play Games ({@code #5495}).
 *
 * <p>Die Schnittstelle ist bewusst klein: sie fragt den Zustand einer Kennung ab, damit
 * {@link PlatformAchievementService} Meldungen idempotent wiederholen kann, ohne doppelt zu melden.</p>
 */
public interface AchievementRemote {

    /**
     * Anzeigename des Dienstes.
     *
     * @return Name, nicht leer
     */
    String name();

    /**
     * Ob der Dienst gerade erreichbar ist.
     *
     * @return {@code true} bei bestehender Verbindung
     */
    boolean isReachable();

    /**
     * Ob der Dienst die Kennung bereits als freigeschaltet führt.
     *
     * @param achievementId Erfolgskennung
     * @return {@code true}, wenn bereits gemeldet
     */
    boolean isUnlocked(String achievementId);

    /**
     * Meldet eine Freischaltung an den Dienst.
     *
     * @param achievementId Erfolgskennung
     * @throws IllegalStateException wenn der Dienst nicht erreichbar ist
     */
    void unlock(String achievementId);
}
