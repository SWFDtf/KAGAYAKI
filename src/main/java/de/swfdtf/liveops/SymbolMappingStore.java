package de.swfdtf.liveops;

import java.io.IOException;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Speichert ProGuard-Mapping-Dateien pro Build und deobfuskiert Stacktraces anhand der Build-ID ({@code #5831}).
 *
 * <p>Ein Mapping wird beim Hochladen geprüft und als {@code <buildId>.map} abgelegt. Beim Symbolisieren werden
 * Klassennamen in Frames und Ausnahmetypen sowie Methodennamen (über die Klasse eindeutig) auf die Originalnamen
 * zurückgeführt. Zeilennummern bleiben unverändert, und Mehrdeutigkeiten von Methoden bleiben obfuskiert.
 */
public final class SymbolMappingStore {

    private static final String SUFFIX = ".map";
    private static final Pattern BUILD_ID = Pattern.compile("[A-Za-z0-9._-]{1,64}");
    private static final Pattern CLASS_LINE = Pattern.compile("^(\\S+) -> (\\S+):\\s*$");
    private static final Pattern MEMBER_LINE = Pattern.compile("^\\s+(.+?) -> (\\S+)\\s*$");
    private static final Pattern LINE_RANGE_PREFIX = Pattern.compile("^\\d+:\\d+:");
    private static final Pattern LINE_RANGE_SUFFIX = Pattern.compile(":\\d+:\\d+$");
    private static final Pattern FRAME = Pattern.compile("^(\\s*at\\s+)([\\w$.]+)\\.([\\w$<>]+)(\\(.*)$");
    private static final Pattern TYPE_LINE = Pattern.compile("^(\\s*(?:Caused by: )?)([\\w$.]+)(.*)$");

    private final Path dir;

    /**
     * Erzeugt den Speicher im angegebenen Verzeichnis.
     *
     * @param dir Verzeichnis für die Mapping-Dateien
     */
    public SymbolMappingStore(Path dir) {
        this.dir = dir.toAbsolutePath();
    }

    /**
     * Lädt das Mapping eines Builds hoch und legt es atomar ab.
     *
     * @param buildId Build-ID (Buchstaben, Ziffern, {@code . _ -}; höchstens 64 Zeichen)
     * @param mapping Inhalt der ProGuard-Mapping-Datei
     * @throws IOException bei Schreibfehlern
     * @throws IllegalArgumentException bei ungültiger Build-ID oder Mapping ohne Klassenzuordnung
     */
    public void upload(String buildId, String mapping) throws IOException {
        if (!BUILD_ID.matcher(buildId).matches()) {
            throw new IllegalArgumentException("ungültige Build-ID: " + buildId);
        }
        Parsed parsed = parse(mapping);
        if (parsed.classes().isEmpty()) {
            throw new IllegalArgumentException("Mapping enthält keine Klassenzuordnung: " + buildId);
        }
        Files.createDirectories(dir);
        Path file = fileFor(buildId);
        Path tmp = file.resolveSibling(file.getFileName() + ".tmp");
        try (Writer w = Files.newBufferedWriter(tmp, StandardCharsets.UTF_8)) {
            w.write(mapping);
        }
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
    }

    /**
     * Prüft, ob für einen Build ein Mapping vorliegt.
     *
     * @param buildId Build-ID
     * @return {@code true}, wenn ein Mapping gespeichert ist
     */
    public boolean hasBuild(String buildId) {
        return BUILD_ID.matcher(buildId).matches() && Files.isRegularFile(fileFor(buildId));
    }

    /**
     * Deobfuskiert einen Stacktrace mit dem Mapping des angegebenen Builds.
     *
     * @param buildId Build-ID des abgestürzten Builds
     * @param stackTrace obfuskierter Stacktrace
     * @return deobfuskierter Stacktrace, oder leer, wenn kein Mapping für den Build vorliegt
     * @throws IOException wenn das Mapping nicht gelesen werden kann
     */
    public Optional<String> symbolicate(String buildId, String stackTrace) throws IOException {
        if (!hasBuild(buildId)) {
            return Optional.empty();
        }
        String text = Files.readString(fileFor(buildId), StandardCharsets.UTF_8);
        return Optional.of(symbolicate(parse(text), stackTrace));
    }

    private static String symbolicate(Parsed mapping, String stackTrace) {
        StringBuilder out = new StringBuilder();
        for (String line : stackTrace.lines().toList()) {
            out.append(rename(mapping, line)).append('\n');
        }
        return out.toString();
    }

    private static String rename(Parsed mapping, String line) {
        Matcher frame = FRAME.matcher(line);
        if (frame.matches()) {
            String cls = mapping.classes().getOrDefault(frame.group(2), frame.group(2));
            String method = mapping.methods().getOrDefault(frame.group(2), Map.of())
                    .getOrDefault(frame.group(3), frame.group(3));
            return frame.group(1) + cls + "." + method + frame.group(4);
        }
        Matcher type = TYPE_LINE.matcher(line);
        if (type.matches()) {
            String cls = mapping.classes().getOrDefault(type.group(2), type.group(2));
            return type.group(1) + cls + type.group(3);
        }
        return line;
    }

    private static Parsed parse(String text) {
        Map<String, String> classes = new HashMap<>();
        Map<String, Map<String, String>> methods = new HashMap<>();
        Map<String, Map<String, Boolean>> ambiguous = new HashMap<>();
        String currentObf = null;
        for (String line : text.lines().toList()) {
            Matcher cls = CLASS_LINE.matcher(line);
            if (cls.matches()) {
                classes.put(cls.group(2), cls.group(1));
                currentObf = cls.group(2);
                continue;
            }
            Matcher member = MEMBER_LINE.matcher(line);
            if (currentObf != null && member.matches()) {
                String left = LINE_RANGE_SUFFIX.matcher(
                        LINE_RANGE_PREFIX.matcher(member.group(1)).replaceFirst("")).replaceFirst("");
                int paren = left.indexOf('(');
                int space = paren < 0 ? -1 : left.lastIndexOf(' ', paren);
                if (space >= 0) {
                    String origName = left.substring(space + 1, paren);
                    String obfName = member.group(2);
                    Map<String, String> byObf = methods.computeIfAbsent(currentObf, k -> new HashMap<>());
                    Map<String, Boolean> seen = ambiguous.computeIfAbsent(currentObf, k -> new HashMap<>());
                    String previous = byObf.putIfAbsent(obfName, origName);
                    if (previous != null && !previous.equals(origName)) {
                        seen.put(obfName, true);
                    }
                }
            }
        }
        for (Map.Entry<String, Map<String, Boolean>> e : ambiguous.entrySet()) {
            e.getValue().keySet().forEach(obf -> methods.get(e.getKey()).remove(obf));
        }
        return new Parsed(classes, methods);
    }

    private Path fileFor(String buildId) {
        return dir.resolve(buildId + SUFFIX);
    }

    private record Parsed(Map<String, String> classes, Map<String, Map<String, String>> methods) {
    }
}
