package de.swfdtf.ai;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

/**
 * Registry aller Blackboard-Schlüssel ({@code #4423}). Schlüssel werden einmalig (typisch als
 * {@code static final}-Konstanten) definiert und erhalten dichte Indizes; Blackboards dimensionieren ihren Speicher
 * danach.
 */
public final class BlackboardRegistry {

    private final List<BlackboardKey<?>> keys = new ArrayList<>();
    private final Map<String, BlackboardKey<?>> byName = new HashMap<>();
    private boolean sealed;

    /**
     * Erzeugt eine leere Registry.
     */
    public BlackboardRegistry() {
    }

    /**
     * Definiert einen Schlüssel ohne Vorgabewert.
     *
     * @param name  eindeutiger Name
     * @param type  Werttyp
     * @param scope Heimat-Scope
     * @param <T>   Werttyp
     * @return Handle
     */
    public <T> BlackboardKey<T> define(String name, Class<T> type, BlackboardScope scope) {
        return define(name, type, scope, null);
    }

    /**
     * Definiert einen Schlüssel.
     *
     * @param name         eindeutiger Name
     * @param type         Werttyp
     * @param scope        Heimat-Scope
     * @param defaultValue Vorgabewert (oder {@code null})
     * @param <T>          Werttyp
     * @return Handle
     */
    public synchronized <T> BlackboardKey<T> define(String name, Class<T> type, BlackboardScope scope,
                                                    T defaultValue) {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(type, "type");
        Objects.requireNonNull(scope, "scope");
        if (sealed) {
            throw new IllegalStateException("registry is sealed; define keys before creating blackboards");
        }
        if (byName.containsKey(name)) {
            throw new IllegalArgumentException("duplicate key " + name);
        }
        if (defaultValue != null) {
            type.cast(defaultValue);
        }
        BlackboardKey<T> key = new BlackboardKey<>(keys.size(), name, type, scope, defaultValue);
        keys.add(key);
        byName.put(name, key);
        return key;
    }

    /**
     * Sucht einen Schlüssel per Name.
     *
     * @param name Name
     * @return Handle oder {@code null}
     */
    public synchronized BlackboardKey<?> find(String name) {
        return byName.get(name);
    }

    /**
     * Alle Schlüssel in Index-Reihenfolge.
     *
     * @return unveränderliche Liste
     */
    public synchronized List<BlackboardKey<?>> keys() {
        return Collections.unmodifiableList(new ArrayList<>(keys));
    }

    /**
     * Anzahl der Schlüssel.
     *
     * @return Anzahl
     */
    public synchronized int size() {
        return keys.size();
    }

    synchronized int seal() {
        sealed = true;
        return keys.size();
    }
}
