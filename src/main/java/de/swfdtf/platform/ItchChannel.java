package de.swfdtf.platform;

import java.util.Locale;

/**
 * itch.io-Channel eines Build-Ziels ({@code #2838}): {@code win-x64}, {@code win-arm64}, {@code osx-universal},
 * {@code linux-x64}, {@code linux-arm64}. Die Namen enthalten OS- und Architektur-Token, an denen itch.io beim Push
 * die Plattform des Channels automatisch erkennt (Auto-Tagging). Das Ziel stammt aus dem {@code <os>-<arch>}-Triple
 * von {@code -Ptarget} (Gradle-Task {@code buildTarget}) bzw. aus {@code os.name}/{@code os.arch}, wie es
 * {@code build.gradle} für die Natives ermittelt.
 *
 * @param name     Channel-Name
 * @param platform {@code windows}, {@code osx} oder {@code linux} (Wert des {@code platform}-Felds im
 *                 Manifest {@code .itch.toml})
 */
public record ItchChannel(String name, String platform) {

    /**
     * Leitet den Channel aus einem Triple ab.
     *
     * @param triple {@code <os>-<arch>}, z. B. {@code windows-x86_64}, {@code macos-arm64}, {@code linux-x64}
     * @return Channel
     * @throws IllegalArgumentException bei unbekanntem Triple oder nicht von itch.io-Desktop-Channels abgedeckten
     *                                  Zielen (Web, Android, iOS)
     */
    public static ItchChannel fromTriple(String triple) {
        String text = triple == null ? "" : triple.trim().toLowerCase(Locale.ROOT);
        int dash = text.indexOf('-');
        if (dash <= 0 || dash == text.length() - 1) {
            throw new IllegalArgumentException("Erwartet <os>-<arch>, erhalten: '" + triple + "'");
        }
        return of(text.substring(0, dash), text.substring(dash + 1));
    }

    /**
     * Leitet den Channel aus Betriebssystem- und Architekturnamen ab (Werte von {@code os.name}/{@code os.arch}
     * oder Triple-Bestandteile).
     *
     * @param os   Betriebssystemname
     * @param arch Architekturname
     * @return Channel
     * @throws IllegalArgumentException bei nicht unterstützter Kombination
     */
    public static ItchChannel of(String os, String arch) {
        String o = os.toLowerCase(Locale.ROOT);
        String a = arch.toLowerCase(Locale.ROOT);
        boolean arm = a.contains("aarch64") || a.contains("arm64");
        boolean x64 = a.equals("x64") || a.equals("x86_64") || a.equals("amd64") || a.equals("x86-64");
        if (o.startsWith("win")) {
            if (arm) {
                return new ItchChannel("win-arm64", "windows");
            }
            if (x64) {
                return new ItchChannel("win-x64", "windows");
            }
        } else if (o.startsWith("mac") || o.startsWith("osx") || o.startsWith("darwin")) {
            if (arm || x64 || a.equals("universal")) {
                return new ItchChannel("osx-universal", "osx");
            }
        } else if (o.startsWith("linux")) {
            if (arm) {
                return new ItchChannel("linux-arm64", "linux");
            }
            if (x64) {
                return new ItchChannel("linux-x64", "linux");
            }
        }
        throw new IllegalArgumentException("Kein itch.io-Desktop-Channel für " + os + "-" + arch);
    }

    /**
     * Ermittelt den Channel des laufenden Systems.
     *
     * @return Channel des Hosts
     */
    public static ItchChannel host() {
        return of(System.getProperty("os.name", ""), System.getProperty("os.arch", ""));
    }
}
