package de.swfdtf.platform;

import java.nio.file.Path;
import java.util.Map;

/**
 * Konventionsort für Logdateien je Betriebssystem ({@code #5507}).
 */
public final class PlatformLogDirectory {

    private PlatformLogDirectory() {
    }

    /**
     * Löst den Logordner auf.
     *
     * <ul>
     *   <li>macOS: {@code ~/Library/Logs/<app>}</li>
     *   <li>Windows: {@code %LOCALAPPDATA%\<app>\Logs}</li>
     *   <li>Linux/sonstige: {@code $XDG_STATE_HOME/<app>/logs} bzw. {@code ~/.local/state/<app>/logs}</li>
     * </ul>
     *
     * @param os       Betriebssystemfamilie
     * @param userHome Wert von {@code user.home}
     * @param env      Umgebungsvariablen
     * @param appId    Anwendungskennung (Verzeichnisname)
     * @return Logordner (nicht zwingend vorhanden)
     */
    public static Path resolve(HostOs os, String userHome, Map<String, String> env, String appId) {
        Path home = Path.of(userHome);
        return switch (os) {
            case MACOS -> home.resolve("Library/Logs").resolve(appId);
            case WINDOWS -> envPath(env, "LOCALAPPDATA", home.resolve("AppData/Local")).resolve(appId).resolve("Logs");
            case LINUX, OTHER -> envPath(env, "XDG_STATE_HOME", home.resolve(".local/state")).resolve(appId)
                    .resolve("logs");
        };
    }

    /**
     * Logordner des laufenden Prozesses.
     *
     * @param appId Anwendungskennung
     * @return Logordner
     */
    public static Path current(String appId) {
        return resolve(HostOs.current(), System.getProperty("user.home", "."), System.getenv(), appId);
    }

    private static Path envPath(Map<String, String> env, String key, Path fallback) {
        String value = env.get(key);
        // Relative XDG-Werte sind laut Spezifikation zu ignorieren.
        return value == null || value.isBlank() || !Path.of(value).isAbsolute() ? fallback : Path.of(value);
    }
}
