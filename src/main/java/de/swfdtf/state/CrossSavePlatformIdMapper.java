package de.swfdtf.state;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Translates platform bound tokens such as prompt styles, key bindings and achievement ids when a save moves to
 * another platform ({@code #2322}). Tokens without a mapping stay as they are.
 */
public final class CrossSavePlatformIdMapper {

    private final Map<String, Map<String, String>> byPlatform = new HashMap<>();
    private final Map<String, String> canonical = new HashMap<>();

    /** Creates a mapper without entries. */
    public CrossSavePlatformIdMapper() {
    }

    /**
     * Registers one thing under its names.
     *
     * @param id    neutral id
     * @param names name per platform
     * @return this
     */
    public CrossSavePlatformIdMapper map(String id, Map<String, String> names) {
        names.forEach((platform, name) -> {
            byPlatform.computeIfAbsent(platform, key -> new HashMap<>()).put(id, name);
            canonical.put(name, id);
        });
        return this;
    }

    /**
     * Rewrites the string values of a save for the target platform.
     *
     * @param save   loaded values; strings and lists of strings are translated
     * @param target platform to load on
     * @return translated copy
     */
    public Map<String, Object> translate(Map<String, ?> save, String target) {
        Map<String, Object> result = new LinkedHashMap<>();
        save.forEach((key, value) -> {
            if (value instanceof List<?> list) {
                result.put(key, list.stream().map(entry -> token(entry, target)).toList());
            } else {
                result.put(key, token(value, target));
            }
        });
        return result;
    }

    private Object token(Object value, String target) {
        String id = value instanceof String name ? canonical.get(name) : null;
        return id == null ? value : byPlatform.getOrDefault(target, Map.of()).getOrDefault(id, (String) value);
    }
}
