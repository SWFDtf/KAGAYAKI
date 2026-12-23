package de.swfdtf.state;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

/**
 * Registry der {@link StateCodec}s je Werttyp ({@code #1106}): eingebaute Codecs für Grundtypen, Enums über ihren
 * Namen sowie frei registrierbare Codecs für Structs.
 */
public final class StateCodecRegistry {

    private final Map<Class<?>, StateCodec<?>> codecs = new ConcurrentHashMap<>();

    /** Erstellt eine Registry mit den eingebauten Codecs für Grundtypen. */
    public StateCodecRegistry() {
        register(Boolean.class, codec(v -> new byte[] {(byte) (v ? 1 : 0)}, d -> d[0] != 0));
        register(Integer.class, codec(v -> ByteBuffer.allocate(Integer.BYTES).putInt(v).array(),
                d -> ByteBuffer.wrap(d).getInt()));
        register(Long.class, codec(v -> ByteBuffer.allocate(Long.BYTES).putLong(v).array(),
                d -> ByteBuffer.wrap(d).getLong()));
        register(Float.class, codec(v -> ByteBuffer.allocate(Float.BYTES).putFloat(v).array(),
                d -> ByteBuffer.wrap(d).getFloat()));
        register(Double.class, codec(v -> ByteBuffer.allocate(Double.BYTES).putDouble(v).array(),
                d -> ByteBuffer.wrap(d).getDouble()));
        register(String.class, codec(v -> v.getBytes(StandardCharsets.UTF_8),
                d -> new String(d, StandardCharsets.UTF_8)));
    }

    /**
     * Registriert oder ersetzt den Codec eines Werttyps.
     *
     * @param type Werttyp
     * @param stateCodec Codec für diesen Typ
     * @param <T> Werttyp
     */
    public <T> void register(Class<T> type, StateCodec<T> stateCodec) {
        codecs.put(Objects.requireNonNull(type, "type"), Objects.requireNonNull(stateCodec, "stateCodec"));
    }

    /**
     * Registriert einen Enum-Typ, der über seinen Namen kodiert wird.
     *
     * @param type Enum-Typ
     * @param <E> Enum-Typ
     */
    public <E extends Enum<E>> void registerEnum(Class<E> type) {
        register(type, codec(e -> e.name().getBytes(StandardCharsets.UTF_8),
                d -> Enum.valueOf(type, new String(d, StandardCharsets.UTF_8))));
    }

    /**
     * Liefert den Codec eines Werttyps.
     *
     * @param type Werttyp
     * @param <T> Werttyp
     * @return registrierter Codec
     * @throws IllegalStateException wenn für den Typ kein Codec registriert ist
     */
    @SuppressWarnings("unchecked")
    public <T> StateCodec<T> codecFor(Class<T> type) {
        StateCodec<?> found = codecs.get(Objects.requireNonNull(type, "type"));
        if (found == null) {
            throw new IllegalStateException("Kein Codec registriert für " + type.getName());
        }
        return (StateCodec<T>) found;
    }

    private static <T> StateCodec<T> codec(Function<T, byte[]> encoder, Function<byte[], T> decoder) {
        return new StateCodec<>() {
            @Override
            public byte[] encode(T value) {
                return encoder.apply(value);
            }

            @Override
            public T decode(byte[] data) {
                return decoder.apply(data);
            }
        };
    }
}
