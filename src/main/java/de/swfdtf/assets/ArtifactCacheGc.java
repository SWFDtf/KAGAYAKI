package de.swfdtf.assets;

import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

/**
 * Größenbasierte Bereinigung (LRU) für einen {@link ArtifactCache} ({@code #5683}).
 *
 * <p>Entfernt zunächst nicht mehr referenzierte Blobs. Liegt die Gesamtgröße danach noch über dem Limit,
 * werden die ältesten Einträge (nach {@code lastModifiedTime}) samt ihrer nur von ihnen genutzten Blobs
 * gelöscht, bis der Cache das Limit einhält. Unterstützt auch den CLI-Aufruf
 * {@code cache gc --max 10G [--cache <dir>]}.</p>
 */
public final class ArtifactCacheGc {

    private static final Pattern SIZE_PATTERN = Pattern.compile("^\\s*([0-9]+)\\s*([KMGT]?I?B?)\\s*$");

    /**
     * Ergebnis eines Bereinigungslaufs.
     *
     * @param entriesRemoved Anzahl gelöschter Einträge
     * @param blobsRemoved Anzahl gelöschter Blobs
     * @param bytesBefore Gesamtgröße vor dem Lauf in Bytes
     * @param bytesAfter Gesamtgröße nach dem Lauf in Bytes
     */
    public record GcReport(int entriesRemoved, int blobsRemoved, long bytesBefore, long bytesAfter) {

        /**
         * Freigegebene Bytes.
         *
         * @return {@code bytesBefore - bytesAfter}
         */
        public long bytesFreed() {
            return Math.max(0L, bytesBefore - bytesAfter);
        }
    }

    private record EntryInfo(Path file, FileTime lastModified, Set<String> blobHexes) {
    }

    private ArtifactCacheGc() {
    }

    /**
     * Parst eine Größenangabe wie {@code 10G}, {@code 500M}, {@code 128K} oder {@code 1024B} (binär, Basis 1024).
     *
     * @param text Größenangabe
     * @return Byte-Anzahl (&ge; 0)
     * @throws IllegalArgumentException bei ungültiger Angabe
     */
    public static long parseSize(String text) {
        Objects.requireNonNull(text, "text");
        Matcher matcher = SIZE_PATTERN.matcher(text.toUpperCase(Locale.ROOT));
        if (!matcher.matches()) {
            throw new IllegalArgumentException("Ungültige Größenangabe: '" + text + "'");
        }
        long value = Long.parseLong(matcher.group(1));
        String unit = matcher.group(2);
        long multiplier = switch (unit) {
            case "", "B" -> 1L;
            case "K", "KB", "KIB" -> 1024L;
            case "M", "MB", "MIB" -> 1024L * 1024L;
            case "G", "GB", "GIB" -> 1024L * 1024L * 1024L;
            case "T", "TB", "TIB" -> 1024L * 1024L * 1024L * 1024L;
            default -> throw new IllegalArgumentException("Unbekannte Größeneinheit: '" + unit + "'");
        };
        return Math.multiplyExact(value, multiplier);
    }

    /**
     * Führt eine LRU-Bereinigung auf dem angegebenen Cache-Verzeichnis durch.
     *
     * @param cacheDir Verzeichnis {@code .kagayaki/cache}
     * @param maxBytes erlaubte Maximalgröße in Bytes (&ge; 0)
     * @return Bericht über entfernte Dateien und Byte-Bilanz
     * @throws IOException bei Dateisystemfehlern
     */
    public static GcReport collect(Path cacheDir, long maxBytes) throws IOException {
        Objects.requireNonNull(cacheDir, "cacheDir");
        if (maxBytes < 0) {
            throw new IllegalArgumentException("maxBytes darf nicht negativ sein: " + maxBytes);
        }
        Path entriesRoot = cacheDir.resolve("entries");
        Path blobsRoot = cacheDir.resolve("blobs");
        long bytesBefore = directorySize(entriesRoot) + directorySize(blobsRoot);
        if (!Files.isDirectory(entriesRoot) && !Files.isDirectory(blobsRoot)) {
            return new GcReport(0, 0, 0L, 0L);
        }

        List<EntryInfo> entries = scanEntries(entriesRoot);
        int blobsRemoved = removeUnreferencedBlobs(blobsRoot, referencedBlobs(entries));
        long currentBytes = directorySize(entriesRoot) + directorySize(blobsRoot);
        int entriesRemoved = 0;

        entries.sort(Comparator.comparing(EntryInfo::lastModified)
                .thenComparing(e -> e.file().getFileName().toString()));

        List<EntryInfo> remaining = new ArrayList<>(entries);
        int index = 0;
        while (currentBytes > maxBytes && index < remaining.size()) {
            EntryInfo victim = remaining.get(index++);
            Files.deleteIfExists(victim.file());
            entriesRemoved++;
            Set<String> liveBlobs = referencedBlobs(remaining.subList(index, remaining.size()));
            blobsRemoved += removeUnreferencedBlobs(blobsRoot, liveBlobs);
            currentBytes = directorySize(entriesRoot) + directorySize(blobsRoot);
        }
        return new GcReport(entriesRemoved, blobsRemoved, bytesBefore, currentBytes);
    }

