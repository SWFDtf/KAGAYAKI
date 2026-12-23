package de.swfdtf.state;

/**
 * Binärer Codec für einen typisierten State-Wert ({@code #1106}).
 *
 * @param <T> Typ des kodierten Werts
 */
public interface StateCodec<T> {

    /**
     * Kodiert einen Wert in Bytes.
     *
     * @param value Wert (nicht {@code null})
     * @return kodierte Bytes
     */
    byte[] encode(T value);

    /**
     * Dekodiert Bytes zurück in einen Wert.
     *
     * @param data kodierte Bytes
     * @return dekodierter Wert
     */
    T decode(byte[] data);
}
