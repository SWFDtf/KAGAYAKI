package de.swfdtf.ui;

import java.lang.management.ManagementFactory;

/** Zeitgrenzen gelten nur auf ausreichend freien Rechnern. */
final class Ch05A5Timing {

    private Ch05A5Timing() {
    }

    static boolean enforce(String goal) {
        int cores = Runtime.getRuntime().availableProcessors();
        double load = ManagementFactory.getOperatingSystemMXBean().getSystemLoadAverage();
        boolean on = cores >= 8 && load < cores * 0.75;
        System.out.println(goal + " Zeitgrenze aktiv: " + on + " (Kerne " + cores + ", Load " + load + ")");
        return on;
    }
}
