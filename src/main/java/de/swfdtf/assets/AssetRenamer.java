package de.swfdtf.assets;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

/**
 * GUID-basiertes Umbenennen mit Neuschreiben der Pfadreferenzen ({@code #5648}).
 *
 * <p>Das umzubenennende Asset wird über seine {@link AssetGuid} identifiziert. {@link #rename(AssetGuid, Path)}
 * ermittelt daraus den aktuellen Pfad, schreibt in allen Text-Projektdateien (Standard: {@code .vjava},
 * {@code .scene}, {@code .vscene}, {@code .json}, {@code .tmj}) jedes <em>vollständig</em> quotierte
 * Zeichenkettenliteral um, das den alten Pfad benennt, und verschiebt danach Quelle samt {@code .vmeta}-Sidecar.
 * Erkannt werden der projektrelative Pfad ({@code "assets/images/a.png"}) und die auf {@code assets/} bezogene
 * Kurzform ({@code "images/a.png"}). Teilstrings anderer Literale (z. B. {@code a.png.bak}) und
 * {@code guid:}-Referenzen bleiben unberührt. Jede Datei wird atomar ersetzt; scheitert eine spätere Phase, werden
 * bereits umgeschriebene Dateien wiederhergestellt. Nicht thread-sicher.</p>
 */
public final class AssetRenamer {

    /** Standardmäßig durchsuchte Dateiendungen (ohne Punkt, kleingeschrieben). */
    public static final Set<String> DEFAULT_TEXT_EXTENSIONS = Set.of("vjava", "scene", "vscene", "json", "tmj");

    private static final Set<String> SKIPPED_DIRECTORIES = Set.of("build", "saves", "out", "dist");
    private static final String ASSETS_PREFIX = "assets/";

    /**
     * Ergebnis eines Umbenennens.
     *
     * @param guid GUID des Assets (unverändert)
     * @param from alter relativer Pfad
     * @param to neuer relativer Pfad
     * @param referencesRewritten Anzahl umgeschriebener Literale
     * @param changedFiles Dateien, in denen mindestens eine Referenz umgeschrieben wurde (relativ, sortiert)
     */
    public record RenameReport(AssetGuid guid, Path from, Path to, int referencesRewritten,
            List<Path> changedFiles) {

        /**
         * Erstellt eine unveränderliche Kopie.
         *
         * @param guid GUID
         * @param from alter Pfad
         * @param to neuer Pfad
         * @param referencesRewritten Anzahl umgeschriebener Literale
         * @param changedFiles geänderte Dateien
         */
        public RenameReport {
            changedFiles = List.copyOf(changedFiles);
        }
    }

    private record Rewrite(Path file, byte[] original, byte[] updated, int count) {
    }

    private final AssetGuidIndex index;
    private final Set<String> textExtensions;

    /**
     * Erstellt einen Umbenenner mit den Standard-Endungen.
     *
     * @param index bereits mit {@link AssetGuidIndex#scan()} aufgebauter GUID-Index
     */
    public AssetRenamer(AssetGuidIndex index) {
        this(index, DEFAULT_TEXT_EXTENSIONS);
    }

    /**
     * Erstellt einen Umbenenner.
     *
     * @param index bereits mit {@link AssetGuidIndex#scan()} aufgebauter GUID-Index
     * @param textExtensions zu durchsuchende Dateiendungen (ohne Punkt)
     */
    public AssetRenamer(AssetGuidIndex index, Set<String> textExtensions) {
        this.index = Objects.requireNonNull(index, "index");
        this.textExtensions = Set.copyOf(textExtensions);
    }

    /**
     * Benennt das Asset mit dem gegebenen alten Pfad um.
     *
     * @param from bisheriger relativer Pfad
     * @param to neuer relativer Pfad
     * @return Bericht
     * @throws IOException bei Dateisystemfehlern (Zustand wird zurückgesetzt)
     * @throws IllegalArgumentException wenn der Pfad nicht indiziert ist
     */
    public RenameReport rename(Path from, Path to) throws IOException {
        AssetGuid guid = index.guidOf(from)
                .orElseThrow(() -> new IllegalArgumentException("Nicht indiziertes Asset: " + from));
        return rename(guid, to);
    }

