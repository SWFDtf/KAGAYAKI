package de.swfdtf.lsp;

import java.lang.management.ManagementFactory;

/**
 * Gemeinsame Testhilfen: synthetische vJava-Projekte mit 1000 Dateien und die Zeitgrenzen-Regel.
 */
final class ProjectFixtures {

    private ProjectFixtures() {
    }

    /**
     * Erzeugt eine vJava-Datei mit Charakter, Bild, Label und je einem {@code jump} und einem {@code call} auf
     * {@code ziel}.
     *
     * @param n Dateinummer
     * @return Quelltext
     */
    static String scriptFile(int n) {
        return "define sofie = Character(\"Sofie\", color=\"#d2a8ff\")\n"
                + "image sofie happy = \"assets/images/sofie_happy.png\"\n"
                + "label kap" + n + ":\n"
                + "    show sofie happy at center\n"
                + "    say sofie \"Hallo " + n + "\"\n"
                + "    jump ziel\n"
                + "    call ziel(" + n + ")\n";
    }

    /**
     * Harte Zeitgrenzen gelten nur bei mindestens 8 Kernen und einer Last unter der Hälfte der Kerne.
     *
     * @return {@code true}, wenn Zeitmessungen hart geprüft werden dürfen
     */
    static boolean timingEnforced() {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        return cores >= 8 && load >= 0 && load < 0.5 * cores;
    }
}
