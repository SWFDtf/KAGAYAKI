package de.swfdtf.assets;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Stream;

/**
 * Erreichbarkeitsanalyse für den Release-Build ({@code #5651}).
 *
 * <p>Ausgehend von Einstiegsskripten werden alle erreichbaren {@code .vjava}-Skripte und daraus die referenzierten
 * Assets bestimmt; alles unter {@code assets/}, was nicht erreichbar ist, wird im {@link Report} als ausgeschlossen
 * geführt. Die Analyse ist bewusst <em>konservativ</em> (im Zweifel bleibt ein Asset im Archiv):</p>
 * <ul>
 *   <li><b>Skripte:</b> Einstiegsskripte, per {@code include} oder Literal {@code "….vjava"} eingebundene Skripte,
 *       Skripte, deren Label im Quelltext eines erreichbaren Skripts als Bezeichner oder Literal vorkommt
 *       ({@code jump}, {@code call}, Menüziele, {@code Jump("…")}), sowie Skripte ohne Labels (reine
 *       Deklarationsdateien mit globalen {@code image}/{@code define}/{@code screen}).</li>
 *   <li><b>Assets:</b> jedes Zeichenkettenliteral eines erreichbaren Skripts (außerhalb von Kommentaren
 *       {@code #} und {@code //}) benennt ein Asset, wenn es dem Projektpfad ({@code assets/bg/a.png}), dem auf
 *       {@code assets/} bezogenen Pfad, einer dieser Formen ohne Endung, einer {@code guid:<uuid>}-Referenz
 *       (gelesen aus den {@code .vmeta}-Sidecars) entspricht oder ein Verzeichnispräfix mit {@code /} am Ende
 *       ist.</li>
 *   <li><b>Transitiv:</b> erreichbare Textassets ({@code json}, {@code tmj}, {@code tmx}, {@code tsx},
 *       {@code tsj}, {@code gltf}, {@code scene}, {@code vscene}) und {@code project.vjava.json} werden nach
 *       Literalen durchsucht, die relativ zur Datei oder zum Projekt auf weitere Assets zeigen.</li>
 *   <li><b>Sidecars:</b> {@code .vmeta} folgt seiner Quelle; Sidecars ausgeschlossener oder fehlender Quellen sind
 *       ebenfalls ausgeschlossen.</li>
 * </ul>
 * <p>Dynamisch zusammengesetzte Pfade (Konkatenation zur Laufzeit) sind statisch nicht auflösbar; dafür dient das
 * Verzeichnispräfix-Literal. Zustandslos und thread-sicher.</p>
 */
public final class AssetReachability {

    /** Projektrelativer Asset-Ordner. */
    public static final String ASSETS_PREFIX = "assets/";

    private static final Set<String> SKIPPED_DIRECTORIES = Set.of(".git", "build", ".gradle", "saves", "out", "dist");
    private static final Set<String> TEXT_ASSET_EXTENSIONS =
            Set.of("json", "tmj", "tmx", "tsx", "tsj", "gltf", "scene", "vscene");
    private static final String SCRIPT_EXTENSION = ".vjava";
    private static final String DESCRIPTOR = "project.vjava.json";

    /**
     * Ergebnis der Analyse; alle Listen sind sortiert und unveränderlich.
     *
     * @param entryScripts verwendete Einstiegsskripte
     * @param reachableScripts erreichbare Skripte
     * @param unreachableScripts nicht erreichbare Skripte (bleiben im Archiv, ihre Assets zählen nicht)
     * @param reachableAssets erreichbare Assets (ohne Sidecars)
     * @param excludedAssets ausgeschlossene Assets (ohne Sidecars)
     * @param excludedPaths alle auszuschließenden Dateien, also {@code excludedAssets} plus verwaiste/zugehörige
     *        Sidecars
     */
    public record Report(List<String> entryScripts, List<String> reachableScripts, List<String> unreachableScripts,
            List<String> reachableAssets, List<String> excludedAssets, List<String> excludedPaths) {

        /**
         * Erstellt unveränderliche Kopien.
         *
         * @param entryScripts Einstiegsskripte
         * @param reachableScripts erreichbare Skripte
         * @param unreachableScripts nicht erreichbare Skripte
         * @param reachableAssets erreichbare Assets
         * @param excludedAssets ausgeschlossene Assets
         * @param excludedPaths auszuschließende Dateien
         */
        public Report {
            entryScripts = List.copyOf(entryScripts);
            reachableScripts = List.copyOf(reachableScripts);
            unreachableScripts = List.copyOf(unreachableScripts);
            reachableAssets = List.copyOf(reachableAssets);
            excludedAssets = List.copyOf(excludedAssets);
            excludedPaths = List.copyOf(excludedPaths);
        }

        /**
         * Rendert den Bericht als Text (eine Zeile je Datei, Präfix {@code kept}/{@code excluded}).
         *
         * @return Berichtstext
         */
        public String toText() {
            StringBuilder text = new StringBuilder("# KAGAYAKI reachability report\n");
            text.append("entry-scripts: ").append(String.join(", ", entryScripts)).append('\n');
            reachableAssets.forEach(path -> text.append("kept ").append(path).append('\n'));
            excludedAssets.forEach(path -> text.append("excluded ").append(path).append('\n'));
            text.append("summary: kept=").append(reachableAssets.size()).append(" excluded=")
                    .append(excludedAssets.size()).append('\n');
            return text.toString();
        }
    }

