package de.swfdtf.state;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.ServiceLoader;

/**
 * Service interface with which a module adds a binary serializer for its own type ({@code #2339}). Register
 * implementations in {@code META-INF/services/de.swfdtf.state.StateCodecProvider}.
 *
 * @param <T> serialized type
 */
public interface StateCodecProvider<T> {

    /**
     * Type handled.
     *
     * @return class
     */
    Class<T> type();

    /**
     * Stable name stored with the data; never change it once saves exist.
     *
     * @return type tag
     */
    String typeTag();

    /**
     * The serializer.
     *
     * @return codec
     */
    StateCodec<T> codec();

    /**
     * Loads all providers into a registry.
     *
     * @param registry target
     * @param loader   class loader that sees the modules
     * @return type per tag
     * @throws IllegalStateException if two modules use the same tag
     */
    static Map<String, Class<?>> registerAll(StateCodecRegistry registry, ClassLoader loader) {
        Map<String, Class<?>> tags = new LinkedHashMap<>();
        for (StateCodecProvider<?> provider : ServiceLoader.load(StateCodecProvider.class, loader)) {
            if (tags.put(provider.typeTag(), provider.type()) != null) {
                throw new IllegalStateException("type tag used twice: " + provider.typeTag());
            }
            register(registry, provider);
        }
        return tags;
    }

    private static <T> void register(StateCodecRegistry registry, StateCodecProvider<T> provider) {
        registry.register(provider.type(), provider.codec());
    }
}
