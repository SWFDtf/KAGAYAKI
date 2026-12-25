package de.swfdtf.web.sub.de.swfdtf.state;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Web-Ersatz für {@code de.swfdtf.state.AchievementProfileStore}: nur im Speicher. Das Original schreibt Dateien
 * über Gson-Reflexion, beides fehlt unter TeaVM; die Web-Laufzeit hängt kein Profil an.
 */
public final class AchievementProfileStore {

    private final Map<String, Long> unlocked = new LinkedHashMap<>();
    private final Map<String, Long> progress = new LinkedHashMap<>();

    private AchievementProfileStore() {
    }

    /**
     * Schaltet frei.
     *
     * @param id Erfolg
     * @param at Zeitpunkt
     * @return ob neu
     */
    public boolean unlock(String id, Instant at) {
        return unlocked.putIfAbsent(id, at.toEpochMilli()) == null;
    }

    /**
     * Ob freigeschaltet.
     *
     * @param id Erfolg
     * @return Zustand
     */
    public boolean isUnlocked(String id) {
        return unlocked.containsKey(id);
    }

    /**
     * Zeitpunkt der Freischaltung.
     *
     * @param id Erfolg
     * @return leer, solange gesperrt
     */
    public Optional<Instant> unlockTime(String id) {
        return Optional.ofNullable(unlocked.get(id)).map(Instant::ofEpochMilli);
    }

    /**
     * Zähler.
     *
     * @param id Erfolg
     * @return Stand
     */
    public long progress(String id) {
        return progress.getOrDefault(id, 0L);
    }

    /**
     * Setzt den Zähler.
     *
     * @param id    Erfolg
     * @param value Stand
     */
    public void setProgress(String id, long value) {
        progress.put(id, value);
    }

    /**
     * Alle Freischaltungen.
     *
     * @return Kopie (Epoch-Millis)
     */
    public Map<String, Long> unlockedSnapshot() {
        return Map.copyOf(unlocked);
    }
}