    private record ScriptInfo(Set<String> labels, Set<String> identifiers, List<String> literals) {
    }

    private AssetReachability() {
    }

    /**
     * Liefert alle Skripte, die das Label (z. B. {@code ProjectDescriptor.getEntryLabel()}) definieren.
     *
     * @param projectRoot Projektordner
     * @param label Label-Name
     * @return projektrelative Skriptpfade (sortiert)
     */
    public static List<String> scriptsDefiningLabel(Path projectRoot, String label) {
        Path root = projectRoot.toAbsolutePath().normalize();
        List<String> result = new ArrayList<>();
        for (String script : discover(root, true)) {
            if (scan(read(root.resolve(script))).labels().contains(label)) {
                result.add(script);
            }
        }
        return result;
    }

    /**
     * Analysiert ein Projekt.
     *
     * @param projectRoot Projektordner
     * @param entryScripts projektrelative Einstiegsskripte (Unix-Pfade)
     * @return Bericht
     * @throws IllegalArgumentException wenn ein Einstiegsskript nicht existiert
     */
    public static Report analyze(Path projectRoot, Collection<String> entryScripts) {
        Path root = Objects.requireNonNull(projectRoot, "projectRoot").toAbsolutePath().normalize();
        List<String> scripts = discover(root, true);
        for (String entry : entryScripts) {
            if (!scripts.contains(entry)) {
                throw new IllegalArgumentException("Einstiegsskript nicht gefunden: " + entry);
            }
        }
        Map<String, ScriptInfo> infos = new TreeMap<>();
        for (String script : scripts) {
            infos.put(script, scan(read(root.resolve(script))));
        }
        Set<String> reachableScripts = reachableScripts(infos, entryScripts);

        List<String> assetFiles = discover(root, false);
        Lookup lookup = new Lookup(root, assetFiles);
        Set<String> reachable = new TreeSet<>();
        Deque<String> pendingTexts = new ArrayDeque<>();
        for (String script : reachableScripts) {
            collect(infos.get(script).literals(), "", lookup, reachable, pendingTexts);
        }
        if (Files.isRegularFile(root.resolve(DESCRIPTOR))) {
            collect(quotedLiterals(read(root.resolve(DESCRIPTOR))), "", lookup, reachable, pendingTexts);
        }
        Set<String> visitedTexts = new HashSet<>();
        while (!pendingTexts.isEmpty()) {
            String asset = pendingTexts.poll();
            if (visitedTexts.add(asset) && isTextAsset(asset)) {
                int slash = asset.lastIndexOf('/');
                String directory = slash < 0 ? "" : asset.substring(0, slash + 1);
                collect(quotedLiterals(read(root.resolve(asset))), directory, lookup, reachable, pendingTexts);
            }
        }

        List<String> sources = new ArrayList<>();
        List<String> sidecars = new ArrayList<>();
        for (String file : assetFiles) {
            (file.endsWith(AssetMeta.SIDECAR_EXTENSION) ? sidecars : sources).add(file);
        }
        List<String> excludedAssets = sources.stream().filter(file -> !reachable.contains(file)).toList();
        List<String> excludedPaths = new ArrayList<>(excludedAssets);
        for (String sidecar : sidecars) {
            String source = sidecar.substring(0, sidecar.length() - AssetMeta.SIDECAR_EXTENSION.length());
            if (!reachable.contains(source)) {
                excludedPaths.add(sidecar);
            }
        }
        excludedPaths.sort(String::compareTo);
        List<String> unreachableScripts = scripts.stream().filter(s -> !reachableScripts.contains(s)).toList();
        return new Report(new ArrayList<>(entryScripts), new ArrayList<>(reachableScripts), unreachableScripts,
                new ArrayList<>(reachable), excludedAssets, excludedPaths);
    }