    /**
     * CLI-Einstiegspunkt für {@code cache gc --max <size> [--cache <cacheDir>]}.
     *
     * @param args Argumente nach {@code cache}
     * @param out Standardausgabe
     * @param err Fehlerausgabe
     * @return Exitcode (0 bei Erfolg, sonst ungleich 0)
     */
    public static int runCli(String[] args, PrintStream out, PrintStream err) {
        Objects.requireNonNull(out, "out");
        Objects.requireNonNull(err, "err");
        if (args == null || args.length == 0 || !"gc".equals(args[0].trim())) {
            err.println("Usage: cache gc --max <size> [--cache <cacheDir>]");
            return 2;
        }
        String maxText = null;
        Path cacheDir = Path.of(".").resolve(ArtifactCache.RELATIVE_PATH);
        for (int i = 1; i < args.length; i++) {
            String arg = args[i];
            if ("--max".equals(arg) && i + 1 < args.length) {
                maxText = args[++i];
            } else if ("--cache".equals(arg) && i + 1 < args.length) {
                cacheDir = Path.of(args[++i]);
            } else {
                err.println("Unknown option: " + arg);
                return 2;
            }
        }
        if (maxText == null) {
            err.println("Missing required option: --max <size>");
            return 2;
        }
        try {
            long maxBytes = parseSize(maxText);
            GcReport report = collect(cacheDir, maxBytes);
            out.printf(Locale.ROOT,
                    "Cache GC done: removed %d entries, %d blobs, freed %d bytes (%d -> %d bytes)%n",
                    report.entriesRemoved(), report.blobsRemoved(), report.bytesFreed(),
                    report.bytesBefore(), report.bytesAfter());
            return 0;
        } catch (IOException | IllegalArgumentException | ArithmeticException e) {
            err.println("Cache GC failed: " + e.getMessage());
            return 1;
        }
    }

    private static List<EntryInfo> scanEntries(Path entriesRoot) throws IOException {
        List<EntryInfo> result = new ArrayList<>();
        if (!Files.isDirectory(entriesRoot)) {
            return result;
        }
        try (Stream<Path> walk = Files.walk(entriesRoot)) {
            for (Path file : walk.filter(Files::isRegularFile).toList()) {
                FileTime mtime = Files.getLastModifiedTime(file);
                Set<String> blobs = parseReferencedBlobs(file);
                result.add(new EntryInfo(file, mtime, blobs));
            }
        }
        return result;
    }

    private static Set<String> parseReferencedBlobs(Path entryFile) throws IOException {
        Set<String> blobs = new HashSet<>();
        for (String line : Files.readAllLines(entryFile, StandardCharsets.UTF_8)) {
            if (line.startsWith("artifact=")) {
                String[] parts = line.substring("artifact=".length()).split("=", 2);
                if (parts.length == 2) {
                    blobs.add(parts[1]);
                }
            }
        }
        return blobs;
    }

    private static Set<String> referencedBlobs(List<EntryInfo> entries) {
        Set<String> live = new HashSet<>();
        for (EntryInfo entry : entries) {
            live.addAll(entry.blobHexes());
        }
        return live;
    }

    private static int removeUnreferencedBlobs(Path blobsRoot, Set<String> liveBlobs) throws IOException {
        if (!Files.isDirectory(blobsRoot)) {
            return 0;
        }
        int removed = 0;
        try (Stream<Path> walk = Files.walk(blobsRoot)) {
            for (Path blob : walk.filter(Files::isRegularFile).toList()) {
                String hex = blob.getFileName().toString();
                if (!liveBlobs.contains(hex)) {
                    Files.deleteIfExists(blob);
                    removed++;
                }
            }
        }
        return removed;
    }

    private static long directorySize(Path root) throws IOException {
        if (!Files.isDirectory(root)) {
            return 0L;
        }
        long total = 0L;
        try (Stream<Path> walk = Files.walk(root)) {
            for (Path file : walk.filter(Files::isRegularFile).toList()) {
                total += Files.size(file);
            }
        }
        return total;
    }
}
