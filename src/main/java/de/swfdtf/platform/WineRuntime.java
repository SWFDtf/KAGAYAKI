package de.swfdtf.platform;

import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.BooleanSupplier;

/**
 * Erkennt, ob der Windows-Build unter Wine oder Proton läuft ({@code #5554}).
 *
 * <p>Unter Wine sind manche DWM- und Taskleistenfunktionen nicht implementiert; {@link DarkTitleBar} und
 * {@link TaskbarProgress} rufen sie dann nicht auf.</p>
 */
public final class WineRuntime {

    private WineRuntime() {
    }

    /**
     * Prüft die Merkmale. Außerhalb von Windows ist das Ergebnis immer {@code false}.
     *
     * @param os             Betriebssystem, das die JVM meldet
     * @param env            Umgebungsvariablen
     * @param ntdllExportsWine liefert, ob {@code ntdll.dll} das Symbol {@code wine_get_version} exportiert
     * @return {@code true} unter Wine oder Proton
     */
    public static boolean detect(HostOs os, Map<String, String> env, BooleanSupplier ntdllExportsWine) {
        Objects.requireNonNull(os, "os");
        Objects.requireNonNull(env, "env");
        Objects.requireNonNull(ntdllExportsWine, "ntdllExportsWine");
        if (os != HostOs.WINDOWS) {
            return false;
        }
        return env.containsKey("STEAM_COMPAT_DATA_PATH") || env.containsKey("WINEPREFIX")
                || env.containsKey("WINEDLLPATH") || ntdllExportsWine.getAsBoolean();
    }

    /**
     * Prüft den laufenden Prozess.
     *
     * @return {@code true} unter Wine oder Proton
     */
    public static boolean isCurrentProcess() {
        return detect(HostOs.current(), System.getenv(), () -> FfmLibrary.open(List.of("ntdll"))
                .map(library -> library.has("wine_get_version")).orElse(false));
    }
}