    private static Set<String> reachableScripts(Map<String, ScriptInfo> infos, Collection<String> entries) {
        Map<String, List<String>> definers = new HashMap<>();
        Set<String> reachable = new TreeSet<>(entries);
        for (Map.Entry<String, ScriptInfo> info : infos.entrySet()) {
            if (info.getValue().labels().isEmpty()) {
                reachable.add(info.getKey());
            }
            for (String label : info.getValue().labels()) {
                definers.computeIfAbsent(label, ignored -> new ArrayList<>()).add(info.getKey());
            }
        }
        Deque<String> queue = new ArrayDeque<>(reachable);
        Set<String> visited = new HashSet<>();
        while (!queue.isEmpty()) {
            String script = queue.poll();
            if (!visited.add(script)) {
                continue;
            }
            ScriptInfo info = infos.get(script);
            List<String> targets = new ArrayList<>();
            for (String name : info.identifiers()) {
                targets.addAll(definers.getOrDefault(name, List.of()));
            }
            for (String literal : info.literals()) {
                targets.addAll(definers.getOrDefault(literal, List.of()));
                if (literal.endsWith(SCRIPT_EXTENSION)) {
                    targets.addAll(resolveScript(infos.keySet(), script, literal));
                }
            }
            for (String target : targets) {
                if (reachable.add(target) || !visited.contains(target)) {
                    queue.add(target);
                }
            }
        }
        return reachable;
    }

    private static List<String> resolveScript(Set<String> scripts, String from, String literal) {
        String normalized = normalize(literal);
        int slash = from.lastIndexOf('/');
        String sibling = normalize((slash < 0 ? "" : from.substring(0, slash + 1)) + normalized);
        List<String> found = new ArrayList<>();
        for (String candidate : List.of(normalized, sibling)) {
            if (scripts.contains(candidate)) {
                found.add(candidate);
            }
        }
        return found;
    }

    private static void collect(List<String> literals, String baseDirectory, Lookup lookup, Set<String> reachable,
            Deque<String> pendingTexts) {
        for (String literal : literals) {
            for (String asset : lookup.resolve(literal, baseDirectory)) {
                if (reachable.add(asset)) {
                    pendingTexts.add(asset);
                }
            }
        }
    }

    private static boolean isTextAsset(String asset) {
        String name = asset.toLowerCase(Locale.ROOT);
        int dot = name.lastIndexOf('.');
        return dot >= 0 && TEXT_ASSET_EXTENSIONS.contains(name.substring(dot + 1));
    }

    /** Index aller Varianten, unter denen ein Asset in einer Zeichenkette erscheinen kann. */
    private static final class Lookup {
        private final Map<String, List<String>> byKey = new HashMap<>();
        private final List<String> assets;

        Lookup(Path root, List<String> assetFiles) {
            this.assets = assetFiles.stream().filter(f -> !f.endsWith(AssetMeta.SIDECAR_EXTENSION)).toList();
            for (String asset : assets) {
                String noExtension = stripExtension(asset);
                for (String key : List.of(asset, noExtension)) {
                    add(key, asset);
                    add(key.substring(ASSETS_PREFIX.length()), asset);
                }
            }
            for (String file : assetFiles) {
                if (file.endsWith(AssetMeta.SIDECAR_EXTENSION)) {
                    try {
                        AssetMeta meta = AssetMeta.read(root.resolve(file));
                        String source = file.substring(0, file.length() - AssetMeta.SIDECAR_EXTENSION.length());
                        add(AssetGuidIndex.REFERENCE_PREFIX + meta.guid(), source);
                    } catch (IOException | RuntimeException e) {
                        // unlesbare Sidecar: Quelle bleibt nur über ihren Pfad erreichbar
                    }
                }
            }
        }

        private void add(String key, String asset) {
            byKey.computeIfAbsent(key, ignored -> new ArrayList<>()).add(asset);
        }

