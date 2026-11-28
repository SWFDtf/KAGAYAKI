package de.swfdtf.core;

import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;

/**
 * Plattformabhängige physische Orte hinter {@code user://} und {@code cache://} ({@code #5424}).
 *
 * @param userDir  Verzeichnis für persistente Nutzerdaten
 * @param cacheDir Verzeichnis für verwerfbare Cache-Daten
 */
public record VfsPlatformPaths(Path userDir, Path cacheDir) {

    /**
     * Konventionelle Desktop-Orte je Betriebssystem.
     *
     * <ul>
     *   <li>macOS: {@code ~/Library/Application Support/<app>}, {@code ~/Library/Caches/<app>}</li>
     *   <li>Windows: {@code %APPDATA%\<app>}, {@code %LOCALAPPDATA%\<app>\Cache}</li>
     *   <li>Linux/sonstige: {@code $XDG_DATA_HOME/<app>} bzw. {@code ~/.local/share/<app>},
     *       {@code $XDG_CACHE_HOME/<app>} bzw. {@code ~/.cache/<app>}</li>
     * </ul>
     *
     * @param osName   Wert von {@code os.name}
     * @param userHome Wert von {@code user.home}
     * @param env      Umgebungsvariablen
     * @param appId    Anwendungskennung (Verzeichnisname)
     * @return aufgelöste Orte
     */
    public static VfsPlatformPaths desktop(String osName, String userHome, Map<String, String> env, String appId) {
        String os = osName.toLowerCase(Locale.ROOT);
        Path home = Path.of(userHome);
        if (os.contains("mac") || os.contains("darwin")) {
            return new VfsPlatformPaths(home.resolve("Library/Application Support").resolve(appId),
                    home.resolve("Library/Caches").resolve(appId));
        }
        if (os.contains("win")) {
            Path roaming = envPath(env, "APPDATA", home.resolve("AppData/Roaming"));
            Path local = envPath(env, "LOCALAPPDATA", home.resolve("AppData/Local"));
            return new VfsPlatformPaths(roaming.resolve(appId), local.resolve(appId).resolve("Cache"));
        }
        Path data = envPath(env, "XDG_DATA_HOME", home.resolve(".local/share"));
        Path cache = envPath(env, "XDG_CACHE_HOME", home.resolve(".cache"));
        return new VfsPlatformPaths(data.resolve(appId), cache.resolve(appId));
    }

    /**
     * Desktop-Orte für den laufenden Prozess.
     *
     * @param appId Anwendungskennung
     * @return aufgelöste Orte
     */
    public static VfsPlatformPaths currentDesktop(String appId) {
        return desktop(System.getProperty("os.name", ""), System.getProperty("user.home", "."), System.getenv(),
                appId);
    }

    private static Path envPath(Map<String, String> env, String key, Path fallback) {
        String value = env.get(key);
        return value == null || value.isBlank() ? fallback : Path.of(value);
    }
}
