package de.swfdtf.platform;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Simulierter {@link CloudSaveBackend} im Speicher, für Tests ohne Plattform-SDK ({@code #5496}).
 *
 * <p>Zählt Schreibvorgänge, damit Tests belegen können, dass vor einer Nutzerwahl nichts überschrieben wird.</p>
 */
public final class SimulatedCloudSaveBackend implements CloudSaveBackend {

    private final String name;
    private final Map<String, SaveVersion> slots = new HashMap<>();
    private int writes;

    /**
     * Erzeugt einen simulierten Cloud-Speicher.
     *
     * @param name Anzeigename, nicht leer
     */
    public SimulatedCloudSaveBackend(String name) {
        Objects.requireNonNull(name, "name");
        if (name.isBlank()) {
            throw new IllegalArgumentException("name must not be blank");
        }
        this.name = name;
    }

    /**
     * Legt einen Stand direkt ab, ohne den Schreibzähler zu erhöhen. So lassen sich Änderungen auf einem anderen
     * Gerät nachbilden.
     *
     * @param slot    Steckplatzname
     * @param version Stand
     */
    public synchronized void seed(String slot, SaveVersion version) {
        slots.put(slot, version);
    }

    /**
     * Liefert die Anzahl der {@link #write(String, SaveVersion)}-Aufrufe.
     *
     * @return Schreibzähler
     */
    public synchronized int writes() {
        return writes;
    }

    @Override
    public String name() {
        return name;
    }

    @Override
    public synchronized Optional<SaveVersion> read(String slot) {
        return Optional.ofNullable(slots.get(slot));
    }

    @Override
    public synchronized void write(String slot, SaveVersion version) {
        writes++;
        slots.put(slot, version);
    }
}
