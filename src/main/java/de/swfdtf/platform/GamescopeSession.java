package de.swfdtf.platform;

import de.swfdtf.core.EngineConfig;

import java.util.Locale;
import java.util.Map;
import java.util.Objects;

/**
 * Kooperation mit dem Compositor Gamescope ({@code #5555}): In einer Gamescope-Sitzung begrenzt allein der
 * Compositor die Bildrate. Die Engine schaltet VSync ein, wodurch ihr eigener Software-Begrenzer entfällt.
 *
 * <p>Gamescope gibt die Zielrate nicht als Umgebungsvariable weiter; sie wirkt über das Blockieren des
 * Buffer-Swaps. HDR-Wunsch wird aus {@code DXVK_HDR} bzw. {@code ENABLE_HDR_WSI} gelesen; die Engine hat noch
 * keine HDR-Ausgabe.</p>
 *
 * @param active       {@code true} in einer Gamescope-Sitzung
 * @param hdrRequested {@code true}, wenn die Sitzung HDR anfordert
 */
public record GamescopeSession(boolean active, boolean hdrRequested) {

    /**
     * Liest die Sitzung aus der Umgebung.
     *
     * @param env Umgebungsvariablen
     * @return erkannte Sitzung
     */
    public static GamescopeSession detect(Map<String, String> env) {
        Objects.requireNonNull(env, "env");
        boolean active = !env.getOrDefault("GAMESCOPE_WAYLAND_DISPLAY", "").isBlank()
                || "gamescope".equals(env.getOrDefault("XDG_CURRENT_DESKTOP", "").toLowerCase(Locale.ROOT));
        boolean hdr = active && ("1".equals(env.get("DXVK_HDR")) || "1".equals(env.get("ENABLE_HDR_WSI")));
        return new GamescopeSession(active, hdr);
    }

    /**
     * Passt die Konfiguration an, damit kein zweites Frame-Limit entsteht.
     *
     * @param config Engine-Konfiguration
     * @return Konfiguration mit VSync in einer Gamescope-Sitzung, sonst unverändert
     */
    public EngineConfig apply(EngineConfig config) {
        Objects.requireNonNull(config, "config");
        return active ? config.toBuilder().vsync(true).build() : config;
    }
}
