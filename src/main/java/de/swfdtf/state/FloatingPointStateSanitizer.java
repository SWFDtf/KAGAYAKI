package de.swfdtf.state;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/** Finds NaN and infinite numbers before a snapshot is written ({@code #2295}). */
public final class FloatingPointStateSanitizer {

    private FloatingPointStateSanitizer() {
    }

    /**
     * Searches nested maps, lists and arrays.
     *
     * @param state variables
     * @return path of the first non-finite number, for example {@code hero.stats[2]}
     */
    public static Optional<String> firstNonFinite(Map<?, ?> state) {
        return Optional.ofNullable(search("", state, Collections.newSetFromMap(new IdentityHashMap<>())));
    }

    /**
     * Rejects a state containing NaN or infinity.
     *
     * @param state variables
     * @throws IllegalStateException naming the variable path
     */
    public static void requireFinite(Map<?, ?> state) {
        firstNonFinite(state).ifPresent(path -> {
            throw new IllegalStateException("Non-finite number in variable '" + path + "'");
        });
    }

    private static String search(String path, Object value, Set<Object> seen) {
        if (value != null && (value instanceof Map<?, ?> || value instanceof Iterable<?> || value instanceof Object[])
                && !seen.add(value)) {
            return null;
        }
        if (value instanceof Double || value instanceof Float) {
            return Double.isFinite(((Number) value).doubleValue()) ? null : path;
        }
        if (value instanceof Map<?, ?> map) {
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                String key = String.valueOf(entry.getKey());
                String found = search(path.isEmpty() ? key : path + "." + key, entry.getValue(), seen);
                if (found != null) {
                    return found;
                }
            }
        } else if (value instanceof Iterable<?> items) {
            int i = 0;
            for (Object item : items) {
                String found = search(path + "[" + i++ + "]", item, seen);
                if (found != null) {
                    return found;
                }
            }
        } else if (value instanceof double[] numbers) {
            for (int i = 0; i < numbers.length; i++) {
                if (!Double.isFinite(numbers[i])) {
                    return path + "[" + i + "]";
                }
            }
        } else if (value instanceof float[] numbers) {
            for (int i = 0; i < numbers.length; i++) {
                if (!Float.isFinite(numbers[i])) {
                    return path + "[" + i + "]";
                }
            }
        } else if (value instanceof Object[] items) {
            for (int i = 0; i < items.length; i++) {
                String found = search(path + "[" + i + "]", items[i], seen);
                if (found != null) {
                    return found;
                }
            }
        }
        return null;
    }
}
