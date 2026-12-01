package de.swfdtf.core;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Kanonische Pfadnormalisierung ({@code #5433}).
 *
 * <p>{@link #canonical(String)} vereinheitlicht Trennzeichen ({@code \} → {@code /}), entfernt doppelte
 * Trenner, {@code .}-Segmente und führende {@code /}, löst {@code ..} auf (ohne die Wurzel zu verlassen) und
 * normalisiert nach Unicode-NFC (macOS liefert Dateinamen als NFD). {@link #findCaseCollisions(Collection)} meldet
 * Pfade, die sich nur in Groß-/Kleinschreibung oder Unicode-Form unterscheiden – auf case-insensitiven Dateisystemen
 * (macOS/Windows) überschreiben sie sich gegenseitig unbemerkt, auf Linux und in {@code .vpak}-Archiven sind es zwei
 * verschiedene Dateien. Das Studio meldet solche Funde als Lint-Warnung {@value #CASE_COLLISION}.</p>
 */
public final class PathCanon {

    /** Stabiler Diagnose-Code für Groß-/Kleinschreibungskollisionen. */
    public static final String CASE_COLLISION = "CASE_COLLISION";

    private PathCanon() {
    }

    /**
     * Eine Gruppe kollidierender Pfade.
     *
     * @param directory kanonischer Elternordner ({@code ""} = Wurzel)
     * @param paths     die kollidierenden Pfade (Struktur vereinheitlicht, Unicode-Form erhalten, sortiert)
     */
    public record CaseCollision(String directory, List<String> paths) {

        /** Kopiert die Pfadliste unveränderlich. */
        public CaseCollision {
            paths = List.copyOf(paths);
        }

        /**
         * Menschenlesbare Meldung.
         *
         * @return Meldung
         */
        public String message() {
            return "Pfade unterscheiden sich nur in Groß-/Kleinschreibung oder Unicode-Form "
                    + "(kollidieren auf macOS/Windows): " + String.join(", ", paths);
        }
    }

    /**
     * Kanonisiert einen relativen Pfad.
     *
     * @param path Rohpfad
     * @return kanonischer Pfad ({@code /}-getrennt, NFC, ohne {@code .}/{@code ..}, ohne führenden {@code /})
     * @throws IllegalArgumentException wenn {@code ..} die Wurzel verlassen würde
     */
    public static String canonical(String path) {
        return structural(Normalizer.normalize(Objects.requireNonNull(path, "path"), Normalizer.Form.NFC));
    }

    /** Vereinheitlicht nur die Pfadstruktur (Trenner, {@code .}, {@code ..}), ohne Unicode-Normalisierung. */
    private static String structural(String path) {
        String unified = path.replace('\\', '/');
        List<String> segments = new ArrayList<>();
        for (String segment : unified.split("/")) {
            if (segment.isEmpty() || ".".equals(segment)) {
                continue;
            }
            if ("..".equals(segment)) {
                if (segments.isEmpty()) {
                    throw new IllegalArgumentException("Pfad verlässt die Wurzel: " + path);
                }
                segments.remove(segments.size() - 1);
                continue;
            }
            segments.add(segment);
        }
        return String.join("/", segments);
    }

    /**
     * Liefert den Vergleichsschlüssel für case-insensitive Dateisysteme (kanonisch, NFC, Unicode-Kleinschreibung).
     *
     * @param path Rohpfad
     * @return Schlüssel
     */
    public static String caseKey(String path) {
        return canonical(path).toLowerCase(Locale.ROOT);
    }

    /**
     * Sucht Kollisionen in einer Pfadmenge.
     *
     * @param paths Pfade (beliebige Trenner/Unicode-Form)
     * @return Kollisionsgruppen, sortiert nach Schlüssel
     */
    public static List<CaseCollision> findCaseCollisions(Collection<String> paths) {
        Map<String, Set<String>> groups = new TreeMap<>();
        for (String raw : paths) {
            groups.computeIfAbsent(caseKey(raw), k -> new LinkedHashSet<>()).add(structural(raw));
        }
        List<CaseCollision> out = new ArrayList<>();
        for (Set<String> group : groups.values()) {
            if (group.size() < 2) {
                continue;
            }
            List<String> sorted = group.stream().sorted().toList();
            String first = canonical(sorted.get(0));
            int slash = first.lastIndexOf('/');
            out.add(new CaseCollision(slash < 0 ? "" : first.substring(0, slash), sorted));
        }
        return out;
    }

    /**
     * Sucht Kollisionen in allen Dateien einer {@link VfsSource} (z. B. {@code .vpak}-Archiv).
     *
     * @param source Quelle
     * @return Kollisionsgruppen
     * @throws IOException bei Lesefehlern
     */
    public static List<CaseCollision> scan(VfsSource source) throws IOException {
        return findCaseCollisions(source.list(""));
    }

    /**
     * Sucht Kollisionen in allen regulären Dateien unterhalb eines Verzeichnisses.
     *
     * @param root Wurzel
     * @return Kollisionsgruppen (Pfade relativ zur Wurzel)
     * @throws IOException bei Lesefehlern
     */
    public static List<CaseCollision> scan(Path root) throws IOException {
        if (!Files.isDirectory(root)) {
            return List.of();
        }
        List<String> files;
        try (Stream<Path> walk = Files.walk(root)) {
            files = walk.filter(Files::isRegularFile)
                    .map(p -> root.relativize(p).toString())
                    .toList();
        }
        return findCaseCollisions(files);
    }
}