    /**
     * Benennt das Asset mit der gegebenen GUID um und schreibt alle Pfadreferenzen neu.
     *
     * @param guid GUID des Assets
     * @param newRelativePath neuer Pfad relativ zum Projektordner
     * @return Bericht
     * @throws IOException bei Dateisystemfehlern (Zustand wird zurückgesetzt)
     * @throws IllegalArgumentException wenn die GUID unbekannt oder das Ziel bereits belegt ist
     */
    public RenameReport rename(AssetGuid guid, Path newRelativePath) throws IOException {
        Path from = index.pathOf(guid)
                .orElseThrow(() -> new IllegalArgumentException("Unbekannte GUID: " + guid));
        Path to = newRelativePath.normalize();
        Path root = index.root();
        if (Files.exists(root.resolve(to))) {
            throw new IllegalArgumentException("Ziel existiert bereits: " + to);
        }
        Map<String, String> replacements = replacements(unix(from), unix(to));
        List<Rewrite> rewrites = planRewrites(root, replacements);

        List<Rewrite> applied = new ArrayList<>();
        try {
            for (Rewrite rewrite : rewrites) {
                replaceAtomically(root.resolve(rewrite.file()), rewrite.updated());
                applied.add(rewrite);
            }
            index.moveAsset(from, to);
        } catch (IOException | RuntimeException e) {
            for (Rewrite rewrite : applied) {
                replaceAtomically(root.resolve(rewrite.file()), rewrite.original());
            }
            throw e;
        }
        int total = rewrites.stream().mapToInt(Rewrite::count).sum();
        return new RenameReport(guid, from, to, total, rewrites.stream().map(Rewrite::file).toList());
    }

    private static Map<String, String> replacements(String from, String to) {
        Map<String, String> map = new LinkedHashMap<>();
        map.put(from, to);
        if (from.startsWith(ASSETS_PREFIX) && to.startsWith(ASSETS_PREFIX)) {
            map.put(from.substring(ASSETS_PREFIX.length()), to.substring(ASSETS_PREFIX.length()));
        }
        return map;
    }

    private List<Rewrite> planRewrites(Path root, Map<String, String> replacements) throws IOException {
        List<Path> candidates;
        try (Stream<Path> walk = Files.walk(root)) {
            candidates = walk.filter(Files::isRegularFile).map(root::relativize)
                    .filter(this::isSearchable).sorted().toList();
        }
        List<Rewrite> rewrites = new ArrayList<>();
        for (Path file : candidates) {
            byte[] original = Files.readAllBytes(root.resolve(file));
            String text = new String(original, StandardCharsets.UTF_8);
            int[] count = new int[1];
            String updated = rewriteLiterals(text, replacements, count);
            if (count[0] > 0) {
                rewrites.add(new Rewrite(file, original, updated.getBytes(StandardCharsets.UTF_8), count[0]));
            }
        }
        return rewrites;
    }

    private boolean isSearchable(Path relative) {
        for (Path part : relative) {
            String name = part.toString();
            if (name.startsWith(".") || SKIPPED_DIRECTORIES.contains(name)) {
                return false;
            }
        }
        String name = relative.getFileName().toString().toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        return dot >= 0 && textExtensions.contains(name.substring(dot + 1));
    }

    /** Ersetzt vollständig quotierte Literale ({@code "…"} oder {@code '…'}, einzeilig) gemäß der Tabelle. */
    static String rewriteLiterals(String text, Map<String, String> replacements, int[] count) {
        StringBuilder out = new StringBuilder(text.length() + 32);
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c != '"' && c != '\'') {
                out.append(c);
                i++;
                continue;
            }
            int end = closingQuote(text, i, c);
            if (end < 0) {
                out.append(c);
                i++;
                continue;
            }
            String content = text.substring(i + 1, end);
            String replacement = replacements.get(content.replace('\\', '/'));
            if (replacement != null && !content.contains("\\\"")) {
                out.append(c).append(replacement).append(c);
                count[0]++;
            } else {
                out.append(text, i, end + 1);
            }
            i = end + 1;
        }
        return out.toString();
    }

    private static int closingQuote(String text, int open, char quote) {
        for (int j = open + 1; j < text.length(); j++) {
            char c = text.charAt(j);
            if (c == '\n' || c == '\r') {
                return -1;
            }
            if (c == '\\' && j + 1 < text.length()) {
                j++;
            } else if (c == quote) {
                return j;
            }
        }
        return -1;
    }

    private static void replaceAtomically(Path target, byte[] data) throws IOException {
        Path temp = Files.createTempFile(target.getParent(), ".rename-", ".part");
        try {
            Files.write(temp, data);
            Files.move(temp, target, StandardCopyOption.ATOMIC_MOVE,
                    StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static String unix(Path path) {
        return path.toString().replace('\\', '/');
    }
}