        List<String> resolve(String literal, String baseDirectory) {
            String normalized = normalize(literal);
            if (normalized.isEmpty()) {
                return List.of();
            }
            List<String> found = new ArrayList<>(byKey.getOrDefault(normalized, List.of()));
            if (!baseDirectory.isEmpty()) {
                found.addAll(byKey.getOrDefault(normalize(baseDirectory + normalized), List.of()));
            }
            if (normalized.endsWith("/")) {
                for (String asset : assets) {
                    if (asset.startsWith(normalized) || asset.startsWith(ASSETS_PREFIX + normalized)) {
                        found.add(asset);
                    }
                }
            }
            return found;
        }
    }

    private static String stripExtension(String path) {
        int dot = path.lastIndexOf('.');
        return dot > path.lastIndexOf('/') ? path.substring(0, dot) : path;
    }

    private static String normalize(String literal) {
        String path = literal.replace('\\', '/');
        if (path.startsWith(AssetGuidIndex.REFERENCE_PREFIX)) {
            return path;
        }
        List<String> parts = new ArrayList<>();
        for (String part : path.split("/", -1)) {
            if (part.equals("..") && !parts.isEmpty()) {
                parts.remove(parts.size() - 1);
            } else if (!part.equals(".")) {
                parts.add(part);
            }
        }
        return String.join("/", parts);
    }

    private static List<String> discover(Path root, boolean scripts) {
        List<String> found = new ArrayList<>();
        Path start = scripts ? root : root.resolve("assets");
        if (!Files.isDirectory(start)) {
            return found;
        }
        Path realRoot;
        try {
            realRoot = root.toRealPath();
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        try (Stream<Path> walk = Files.walk(start)) {
            walk.filter(Files::isRegularFile)
                    .filter(file -> isWithinRealRoot(file, realRoot))
                    .map(root::relativize)
                    .forEach(relative -> {
                        for (Path part : relative) {
                            if (SKIPPED_DIRECTORIES.contains(part.toString())) {
                                return;
                            }
                        }
                        String unix = relative.toString().replace('\\', '/');
                        if (!scripts || unix.endsWith(SCRIPT_EXTENSION)) {
                            found.add(unix);
                        }
                    });
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        found.sort(String::compareTo);
        return found;
    }

    private static boolean isWithinRealRoot(Path candidate, Path realRoot) {
        try {
            return candidate.toRealPath().startsWith(realRoot);
        } catch (IOException e) {
            return false;
        }
    }

    private static String read(Path file) {
        try {
            return Files.readString(file, StandardCharsets.UTF_8);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    /** Zerlegt ein Skript in Label-Definitionen, Bezeichner und Literale (Kommentare werden übersprungen). */
    private static ScriptInfo scan(String text) {
        Set<String> labels = new HashSet<>();
        Set<String> identifiers = new HashSet<>();
        List<String> literals = new ArrayList<>();
        String previous = "";
        int i = 0;
        int n = text.length();
        while (i < n) {
            char c = text.charAt(i);
            if (c == '#' || (c == '/' && i + 1 < n && text.charAt(i + 1) == '/')) {
                while (i < n && text.charAt(i) != '\n') {
                    i++;
                }
            } else if (c == '"' || c == '\'') {
                int end = i + 1;
                while (end < n && text.charAt(end) != c && text.charAt(end) != '\n') {
                    end += text.charAt(end) == '\\' ? 2 : 1;
                }
                if (end < n && text.charAt(end) == c) {
                    literals.add(text.substring(i + 1, end));
                    i = end + 1;
                } else {
                    i++;
                }
                previous = "";
            } else if (Character.isJavaIdentifierStart(c)) {
                int end = i + 1;
                while (end < n && Character.isJavaIdentifierPart(text.charAt(end))) {
                    end++;
                }
                String word = text.substring(i, end);
                identifiers.add(word);
                if (previous.equals("label")) {
                    labels.add(word);
                }
                previous = word;
                i = end;
            } else {
                i++;
            }
        }
        return new ScriptInfo(labels, identifiers, literals);
    }

    /** Alle quotierten Zeichenketten eines Textes (ohne Kommentarbehandlung, für JSON/TMX/glTF). */
    private static List<String> quotedLiterals(String text) {
        List<String> literals = new ArrayList<>();
        int i = 0;
        while (i < text.length()) {
            char c = text.charAt(i);
            if (c == '"' || c == '\'') {
                int end = text.indexOf(c, i + 1);
                if (end > 0) {
                    literals.add(text.substring(i + 1, end));
                    i = end + 1;
                    continue;
                }
            }
            i++;
        }
        return literals;
    }
}
