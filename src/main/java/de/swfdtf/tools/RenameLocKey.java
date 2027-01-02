package de.swfdtf.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/** Benennt einen UI-String-Schlüssel projektweit um ({@code #2793}). */
public final class RenameLocKey {

    private static final Pattern KEY = Pattern.compile("[A-Za-z0-9_]+(?:[.-][A-Za-z0-9_]+)*");
    private static final List<String> SUFFIXES = List.of(".vjava", ".java", ".json", ".csv", ".po", ".pot",
            ".xliff", ".xlf", ".properties", ".arb");
    private static final List<String> SKIPPED = List.of("build", ".git", ".gradle", "node_modules");

    private RenameLocKey() {
    }

    /**
     * Ersetzt den Schlüssel in Skripten, Screens, Java-Tests, {@code tl/}- und Begleitdateien. Ein Treffer ist
     * nur der ganze Schlüssel, nicht ein Teil von {@code menu.start_game_hint}. Schlägt ein Schreiben fehl,
     * werden die schon geschriebenen Dateien zurückgesetzt.
     *
     * @param project Projektordner
     * @param oldKey bisheriger Schlüssel
     * @param newKey neuer Schlüssel, darf noch nicht vorkommen
     * @return geänderte Dateien, relativ zum Projekt, mit Zahl der Treffer
     * @throws IOException bei Lese- oder Schreibfehlern
     */
    public static Map<String, Integer> rename(Path project, String oldKey, String newKey) throws IOException {
        if (!KEY.matcher(oldKey).matches() || !KEY.matcher(newKey).matches() || oldKey.equals(newKey)) {
            throw new IllegalArgumentException("Ungültige Schlüssel: " + oldKey + ", " + newKey);
        }
        List<Path> files;
        try (Stream<Path> walk = Files.walk(project)) {
            files = walk.filter(Files::isRegularFile).filter(file -> {
                Path relative = project.relativize(file);
                for (Path part : relative) {
                    if (SKIPPED.contains(part.toString())) {
                        return false;
                    }
                }
                return SUFFIXES.stream().anyMatch(relative.toString()::endsWith);
            }).sorted().toList();
        }
        Map<Path, String> before = new LinkedHashMap<>();
        Map<Path, String> after = new LinkedHashMap<>();
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (Path file : files) {
            String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            if (pattern(newKey).matcher(text).find()) {
                throw new IllegalArgumentException(newKey + " gibt es schon in " + project.relativize(file));
            }
            Matcher matcher = pattern(oldKey).matcher(text);
            int count = 0;
            while (matcher.find()) {
                count++;
            }
            if (count > 0) {
                before.put(file, text);
                after.put(file, matcher.reset().replaceAll(Matcher.quoteReplacement(newKey)));
                counts.put(project.relativize(file).toString().replace('\\', '/'), count);
            }
        }
        try {
            for (Map.Entry<Path, String> entry : after.entrySet()) {
                Files.writeString(entry.getKey(), entry.getValue(), StandardCharsets.UTF_8);
            }
        } catch (IOException ex) {
            for (Map.Entry<Path, String> entry : before.entrySet()) {
                Files.writeString(entry.getKey(), entry.getValue(), StandardCharsets.UTF_8);
            }
            throw ex;
        }
        return counts;
    }

    /** Der ganze Schlüssel: davor und danach weder Wortzeichen noch ein Punkt mit Wortzeichen. */
    private static Pattern pattern(String key) {
        return Pattern.compile("(?<![\\w-])(?<!\\w\\.)" + Pattern.quote(key) + "(?![\\w-])(?!\\.\\w)");
    }

    /**
     * {@code <projekt> <alt> <neu>}.
     *
     * @param args Argumente
     * @throws IOException bei Fehlern
     */
    public static void main(String[] args) throws IOException {
        if (args.length != 3) {
            throw new IllegalArgumentException("Aufruf: <projekt> <alter-schlüssel> <neuer-schlüssel>");
        }
        rename(Path.of(args[0]), args[1], args[2])
                .forEach((file, count) -> System.out.println(file + ": " + count));
    }
}
