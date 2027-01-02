package de.swfdtf.tools;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;

/** Finds checkpoints that point to a label the script no longer has ({@code #2350}). */
public final class TimelineDeadEndDetector {

    private TimelineDeadEndDetector() {
    }

    /**
     * Lists unresolvable checkpoints.
     *
     * @param checkpoints label by checkpoint name
     * @param labels      labels of the compiled script
     * @param fallbacks   new label by old label
     * @return {@code "name -> label"} for every dead end, sorted by name
     */
    public static List<String> orphaned(Map<String, String> checkpoints, Set<String> labels,
                                        Map<String, String> fallbacks) {
        return new TreeMap<>(checkpoints).entrySet().stream()
                .filter(e -> e.getValue() != null && !e.getValue().isEmpty())
                .filter(e -> !labels.contains(fallbacks.getOrDefault(e.getValue(), e.getValue())))
                .map(e -> e.getKey() + " -> " + e.getValue())
                .toList();
    }
}
