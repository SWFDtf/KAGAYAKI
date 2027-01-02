package de.swfdtf.state;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.Collection;
import java.util.Set;
import java.util.TreeMap;

/** Counts how often replay runs reached each label and choice and exports {@code coverage.json} ({@code #2300}). */
public final class ReplayCoverageHeatmap {

    private final TreeMap<String, Integer> labels = new TreeMap<>();
    private final TreeMap<String, Integer> choices = new TreeMap<>();

    /**
     * Starts with everything the script offers.
     *
     * @param allLabels  labels of the project
     * @param allChoices choice edges of the project
     */
    public ReplayCoverageHeatmap(Set<String> allLabels, Set<String> allChoices) {
        allLabels.forEach(label -> labels.put(label, 0));
        allChoices.forEach(choice -> choices.put(choice, 0));
    }

    /**
     * Adds one run; unknown names are ignored.
     *
     * @param visitedLabels  labels reached
     * @param visitedChoices choices taken
     */
    public void addRun(Collection<String> visitedLabels, Collection<String> visitedChoices) {
        Set.copyOf(visitedLabels).forEach(label -> labels.computeIfPresent(label, (k, v) -> v + 1));
        Set.copyOf(visitedChoices).forEach(choice -> choices.computeIfPresent(choice, (k, v) -> v + 1));
    }

    /**
     * Machine readable report.
     *
     * @return JSON with percentages, hit counts and untested names
     */
    public String toJson() {
        JsonObject root = new JsonObject();
        root.add("labels", section(labels));
        root.add("choices", section(choices));
        return root.toString();
    }

    private static JsonObject section(TreeMap<String, Integer> counts) {
        JsonObject hits = new JsonObject();
        JsonArray untested = new JsonArray();
        counts.forEach((name, count) -> {
            hits.addProperty(name, count);
            if (count == 0) {
                untested.add(name);
            }
        });
        JsonObject section = new JsonObject();
        section.addProperty("percent",
                counts.isEmpty() ? 100.0 : 100.0 * (counts.size() - untested.size()) / counts.size());
        section.add("hits", hits);
        section.add("untested", untested);
        return section;
    }
}
