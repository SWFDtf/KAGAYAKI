package de.swfdtf.narrative;

import java.util.Objects;

/**
 * Typsichere Charakterkennung für den Beziehungsgraphen ({@code #4223}).
 *
 * @param value Kennung (nicht leer, ohne Leerraum am Rand)
 */
public record CharacterId(String value) implements Comparable<CharacterId> {

    /** Prüft die Kennung. */
    public CharacterId {
        Objects.requireNonNull(value, "value");
        if (value.isBlank() || !value.equals(value.strip())) {
            throw new IllegalArgumentException("ungültige CharacterId: '" + value + "'");
        }
    }

    /**
     * Erzeugt eine Kennung.
     *
     * @param value Kennung
     * @return {@code CharacterId}
     */
    public static CharacterId of(String value) {
        return new CharacterId(value);
    }

    @Override
    public int compareTo(CharacterId other) {
        return value.compareTo(other.value);
    }

    @Override
    public String toString() {
        return value;
    }
}
