package de.swfdtf.platform;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/**
 * Erkennt ChromeOS über die Release-Datei und liefert das passende Fensterverhalten ({@code #5532}).
 *
 * <p>ChromeOS legt in {@code lsb-release} die Zeile {@code CHROMEOS_RELEASE_NAME=…} ab. Ist sie vorhanden, startet
 * das Spiel im freien Fenstermodus mit Maus-Hover und dem Tastatur-Standardlayout von ChromeOS. Ohne die Zeile
 * bleibt das bisherige Verhalten erhalten.</p>
 *
 * <p><b>Nicht belegt:</b> Die Abnahme verlangt den Start im ChromeOS-Emulator. Die Erkennung der
 * Android-Laufzeit über Systemfunktionen fehlt; sie braucht das Android-SDK, das auf diesem Rechner nicht
 * vorhanden ist. Getestet wird die Datei-Erkennung mit simulierten Release-Dateien.</p>
 */
public final class ChromeOsWindowPolicy {

    /** Schlüssel in der Release-Datei, der nur auf ChromeOS gesetzt ist. */
    public static final String RELEASE_KEY = "CHROMEOS_RELEASE_NAME";

    /**
     * Fensterverhalten.
     *
     * @param freeWindowed          {@code true} für freien Fenstermodus mit Skalierung
     * @param hoverEnabled          {@code true}, wenn Maus-Hover aktiv ist
     * @param chromeKeyboardLayout  {@code true} für das ChromeOS-Tastatur-Standardlayout
     */
    public record WindowPolicy(boolean freeWindowed, boolean hoverEnabled, boolean chromeKeyboardLayout) {
    }

    private ChromeOsWindowPolicy() {
    }

    /**
     * Prüft, ob die Release-Datei den ChromeOS-Schlüssel enthält.
     *
     * @param lsbRelease Pfad zur Release-Datei, z. B. {@code /etc/lsb-release}
     * @return {@code true} bei ChromeOS, {@code false} bei fehlender oder nicht lesbarer Datei
     */
    public static boolean isChromeOs(Path lsbRelease) {
        if (lsbRelease == null || !Files.isRegularFile(lsbRelease)) {
            return false;
        }
        try {
            return hasReleaseKey(Files.readAllLines(lsbRelease, StandardCharsets.UTF_8));
        } catch (IOException ignored) {
            return false;
        }
    }

    /**
     * Prüft Zeilen einer Release-Datei auf den ChromeOS-Schlüssel.
     *
     * @param lines Zeilen der Datei
     * @return {@code true}, wenn eine Zeile mit dem Schlüssel und einem Wert beginnt
     */
    static boolean hasReleaseKey(List<String> lines) {
        String prefix = RELEASE_KEY + "=";
        return lines.stream().map(String::strip)
                .anyMatch(line -> line.startsWith(prefix) && line.length() > prefix.length());
    }

    /**
     * Liefert das Fensterverhalten für die Erkennung.
     *
     * @param chromeOs {@code true} bei ChromeOS
     * @return Fensterverhalten
     */
    public static WindowPolicy policyFor(boolean chromeOs) {
        return new WindowPolicy(chromeOs, chromeOs, chromeOs);
    }
}
