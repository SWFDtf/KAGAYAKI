package de.swfdtf.platform;

import de.swfdtf.core.DeviceTextScale;
import de.swfdtf.core.EngineAPI;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Erkennt Streaming-Sitzungen (Steam Remote Play, Sunshine, Windows-Remotedesktop) und vergrößert die Schrift
 * ({@code #5553}).
 *
 * <p>Ausgewertet werden nur Umgebungsvariablen des Spielprozesses: {@code SteamStreaming=1},
 * {@code SUNSHINE_CLIENT_WIDTH} und {@code SESSIONNAME=RDP-…}. Ein Stream, der erst nach dem Spielstart beginnt,
 * wird dadurch nicht erkannt.</p>
 */
public final class RemotePlayDetector {

    private RemotePlayDetector() {
    }

    /**
     * Prüft, ob der Prozess in einer Streaming-Sitzung läuft.
     *
     * @param env Umgebungsvariablen
     * @return {@code true} bei Streaming-Sitzung
     */
    public static boolean isRemoteSession(Map<String, String> env) {
        Objects.requireNonNull(env, "env");
        return "1".equals(env.get("SteamStreaming"))
                || !env.getOrDefault("SUNSHINE_CLIENT_WIDTH", "").isBlank()
                || env.getOrDefault("SESSIONNAME", "").toUpperCase(Locale.ROOT).startsWith("RDP-");
    }

    /**
     * Registriert in einer Streaming-Sitzung den Schriftfaktor des Profils {@code remote} an der Engine.
     *
     * @param api Engine-API, vor dem Start
     * @param env Umgebungsvariablen
     * @return {@code true}, wenn das Profil aktiviert wurde
     */
    public static boolean apply(EngineAPI api, Map<String, String> env) {
        Objects.requireNonNull(api, "api");
        if (!isRemoteSession(env)) {
            return false;
        }
        api.registerService(DeviceTextScale.class, new DeviceTextScale(DeviceProfile.REMOTE.fontScale()));
        api.getLogger().info("Platform", "Geräteprofil " + DeviceProfile.REMOTE_NAME + " aktiv");
        return true;
    }
}
