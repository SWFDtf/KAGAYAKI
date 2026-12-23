package de.swfdtf.state;

import java.util.Objects;

/**
 * Statisch typisiertes Handle für einen Eintrag in {@link TypedStateStore} ({@code #1106}).
 *
 * @param name eindeutiger, nicht leerer Schlüsselname
 * @param type Java-Typ des Werts; bestimmt Rückgabetyp und Codec
 * @param <T> Werttyp des Schlüssels
 */
public record StateKey<T>(String name, Class<T> type) {

    /**
     * Validiert den Schlüssel.
     *
     * @param name eindeutiger, nicht leerer Schlüsselname
     * @param type Werttyp
     * @throws IllegalArgumentException wenn der Name leer ist
     */
    public StateKey {
        Objects.requireNonNull(name, "name");
        Objects.requireNonNull(type, "type");
        if (name.isBlank()) {
            throw new IllegalArgumentException("StateKey-Name darf nicht leer sein");
        }
    }
}
