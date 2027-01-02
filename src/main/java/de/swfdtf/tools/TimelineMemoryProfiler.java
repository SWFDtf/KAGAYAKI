package de.swfdtf.tools;

import de.swfdtf.state.SaveManager;
import de.swfdtf.state.SaveSlotData;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

/**
 * Shows which variable takes how much room in which save ({@code #2324}). The output is in the folded-stack format
 * that flame graph viewers read: {@code slot;namespace;key bytes}. The namespace is the part of the name before the
 * first dot.
 */
public final class TimelineMemoryProfiler {

    /**
     * One variable of one save.
     *
     * @param slot      save slot
     * @param namespace namespace, {@code core} without a dot
     * @param key       variable name
     * @param bytes     encoded size
     */
    public record Entry(String slot, String namespace, String key, long bytes) {
    }

    private TimelineMemoryProfiler() {
    }

    /**
     * Measures all variables of all saves.
     *
     * @param savesDir save directory
     * @return entries, largest first
     * @throws IOException if a save cannot be read
     */
    public static List<Entry> profile(Path savesDir) throws IOException {
        List<String> slots;
        try (Stream<Path> files = Files.list(savesDir)) {
            slots = files.map(file -> file.getFileName().toString()).filter(name -> name.endsWith(".ksav"))
                    .map(name -> name.substring(0, name.length() - ".ksav".length())).sorted().toList();
        }
        SaveManager manager = new SaveManager(savesDir);
        List<Entry> entries = new ArrayList<>();
        for (String slot : slots) {
            SaveSlotData data = manager.loadSlot(slot);
            for (Map.Entry<String, Object> variable : data.variables().entrySet()) {
                String key = variable.getKey();
                int dot = key.indexOf('.');
                entries.add(new Entry(slot, dot > 0 ? key.substring(0, dot) : "core", key, size(variable.getValue())));
            }
        }
        entries.sort(Comparator.comparingLong(Entry::bytes).reversed().thenComparing(Entry::slot)
                .thenComparing(Entry::key));
        return entries;
    }

    private static long size(Object value) {
        if (value instanceof String text) {
            return text.getBytes(StandardCharsets.UTF_8).length;
        }
        if (value instanceof Iterable<?> items) {
            long sum = 0;
            for (Object item : items) {
                sum += size(item);
            }
            return sum;
        }
        if (value instanceof Map<?, ?> map) {
            long sum = 0;
            for (Map.Entry<?, ?> entry : map.entrySet()) {
                sum += size(entry.getKey()) + size(entry.getValue());
            }
            return sum;
        }
        if (value instanceof byte[] bytes) {
            return bytes.length;
        }
        return String.valueOf(value).length();
    }

    /**
     * Command line: {@code <saves directory>} prints the folded stacks.
     *
     * @param args save directory
     * @throws IOException if a save cannot be read
     */
    public static void main(String[] args) throws IOException {
        if (args.length != 1) {
            System.err.println("usage: TimelineMemoryProfiler <saves directory>");
            System.exit(2);
        }
        for (Entry entry : profile(Path.of(args[0]))) {
            System.out.println(entry.slot() + ";" + entry.namespace() + ";" + entry.key() + " " + entry.bytes());
        }
    }
}
