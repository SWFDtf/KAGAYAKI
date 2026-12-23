package de.swfdtf.state;

import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.NoSuchElementException;
import java.util.Objects;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Typsicherer State-Speicher ({@code #1106}): Werte werden nur über {@link StateKey}-Handles geschrieben und gelesen.
 * Der Rückgabetyp von {@link #get(StateKey)} folgt dem Handle, ein falscher Typ wird daher bereits beim Kompilieren
 * abgelehnt. Persistenz erfolgt über den {@link StateCodecRegistry}.
 */
public final class TypedStateStore {

    private final StateCodecRegistry codecs;
    private final Map<String, Class<?>> types = new HashMap<>();
    private final Map<String, Object> values = new TreeMap<>();

    /**
     * Erstellt einen leeren Speicher.
     *
     * @param codecs Codec-Registry für Persistenz
     */
    public TypedStateStore(StateCodecRegistry codecs) {
        this.codecs = Objects.requireNonNull(codecs, "codecs");
    }

    /**
     * Schreibt einen Wert unter einem Handle.
     *
     * @param key Handle
     * @param value Wert (nicht {@code null})
     * @param <T> Werttyp des Handles
     * @throws IllegalStateException wenn der Name bereits mit einem anderen Typ belegt ist
     */
    public <T> void put(StateKey<T> key, T value) {
        Objects.requireNonNull(key, "key");
        Objects.requireNonNull(value, "value");
        Class<?> known = types.putIfAbsent(key.name(), key.type());
        if (known != null && known != key.type()) {
            throw new IllegalStateException("StateKey '" + key.name() + "' ist bereits als " + known.getName()
                    + " registriert");
        }
        values.put(key.name(), value);
    }

    /**
     * Liest einen Wert, falls vorhanden.
     *
     * @param key Handle
     * @param <T> Werttyp des Handles
     * @return Wert oder leer
     * @throws ClassCastException wenn der gespeicherte Wert nicht dem Typ des Handles entspricht
     */
    public <T> Optional<T> find(StateKey<T> key) {
        Objects.requireNonNull(key, "key");
        return Optional.ofNullable(values.get(key.name())).map(key.type()::cast);
    }

    /**
     * Liest einen Wert, der vorhanden sein muss.
     *
     * @param key Handle
     * @param <T> Werttyp des Handles
     * @return Wert
     * @throws NoSuchElementException wenn kein Wert gespeichert ist
     */
    public <T> T get(StateKey<T> key) {
        return find(key).orElseThrow(() -> new NoSuchElementException("Kein Wert für StateKey '" + key.name() + "'"));
    }

    /**
     * Entfernt einen Wert.
     *
     * @param key Handle
     * @return {@code true}, wenn ein Wert entfernt wurde
     */
    public boolean remove(StateKey<?> key) {
        types.remove(key.name());
        return values.remove(key.name()) != null;
    }

    /**
     * Liefert eine unveränderliche Momentaufnahme aller Werte, sortiert nach Schlüsselname.
     *
     * @return Schlüsselname auf Wert
     */
    public Map<String, Object> snapshot() {
        return Collections.unmodifiableMap(new TreeMap<>(values));
    }

    /**
     * Kodiert den Wert eines Handles mit dem Codec seines Typs.
     *
     * @param key Handle
     * @param <T> Werttyp des Handles
     * @return kodierte Bytes
     */
    public <T> byte[] encode(StateKey<T> key) {
        return codecs.codecFor(key.type()).encode(get(key));
    }

    /**
     * Dekodiert Bytes und schreibt das Ergebnis unter dem Handle.
     *
     * @param key Handle
     * @param data kodierte Bytes
     * @param <T> Werttyp des Handles
     */
    public <T> void restore(StateKey<T> key, byte[] data) {
        put(key, codecs.codecFor(key.type()).decode(data));
    }
}
