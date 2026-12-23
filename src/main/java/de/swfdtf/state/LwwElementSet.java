package de.swfdtf.state;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;

/**
 * Last-Writer-Wins-Element-Set für Multi-User-Co-Editing von {@code $}-Variablen ({@code #1221}). Jeder Eintrag trägt
 * einen Zeitstempel aus Lamport-Zähler und Replik-Kennung; der größere Stempel gewinnt, Löschungen sind
 * Grabsteine mit ebenfalls einem Stempel. Lokale Änderungen werden als Delta gesammelt und können an andere Repliken
 * übertragen werden; das Einspielen ist idempotent und unabhängig von der Reihenfolge.
 *
 * @param <K> Schlüsseltyp
 * @param <V> Werttyp
 */
public final class LwwElementSet<K, V> {

    /**
     * Zeitstempel eines Eintrags: Lamport-Zähler, bei Gleichstand Replik-Kennung.
     *
     * @param counter Lamport-Zähler
     * @param replica Replik-Kennung
     */
    public record Stamp(long counter, String replica) implements Comparable<Stamp> {

        @Override
        public int compareTo(Stamp other) {
            int byCounter = Long.compare(counter, other.counter);
            return byCounter != 0 ? byCounter : replica.compareTo(other.replica);
        }
    }

    /**
     * Zustand eines Schlüssels; {@code value} ist {@code null} bei einem Grabstein.
     *
     * @param value Wert oder {@code null}
     * @param stamp Zeitstempel der letzten Änderung
     * @param <V> Werttyp
     */
    public record Entry<V>(V value, Stamp stamp) {
    }

    /**
     * Änderung eines Schlüssels für den Austausch zwischen Repliken.
     *
     * @param key Schlüssel
     * @param entry neuer Zustand
     * @param <K> Schlüsseltyp
     * @param <V> Werttyp
     */
    public record Change<K, V>(K key, Entry<V> entry) {
    }

    private final String replica;
    private final Map<K, Entry<V>> entries = new HashMap<>();
    private final Map<K, Entry<V>> dirty = new LinkedHashMap<>();
    private long clock;

    /**
     * Erstellt ein leeres Set für eine Replik.
     *
     * @param replica eindeutige Replik-Kennung
     */
    public LwwElementSet(String replica) {
        this.replica = Objects.requireNonNull(replica, "replica");
    }

    /**
     * Setzt einen Wert lokal.
     *
     * @param key Schlüssel
     * @param value Wert (nicht {@code null})
     */
    public void put(K key, V value) {
        write(Objects.requireNonNull(key, "key"), Objects.requireNonNull(value, "value"));
    }

    /**
     * Entfernt einen Schlüssel lokal (Grabstein).
     *
     * @param key Schlüssel
     */
    public void remove(K key) {
        write(Objects.requireNonNull(key, "key"), null);
    }

    /**
     * Liest den aktuellen Wert eines Schlüssels.
     *
     * @param key Schlüssel
     * @return Wert oder leer bei fehlendem Eintrag oder Grabstein
     */
    public Optional<V> get(K key) {
        Entry<V> e = entries.get(key);
        return e == null ? Optional.empty() : Optional.ofNullable(e.value());
    }

    /**
     * Liefert alle lokal seit dem letzten Aufruf geschriebenen Änderungen und leert das Delta.
     *
     * @return Änderungen in Schreibreihenfolge
     */
    public List<Change<K, V>> drainChanges() {
        List<Change<K, V>> changes = new ArrayList<>(dirty.size());
        for (Map.Entry<K, Entry<V>> e : dirty.entrySet()) {
            changes.add(new Change<>(e.getKey(), e.getValue()));
        }
        dirty.clear();
        return changes;
    }

    /**
     * Spielt Änderungen einer anderen Replik ein. Ein Eintrag wird nur überschrieben, wenn sein Stempel größer ist.
     *
     * @param changes Änderungen
     */
    public void apply(List<Change<K, V>> changes) {
        for (Change<K, V> change : changes) {
            clock = Math.max(clock, change.entry().stamp().counter());
            Entry<V> current = entries.get(change.key());
            if (current == null || change.entry().stamp().compareTo(current.stamp()) > 0) {
                entries.put(change.key(), change.entry());
            }
        }
    }

    /**
     * Liefert alle sichtbaren Einträge (ohne Grabsteine).
     *
     * @return unveränderliche Sicht auf Schlüssel und Werte
     */
    public Map<K, V> view() {
        Map<K, V> visible = new HashMap<>();
        for (Map.Entry<K, Entry<V>> e : entries.entrySet()) {
            if (e.getValue().value() != null) {
                visible.put(e.getKey(), e.getValue().value());
            }
        }
        return Collections.unmodifiableMap(visible);
    }

    private void write(K key, V value) {
        Entry<V> entry = new Entry<>(value, new Stamp(++clock, replica));
        entries.put(key, entry);
        dirty.put(key, entry);
    }
}
