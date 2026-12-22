package de.swfdtf.platform;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

/**
 * Wählt das Geräteprofil aus Umgebungsvariablen und DMI-Daten ({@code #5452}).
 *
 * <p>Steam Deck wird erkannt, wenn mindestens eine Bedingung zutrifft:</p>
 * <ul>
 *   <li>die Umgebungsvariable {@code SteamDeck} hat den Wert {@code 1} (setzt Steam im Spielmodus),</li>
 *   <li>die DMI-Angaben nennen den Hersteller {@code Valve} und das Produkt {@code Jupiter} (LCD) oder
 *       {@code Galileo} (OLED),</li>
 *   <li>eine Gamescope-Sitzung ({@code GAMESCOPE_WAYLAND_DISPLAY} oder {@code XDG_CURRENT_DESKTOP=gamescope})
 *       läuft zusammen mit {@code SteamOS=1} oder {@code SteamGameId}.</li>
 * </ul>
 * <p>Gamescope allein genügt nicht, weil es auch auf gewöhnlichen Desktop-Rechnern läuft. Eine Streaming-Sitzung
 * ({@link RemotePlayDetector}) hat Vorrang und liefert {@link DeviceProfile#REMOTE} ({@code #5553}).</p>
 */
public final class DeviceProfileSelector {

    private static final Set<String> DECK_PRODUCTS = Set.of("jupiter", "galileo");
    private static final Path DMI_DIR = Path.of("/sys/class/dmi/id");

    private DeviceProfileSelector() {
    }

    /**
     * Lesezugriff auf die DMI-Felder des Systems.
     */
    @FunctionalInterface
    public interface Dmi {

        /**
         * Liefert ein DMI-Feld.
         *
         * @param field Feldname, z. B. {@code board_vendor} oder {@code product_name}
         * @return Wert oder {@code null}, wenn nicht lesbar
         */
        String read(String field);

        /**
         * Liefert einen Zugriff ohne DMI-Daten.
         *
         * @return Zugriff, der immer {@code null} liefert
         */
        static Dmi none() {
            return field -> null;
        }

        /**
         * Liefert den Zugriff auf {@code /sys/class/dmi/id}; unter Systemen ohne dieses Verzeichnis ist jedes Feld
         * leer.
         *
         * @return Zugriff auf das Dateisystem
         */
        static Dmi system() {
            return field -> {
                try {
                    return Files.readString(DMI_DIR.resolve(field), StandardCharsets.UTF_8).trim();
                } catch (IOException | RuntimeException e) {
                    return null;
                }
            };
        }
    }

    /**
     * Prüft, ob das Gerät ein Steam Deck ist.
     *
     * @param env Umgebungsvariablen
     * @param dmi DMI-Zugriff
     * @return {@code true} bei Steam Deck
     */
    public static boolean isSteamDeck(Map<String, String> env, Dmi dmi) {
        Objects.requireNonNull(env, "env");
        Objects.requireNonNull(dmi, "dmi");
        if ("1".equals(env.get("SteamDeck"))) {
            return true;
        }
        String vendor = lower(dmi.read("board_vendor"));
        String product = lower(dmi.read("product_name"));
        String board = lower(dmi.read("board_name"));
        if ("valve".equals(vendor) && (DECK_PRODUCTS.contains(product) || DECK_PRODUCTS.contains(board))) {
            return true;
        }
        boolean gamescope = !blank(env.get("GAMESCOPE_WAYLAND_DISPLAY"))
                || "gamescope".equals(lower(env.get("XDG_CURRENT_DESKTOP")));
        return gamescope && ("1".equals(env.get("SteamOS")) || !blank(env.get("SteamGameId")));
    }

    /**
     * Wählt das Profil.
     *
     * @param env Umgebungsvariablen
     * @param dmi DMI-Zugriff
     * @return {@link DeviceProfile#REMOTE}, {@link DeviceProfile#STEAM_DECK} oder {@link DeviceProfile#DESKTOP}
     */
    public static DeviceProfile select(Map<String, String> env, Dmi dmi) {
        if (RemotePlayDetector.isRemoteSession(env)) {
            return DeviceProfile.REMOTE;
        }
        return isSteamDeck(env, dmi) ? DeviceProfile.STEAM_DECK : DeviceProfile.DESKTOP;
    }

    /**
     * Wählt das Profil des laufenden Prozesses.
     *
     * @return gewähltes Profil
     */
    public static DeviceProfile detectCurrent() {
        return select(System.getenv(), Dmi.system());
    }

    private static String lower(String value) {
        return value == null ? "" : value.trim().toLowerCase(Locale.ROOT);
    }

    private static boolean blank(String value) {
        return value == null || value.isBlank();
    }
}
