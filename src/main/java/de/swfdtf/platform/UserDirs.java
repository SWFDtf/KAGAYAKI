package de.swfdtf.platform;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Benutzerverzeichnis-Auflöser für Spielstände, Konfiguration, Cache und Zustandsdaten ({@code #5434}).
 *
 * <p>Folgt je Betriebssystem den Konventionen:</p>
 * <ul>
 *   <li>Linux/BSD: XDG Base Directory Specification ({@code XDG_DATA_HOME}, {@code XDG_CONFIG_HOME},
 *       {@code XDG_CACHE_HOME}, {@code XDG_STATE_HOME}); nicht gesetzte, leere oder relative Werte werden gemäß
 *       Spezifikation ignoriert und durch {@code ~/.local/share}, {@code ~/.config}, {@code ~/.cache} bzw.
 *       {@code ~/.local/state} ersetzt.</li>
 *   <li>Windows: {@code %APPDATA%} für Daten und Konfiguration, {@code %LOCALAPPDATA%} für Cache und Zustand.</li>
 *   <li>macOS: {@code ~/Library/Application Support}, {@code ~/Library/Preferences} und
 *       {@code ~/Library/Caches}.</li>
 * </ul>
 *
 * @param dataDir   persistente Nutzerdaten
 * @param configDir Konfiguration
 * @param cacheDir  verwerfbarer Cache
 * @param stateDir  Laufzeitzustand (Logs, zuletzt geöffnet)
 */
public record UserDirs(Path dataDir, Path configDir, Path cacheDir, Path stateDir) {

    /** Unterordner der Spielstände innerhalb von {@link #dataDir()}. */
    public static final String SAVES_FOLDER = "saves";

    /**
     * Löst die Verzeichnisse für ein Betriebssystem auf.
     *
     * @param osName   Wert von {@code os.name}
     * @param userHome Wert von {@code user.home}
     * @param env      Umgebungsvariablen
     * @param appId    Anwendungskennung (Verzeichnisname)
     * @return aufgelöste Verzeichnisse
     */
    public static UserDirs resolve(String osName, String userHome, Map<String, String> env, String appId) {
        Objects.requireNonNull(osName, "osName");
        Objects.requireNonNull(userHome, "userHome");
        Objects.requireNonNull(env, "env");
        Objects.requireNonNull(appId, "appId");
        String os = osName.toLowerCase(Locale.ROOT);
        Path home = Path.of(userHome);
        if (os.contains("mac") || os.contains("darwin")) {
            Path library = home.resolve("Library");
            return new UserDirs(library.resolve("Application Support").resolve(appId),
                    library.resolve("Preferences").resolve(appId),
                    library.resolve("Caches").resolve(appId),
                    library.resolve("Application Support").resolve(appId).resolve("State"));
        }
        if (os.contains("win")) {
            Path roaming = absoluteEnv(env, "APPDATA", home.resolve("AppData").resolve("Roaming"));
            Path local = absoluteEnv(env, "LOCALAPPDATA", home.resolve("AppData").resolve("Local"));
            return new UserDirs(roaming.resolve(appId), roaming.resolve(appId).resolve("Config"),
                    local.resolve(appId).resolve("Cache"), local.resolve(appId).resolve("State"));
        }
        return new UserDirs(
                absoluteEnv(env, "XDG_DATA_HOME", home.resolve(".local").resolve("share")).resolve(appId),
                absoluteEnv(env, "XDG_CONFIG_HOME", home.resolve(".config")).resolve(appId),
                absoluteEnv(env, "XDG_CACHE_HOME", home.resolve(".cache")).resolve(appId),
                absoluteEnv(env, "XDG_STATE_HOME", home.resolve(".local").resolve("state")).resolve(appId));
    }

    /**
     * Löst die Verzeichnisse für den laufenden Prozess auf.
     *
     * @param appId Anwendungskennung
     * @return aufgelöste Verzeichnisse
     */
    public static UserDirs current(String appId) {
        return resolve(System.getProperty("os.name", ""), System.getProperty("user.home", "."), System.getenv(),
                appId);
    }

    /**
     * Verzeichnis der Spielstände.
     *
     * @return {@code dataDir/saves}
     */
    public Path saveDir() {
        return dataDir.resolve(SAVES_FOLDER);
    }

    // Relative oder leere Werte sind nach XDG-Spezifikation ungültig und werden ignoriert.
    private static Path absoluteEnv(Map<String, String> env, String key, Path fallback) {
        String value = env.get(key);
        if (value == null || value.isBlank()) {
            return fallback;
        }
        Path path = Path.of(value);
        return isAbsolute(value, path) ? path : fallback;
    }

    // Windows-Pfade wie C:\x gelten auch auf einem Nicht-Windows-Host als absolut (Test-Hosts).
    private static boolean isAbsolute(String raw, Path path) {
        return path.isAbsolute() || (raw.length() > 2 && Character.isLetter(raw.charAt(0)) && raw.charAt(1) == ':');
    }
}
