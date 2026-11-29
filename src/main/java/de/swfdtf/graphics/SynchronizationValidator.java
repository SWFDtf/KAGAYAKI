package de.swfdtf.graphics;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Headless Nachbildung der Synchronization-Validation der Khronos-Validation-Layer ({@code #4624}).
 *
 * <p>Jede überwachte Ressource trägt eine Inhaltsversion (wer sie zuletzt geschrieben hat) und die Zahl laufender
 * GPU-Zugriffe. Erkannt werden:</p>
 * <ul>
 *   <li>{@link HazardType#READ_AFTER_WRITE}: ein GPU-Zugriff beginnt, bevor der erwartete Schreibvorgang
 *       (CPU-Update oder Upload auf einer anderen Queue) sichtbar ist, oder der Inhalt wurde schon überschrieben,</li>
 *   <li>{@link HazardType#WRITE_AFTER_READ}: die CPU schreibt, während ein GPU-Zugriff läuft, bzw. der Inhalt ändert
 *       sich während des Zugriffs.</li>
 * </ul>
 * <p>Thread-sicher; wird von CPU-Thread und Queue-Threads gleichzeitig aufgerufen.</p>
 */
public final class SynchronizationValidator {

    /** Art eines Hazards. */
    public enum HazardType {
        /** Lesen vor Sichtbarkeit des Schreibens. */
        READ_AFTER_WRITE,
        /** Schreiben während eines laufenden Lesezugriffs. */
        WRITE_AFTER_READ
    }

    /**
     * Gemeldeter Hazard.
     *
     * @param type     Art
     * @param resource Ressource
     * @param detail   Beschreibung
     */
    public record Hazard(HazardType type, String resource, String detail) {
    }

    private static final class State {
        long version = Long.MIN_VALUE;
        int deviceAccesses;
    }

    private final Map<String, State> states = new HashMap<>();
    private final List<Hazard> hazards = new ArrayList<>();
    private long checks;

    /** Erzeugt einen leeren Validator. */
    public SynchronizationValidator() {
    }

    /**
     * CPU schreibt eine Ressource (z. B. persistent gemappter Uniform-Ring).
     *
     * @param resource Ressource
     * @param version  neue Inhaltsversion
     */
    public synchronized void hostWrite(String resource, long version) {
        State s = state(resource);
        checks++;
        if (s.deviceAccesses > 0) {
            hazards.add(new Hazard(HazardType.WRITE_AFTER_READ, resource,
                    "Host-Schreiben v" + version + " während " + s.deviceAccesses + " GPU-Zugriff(en)"));
        }
        s.version = version;
    }

    /**
     * Eine Queue schreibt eine Ressource (z. B. Upload per Transfer-Queue); sichtbar ab diesem Aufruf.
     *
     * @param resource Ressource
     * @param version  neue Inhaltsversion
     */
    public synchronized void deviceWrite(String resource, long version) {
        State s = state(resource);
        checks++;
        if (s.deviceAccesses > 0) {
            hazards.add(new Hazard(HazardType.WRITE_AFTER_READ, resource,
                    "GPU-Schreiben v" + version + " während laufendem Lesezugriff"));
        }
        s.version = version;
    }

    /**
     * Beginn eines GPU-Lesezugriffs, der Inhaltsversion {@code expectedVersion} voraussetzt.
     *
     * @param resource        Ressource
     * @param expectedVersion erwartete Version
     */
    public synchronized void deviceReadBegin(String resource, long expectedVersion) {
        State s = state(resource);
        checks++;
        if (s.version != expectedVersion) {
            hazards.add(new Hazard(HazardType.READ_AFTER_WRITE, resource,
                    "GPU liest v" + expectedVersion + ", sichtbar ist " + describe(s.version)));
        }
        s.deviceAccesses++;
    }

    /**
     * Ende eines GPU-Lesezugriffs.
     *
     * @param resource        Ressource
     * @param expectedVersion erwartete Version
     */
    public synchronized void deviceReadEnd(String resource, long expectedVersion) {
        State s = state(resource);
        checks++;
        if (s.version != expectedVersion) {
            hazards.add(new Hazard(HazardType.WRITE_AFTER_READ, resource,
                    "Inhalt während des GPU-Zugriffs auf " + describe(s.version) + " geändert"));
        }
        s.deviceAccesses--;
    }

    /**
     * Entfernt eine nicht mehr benötigte Ressource.
     *
     * @param resource Ressource
     */
    public synchronized void forget(String resource) {
        states.remove(resource);
    }

    /**
     * Bisher gefundene Hazards.
     *
     * @return Hazards
     */
    public synchronized List<Hazard> hazards() {
        return List.copyOf(hazards);
    }

    /**
     * Anzahl durchgeführter Prüfungen.
     *
     * @return Anzahl
     */
    public synchronized long checks() {
        return checks;
    }

    private State state(String resource) {
        return states.computeIfAbsent(Objects.requireNonNull(resource, "resource"), k -> new State());
    }

    private static String describe(long version) {
        return version == Long.MIN_VALUE ? "nichts" : "v" + version;
    }
}
