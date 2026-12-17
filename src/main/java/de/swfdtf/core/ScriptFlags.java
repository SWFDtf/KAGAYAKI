package de.swfdtf.core;

import java.util.Objects;

/**
 * Quelle für benannte Feature-Flags der vJava-Funktion {@code flag("name")} ({@code #5840}).
 *
 * <p>Die Quelle wird beim Start einmalig gesetzt (z. B. aus einer Ferneinstellung mit lokalem Standard). Ohne
 * Quelle sind alle Flags ausgeschaltet. Das Modul liegt in {@code core}, damit {@code parser} nicht von
 * {@code liveops} abhängt.
 */
public final class ScriptFlags {

    /** Auflösung eines Flag-Namens zu einem Wahrheitswert. */
    @FunctionalInterface
    public interface Source {

        /**
         * Liefert den Wert eines Flags.
         *
         * @param name Flag-Name
         * @return {@code true}, wenn das Flag eingeschaltet ist
         */
        boolean isEnabled(String name);
    }

    private static volatile Source source = name -> false;

    private ScriptFlags() {
    }

    /**
     * Setzt die Quelle für alle {@code flag(...)}-Aufrufe.
     *
     * @param newSource Quelle, nicht {@code null}
     */
    public static void install(Source newSource) {
        source = Objects.requireNonNull(newSource, "newSource");
    }

    /**
     * Stellt die Quelle zurück, bei der alle Flags ausgeschaltet sind.
     */
    public static void reset() {
        source = name -> false;
    }

    /**
     * Wert eines Flags aus der aktuell installierten Quelle.
     *
     * @param name Flag-Name
     * @return {@code true}, wenn das Flag eingeschaltet ist
     */
    public static boolean isEnabled(String name) {
        return source.isEnabled(name);
    }
}
