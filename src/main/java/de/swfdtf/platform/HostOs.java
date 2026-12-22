package de.swfdtf.platform;

import java.util.Locale;

/**
 * Betriebssystemfamilie des Hosts für die Desktop-Integrationen ({@code #5456} bis {@code #5460}).
 *
 * <p>Erkannt wird über {@code os.name}; alle übrigen Systeme ergeben {@link #OTHER}.</p>
 */
public enum HostOs {
    /** macOS (Darwin). */
    MACOS,
    /** Windows. */
    WINDOWS,
    /** Linux und andere freedesktop-kompatible Systeme. */
    LINUX,
    /** Alle übrigen Systeme. */
    OTHER;

    /**
     * Liefert das Betriebssystem der laufenden JVM.
     *
     * @return erkannte Familie
     */
    public static HostOs current() {
        return of(System.getProperty("os.name", ""));
    }

    /**
     * Ordnet einen {@code os.name}-Wert einer Familie zu.
     *
     * @param osName Wert von {@code os.name}, {@code null} gilt als unbekannt
     * @return erkannte Familie oder {@link #OTHER}
     */
    public static HostOs of(String osName) {
        String name = osName == null ? "" : osName.toLowerCase(Locale.ROOT);
        if (name.startsWith("mac") || name.startsWith("darwin")) {
            return MACOS;
        }
        if (name.startsWith("windows")) {
            return WINDOWS;
        }
        if (name.startsWith("linux")) {
            return LINUX;
        }
        return OTHER;
    }
}
