package de.swfdtf.platform;

import java.util.Objects;
import java.util.Set;
import java.util.TreeSet;

/**
 * Simulierter {@link AchievementRemote} für Tests ohne Store-SDK ({@code #5495}).
 *
 * <p>Zählt jeden Meldeaufruf, damit Tests belegen können, dass eine Freischaltung genau einmal gemeldet wird.</p>
 */
public final class SimulatedAchievementRemote implements AchievementRemote {

    private final String name;
    private final Set<String> unlocked = new TreeSet<>();
    private boolean reachable = true;
    private int unlockCalls;

    /**
     * Erzeugt einen simulierten Erfolgsdienst.
     *
     * @param name Anzeigename, nicht leer
     */
    public SimulatedAchievementRemote(String name) {
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        this.name = name;
    }

    /**
     * Schaltet die Erreichbarkeit um, z. B. für einen Verbindungsverlust.
     *
     * @param reachable {@code true} = verbunden
     */
    public synchronized void setReachable(boolean reachable) {
        this.reachable = reachable;
    }

    /**
     * Liefert alle beim Dienst freigeschalteten Kennungen.
     *
     * @return unveränderliche Kopie
     */
    public synchronized Set<String> unlocked() {
        return Set.copyOf(unlocked);
    }

    /**
     * Liefert die Anzahl der Meldeaufrufe an den Dienst, inklusive wiederholter Meldungen.
     *
     * @return Anzahl der {@link #unlock(String)}-Aufrufe
     */
    public synchronized int unlockCalls() {
        return unlockCalls;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public synchronized boolean isReachable() {
        return reachable;
    }

    @Override
    public synchronized boolean isUnlocked(String achievementId) {
        return unlocked.contains(achievementId);
    }

    @Override
    public synchronized void unlock(String achievementId) {
        if (!reachable) {
            throw new IllegalStateException(name + " nicht erreichbar");
        }
        unlockCalls++;
        unlocked.add(achievementId);
    }
}
